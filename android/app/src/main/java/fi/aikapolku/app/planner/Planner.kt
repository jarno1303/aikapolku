package fi.aikapolku.app.planner

import fi.aikapolku.app.data.ClientDay
import fi.aikapolku.app.data.DayChanges
import fi.aikapolku.app.data.EventChange
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.ExceptionKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupSchedule
import fi.aikapolku.app.data.Leave
import fi.aikapolku.app.data.MemberException
import fi.aikapolku.app.data.UnitOverrides
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/*
 * Suunnittelutila (30.11.2026, docs/SUUNNITTELUTILA.md): usean asukkaan viikko yhdellä kertaa.
 * Puhdasta logiikkaa ilman Androidia (ei Contextia eikä näkymiä), jotta tabletin näkymä ja
 * myöhempi tietokone- tai selainversio käyttävät samaa päättelyä ja yksikkötestit kattavat sen.
 *
 * Asukkaan päivä lasketaan aina samalla [ClientDay]-päättelyllä kuin asukkaan omassa
 * näkymässä: korvaukset, poikkeukset, toimintojen aikana piilossa olevat yksikön kohdat ja
 * lomat ovat mukana. Suunnittelutila vain yhdistää useamman asukkaan päivät ja kertoo, mistä
 * kukin kohta tulee ja kenellä se on.
 */

/** Mistä kohta tulee. Näkymä värittää lähteen mukaan. */
internal enum class SourceKind {
    /** Ylin yksikkö (esim. Villa Metsämaja). */
    UNIT,
    /** Alayksikkö (esim. Omena). */
    SUB_UNIT,
    /** Nimetty joukko tai ryhmä (esim. Saunavuoro). */
    GROUP,
    /** Päivän toiminta (esim. Päivätoiminta Tammi). */
    ACTIVITY,
    /** Asukkaan oma kohta. */
    OWN,
    /** Loma tai poissaolo. */
    LEAVE
}

internal data class ItemSource(val kind: SourceKind, val groupId: String = "", val name: String = "")

/**
 * Yksi kohta valittujen asukkaiden viikossa. Ryhmän kohta on yksi kohta, vaikka se olisi
 * monella asukkaalla ([residents]); asukkaan oma kohta on aina yhden asukkaan.
 */
internal enum class TimeChangeKind { DATED, RECURRING }

/** Keep the original time in the caregiver calendar even after all selected residents move. */
internal data class ResidentTimeChange(val kind: TimeChangeKind, val previousStart: String, val previousEnd: String)

internal data class ResidentItem(val start: String, val end: String, val name: String, val cardPhoto: String,
    val event: WeekEvent, val timeChange: ResidentTimeChange? = null)

internal data class PlanItem(
    /** Tunniste: sama kaikille asukkaille, joilla kohta on (asukkaan päivän tunnus, omissa asukas edessä). */
    val key: String,
    val day: Int,
    val start: String,
    /** Kestävän kohdan loppu (toiminta, päivätoiminta); tyhjä = kellonaikaan sidottu kortti. */
    val end: String,
    val name: String,
    val cardPhoto: String,
    val kind: EventKind,
    val source: ItemSource,
    /** Valituista asukkaista ne, joilla kohta on tänä päivänä. */
    val residents: List<String>,
    /** Valittujen asukkaiden määrä (kattavuus "2/3"). */
    val selected: Int,
    /** Asukkailla eri ajat (esim. toiminnan omat ajat): [start] on ensimmäisen. */
    val timesDiffer: Boolean = false,
    val residentItems: Map<String, ResidentItem> = emptyMap()
) {
    val coverage: String get() = "${residents.size}/$selected"
    val allSelected: Boolean get() = residents.size == selected

    /** Exact displayed time/name for this resident, including their recurring replacement. */
    fun forResident(id: String): PlanItem {
        val own = residentItems[id] ?: return this
        return copy(start = own.start, end = own.end, name = own.name, cardPhoto = own.cardPhoto, kind = own.event.kind)
    }
}

/** Saman asukkaan kaksi kohtaa päällekkäin samana päivänä. */
internal data class PlanConflict(val residentId: String, val day: Int, val first: String, val second: String) {
    /** Sama pari riippumatta järjestyksestä. */
    fun sameAs(other: PlanConflict): Boolean =
        residentId == other.residentId && day == other.day && setOf(first, second) == setOf(other.first, other.second)
}

/** Valittujen asukkaiden viikko: päivät 1–7 kellonajan mukaan ja päällekkäisyydet. */
internal data class PlanWeek(
    val monday: LocalDate,
    val residents: List<String>,
    val days: Map<Int, List<PlanItem>>,
    val conflicts: List<PlanConflict>
) {
    fun item(day: Int, key: String): PlanItem? = days[day].orEmpty().firstOrNull { it.key == key }
    fun conflictsOf(day: Int, key: String): List<PlanConflict> =
        conflicts.filter { it.day == day && (it.first == key || it.second == key) }
}

