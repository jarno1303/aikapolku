package fi.aikapolku.app.data

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import org.json.JSONArray
import org.json.JSONObject

/** Viikko-ohjelman tapahtuman sisältö: kokonainen päiväohjelma tai yksittäinen kortti. */
internal enum class EventKind(val key: String) {
    PROGRAM("program"),
    CARD("card");

    companion object {
        fun from(key: String?): EventKind = entries.firstOrNull { it.key == key } ?: PROGRAM
    }
}

/**
 * Yksi viikko-ohjelman tapahtuma.
 * [day] 1 = maanantai … 7 = sunnuntai. [week] 0 = viikko A, 1 = viikko B (vuoroviikot).
 * [time] muodossa HH:mm. Kortilla [cardName] ja [cardPhoto] (oma kuva tai builtin:tunnus).
 */
internal data class WeekEvent(
    val id: String,
    val day: Int,
    val week: Int,
    val time: String,
    val kind: EventKind,
    val programId: String = "",
    val cardName: String = "",
    val cardPhoto: String = "",
    /** Ilmoitus tapahtumasta: alkaessa ([notifyBefore] = 0) tai 5/10/15 min ennen. */
    val notify: Boolean = false,
    val notifyBefore: Int = 0,
    /**
     * Kestävä tapahtuma (esim. koulu, päivätoiminta): ei kuitata, vaan se on "nyt", kunnes
     * seuraava tapahtuma alkaa. Vain korttitapahtumille.
     */
    val ongoing: Boolean = false,
    /**
     * Kestävän tapahtuman loppu (esim. päivätoiminta klo 14.00): sen jälkeen tapahtuma ei ole
     * enää "nyt". Tyhjä = kestää seuraavaan tapahtumaan asti.
     */
    val until: String = "",
    /** ISO date for one-off events; empty means recurring (legacy A/B or every week). */
    val onceDate: String = "",
    /** Explicit weekly repeat, including both weeks in an alternating plan. */
    val everyWeek: Boolean = false
) {
    fun scheduledDate(): LocalDate? = onceDate.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }
}

/** Yksi tuleva ilmoitus: kenen profiilin tapahtuma, minä päivänä ja milloin ilmoitetaan. */
internal data class Reminder(
    val profileId: String,
    val event: WeekEvent,
    val date: LocalDate,
    val at: LocalDateTime,
    /** Päivän muutos: ilmoitus kertoo muutoksesta (peruttu, tilalle, uusi aika). */
    val change: EventChange? = null
)

/**
 * Profiilin viikko-ohjelma. Vuoroviikoissa [anchorMonday] on jonkin A-viikon maanantai
 * (epochDay); siitä lähtien viikot vuorottelevat A, B, A, B …
 */
internal data class WeekPlan(
    val events: List<WeekEvent> = emptyList(),
    val alternating: Boolean = false,
    val anchorMonday: Long = 0L
) : DaySource {
    override fun eventsFor(date: LocalDate): List<WeekEvent> = WeekSchedule.eventsFor(this, date)
    override fun event(id: String): WeekEvent? = events.firstOrNull { it.id == id }
    override fun eventIds(): Set<String> = events.map { it.id }.toSet()
    override fun scheduledDates(): Set<LocalDate> = events.mapNotNull { it.scheduledDate() }.toSet()
}

/**
 * Päivän tapahtumien lähde. Asiakkaan oma viikko-ohjelma ([WeekPlan]) tai asiakkaan koko
 * päivä ryhmineen ([ClientDay]). Näkymät, muistutukset ja muutokset lukevat päivän tämän
 * kautta, joten niiden ei tarvitse tietää ryhmistä.
 */
internal interface DaySource {
    /** Päivän tapahtumat kellonajan mukaan. */
    fun eventsFor(date: LocalDate): List<WeekEvent>
    /** Tapahtuma tunnuksella (esim. ilmoituksesta tai muutoksesta avattaessa). */
    fun event(id: String): WeekEvent?
    /** Kaikki tunnukset, joihin muutos voi viitata (vanhojen muutosten siivous). */
    fun eventIds(): Set<String>
    fun scheduledDates(): Set<LocalDate> = emptySet()
}

/** Viikko-ohjelman päättely: puhdas logiikka, testattavissa ilman laitetta. */
internal object WeekSchedule {
    const val WEEK_A = 0
    const val WEEK_B = 1

