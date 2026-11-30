package fi.aikapolku.app.data

/*
 * Ohjattu aloitus (V4, Y8): yksikkö, alayksiköt, asukkaat, yhteiset ruokailut ja päivän toiminnat
 * yhdellä kertaa. Puhdas rakentaja: tuottaa ryhmät, jotka tallennetaan GroupStoreen.
 */

/**
 * Yhteinen kohta (yleensä ruokailu). [weekday] / [weekend] = kellonaika, null = ei niinä päivinä.
 * [notifyBefore] = muistutus minuuttia ennen, null = ei muistutusta. [days] rajaa viikonpäivät
 * (1 = ma … 7 = su). [photo] = kortin kuva; tyhjä = valmis kortti [cardId].
 */
internal data class MealSpec(
    val cardId: String,
    val name: String,
    val weekday: String?,
    val weekend: String?,
    val notifyBefore: Int? = null,
    val days: Set<Int> = UnitSetup.ALL_DAYS,
    val photo: String = ""
) {
    /** Kortin kuva; sama kuva samana päivänä = sama kohta (tarkempi kohdejoukko korvaa). */
    val cardPhoto: String get() = photo.ifBlank { "builtin:$cardId" }
}

/** Kohdejoukko (30.11.2026): kenelle yhteiset kohdat tulevat. Koko yksikön kohdat ovat [UnitSpec.meals]. */
internal sealed interface RoundTarget {
    /** Alayksikkö [UnitSpec.subUnits]-listan indeksillä. */
    data class SubUnit(val index: Int) : RoundTarget

    /** Valitut asukkaat omana ryhmänään, esim. "Saunavuoro". */
    data class Selected(val name: String, val members: Set<String>) : RoundTarget
}

/** Kohdejoukon yhteiset kohdat. */
internal data class RoundSpec(val target: RoundTarget, val items: List<MealSpec>)

/** Esikatselun huomio: mikä korvaa minkä tai mahdollinen päällekkäisyys. */
internal enum class NoteKind {
    /** Tarkemman joukon kohta korvaa laajemman joukon saman kortin samana päivänä. */
    REPLACES,
    /** Sama kortti samana päivänä kahdesta yhtä tarkasta joukosta (molemmat näkyvät). */
    DUPLICATE,
    /** Valittujen asukkaiden kohta osuu asukkaan toiminnan ajalle (näkyy silti). */
    DURING_ACTIVITY
}

/** [group] = tarkempi joukko, [other] = laajempi joukko tai toiminta, [members] = asukkaat, joita koskee. */
internal data class SetupNote(
    val kind: NoteKind,
    val group: String,
    val other: String,
    val card: String,
    val days: Set<Int>,
    val members: Set<String>
)

internal data class UnitBuild(val groups: List<Group>, val notes: List<SetupNote>)

/** Päivän toiminta: nimi, kuva, kokoontumiset (päivä ja aika) ja asukkaat. */
internal data class ActivitySpec(
    val name: String,
    val photo: String,
    val sessions: List<ActivitySession>,
    val members: Set<String>
)

/** Alayksikkö ja sen asukkaat. */
internal data class SubUnitSpec(val name: String, val members: List<String>)

internal data class UnitSpec(
    val name: String,
    val subUnits: List<SubUnitSpec>,
    /** Asukkaat suoraan ylimmässä yksikössä (ei alayksikköä). */
    val members: List<String>,
    /** Koko yksikön yhteiset kohdat. */
    val meals: List<MealSpec>,
    val activities: List<ActivitySpec>,
    /** Alayksiköiden ja valittujen asukkaiden yhteiset kohdat (tarkempi voittaa). */
    val rounds: List<RoundSpec> = emptyList()
)

internal object UnitSetup {
    val ALL_DAYS: Set<Int> = (1..7).toSet()
    val WEEKDAYS = 1..5
    val WEEKEND = 6..7

    /** Tavalliset ruokailut ja ajat (arki / viikonloppu); ohjaaja muuttaa tarvittaessa. */
    fun defaultMeals(name: (String) -> String): List<MealSpec> = listOf(
        MealSpec("breakfast", name("breakfast"), "08:00", "09:00"),
        MealSpec("lunch_meal", name("lunch_meal"), "11:00", "12:00"),
        MealSpec("snack", name("snack"), "14:30", "14:30"),
        MealSpec("dinner", name("dinner"), "17:00", "17:00"),
        MealSpec("evening_snack", name("evening_snack"), "20:00", "20:00")
    )

    /** Asukaskierros: asukkaan omat kohdat viikko-ohjelmaan (uudet tunnukset [newId]illä). */
    fun ownEvents(items: List<MealSpec>, newId: () -> String): List<WeekEvent> = items.flatMap { m ->
        fun event(d: Int, t: String) = WeekEvent(
            newId(), d, WeekSchedule.WEEK_A, t, EventKind.CARD, cardName = m.name, cardPhoto = m.cardPhoto,
            notify = m.notifyBefore != null, notifyBefore = m.notifyBefore ?: 0
        )
        WEEKDAYS.filter { it in m.days }.mapNotNull { d -> m.weekday?.let { t -> event(d, t) } } +
            WEEKEND.filter { it in m.days }.mapNotNull { d -> m.weekend?.let { t -> event(d, t) } }
    }

