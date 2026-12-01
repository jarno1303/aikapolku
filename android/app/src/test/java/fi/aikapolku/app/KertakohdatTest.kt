package fi.aikapolku.app

import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.ChangeReveal
import fi.aikapolku.app.data.ChangeStore
import fi.aikapolku.app.data.ChangeType
import fi.aikapolku.app.data.ClientDay
import fi.aikapolku.app.data.DayChanges
import fi.aikapolku.app.data.EventChange
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupSchedule
import fi.aikapolku.app.data.Moves
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Kertakohdat ja oma loppuaika (1.12.2026): lääkäri vain tälle päivälle, päivätoiminta päättyy
 * aiemmin. Robolectric, koska tallennus käyttää Androidin JSON-luokkia.
 */
@RunWith(RobolectricTestRunner::class)
class KertakohdatTest {
    // 2.11.2026 on maanantai.
    private val monday = LocalDate.of(2026, 11, 2)
    private val eero = "eero"

    private fun card(id: String, time: String, day: Int = 1) =
        WeekEvent(id, day, 0, time, EventKind.CARD, cardName = id)

    private fun added(id: String, time: String, name: String, date: LocalDate = monday, reveal: ChangeReveal = ChangeReveal.NOW) =
        EventChange(
            id = id, date = date, eventId = DayChanges.addedEventId(id), type = ChangeType.ADD,
            kind = EventKind.CARD, cardName = name, cardPhoto = "builtin:doctor", time = time, reveal = reveal, showOriginal = false
        )

    private val home = Group("u", "Villa Esimerkki", members = listOf(eero), kind = GroupKind.UNIT,
        plan = WeekPlan((1..7).map { card("pv$it", "17:00", it) } + (1..7).map { card("lo$it", "12:00", it) }))
    private val dayActivity = Group("pt", "Päivätoiminta", members = listOf(eero), kind = GroupKind.ACTIVITY,
        sessions = (1..5).map { ActivitySession(it, "09:10", "15:00") }, leaveCard = "Lähtö", returnCard = "Kotiin")
    private val sessionId = GroupSchedule.eventId("pt", Units.sessionEventId(1))

    private fun day(changes: List<EventChange>) =
        ClientDay(WeekPlan(), listOf(home, dayActivity), eero, ownChanges = changes)

    @Test
    fun `kertakohta tulee vain sille paivalle`() {
        val doctor = added("l1", "12:00", "Lääkäri")
        val d = day(listOf(doctor))
        assertTrue(d.eventsFor(monday).any { it.id == doctor.eventId && it.cardName == "Lääkäri" && it.time == "12:00" })
        assertFalse(d.eventsFor(monday.plusDays(7)).any { DayChanges.isAddedId(it.id) })
        assertEquals("Lääkäri", d.event(doctor.eventId)?.cardName)
        assertTrue(doctor.eventId in d.eventIds())
    }

    @Test
    fun `kertakohta naytetaan muutoksena ja vasta kun se nakyy`() {
        val evening = added("l2", "12:00", "Lääkäri", reveal = ChangeReveal.MORNING)
        val d = day(listOf(evening))
        val events = d.eventsFor(monday)
        // Asukkaalle ei vielä edellisenä päivänä; ohjaajalle (now = null) heti.
        assertTrue(DayChanges.entries(events, listOf(evening), monday, monday.minusDays(1).atTime(20, 0)).none { it.original.id == evening.eventId })
        val caregiver = DayChanges.entries(events, listOf(evening), monday, null).first { it.original.id == evening.eventId }
        assertEquals(ChangeType.ADD, caregiver.change?.type)
        val morning = DayChanges.entries(events, listOf(evening), monday, monday.atTime(7, 0))
        assertTrue(morning.any { it.event.cardName == "Lääkäri" })
        // Ilmoitus aloitusnäkymään.
        val shown = DayChanges.announced(d, listOf(evening), monday.atTime(7, 0)) { false }
        assertTrue(shown.any { it.first.id == "l2" })
    }

    @Test
    fun `paivatoiminnan oma loppuaika muuttaa sijainnin ja kortin`() {
        val end = EventChange("e1", monday, sessionId, ChangeType.END, until = "11:30", showOriginal = true)
        val d = day(listOf(end))
        val span = d.spans(monday).single()
        assertEquals("11:30", span.end)
        assertEquals("15:00", span.plannedEnd)
        // Lounas 12.00 näkyy, koska asukas on kotona (ei enää toiminnassa).
        assertTrue(d.eventsFor(monday).any { it.id.endsWith("lo1") })
        // Kokoontumiskortti suunnitellulla lopulla; muutos lyhentää sen.
        val session = d.eventsFor(monday).first { it.id == sessionId }
        assertEquals("15:00", session.until)
        assertEquals("11:30", DayChanges.effective(session, end).until)
        // Kotiinpaluukortti siirtyy todelliseen loppuun.
        assertTrue(d.eventsFor(monday).any { it.cardName == "Kotiin" && it.time == "11:30" })
        // Ilman muutosta lounas ei näy (toiminnan aikana).
        assertFalse(day(emptyList()).eventsFor(monday).any { it.id.endsWith("lo1") })
    }

    @Test
    fun `loppuaika ei voi olla ennen alkua eika kestamattomalle`() {
        val session = WeekEvent("s", 1, 0, "09:10", EventKind.CARD, cardName = "PT", ongoing = true, until = "15:00")
        assertEquals("15:00", DayChanges.effective(session, EventChange("x", monday, "s", ChangeType.END, until = "08:00")).until)
        val lunch = card("Lounas", "12:00")
        assertEquals("", DayChanges.effective(lunch, EventChange("y", monday, "Lounas", ChangeType.END, until = "13:00")).until)
    }

    @Test
    fun `tallennus siivous ja siirto sailyttavat kertakohdan`() {
        val doctor = added("l3", "12:00", "Lääkäri")
        val end = EventChange("e2", monday, sessionId, ChangeType.END, until = "11:30")
        val decoded = ChangeStore.decode(ChangeStore.encode(listOf(doctor, end)))
        assertEquals(listOf(doctor, end), decoded)
        // Tapahtumaluettelo ei sisällä kertakohtaa: se säilyy silti.
        assertEquals(1, DayChanges.cleaned(listOf(doctor), monday, setOf("muu")).size)
        // Raahaus uuteen aikaan siirtää kertakohdan itseään (ei uutta siirtomuutosta).
        val moved = Moves.dayChange(listOf(doctor), doctor.eventId, monday, "12:30", ChangeReveal.NOW, true) { "uusi" }
        assertNotNull(moved)
        assertEquals(ChangeType.ADD, moved!!.type)
        assertEquals("12:30", moved.time)
        assertEquals("l3", moved.id)
    }

    @Test
    fun `vanha versio ohittaa tuntemattoman lajin`() {
        val text = """[{"id":"z","date":"2026-11-02","eventId":"a","type":"tuntematon"}]"""
        assertTrue(ChangeStore.decode(text).isEmpty())
        assertNull(DayChanges.addedEvent(EventChange("q", monday, "a", ChangeType.MOVE, time = "10:00")))
    }
}