/** Muutoksen vaikutus ennen tallennusta: kenelle viikko muuttuu ja mitä päällekkäisyyksille käy. */
internal data class PlanImpact(
    /** Asukkaat, joiden viikko muuttuu. */
    val affected: List<String>,
    /** Valituista ne, joihin muutos ei vaikuta. */
    val unaffected: List<String>,
    val conflictsAdded: List<PlanConflict>,
    val conflictsRemoved: List<PlanConflict>
)

/** Kohta, joka lisätään usealle asukkaalle (kortti, ajat ja päivät). */
internal data class NewItem(
    val name: String,
    val cardPhoto: String,
    val time: String,
    val days: Set<Int>,
    val notify: Boolean = false,
    val notifyBefore: Int = 0
)

internal object Planner {

    /** Viikon maanantai päivämäärälle. */
    fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Kohdan lähde asukkaan päivän tunnuksesta. */
    fun sourceOf(eventId: String, all: List<Group>): ItemSource {
        if (eventId.startsWith(Leave.PREFIX)) return ItemSource(SourceKind.LEAVE)
        val (groupId, _) = GroupSchedule.parse(eventId) ?: return ItemSource(SourceKind.OWN)
        val g = all.firstOrNull { it.id == groupId } ?: return ItemSource(SourceKind.GROUP, groupId)
        val kind = when (g.kind) {
            GroupKind.UNIT -> if (g.parentId.isBlank()) SourceKind.UNIT else SourceKind.SUB_UNIT
            GroupKind.ACTIVITY -> SourceKind.ACTIVITY
            GroupKind.GROUP -> SourceKind.GROUP
        }
        return ItemSource(kind, g.id, g.name)
    }

    /**
     * Valittujen asukkaiden viikko. [days] = asukkaan päivän laskija (oletus: [ClientDay] ilman
     * poissaoloja ja päivämuutoksia, eli viikkorunko). [nameOf] = näytettävä nimi asukkaalle (päiväohjelman nimi).
     */
    fun week(
        residents: List<String>,
        all: List<Group>,
        ownPlans: Map<String, WeekPlan>,
        monday: LocalDate,
        nameOf: (residentId: String, event: WeekEvent) -> String = { _, e -> e.cardName },
        leaves: List<Leave> = emptyList(),
        leaveTitle: (Leave) -> String = { "" },
        personalChanges: (String) -> List<EventChange> = { emptyList() },
        days: (String) -> ClientDay = { id ->
            ClientDay(ownPlans[id] ?: WeekPlan(), Units.groupsFor(all, id), id,
                leaves = leaves.filter { it.memberId == id }, leaveTitle = leaveTitle, ownChanges = personalChanges(id))
        }
    ): PlanWeek {
        val selected = residents.distinct()
        val byDay = mutableMapOf<Int, List<PlanItem>>()
        val conflicts = mutableListOf<PlanConflict>()
        val perResident = selected.associateWith { days(it) }
        for (d in 1..7) {
            val date = monday.plusDays((d - 1).toLong())
            // Asukas → hänen päivänsä kohdat (avaimella).
            val entries = selected.associateWith { rid ->
                val source = perResident.getValue(rid)
                DayChanges.entries(source.eventsFor(date), source.withGroupChanges(personalChanges(rid)), date, null)
                    .filterNot { it.cancelled }
            }
            val dayItems = entries.mapValues { (rid, rows) -> rows.map { keyOf(rid, it.event) to it.event } }
            val merged = linkedMapOf<String, PlanItem>()
            for (rid in selected) for (entry in entries.getValue(rid)) {
                val e = entry.event
                val key = keyOf(rid, e)
                val prev = merged[key]
                val dated = entry.change != null && (entry.event.time != entry.original.time || entry.event.until != entry.original.until)
                val recurring = GroupSchedule.parse(e.id)?.let { (gid, eid) ->
                    val group = perResident.getValue(rid).groups.firstOrNull { it.id == gid }
                    val override = group?.eventTimes?.firstOrNull { it.eventId == eid && it.memberId == rid }
                    val raw = group?.plan?.event(eid)
                    if (override != null && raw != null &&
                        (entry.original.time != raw.time || entry.original.until != raw.until))
                        ResidentTimeChange(TimeChangeKind.RECURRING, raw.time, raw.until) else null
                }
                val timeChange = if (dated)
                    ResidentTimeChange(TimeChangeKind.DATED, entry.original.time, entry.original.until)
                else recurring
                val individual = ResidentItem(e.time, e.until, nameOf(rid, e), e.cardPhoto, e, timeChange)
                merged[key] = if (prev == null) {
                    PlanItem(
                        key = key, day = d, start = e.time, end = e.until, name = nameOf(rid, e), cardPhoto = e.cardPhoto,
                        kind = e.kind, source = sourceOf(e.id, all), residents = listOf(rid), selected = selected.size,
                        residentItems = mapOf(rid to individual)
                    )
                } else if (rid in prev.residents) prev
                else prev.copy(residents = prev.residents + rid, timesDiffer = prev.timesDiffer || prev.start != e.time || prev.end != e.until,
                    residentItems = prev.residentItems + (rid to individual))
            }
            byDay[d] = merged.values.sortedWith(compareBy({ WeekSchedule.minutesOf(it.start) }, { it.name }))
            for (rid in selected) conflicts += conflictsFor(rid, d, dayItems.getValue(rid))
        }
        return PlanWeek(monday, selected, byDay, conflicts)
    }

