package fi.aikapolku.app.data

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject

/**
 * Muutoksen laji: peruttu, tilalle muuta, uusi aika (saman päivän sisällä), lisätty vain tälle
 * päivälle (esim. lääkäri) tai kestävän kohdan uusi loppuaika (esim. päivätoiminta päättyy 11.30).
 * Vanha sovellusversio ohittaa tuntemattoman lajin ([ChangeStore.decode]).
 */
internal enum class ChangeType(val key: String) {
    CANCEL("cancel"),
    REPLACE("replace"),
    MOVE("move"),
    /** Kertakohta (1.12.2026): tapahtuma vain tälle päivälle; viikko-ohjelma ei muutu. */
    ADD("add"),
    /** Kestävän kohdan loppuaika tälle päivälle ([EventChange.until]). */
    END("end");

    companion object {
        fun from(key: String?): ChangeType? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Milloin käyttäjä näkee muutoksen. Valitaan muutoskohtaisesti, koska osaa asiakkaista
 * etukäteistieto rauhoittaa ja osaa se ahdistaa. Ohjaaja näkee muutoksen aina heti.
 */
internal enum class ChangeReveal(val key: String) {
    NOW("now"),
    /** Edellisenä iltana klo [DayChanges.EVENING_HOUR] (tälle päivälle tehty muutos näkyy heti). */
    EVENING("evening"),
    MORNING("morning"),
    AT_EVENT("event");

    companion object {
        fun from(key: String?): ChangeReveal = entries.firstOrNull { it.key == key } ?: NOW
    }
}

/**
 * Yhden päivän muutos viikko-ohjelman tapahtumaan ([eventId]). Viikko-ohjelma ei muutu.
 * Korvaava sisältö ([kind], [programId], [cardName], [cardPhoto]) vain lajilla REPLACE,
 * uusi kellonaika ([time]) vain lajilla MOVE.
 */
internal data class EventChange(
    val id: String,
    val date: LocalDate,
    val eventId: String,
    val type: ChangeType,
    val kind: EventKind = EventKind.CARD,
    val programId: String = "",
    val cardName: String = "",
    val cardPhoto: String = "",
    val time: String = "",
    val reason: String = "",
    val voicePath: String = "",
    val autoPlayVoice: Boolean = false,
    val reveal: ChangeReveal = ChangeReveal.NOW,
    /**
     * Kestävän kohdan loppuaika tälle päivälle (lajilla END; myös siirretyllä tai korvatulla
     * kestävällä kohdalla). Tyhjä = ennallaan.
     */
    val until: String = "",
    /** Näytetäänkö käyttäjälle, mikä korvattiin (yliviivattuna). Perutussa aina. */
    val showOriginal: Boolean = true,
    /**
     * Päiväohjelman yksittäinen vaihe ([stepId]); tyhjä = koko tapahtuma. Vaiheen nimi ja kuva
     * talletetaan muutokseen näyttämistä varten. Vaihemuutos: vain CANCEL tai REPLACE (kortti).
     */
    val stepId: String = "",
    val stepName: String = "",
    val stepPhoto: String = "",
    /**
     * Vaiheittainen ilmoitus: näkymisen ([reveal]) lisäksi muistutus muutoksesta
     * [DayChanges.REMIND_BEFORE_MIN] min ennen tapahtumaa, vaikka tapahtumalla ei olisi omaa ilmoitusta.
     */
    val remind: Boolean = false
) {
    val isStep: Boolean get() = stepId.isNotBlank()

    /** Kertakohta: tapahtuma on tämä muutos itse ([DayChanges.addedEvent]). */
    val isAdded: Boolean get() = type == ChangeType.ADD

    /** Kuittausavain AckStoreen ("Selvä" muutosnäkymässä). */
    val ackId: String get() = "change:$id"
}

/** Päivän rivi muutosten jälkeen: voimassa oleva tapahtuma, alkuperäinen ja näkyvä muutos. */
internal data class DayEntry(
    val event: WeekEvent,
    val original: WeekEvent,
    val change: EventChange?,
    /** Päiväohjelman vaiheiden muutokset (näkyvät). */
    val stepChanges: List<EventChange> = emptyList()
) {
    val cancelled: Boolean get() = change?.type == ChangeType.CANCEL
}

/** Muutosten soveltaminen päivään: puhdas logiikka, testattavissa ilman laitetta. */
internal object DayChanges {
    const val KEEP_DAYS = 7L
    /** "Edellisenä iltana" näkyvä muutos tulee näkyviin tähän aikaan. */
    const val EVENING_HOUR = 18
    /** Vaiheittaisen ilmoituksen muistutus näin monta minuuttia ennen tapahtumaa. */
    const val REMIND_BEFORE_MIN = 15
    /** "Pysyy samana" -osiossa näytettävien tapahtumien enimmäismäärä. */
    const val UNCHANGED_SHOWN = 3

    /** Kertakohdan tapahtumatunnuksen alku: "lisays-<muutoksen tunnus>". */
    const val ADDED_PREFIX = "lisays-"

    fun isAddedId(eventId: String): Boolean = eventId.startsWith(ADDED_PREFIX)

    /** Kertakohdan tapahtumatunnus (muutoksen tunnuksesta). */
    fun addedEventId(changeId: String): String = ADDED_PREFIX + changeId

    /** Kertakohdan tapahtuma (päivä, aika ja sisältö muutoksesta). null = ei kertakohta. */
    fun addedEvent(change: EventChange): WeekEvent? {
        if (change.type != ChangeType.ADD || change.isStep || change.time.isBlank()) return null
        return WeekEvent(
            id = change.eventId,
            day = change.date.dayOfWeek.value,
            week = WeekSchedule.WEEK_A,
            time = change.time,
            kind = change.kind,
            programId = if (change.kind == EventKind.PROGRAM) change.programId else "",
            cardName = if (change.kind == EventKind.CARD) change.cardName else "",
            cardPhoto = if (change.kind == EventKind.CARD) change.cardPhoto else "",
            onceDate = change.date.toString()
        )
    }

    /** Päivän kertakohdat aikajärjestyksessä (kaikki, myös vielä näkymättömät). */
    fun addedFor(changes: List<EventChange>, date: LocalDate): List<WeekEvent> =
        changes.filter { it.date == date && it.isAdded }.mapNotNull { addedEvent(it) }

    /** Kestävän kohdan loppuaika muutoksen jälkeen (vain kestävälle; ei aikaisemmin kuin alku). */
    private fun until(original: WeekEvent, change: EventChange, time: String): String {
        if (!original.ongoing || change.until.isBlank()) return original.until
        return change.until.takeIf { WeekSchedule.minutesOf(it) > WeekSchedule.minutesOf(time) } ?: original.until
    }

    /** Tapahtuma muutoksen jälkeen. Vaihemuutos ei muuta tapahtumaa (vain ohjelman vaihetta). */
    fun effective(original: WeekEvent, change: EventChange): WeekEvent = if (change.isStep) original else when (change.type) {
        ChangeType.CANCEL -> original
        ChangeType.REPLACE -> {
            // Korvattu kohta voi myös siirtyä samana päivänä (raahaus Tänään-listalla).
            val time = change.time.ifBlank { original.time }
            val moved = WeekSchedule.retime(original, time) ?: original
            moved.copy(
                kind = change.kind,
                programId = if (change.kind == EventKind.PROGRAM) change.programId else "",
                cardName = if (change.kind == EventKind.CARD) change.cardName else "",
                cardPhoto = if (change.kind == EventKind.CARD) change.cardPhoto else "",
                until = until(moved, change, moved.time)
            )
        }
        ChangeType.MOVE -> change.time.ifBlank { original.time }.let { time ->
            val moved = WeekSchedule.retime(original, time) ?: original
            moved.copy(until = until(moved, change, moved.time))
        }
        ChangeType.ADD -> original
        ChangeType.END -> original.copy(until = until(original, change, original.time))
    }

    /**
     * Hetki, josta alkaen käyttäjä näkee muutoksen. "Tapahtuman aikaan" tarkoittaa
     * aikaisinta näistä: alkuperäinen aika, uusi aika ja tapahtuman ennakkomuistutus,
     * jotta muistutus ei kerro vanhasta tapahtumasta.
     */
    fun revealAt(change: EventChange, original: WeekEvent): LocalDateTime? = when (change.reveal) {
        ChangeReveal.NOW -> null
        ChangeReveal.EVENING -> change.date.minusDays(1).atTime(EVENING_HOUR, 0)
        ChangeReveal.MORNING -> change.date.atStartOfDay()
        ChangeReveal.AT_EVENT -> {
            val times = listOfNotNull(
                WeekSchedule.minutesOf(original.time),
                change.time.takeIf { change.type == ChangeType.MOVE && it.isNotBlank() }?.let(WeekSchedule::minutesOf)
            )
            val before = if (original.notify) original.notifyBefore.coerceIn(0, 60) else 0
            change.date.atStartOfDay().plusMinutes((times.min() - before).toLong())
        }
    }

    fun isRevealed(change: EventChange, original: WeekEvent, now: LocalDateTime): Boolean =
        revealAt(change, original)?.let { !now.isBefore(it) } ?: true

    /**
     * Päivän rivit aikajärjestyksessä. [now] = käyttäjän näkymä (vain jo näkyvät muutokset);
     * null = kaikki muutokset (ohjaaja, muistutukset). Perutut ovat mukana merkittyinä.
     */
    fun entries(events: List<WeekEvent>, changes: List<EventChange>, date: LocalDate, now: LocalDateTime?): List<DayEntry> =
        events.mapNotNull { e ->
            val own = changes.filter { it.date == date && it.eventId == e.id && (now == null || isRevealed(it, e, now)) }
            val change = own.firstOrNull { !it.isStep }
            // Kertakohta näkyy käyttäjälle vasta, kun sen muutos näkyy (esim. "edellisenä iltana").
            if (isAddedId(e.id) && change == null) return@mapNotNull null
            // Koko tapahtuman muutos korvaa vaihemuutokset (esim. peruttu ohjelma).
            // Kertakohdan muutos on itse kohta: sen päiväohjelman vaihemuutokset pätevät.
            val steps = if (change == null || change.isAdded) own.filter { it.isStep } else emptyList()
            DayEntry(if (change != null) effective(e, change) else e, e, change, steps)
        }.sortedWith(compareBy({ WeekSchedule.minutesOf(it.event.time) }, { it.event.id }))

    /**
     * "Pysyy samana": muutoksen jälkeen tulevat päivän tapahtumat, joihin ei ole tullut
     * muutosta (enintään [limit]). Vertailuaika on muutetun tapahtuman alkuperäinen tai uusi
     * aika, kumpi on aiempi. [entries] = päivän rivit käyttäjän näkymästä ([entries] + now).
     */
    fun unchangedAfter(entries: List<DayEntry>, change: EventChange, limit: Int = UNCHANGED_SHOWN): List<WeekEvent> {
        val target = entries.firstOrNull { it.original.id == change.eventId } ?: return emptyList()
        val from = minOf(WeekSchedule.minutesOf(target.original.time), WeekSchedule.minutesOf(target.event.time))
        return entries
            .filter { it.original.id != change.eventId && it.change == null && it.stepChanges.isEmpty() }
            .filter { WeekSchedule.minutesOf(it.event.time) > from }
            .map { it.event }
            .take(limit)
    }

    /** Muutokset, jotka näytetään käyttäjälle aloitusnäkymässä: näkyvät ja kuittaamattomat. */
    fun announced(
        plan: DaySource,
        changes: List<EventChange>,
        now: LocalDateTime,
        acked: (EventChange) -> Boolean
    ): List<Pair<EventChange, WeekEvent>> {
        val today = now.toLocalDate()
        return listOf(today, today.plusDays(1)).flatMap { date ->
            plan.eventsFor(date).flatMap { e ->
                changes.filter { it.date == date && it.eventId == e.id && isRevealed(it, e, now) && !acked(it) }
                    .sortedBy { it.isStep }
                    .map { it to e }
            }
        }
    }

    /** Vanhat (yli viikon) ja tapahtumaa vailla olevat muutokset pois. Kertakohta on oma tapahtumansa. */
    fun cleaned(changes: List<EventChange>, today: LocalDate, eventIds: Set<String>?): List<EventChange> =
        changes.filter {
            !it.date.isBefore(today.minusDays(KEEP_DAYS)) && (eventIds == null || it.isAdded || it.eventId in eventIds)
        }

    /** Tallentaa muutoksen; samalle päivälle, tapahtumalle ja vaiheelle on vain yksi muutos. */
    fun upsert(changes: List<EventChange>, change: EventChange): List<EventChange> =
        changes.filterNot {
            it.id == change.id || (it.date == change.date && it.eventId == change.eventId && it.stepId == change.stepId)
        } + change

    /** Tapahtuman koko muutos (ei vaihemuutos) päivälle. */
    fun wholeChange(changes: List<EventChange>, date: LocalDate, eventId: String): EventChange? =
        changes.firstOrNull { it.date == date && it.eventId == eventId && !it.isStep }

    /**
     * Päiväohjelman suoritus: päivän vaihemuutokset ohjelman vaiheisiin. Peruttua vaihetta ei
     * poisteta (keskeytetty ohjelma jatkuu oikeasta kohdasta), vaan se merkitään ohitettavaksi.
     * [substeps] = valmiit osavaiheet korvaavalle kortille.
     */
    fun applyToProgram(
        program: DayProgram,
        stepChanges: List<EventChange>,
        substeps: (name: String, photo: String) -> List<String>
    ): DayProgram {
        if (stepChanges.isEmpty()) return program
        return program.copy(steps = program.steps.map { step ->
            val c = stepChanges.firstOrNull { it.stepId == step.id } ?: return@map step
            val from = if (c.showOriginal || c.type == ChangeType.CANCEL) step.name else ""
            when (c.type) {
                ChangeType.CANCEL -> step.copy(changedToday = true, cancelledToday = true, changedFrom = from)
                ChangeType.REPLACE -> step.copy(
                    name = c.cardName,
                    photo = c.cardPhoto,
                    description = "",
                    voicePath = "",
                    autoPlayVoice = false,
                    subSteps = substeps(c.cardName, c.cardPhoto),
                    changedToday = true,
                    changedFrom = from
                )
                ChangeType.MOVE, ChangeType.ADD, ChangeType.END -> step
            }
        })
    }

    /** Päivän vaihemuutokset ohjelmalle: kaikki sen päivän tapahtumat, joissa ohjelma on. */
    fun stepChangesFor(plan: DaySource, changes: List<EventChange>, date: LocalDate, programId: String): List<EventChange> {
        val eventIds = plan.eventsFor(date)
            .filter { it.kind == EventKind.PROGRAM && it.programId == programId &&
                wholeChange(changes, date, it.id)?.takeUnless { c -> c.isAdded } == null }
            .map { it.id }.toSet()
        return changes.filter { it.date == date && it.isStep && it.eventId in eventIds }.distinctBy { it.stepId }
    }
}

/** Profiilin muutokset. */
internal class ChangeStore(context: Context, profileId: String = ProfileStore.currentId(context)) {
    private val prefs = ProfileScope.prefs(context, ProfileScope.CHANGES, profileId)

    fun load(): List<EventChange> = decode(prefs.getString(KEY, null))

    fun save(changes: List<EventChange>) {
        check(prefs.edit().putString(KEY, encode(changes)).commit()) { "Day change save failed" }
    }

    fun upsert(change: EventChange) {
        save(DayChanges.cleaned(DayChanges.upsert(load(), change), LocalDate.now(), null))
        prefs.edit()
            .putString(KEY_LAST_REVEAL, change.reveal.key)
            .putBoolean(KEY_LAST_SHOW_ORIGINAL, change.showOriginal)
            .apply()
    }

    fun delete(id: String) = save(load().filterNot { it.id == id })

    /** Poistaa vanhat ja poistettuihin tapahtumiin liittyvät muutokset. */
    fun clean(today: LocalDate, eventIds: Set<String>) {
        val all = load()
        val kept = DayChanges.cleaned(all, today, eventIds)
        if (kept.size != all.size) save(kept)
    }

    /** Edellisen muutoksen valinnat ovat valmiina seuraavassa (saman asiakkaan ohjaajalle). */
    /** Asukaskierroksen oletus voittaa edellisen muutoksen valinnan (jokaisen muutoksen kohdalla voi vaihtaa). */
    val lastReveal: ChangeReveal get() =
        prefs.getString(KEY_DEFAULT_REVEAL, null)?.let { ChangeReveal.from(it) } ?: ChangeReveal.from(prefs.getString(KEY_LAST_REVEAL, null))

    /** Asukaskierros: miten muutoksista kerrotaan tälle asukkaalle (uuden muutoksen oletus). */
    fun setDefaultReveal(reveal: ChangeReveal) {
        prefs.edit().putString(KEY_DEFAULT_REVEAL, reveal.key).commit()
    }
    val lastShowOriginal: Boolean get() = prefs.getBoolean(KEY_LAST_SHOW_ORIGINAL, true)

    companion object {
        private const val KEY = "changes"
        private const val KEY_LAST_REVEAL = "last_reveal"
        private const val KEY_DEFAULT_REVEAL = "default_reveal"
        private const val KEY_LAST_SHOW_ORIGINAL = "last_show_original"

        fun encode(changes: List<EventChange>): String {
            val array = JSONArray()
            changes.forEach { c ->
                array.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("date", c.date.toString())
                        .put("eventId", c.eventId)
                        .put("type", c.type.key)
                        .put("kind", c.kind.key)
                        .put("programId", c.programId)
                        .put("cardName", c.cardName)
                        .put("cardPhoto", c.cardPhoto)
                        .put("time", c.time)
                        .put("reason", c.reason)
                        .put("voicePath", c.voicePath)
                        .put("autoPlayVoice", c.autoPlayVoice)
                        .put("reveal", c.reveal.key)
                        .put("showOriginal", c.showOriginal)
                        .put("stepId", c.stepId)
                        .put("stepName", c.stepName)
                        .put("stepPhoto", c.stepPhoto)
                        .put("remind", c.remind)
                        .put("until", c.until)
                )
            }
            return array.toString()
        }

        fun decode(text: String?): List<EventChange> {
            if (text.isNullOrBlank()) return emptyList()
            val array = runCatching { JSONArray(text) }.getOrElse { return emptyList() }
            return (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                val eventId = o.optString("eventId")
                val date = runCatching { LocalDate.parse(o.optString("date")) }.getOrNull()
                val type = ChangeType.from(o.optString("type"))
                if (id.isBlank() || eventId.isBlank() || date == null || type == null) return@mapNotNull null
                val time = o.optString("time").takeIf { it.isNotBlank() }
                    ?.let { WeekSchedule.minutesOf(it).let { m -> WeekSchedule.formatTime(m / 60, m % 60) } } ?: ""
                EventChange(
                    id = id,
                    date = date,
                    eventId = eventId,
                    type = type,
                    kind = EventKind.from(o.optString("kind")),
                    programId = o.optString("programId"),
                    cardName = o.optString("cardName"),
                    cardPhoto = o.optString("cardPhoto"),
                    time = time,
                    reason = o.optString("reason"),
                    voicePath = o.optString("voicePath"),
                    autoPlayVoice = o.optBoolean("autoPlayVoice", false),
                    reveal = ChangeReveal.from(o.optString("reveal")),
                    showOriginal = o.optBoolean("showOriginal", true),
                    stepId = o.optString("stepId"),
                    stepName = o.optString("stepName"),
                    stepPhoto = o.optString("stepPhoto"),
                    remind = o.optBoolean("remind", false),
                    until = o.optString("until").takeIf { it.isNotBlank() }
                        ?.let { WeekSchedule.minutesOf(it).let { m -> WeekSchedule.formatTime(m / 60, m % 60) } } ?: ""
                )
            }
        }
    }
}
