package fi.aikapolku.app.planner

import fi.aikapolku.app.data.*
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TaskRecurrenceTest {
    private val monday = LocalDate.of(2026, 11, 30)
    private val once = WeekEvent("once", 1, 0, "10:00", EventKind.CARD,
        cardName = "Hammaslääkäri", notify = true, onceDate = monday.toString())
    private val weekly = WeekEvent("weekly", 1, 0, "18:00", EventKind.CARD,
        cardName = "Pyykinpesu", everyWeek = true)
    private val legacy = WeekEvent("legacy", 1, 0, "09:00", EventKind.CARD, cardName = "A-viikon kohta")

    @Test fun datedTaskDoesNotRepeatAndWeeklyTaskAppearsInBothWeeks() {
        val plan = WeekPlan(listOf(once, weekly, legacy), alternating = true, anchorMonday = monday.toEpochDay())
        assertEquals(setOf("once", "weekly", "legacy"), plan.eventsFor(monday).map { it.id }.toSet())
        assertEquals(listOf("weekly"), plan.eventsFor(monday.plusWeeks(1)).map { it.id })
        assertEquals(setOf("weekly", "legacy"), plan.eventsFor(monday.plusWeeks(2)).map { it.id }.toSet())
        assertTrue(plan.eventsFor(monday.plusDays(1)).isEmpty())
    }

    @Test fun roundTripPreservesDatesAndBackwardCompatibility() {
        val plan = WeekPlan(listOf(once, weekly, legacy))
        assertEquals(plan, WeekStore.decode(WeekStore.encode(plan)))
        val old = WeekStore.decode("""{"events":[{"id":"old","day":1,"week":0,"time":"10:00","kind":"card","cardName":"Old"}]}""")
        assertTrue(old.events.single().onceDate.isEmpty())
        assertEquals("old", old.eventsFor(monday.plusWeeks(1)).single().id)
    }

    @Test fun distantTaskSchedulesAlarmEvenWithoutOtherEvents() {
        val future = monday.plusDays(50)
        val task = once.copy(day = future.dayOfWeek.value, onceDate = future.toString(), time = "00:05", notifyBefore = 10)
        val source = ClientDay(WeekPlan(listOf(task)), emptyList(), "resident")
        val plans = mapOf<String, DaySource>("resident" to source)
        val expected = future.atStartOfDay().minusMinutes(5)
        assertEquals(expected, WeekSchedule.nextReminderAt(plans, monday.atStartOfDay()))
        assertEquals("once", WeekSchedule.dueReminders(plans, expected).single().event.id)
        assertNull(WeekSchedule.nextReminderAt(plans, future.plusDays(1).atStartOfDay()))
    }

    @Test fun recurringTemplateOperationsPreserveDatedTasks() {
        val plan = WeekPlan(listOf(once, weekly))
        var i = 0
        assertEquals(once, Runko.clearDay(plan, 1, 0).events.single())
        val copied = Runko.copyDay(plan, 1, 0, setOf(2)) { "copy" + i++ }
        assertEquals(1, copied.events.count { it.onceDate.isNotBlank() })
        assertEquals(1, copied.eventsFor(monday.plusDays(1)).size)
        assertTrue(Runko.copyFrom(plan) { "new" + i++ }.events.none { it.onceDate.isNotBlank() })
    }

    @Test fun plannerShowsOneOffOnlyInChosenWeekAndForItsResident() {
        val residentPlans = mapOf("a" to WeekPlan(listOf(once)), "b" to WeekPlan())
        val first = Planner.week(listOf("a", "b"), emptyList(), residentPlans, monday)
        assertEquals(listOf("a"), first.days.getValue(1).single().residents)
        val next = Planner.week(listOf("a", "b"), emptyList(), residentPlans, monday.plusWeeks(1))
        assertTrue(next.days.values.flatten().isEmpty())
    }
}