    /** Avain: ryhmän kohta on sama kaikille; oma kohta yksilöidään asukkaalla. */
    fun keyOf(residentId: String, e: WeekEvent): String =
        if (GroupSchedule.isGroupEvent(e.id)) e.id else "own:$residentId:${e.id}"

    /**
     * Päällekkäisyydet yhden asukkaan päivässä. Kortti on hetki ([start], 1 min); kestävä kohta
     * kestää [WeekEvent.until] asti. Saman ryhmän kohdat (toiminnan runko toiminnan aikana,
     * siirtymäkortit) eivät ole päällekkäisyyksiä keskenään.
     */
    fun conflictsFor(residentId: String, day: Int, items: List<Pair<String, WeekEvent>>): List<PlanConflict> {
        fun range(e: WeekEvent): IntRange {
            val s = WeekSchedule.minutesOf(e.time)
            val end = if (e.until.isNotBlank()) WeekSchedule.minutesOf(e.until) else s + 1
            return s until maxOf(end, s + 1)
        }
        fun owner(e: WeekEvent): String = GroupSchedule.parse(e.id)?.first ?: "own"
        val out = mutableListOf<PlanConflict>()
        for (i in items.indices) for (j in i + 1 until items.size) {
            val (ka, a) = items[i]
            val (kb, b) = items[j]
            // Lomakortti ei ole päällekkäisyys: lomalla näkyvät kohdat on jätetty tarkoituksella.
            if (a.id.startsWith(Leave.PREFIX) || b.id.startsWith(Leave.PREFIX)) continue
            if (owner(a) == owner(b) && owner(a) != "own") continue
            val ra = range(a)
            val rb = range(b)
            if (ra.first < rb.last + 1 && rb.first < ra.last + 1) out += PlanConflict(residentId, day, ka, kb)
        }
        return out
    }

    /** Muutoksen vaikutus: verrataan viikkoa ennen ja jälkeen (samat valitut asukkaat). */
    fun impact(before: PlanWeek, after: PlanWeek): PlanImpact {
        fun signature(w: PlanWeek, rid: String): List<String> = (1..7).flatMap { d ->
            w.days[d].orEmpty().filter { rid in it.residents }.map { it.forResident(rid) }
                .map {
                    val e = it.residentItems[rid]?.event
                    listOf(d, it.key, it.start, it.end, it.name, it.cardPhoto, it.kind,
                        e?.programId, e?.notify, e?.notifyBefore, e?.ongoing, e?.week, e?.onceDate, e?.everyWeek).joinToString("|")
                }
        }.sorted()
        val residents = (before.residents + after.residents).distinct()
        val affected = residents.filter { signature(before, it) != signature(after, it) }
        return PlanImpact(
            affected = affected,
            unaffected = residents - affected.toSet(),
            conflictsAdded = after.conflicts.filter { c -> before.conflicts.none { it.sameAs(c) } },
            conflictsRemoved = before.conflicts.filter { c -> after.conflicts.none { it.sameAs(c) } }
        )
    }

    // --- Muutokset (palauttavat uuden ryhmälistan; tallennus on näkymän ja varaston asia) ---

    /** Nimetty joukko, jossa ovat täsmälleen nämä asukkaat (ehdotetaan ennen uuden luomista). */
    fun groupWithMembers(all: List<Group>, members: Collection<String>): Group? {
        val wanted = members.toSet()
        // Ohjatun aloituksen kohdejoukko (korvaa yksikön kohtia) ei ole tavallinen joukko.
        return all.firstOrNull { it.kind == GroupKind.GROUP && !it.overrides && it.members.toSet() == wanted }
    }