    /** Rakentaa ryhmät: ylin yksikkö (ruokailut), alayksiköt (asukkaat) ja toiminnat. */
    fun build(spec: UnitSpec, newId: () -> String): List<Group> = buildWithNotes(spec, newId).groups

    /**
     * Rakentaa ryhmät ja esikatselun huomiot. Kohdejoukot: koko yksikkö ([UnitSpec.meals]) →
     * alayksiköt → valitut asukkaat. Tarkempi kohde voittaa: sama kortti samana päivänä
     * tarkemmasta joukosta korvaa laajemman.
     */
    fun buildWithNotes(spec: UnitSpec, newId: () -> String): UnitBuild {
        val topId = newId()
        var n = 0
        fun itemEvents(items: List<MealSpec>): List<WeekEvent> = items.flatMap { m ->
            fun event(d: Int, t: String) = WeekEvent(
                "m${n++}", d, WeekSchedule.WEEK_A, t, EventKind.CARD, cardName = m.name, cardPhoto = m.cardPhoto,
                notify = m.notifyBefore != null, notifyBefore = m.notifyBefore ?: 0
            )
            WEEKDAYS.filter { it in m.days }.mapNotNull { d -> m.weekday?.let { t -> event(d, t) } } +
                WEEKEND.filter { it in m.days }.mapNotNull { d -> m.weekend?.let { t -> event(d, t) } }
        }
        fun key(e: WeekEvent) = e.day to e.cardPhoto
        val notes = mutableListOf<SetupNote>()
        fun note(kind: NoteKind, group: String, other: String, card: String, day: Int, members: Set<String>) {
            val i = notes.indexOfFirst { it.kind == kind && it.group == group && it.other == other && it.card == card }
            if (i < 0) notes += SetupNote(kind, group, other, card, setOf(day), members)
            else notes[i] = notes[i].copy(days = notes[i].days + day, members = notes[i].members + members)
        }

        val directMembers = spec.members.distinct()
        // Alayksiköt alkuperäisellä indeksillä (nimettömät pois).
        val subIndex = spec.subUnits.indices.filter { spec.subUnits[it].name.isNotBlank() }
        val subEvents = subIndex.associateWith { i ->
            itemEvents(spec.rounds.filter { (it.target as? RoundTarget.SubUnit)?.index == i }.flatMap { it.items })
        }.toMutableMap()
        val subIds = subIndex.associateWith { newId() }
        val subMembers = subIndex.associateWith { spec.subUnits[it].members.distinct() }
        val topName = spec.name.trim()

        // 1. Alayksikkö korvaa koko yksikön kohdan.
        val topEvents = mutableListOf<WeekEvent>()
        val topExceptions = mutableListOf<MemberException>()
        itemEvents(spec.meals).forEach { e ->
            val overriding = subIndex.filter { i -> subEvents.getValue(i).any { key(it) == key(e) } }
            if (overriding.isEmpty()) { topEvents += e; return@forEach }
            overriding.forEach { i ->
                note(NoteKind.REPLACES, spec.subUnits[i].name.trim(), topName, e.cardName, e.day, subMembers.getValue(i).toSet())
            }
            if (directMembers.isNotEmpty()) {
                // Yksikössä asukkaita ilman alayksikköä: kohta pysyy, korvaavien alayksiköiden asukkaille poikkeus.
                topEvents += e
                overriding.flatMap { subMembers.getValue(it) }.distinct()
                    .forEach { m -> topExceptions += MemberException(e.id, m, ExceptionKind.SKIP) }
            } else {
                // Kohta siirtyy niille alayksiköille, jotka eivät korvaa sitä (myöhemmin lisätty asukas saa oikean ajan).
                (subIndex - overriding.toSet()).forEach { i -> subEvents[i] = subEvents.getValue(i) + e.copy(id = "m${n++}") }
            }
        }

        // 2. Valitut asukkaat: omat ryhmät. Korvaukset (poikkeukset) lasketaan lopuksi [UnitOverrides]illa,
        // jotta ne pysyvät oikein, kun ryhmän jäseniä tai kohtia myöhemmin muutetaan.
        val selected = spec.rounds.mapNotNull { r ->
            val t = r.target as? RoundTarget.Selected ?: return@mapNotNull null
            if (t.name.isBlank() || t.members.isEmpty()) return@mapNotNull null
            Triple(t.name.trim(), t.members.toList().distinct(), itemEvents(r.items))
        }.filter { it.third.isNotEmpty() }
        selected.forEach { (name, members, events) ->
            events.forEach { e ->
                members.forEach { m ->
                    val sub = subIndex.firstOrNull { m in subMembers.getValue(it) }
                    if (sub != null && subEvents.getValue(sub).any { key(it) == key(e) }) {
                        note(NoteKind.REPLACES, name, spec.subUnits[sub].name.trim(), e.cardName, e.day, setOf(m))
                    }
                    val inUnit = sub != null || m in directMembers
                    val skipped = topExceptions.filter { it.memberId == m }.map { it.eventId }.toSet()
                    if (inUnit && topEvents.any { key(it) == key(e) && it.id !in skipped }) {
                        note(NoteKind.REPLACES, name, topName, e.cardName, e.day, setOf(m))
                    }
                }
            }
        }
        // Yhtä tarkat joukot samalle asukkaalle: sama kortti samana päivänä kahdesti.
        for (a in selected.indices) for (b in a + 1 until selected.size) {
            val shared = selected[a].second.intersect(selected[b].second.toSet())
            if (shared.isEmpty()) continue
            selected[a].third.forEach { e ->
                if (selected[b].third.any { key(it) == key(e) }) {
                    note(NoteKind.DUPLICATE, selected[a].first, selected[b].first, e.cardName, e.day, shared)
                }
            }
        }

        val top = Group(
            id = topId,
            name = topName,
            members = directMembers,
            plan = WeekPlan(topEvents),
            exceptions = topExceptions.distinct(),
            kind = GroupKind.UNIT
        )
        val subs = subIndex.map { i ->
            Group(
                subIds.getValue(i), spec.subUnits[i].name.trim(), subMembers.getValue(i),
                plan = WeekPlan(subEvents.getValue(i)),
                kind = GroupKind.UNIT, parentId = topId
            )
        }
        val selectedGroups = selected.map { (name, members, events) ->
            Group(newId(), name, members, plan = WeekPlan(events), kind = GroupKind.GROUP, overrides = true)
        }
        val activities = spec.activities.filter { a ->
            a.name.isNotBlank() && a.sessions.isNotEmpty() &&
                a.sessions.all { WeekSchedule.minutesOf(it.end) > WeekSchedule.minutesOf(it.start) }
        }.map { a ->
            Group(
                id = newId(),
                name = a.name.trim(),
                members = a.members.toList(),
                kind = GroupKind.ACTIVITY,
                sessions = a.sessions.sortedBy { it.day },
                cardPhoto = a.photo
            )
        }
        // Valittujen asukkaiden kohta toiminnan aikana: ryhmän kohdat näkyvät aina, joten huomautus.
        selectedGroups.forEach { g ->
            g.plan.events.forEach { e ->
                g.members.forEach { m ->
                    activities.forEach { act ->
                        val busy = Units.sessionsFor(act, m, e.day).any { (s, end) ->
                            WeekSchedule.minutesOf(e.time) in WeekSchedule.minutesOf(s) until WeekSchedule.minutesOf(end)
                        }
                        if (busy) note(NoteKind.DURING_ACTIVITY, g.name, act.name, e.cardName, e.day, setOf(m))
                    }
                }
            }
        }
        return UnitBuild(UnitOverrides.reconcile(listOf(top) + subs + selectedGroups + activities), notes)
    }
}