    fun monday(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Kumpi viikko (A/B) on käynnissä annettuna päivänä. Ilman vuoroviikkoja aina A. */
    fun weekOf(plan: WeekPlan, date: LocalDate): Int {
        if (!plan.alternating) return WEEK_A
        val weeks = ChronoUnit.WEEKS.between(LocalDate.ofEpochDay(plan.anchorMonday), monday(date))
        return Math.floorMod(weeks, 2L).toInt()
    }

    /** Asettaa vuorottelun niin, että annettu päivä osuu viikolle [week]. */
    fun withCurrentWeek(plan: WeekPlan, today: LocalDate, week: Int): WeekPlan {
        val thisMonday = monday(today)
        val anchor = if (week == WEEK_A) thisMonday else thisMonday.minusWeeks(1)
        return plan.copy(anchorMonday = anchor.toEpochDay())
    }

    /** Päivän tapahtumat kellonajan mukaan. */
    fun eventsFor(plan: WeekPlan, date: LocalDate): List<WeekEvent> {
        val week = weekOf(plan, date)
        return (eventsOn(plan, date.dayOfWeek.value, week) + plan.events.filter { it.scheduledDate() == date })
            .sortedWith(compareBy({ minutesOf(it.time) }, { it.id }))
    }

    /** Viikonpäivän tapahtumat muokkausta varten. Ilman vuoroviikkoja näytetään viikko A. */
    fun eventsOn(plan: WeekPlan, day: Int, week: Int): List<WeekEvent> {
        val shownWeek = if (plan.alternating) week else WEEK_A
        return plan.events
            .filter { it.onceDate.isBlank() && it.day == day && (it.everyWeek || it.week == shownWeek) }
            .sortedWith(compareBy({ minutesOf(it.time) }, { it.id }))
    }

    /**
     * Korostettava tapahtuma: viimeisin jo alkanut, jos se on tekemättä; muuten seuraava
     * tekemätön. Ennen ensimmäistä tapahtumaa korostetaan ensimmäinen tekemätön (tulossa).
     * [done] = kuitattujen tapahtumien tunnukset. -1, jos korostettavaa ei ole.
     */
    fun currentIndex(events: List<WeekEvent>, now: LocalTime, done: Set<String> = emptySet()): Int {
        if (events.isEmpty()) return -1
        val nowMinutes = now.hour * 60 + now.minute
        // Päättynyt kestävä tapahtuma (until ohi) on kuin tehty: korostus siirtyy eteenpäin.
        fun over(e: WeekEvent) = e.ongoing && e.until.isNotBlank() && minutesOf(e.until) <= nowMinutes
        val started = events.indexOfLast { minutesOf(it.time) <= nowMinutes }
        if (started >= 0 && events[started].id !in done && !over(events[started])) return started
        val from = maxOf(started + 1, 0)
        return (from until events.size).firstOrNull { events[it].id !in done && !over(events[it]) } ?: -1
    }

    /**
     * Aloitusnäkymän tiivis lista: korostettu tapahtuma ja enintään [upcoming] seuraavaa
     * tekemätöntä. Tehdyt ja väliin jääneet jätetään pois (ne näkyvät koko päivän näkymässä).
     */
    fun compactIndices(events: List<WeekEvent>, current: Int, done: Set<String>, upcoming: Int = 2): List<Int> {
        if (current < 0) return emptyList()
        val next = (current + 1 until events.size).filter { events[it].id !in done }.take(upcoming)
        return listOf(current) + next
    }

    fun validTime(time: String): Boolean = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]").matches(time)

    /** Move a timed event without changing its duration or identity. No cross-midnight move. */
    fun retime(event: WeekEvent, time: String): WeekEvent? {
        if (!validTime(time)) return null
        if (event.until.isBlank()) return event.copy(time = time)
        val duration = minutesOf(event.until) - minutesOf(event.time)
        val end = minutesOf(time) + duration
        if (duration <= 0 || end >= 24 * 60) return null
        return event.copy(time = time, until = formatTime(end / 60, end % 60))
    }

    fun minutesOf(time: String): Int {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h * 60 + m
    }

