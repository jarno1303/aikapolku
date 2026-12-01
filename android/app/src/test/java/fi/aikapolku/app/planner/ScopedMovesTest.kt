package fi.aikapolku.app.planner

import fi.aikapolku.app.data.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ScopedMovesTest {
    private val date = LocalDate.of(2026, 11, 30)
    private val card = WeekEvent("breakfast", 1, 0, "07:30", EventKind.CARD,
        cardName = "Aamupala", notify = true, notifyBefore = 5)
    private val root = Group("root", "Villa", kind = GroupKind.UNIT, plan = WeekPlan(listOf(card)))
    private val sub = Group("sub", "Koivu", listOf("a", "b", "c"), kind = GroupKind.UNIT, parentId = root.id)
    private val groups = listOf(root, sub)
    private val key = GroupSchedule.eventId(root.id, card.id)

    @Test fun inheritedGroupMoveOnlyChangesOneResident() {
        val after = ScopedMoves.weekly(groups, root.id, card.id, setOf("a"), "08:00", false)!!
        assertEquals(root.plan, after.first().plan)
        assertEquals(listOf("a", "b", "c"), ScopedMoves.participants(groups, root, card.id))
        val week = Planner.week(listOf("a", "b", "c"), after, emptyMap(), date)
        val item = week.item(1, key)!!
        assertEquals("08:00", item.forResident("a").start)
        assertEquals("07:30", item.forResident("b").start)
        assertEquals("07:30", item.forResident("c").start)
        assertTrue(item.residentItems.getValue("a").event.notify)
        assertEquals(key, item.residentItems.getValue("a").event.id)
        assertEquals(listOf("a"), Planner.impact(Planner.week(listOf("a", "b", "c"), groups, emptyMap(), date), week).affected)
    }

    @Test fun multipleResidentsAndExplicitWholeGroup() {
        val partial = ScopedMoves.weekly(groups, root.id, card.id, setOf("a", "c"), "08:00", false)!!
        assertEquals(2, partial.first().eventTimes.size)
        assertNull(ScopedMoves.weekly(partial, root.id, card.id, setOf("a"), "09:00", true))
        val all = ScopedMoves.weekly(partial, root.id, card.id, setOf("a", "b", "c"), "09:00", true)!!
        assertEquals("09:00", all.first().plan.events.single().time)
        assertTrue(all.first().eventTimes.isEmpty())
    }

    @Test fun datedChangeDoesNotRepeatOrChangeOtherResidents() {
        val event = card.copy(id = key)
        val updates = ScopedMoves.dated(emptyMap(), emptyMap(), mapOf("a" to event), date, "08:00",
            { ChangeReveal.NOW }, { "change-a" })!!
        assertEquals(setOf("a"), updates.keys)
        fun week(monday: LocalDate) = Planner.week(listOf("a", "b"), groups, emptyMap(), monday,
            personalChanges = { updates[it].orEmpty() })
        assertEquals("08:00", week(date).item(1, key)!!.forResident("a").start)
        assertEquals("07:30", week(date).item(1, key)!!.forResident("b").start)
        assertEquals("07:30", week(date.plusWeeks(1)).item(1, key)!!.forResident("a").start)
    }

    @Test fun existingReplacementAndDurationArePreserved() {
        val event = card.copy(id = key, ongoing = true, until = "08:00")
        val existing = EventChange("existing", date, key, ChangeType.REPLACE, cardName = "Oma aamupala")
        val update = ScopedMoves.dated(mapOf("a" to listOf(existing)), mapOf("a" to listOf(existing)),
            mapOf("a" to event), date, "09:00", { ChangeReveal.NOW }, { "new" })!!.getValue("a").single()
        assertEquals("existing", update.id)
        assertEquals(ChangeType.REPLACE, update.type)
        assertEquals("Oma aamupala", update.cardName)
        assertEquals("09:30", DayChanges.effective(event, update).until)
        assertNull(ScopedMoves.dated(emptyMap(), emptyMap(), mapOf("a" to event), date, "23:50",
            { ChangeReveal.NOW }, { "new" }))
        assertNull(ScopedMoves.dated(emptyMap(), mapOf("a" to listOf(existing.copy(type = ChangeType.CANCEL))),
            mapOf("a" to event), date, "09:00", { ChangeReveal.NOW }, { "new" }))
    }
}