/**
 * Valittujen asukkaiden joukon korvaukset (tarkempi voittaa): joukon ([Group.overrides]) kohta
 * korvaa jäsenen yksiköiden saman kortin samana päivänä ja viikolla. Korvaukset tallentuvat
 * lähteellisinä poikkeuksina ([MemberException.source]) ja lasketaan aina kokonaan uudelleen,
 * joten jäsenen poisto, uusi jäsen, kohdan muutos tai joukon poisto päivittävät ne. Ohjaajan
 * itse tekemiin poikkeuksiin ei kosketa. Puhdas funktio.
 */
internal object UnitOverrides {
    fun reconcile(groups: List<Group>): List<Group> {
        val clean = groups.map { g ->
            if (g.exceptions.none { it.source.isNotEmpty() }) g else g.copy(exceptions = g.exceptions.filter { it.source.isEmpty() })
        }
        val sources = clean.filter { it.overrides && it.kind == GroupKind.GROUP }
        if (sources.isEmpty()) return clean
        val added = mutableMapOf<String, MutableList<MemberException>>()
        sources.forEach { src ->
            src.members.forEach { m ->
                val units = Units.groupsFor(clean, m).filter { it.kind == GroupKind.UNIT }
                src.plan.events.filter { it.kind == EventKind.CARD }.forEach { e ->
                    units.forEach { u ->
                        val original = clean.first { it.id == u.id }
                        original.plan.events.filter { b ->
                            b.kind == EventKind.CARD && b.day == e.day && b.week == e.week && b.cardPhoto == e.cardPhoto
                        }.forEach { b ->
                            val exists = original.exceptions.any { it.eventId == b.id && it.memberId == m } ||
                                added[u.id].orEmpty().any { it.eventId == b.id && it.memberId == m }
                            if (!exists) added.getOrPut(u.id) { mutableListOf() } += MemberException(b.id, m, ExceptionKind.SKIP, source = src.id)
                        }
                    }
                }
            }
        }
        return clean.map { g -> added[g.id]?.let { g.copy(exceptions = g.exceptions + it) } ?: g }
    }
}
