package fi.aikapolku.app.planner

import fi.aikapolku.app.data.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ResidentComparisonTest {
    private val monday = LocalDate.of(2026, 11, 30)
    private val activity = Group("a", "Päivätoiminta", members = listOf("a1", "a2"),
        kind = GroupKind.ACTIVITY, sessions = listOf(ActivitySession(1, "09:00", "12:00")),
        plan = WeekPlan(listOf(WeekEvent("work", 1, 0, "10:00", EventKind.CARD, cardName = "Askartelu"))))

    @Test fun comparisonKeepsResidentSpecificTimes() {
        val group = activity.copy(memberTimes = listOf(MemberTime("a2", start = "09:30", end = "11:30")))
        val week = Planner.week(listOf("a1", "a2"), listOf(group), emptyMap(), monday)
        val item = week.days.getValue(1).single()
        assertTrue(item.timesDiffer)
        assertEquals("09:00", item.forResident("a1").start)
        assertEquals("09:30", item.forResident("a2").start)
        assertEquals("11:30", item.forResident("a2").end)
    }

    @Test fun activityChangeShiftsPlanAndKeepsOtherDays() {
        val group = activity.copy(sessions = activity.sessions + ActivitySession(2, "09:00", "12:00"))
        val changed = Planner.changeActivityTime(listOf(group), "a", 1, "10:00", "13:00")!!.single()
        assertEquals("11:00", changed.plan.events.single().time)
        assertEquals(ActivitySession(1, "10:00", "13:00"), changed.sessions.first())
        assertEquals(ActivitySession(2, "09:00", "12:00"), changed.sessions.last())
        assertNull(Planner.changeActivityTime(listOf(group), "a", 1, "10:00", "10:30"))
    }

    @Test fun impactDoesNotReportResidentWithUnchangedOverride() {
        val group = activity.copy(memberTimes = listOf(MemberTime("a2", start = "09:30", end = "11:30")))
        val after = Planner.changeActivityTime(listOf(group), "a", 1, "09:15", "12:15")!!
        fun week(groups: List<Group>) = Planner.week(listOf("a1", "a2"), groups, emptyMap(), monday)
        assertEquals(listOf("a1"), Planner.impact(week(listOf(group)), week(after)).affected)
    }
}
