package fi.aikapolku.app.planner

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fi.aikapolku.app.data.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UnitManagementTest {
    @Test fun templateRemapsIdsAndDoesNotCopyPrivateContent() {
        val generic = WeekEvent("shared", 1, 0, "08:00", EventKind.CARD,
            cardName = "Original custom title", cardPhoto = "builtin:breakfast", notify = true)
        val private = WeekEvent("private", 1, 0, "09:00", EventKind.CARD,
            cardName = "Private information", cardPhoto = "/data/private.jpg")
        val root = Group("root", "Old", kind = GroupKind.UNIT, plan = WeekPlan(listOf(generic, private)),
            exceptions = listOf(MemberException("shared", "old1", ExceptionKind.SKIP)))
        val child = Group("child", "Koivu", listOf("old1", "old2"), kind = GroupKind.UNIT, parentId = root.id)
        val activity = Group("activity", "Old activity", listOf("old1", "old2"), kind = GroupKind.ACTIVITY,
            sessions = listOf(ActivitySession(1, "10:00", "12:00")), memberTimes = listOf(MemberTime("old1", start = "11:00", end = "12:00")))
        val single = Group("personal", "Private name", listOf("old1"))
        val shared = Group("shared-external", "External", listOf("old1", "external"))
        var i = 0
        val copy = UnitTemplate.copy(listOf(root, child, activity, single, shared), root.id, "New",
            mapOf("old1" to "new1", "old2" to "new2"), { if (it == "breakfast") "Aamupala" else null }, { "new-g" + i++ })
        assertEquals(3, copy.size)
        val top = copy.first { it.name == "New" }
        val sub = copy.first { it.parentId == top.id }
        assertEquals(listOf("new1", "new2"), sub.members)
        assertEquals("Aamupala", top.plan.events.single().cardName)
        assertFalse(top.plan.events.single().notify)
        assertTrue(top.exceptions.isEmpty())
        assertTrue(copy.first { it.kind == GroupKind.ACTIVITY }.memberTimes.isEmpty())
        assertFalse(GroupStore.encode(copy).contains("old1"))
        assertFalse(GroupStore.encode(copy).contains("Private information"))
    }

    @Test fun demoCreatesTenRealProfilesAndOwnWeeksWithoutOverwriting() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val existing = ProfileStore.add(ctx, "Existing")
        val original = WeekPlan(listOf(WeekEvent("old-event", 1, 0, "09:00", EventKind.CARD, cardName = "Old")))
        WeekStore(ctx, existing.id).save(original)
        val ids = UnitExamples.create(ctx, "Demo")
        assertEquals(10, ids.distinct().size)
        assertEquals(original, WeekStore(ctx, existing.id).load())
        val groups = GroupStore(ctx).load()
        val root = groups.first { it.kind == GroupKind.UNIT && it.name == "Demo" }
        assertEquals(listOf(5, 5), Units.children(root, groups).map { it.members.size })
        assertEquals(listOf(4, 6), groups.filter { it.kind == GroupKind.ACTIVITY }.map { it.members.size })
        assertTrue(ids.all { WeekStore(ctx, it).load().events.size == 2 })
        assertTrue(ids.all { id -> ClientWeek.load(ctx, id).eventsFor(LocalDate.of(2026, 11, 30))
            .any { it.cardName == "Aamupala" || it.cardPhoto == "builtin:breakfast" } })
        assertTrue(runCatching { UnitExamples.create(ctx, "Demo") }.isFailure)
        assertEquals(10, ProfileStore.list(ctx).count { it.id in ids })
    }

    @Test fun individualReminderChangeAffectsOnlyItsResident() {
        val monday = LocalDate.of(2026, 11, 30)
        val event = WeekEvent("own", 1, 0, "15:00", EventKind.CARD, cardName = "Reading")
        fun week(e: WeekEvent) = Planner.week(listOf("a", "b"), emptyList(),
            mapOf("a" to WeekPlan(listOf(e)), "b" to WeekPlan(listOf(event))), monday)
        assertEquals(listOf("a"), Planner.impact(week(event), week(event.copy(notify = true))).affected)
    }
}