    /**
     * Lisää kohta valituille: aina nimettyyn joukkoon (päätös 30.11.2026). [groupId] = olemassa
     * oleva joukko; tyhjä = uusi joukko nimellä [groupName] ja jäseninä [members].
     */
    fun addForSelected(
        all: List<Group>,
        members: List<String>,
        item: NewItem,
        groupId: String,
        groupName: String,
        newId: () -> String
    ): Pair<List<Group>, String> {
        require(members.isNotEmpty()) { "Ei valittuja asukkaita" }
        require(item.days.isNotEmpty()) { "Ei päiviä" }
        val events = item.days.sorted().map { d ->
            WeekEvent(
                id = newId(), day = d, week = WeekSchedule.WEEK_A, time = item.time, kind = EventKind.CARD,
                cardName = item.name, cardPhoto = item.cardPhoto, notify = item.notify, notifyBefore = item.notifyBefore
            )
        }
        // Olemassa oleva tavallinen joukko; muuten (ei löydy tai kohdejoukko) uusi joukko.
        val existing = all.firstOrNull { it.id == groupId && groupId.isNotBlank() && it.kind == GroupKind.GROUP && !it.overrides }
        val group = if (existing != null) {
            existing.copy(members = (existing.members + members).distinct(), plan = existing.plan.copy(events = existing.plan.events + events))
        } else {
            Group(id = newId(), name = groupName.trim().ifBlank { item.name }, members = members.distinct(), plan = WeekPlan(events))
        }
        return UnitOverrides.reconcile(all.filterNot { it.id == group.id } + group) to group.id
    }

    /** Ryhmän kohdan uusi kellonaika (koskee kaikkia jäseniä). */
    fun moveGroupEvent(all: List<Group>, groupId: String, eventId: String, time: String): List<Group> =
        UnitOverrides.reconcile(all.map { g ->
            if (g.id != groupId) g
            else g.copy(plan = g.plan.copy(events = g.plan.events.map { if (it.id == eventId) it.copy(time = time) else it }))
        })

    /** Move/resize the shared activity session for a weekday. Explicit member
     * overrides stay unchanged. Shift the activity's own plan with the start;
     * reject a shorter span if an existing card would fall outside it. */
    fun changeActivityTime(all: List<Group>, groupId: String, day: Int,
                           start: String, end: String): List<Group>? {
        val group = all.firstOrNull { it.id == groupId && it.kind == GroupKind.ACTIVITY } ?: return null
        val old = group.sessions.filter { it.day == day }.singleOrNull() ?: return null
        val first = WeekSchedule.minutesOf(start)
        val last = WeekSchedule.minutesOf(end)
        if (first >= last) return null
        val delta = first - WeekSchedule.minutesOf(old.start)
        val events = group.plan.events.map { event ->
            if (event.day != day) event else {
                val at = WeekSchedule.minutesOf(event.time) + delta
                val until = event.until.takeIf { it.isNotBlank() }?.let { WeekSchedule.minutesOf(it) + delta }
                if (at !in (first until last) || (until != null && (until <= at || until > last))) return null
                event.copy(time = WeekSchedule.formatTime(at / 60, at % 60),
                    until = until?.let { WeekSchedule.formatTime(it / 60, it % 60) }.orEmpty())
            }
        }
        val updated = group.copy(
            sessions = group.sessions.map { if (it.day == day) it.copy(start = start, end = end) else it },
            plan = group.plan.copy(events = events)
        )
        return UnitOverrides.reconcile(all.map { if (it.id == groupId) updated else it })
    }

    /** Toistuva poikkeus: asukkaalla ei tätä ryhmän kohtaa (ohjaajan oma poikkeus, ei lähdettä). */
    fun skipForResident(all: List<Group>, groupId: String, eventId: String, residentId: String): List<Group> =
        UnitOverrides.reconcile(all.map { g ->
            if (g.id != groupId) g
            else g.copy(exceptions = g.exceptions.filterNot { it.eventId == eventId && it.memberId == residentId } +
                MemberException(eventId, residentId, ExceptionKind.SKIP))
        })

    /** Jäsenet joukkoon tai pois. Tyhjä joukko palautetaan sellaisenaan: näkymä kysyy poistosta. */
    fun setMembers(all: List<Group>, groupId: String, members: List<String>): List<Group> =
        UnitOverrides.reconcile(all.map { g ->
            if (g.id != groupId) g
            else g.copy(members = members.distinct(), exceptions = g.exceptions.filter { it.memberId in members })
        })

    /** Joukon poisto (viimeinen jäsen poistettu ja ohjaaja vahvistaa). */
    fun deleteGroup(all: List<Group>, groupId: String): List<Group> = UnitOverrides.reconcile(all.filterNot { it.id == groupId })

    /** Asukkaat, joihin ryhmän kohta vaikuttaa (jäsenet ilman toistuvaa poikkeusta). */
    fun reachOf(group: Group, eventId: String): List<String> =
        group.members.filter { m -> group.exceptions.none { it.eventId == eventId && it.memberId == m } }
}
