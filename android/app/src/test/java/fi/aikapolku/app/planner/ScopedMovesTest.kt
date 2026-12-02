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

    @Test fun twoResidentsFromDifferentSubunitsBothMoveWithoutChangingOthers() {
        val koivu = sub.copy(members = listOf("aino", "eero"))
        val manty = sub.copy(id = "manty", name = "Mänty", members = listOf("emma", "juhani"))
        val all = listOf(root, koivu, manty)
        val residents = listOf("aino", "eero", "emma", "juhani")
        val targets = setOf("aino", "emma")
        val before = Planner.week(residents, all, emptyMap(), date)
        val recurring = ScopedMoves.weekly(all, root.id, card.id, targets, "08:00", false)!!
        val after = Planner.week(residents, recurring, emptyMap(), date)
        assertEquals(targets, Planner.impact(before, after).affected.toSet())
        for (id in residents) assertEquals(if (id in targets) "08:00" else "07:30",
            after.item(1, key)!!.forResident(id).start)
        assertEquals(card.time, recurring.first().plan.events.single().time)
        val once = ScopedMoves.dated(emptyMap(), emptyMap(),
            targets.associateWith { before.item(1, key)!!.residentItems.getValue(it).event },
            date, "08:15", { ChangeReveal.NOW }, { java.util.UUID.randomUUID().toString() })!!
        assertEquals(targets, once.keys)
        val dated = Planner.week(residents, all, emptyMap(), date, personalChanges = { once[it].orEmpty() })
        assertEquals(targets, Planner.impact(before, dated).affected.toSet())
        assertEquals("08:15", dated.item(1, key)!!.forResident("emma").start)
        assertEquals("07:30", dated.item(1, key)!!.forResident("juhani").start)
    }

    @Test fun calendarMarksDatedAndRecurringTimeChangesEvenWhenBothResidentsHaveSameTime() {
        val ids = listOf("a", "b")
        val event = card.copy(id = key)
        val updates = ScopedMoves.dated(emptyMap(), emptyMap(), ids.associateWith { event },
            date, "06:30", { ChangeReveal.NOW }, { java.util.UUID.randomUUID().toString() })!!
        val dated = Planner.week(ids, groups, emptyMap(), date, personalChanges = { updates[it].orEmpty() })
        val item = dated.item(1, key)!!
        assertFalse(item.timesDiffer)
        for (id in ids) {
            val row = item.residentItems.getValue(id)
            assertEquals("06:30", row.start)
            assertEquals(ResidentTimeChange(TimeChangeKind.DATED, "07:30", ""), row.timeChange)
        }
        val weekly = ScopedMoves.weekly(groups, root.id, card.id, setOf("a"), "06:00", false)!!
        val next = Planner.week(ids, weekly, emptyMap(), date.plusWeeks(1)).item(1, key)!!
        assertTrue(next.timesDiffer)
        assertEquals(ResidentTimeChange(TimeChangeKind.RECURRING, "07:30", ""), next.residentItems.getValue("a").timeChange)
        assertNull(next.residentItems.getValue("b").timeChange)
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