    fun formatTime(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    val NOTIFY_BEFORE_CHOICES = listOf(0, 5, 10, 15)

    /**
     * Ilmoitukset päiviltä [from] … [from] + [days] - 1 kaikista profiileista. Päivän muutokset
     * ([changes] profiileittain) huomioidaan: siirretty ilmoitetaan uuteen aikaan, korvattu
     * uudella sisällöllä ja peruttu alkuperäiseen aikaan muutosilmoituksena.
     */
    fun reminders(
        plans: Map<String, DaySource>,
        from: LocalDate,
        days: Int,
        changes: Map<String, List<EventChange>> = emptyMap()
    ): List<Reminder> =
        (0 until days).flatMap { offset ->
            val date = from.plusDays(offset.toLong())
            plans.flatMap { (profileId, plan) ->
                DayChanges.entries(plan.eventsFor(date), changes[profileId].orEmpty(), date, null)
                    // Oma ilmoitus tai vaiheittaisen muutoksen muistutus (ks. EventChange.remind).
                    .filter { it.original.notify || it.change?.remind == true }
                    .map { entry ->
                        val before = when {
                            entry.original.notify -> entry.original.notifyBefore
                            // "Tapahtuman aikaan" näkyvää muutosta ei kerrota ennen sen näkymistä.
                            entry.change?.reveal == ChangeReveal.AT_EVENT -> 0
                            else -> DayChanges.REMIND_BEFORE_MIN
                        }
                        val event = entry.event.copy(notify = true, notifyBefore = before)
                        val start = date.atStartOfDay().plusMinutes(minutesOf(event.time).toLong())
                        Reminder(
                            profileId, event, date,
                            start.minusMinutes(event.notifyBefore.coerceIn(0, 60).toLong()),
                            entry.change
                        )
                    }
            }
        }

    /** Seuraava ilmoitushetki [now]:n jälkeen (minuutin tarkkuudella), tai null. */
    fun nextReminderAt(
        plans: Map<String, DaySource>,
        now: LocalDateTime,
        changes: Map<String, List<EventChange>> = emptyMap()
    ): LocalDateTime? {
        val minute = now.withSecond(0).withNano(0)
        val today = minute.toLocalDate()
        val nearby = reminders(plans, today, 16, changes)
        // A dated task beyond the regular two-week search must not lose its alarm.
        val distant = plans.values.flatMap { it.scheduledDates() }.distinct()
            .filter { !it.isBefore(today.plusDays(16)) }
            .flatMap { date -> reminders(plans, date, 1, changes) }
        return (nearby + distant).map { it.at }.filter { it.isAfter(minute) }.minOrNull()
    }

    /** Ilmoitukset, jotka kuuluvat hetkelle [at]. Ennakkoilmoitus voi osua edelliselle päivälle. */
    fun dueReminders(
        plans: Map<String, DaySource>,
        at: LocalDateTime,
        changes: Map<String, List<EventChange>> = emptyMap()
    ): List<Reminder> {
        val minute = at.withSecond(0).withNano(0)
        return reminders(plans, minute.toLocalDate(), 2, changes).filter { it.at == minute }
    }

    /** Poistaa tapahtumat, joiden päiväohjelmaa ei enää ole. */
    fun withoutMissingPrograms(plan: WeekPlan, programIds: Set<String>): WeekPlan =
        plan.copy(events = plan.events.filterNot { it.kind == EventKind.PROGRAM && it.programId !in programIds })
}

/** Viikko-ohjelman tallennus nykyiseen profiiliin. */
internal class WeekStore(context: Context, profileId: String = ProfileStore.currentId(context)) {
    private val prefs = ProfileScope.prefs(context, ProfileScope.WEEK, profileId)

    fun load(): WeekPlan = decode(prefs.getString(KEY, null))

    fun save(plan: WeekPlan) {
        prefs.edit().putString(KEY, encode(plan)).apply()
    }

    companion object {
        private const val KEY = "week_plan"

        fun encode(plan: WeekPlan): String {
            val events = JSONArray()
            plan.events.forEach { e ->
                events.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("day", e.day)
                        .put("week", e.week)
                        .put("time", e.time)
                        .put("kind", e.kind.key)
                        .put("programId", e.programId)
                        .put("cardName", e.cardName)
                        .put("cardPhoto", e.cardPhoto)
                        .put("notify", e.notify)
                        .put("notifyBefore", e.notifyBefore)
                        .put("ongoing", e.ongoing)
                        .put("until", e.until)
                        .put("onceDate", e.onceDate)
                        .put("everyWeek", e.everyWeek)
                )
            }
            return JSONObject()
                .put("events", events)
                .put("alternating", plan.alternating)
                .put("anchorMonday", plan.anchorMonday)
                .toString()
        }

        fun decode(text: String?): WeekPlan {
            if (text.isNullOrBlank()) return WeekPlan()
            val root = runCatching { JSONObject(text) }.getOrElse { return WeekPlan() }
            val array = root.optJSONArray("events") ?: JSONArray()
            val events = (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                val day = o.optInt("day", 0)
                if (id.isBlank() || day !in 1..7) return@mapNotNull null
                val time = WeekSchedule.minutesOf(o.optString("time")).let { WeekSchedule.formatTime(it / 60, it % 60) }
                WeekEvent(
                    id = id,
                    day = day,
                    week = o.optInt("week", 0).coerceIn(0, 1),
                    time = time,
                    kind = EventKind.from(o.optString("kind")),
                    programId = o.optString("programId"),
                    cardName = o.optString("cardName"),
                    cardPhoto = o.optString("cardPhoto"),
                    notify = o.optBoolean("notify", false),
                    notifyBefore = o.optInt("notifyBefore", 0).coerceIn(0, 60),
                    ongoing = o.optBoolean("ongoing", false),
                    until = o.optString("until").takeIf { it.isNotBlank() }
                        ?.let { u -> WeekSchedule.minutesOf(u).let { WeekSchedule.formatTime(it / 60, it % 60) } }.orEmpty(),
                    onceDate = o.optString("onceDate"),
                    everyWeek = o.optBoolean("everyWeek", false)
                )
            }
            return WeekPlan(
                events = events,
                alternating = root.optBoolean("alternating", false),
                anchorMonday = root.optLong("anchorMonday", 0L)
            )
        }
    }
}
