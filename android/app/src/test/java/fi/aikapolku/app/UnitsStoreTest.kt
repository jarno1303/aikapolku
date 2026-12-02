package fi.aikapolku.app

import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.MemberTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import fi.aikapolku.app.data.*
import fi.aikapolku.app.link.ResidentShare
import fi.aikapolku.app.planner.Planner
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Yksikkömallin kentät säilyvät tallennuksessa; vanhat ryhmät lukeutuvat ennallaan. */
@RunWith(RobolectricTestRunner::class)
class UnitsStoreTest {
    @get:org.junit.Rule
    val composeFlush = fi.aikapolku.app.ComposeStateFlush()

    @Test
    fun `yksikot ja toiminnat sailyvat tallennuksessa`() {
        val groups = listOf(
            Group("villa", "Villa Metsäketo", kind = GroupKind.UNIT),
            Group("omena", "Omena", listOf("a", "b"), kind = GroupKind.UNIT, parentId = "villa"),
            Group(
                "paiva", "Päivätoiminta", listOf("a"), kind = GroupKind.ACTIVITY,
                sessions = listOf(ActivitySession(1, "09:00", "14:00"), ActivitySession(5, "09:00", "12:00")),
                memberTimes = listOf(MemberTime("a", setOf(1), "10:00", "13:00")),
                cardPhoto = "builtin:schoolwork", leaveCard = "Lähtö", returnCard = "Paluu kotiin"
            )
        )
        assertEquals(groups, GroupStore.decode(GroupStore.encode(groups)))
    }

    @Test
    fun `kohdejoukon korvaukset sailyvat tallennuksessa`() {
        val groups = listOf(
            Group(
                "villa", "Villa Metsäketo", kind = GroupKind.UNIT,
                exceptions = listOf(
                    fi.aikapolku.app.data.MemberException("m1", "a", fi.aikapolku.app.data.ExceptionKind.SKIP, source = "sauna"),
                    fi.aikapolku.app.data.MemberException("m2", "b", fi.aikapolku.app.data.ExceptionKind.SKIP)
                )
            ),
            Group("sauna", "Saunavuoro", listOf("a"), kind = GroupKind.GROUP, overrides = true)
        )
        assertEquals(groups, GroupStore.decode(GroupStore.encode(groups)))
    }

    @Test fun scale_2_subunits_10_residents() = scale(2)
    @Test fun scale_6_subunits_30_residents() = scale(6)
    @Test fun scale_10_subunits_50_residents() = scale(10)
    @Test fun scale_20_subunits_100_residents() = scale(20)

    /** End-to-end data model, persistence and planner benchmark, not a physical UI load test. */
    private fun scale(subCount: Int) {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val monday = LocalDate.of(2026, 11, 16)
        val residents = (0 until subCount * 5).map { "scale-member-${it.toString().padStart(3, '0')}" }
        val subs = residents.chunked(5).mapIndexed { i, members -> SubUnitSpec("Alayksikkö ${i+1}", members) }
        var n = 0
        val started = System.nanoTime()
        val groups = UnitSetup.build(UnitSpec("Skaalaustesti", subs, emptyList(),
            UnitSetup.defaultMeals { it }, emptyList(),
            rounds = listOf(RoundSpec(RoundTarget.SubUnit(0),
                listOf(MealSpec("breakfast", "breakfast", "07:30", null))))))
            { "scale-group-${n++}" }
        val store = GroupStore(ctx)
        store.save(groups)
        var saved = store.load()
        assertEquals(groups, saved)
        val root = saved.single { it.parentId.isBlank() }
        val children = Units.children(root, saved)
        assertEquals(subCount, children.size)
        assertEquals(residents.toSet(), Units.residents(root, saved).toSet())
        subs.forEach { sub ->
            assertEquals(sub.members.toSet(), children.single { it.name == sub.name }.members.toSet())
        }
        val first = residents.first()
        val second = residents[1]
        val firstChild = children.first()
        val secondChild = children[1]
        val breakfast = firstChild.plan.events.single { it.cardName == "breakfast" && it.day == 1 }
        saved = saved.map { g -> if (g.id == firstChild.id) g.copy(eventTimes = listOf(
            MemberEventTime(breakfast.id, first, "06:45"))) else g }
        store.save(saved)
        saved = store.load()
        val dated = EventChange("scale-dated", monday.plusWeeks(3),
            GroupSchedule.eventId(firstChild.id, breakfast.id), ChangeType.MOVE, time = "06:15")
        val own = residents.associateWith { id -> WeekPlan(listOf(
            WeekEvent("own-$id", 1, 0, "18:30", EventKind.CARD, cardName = "OMA-$id", cardPhoto = "builtin:reading")
        )) }
        val planStart = System.nanoTime()
        for (week in 0..3) {
            val plan = Planner.week(residents, saved, own, monday.plusWeeks(week.toLong()),
                personalChanges = { if (it == first) listOf(dated) else emptyList() })
            assertEquals(residents, plan.residents)
            val rows = plan.days.getValue(1)
            residents.forEachIndexed { index, id ->
                val ownRows = rows.filter { id in it.residents && it.name.startsWith("OMA-") }
                assertEquals(listOf("OMA-$id"), ownRows.map { it.name })
                val b = rows.single { id in it.residents && it.name == "breakfast" }
                val time = when {
                    index == 0 && week == 3 -> "06:15"
                    index == 0 -> "06:45"
                    index < 5 -> "07:30"
                    else -> "08:00"
                }
                assertEquals(time, b.forResident(id).start)
                assertEquals(1, rows.count { id in it.residents && it.name == "lunch_meal" })
            }
        }
        val planMs = (System.nanoTime() - planStart) / 1_000_000
        // Every resident's shared data contains only their own member identifiers and
        // the appropriate ancestor path, never another resident's membership or times.
        residents.forEach { id ->
            val share = ResidentShare.of(saved, emptyMap(), emptyMap(), emptyList(), id)
            val roundTrip = ResidentShare.decode(ResidentShare.encode(share))
            assertEquals(2, roundTrip.groups.size)
            assertTrue(roundTrip.groups.flatMap { it.members }.all { it == ResidentShare.SELF })
            assertTrue(roundTrip.groups.flatMap { it.eventTimes }.all { it.memberId == ResidentShare.SELF })
            assertTrue(roundTrip.groups.flatMap { it.exceptions }.all { it.memberId == ResidentShare.SELF })
            val actualChild = children.single { id in it.members }
            assertEquals(setOf(root.id, actualChild.id), roundTrip.groups.map { it.id }.toSet())
            val sharedText = ResidentShare.encode(roundTrip).toString()
            residents.forEach { other -> assertFalse("Unexpected member ID $other", sharedText.contains(other)) }
        }
        // Move only the first person to another subunit. Save also removes stale individual time.
        store.save(saved.map { g -> when (g.id) {
            firstChild.id -> g.copy(members = g.members - first)
            secondChild.id -> g.copy(members = g.members + first)
            else -> g
        } })
        val moved = store.load()
        assertEquals(residents.toSet(), Units.residents(root, moved).toSet())
        assertFalse(moved.single { it.id == firstChild.id }.members.contains(first))
        assertTrue(moved.single { it.id == secondChild.id }.members.contains(first))
        assertTrue(moved.single { it.id == firstChild.id }.eventTimes.none { it.memberId == first })
        fun breakfastTime(id: String) = ClientDay(WeekPlan(), Units.groupsFor(moved, id), id)
            .eventsFor(monday).single { it.cardName == "breakfast" }.time
        assertEquals("08:00", breakfastTime(first))
        assertEquals("07:30", breakfastTime(second))
        println("SCALE_RESULT: $subCount alayksikköä, ${residents.size} asukasta, 4 viikon suunnittelu ${planMs} ms, kokonaisuus ${(System.nanoTime()-started)/1_000_000} ms")
    }

    @Test
    fun `vanha tallennus ilman uusia kenttia on ryhma`() {
        val old = """{"version":1,"groups":[{"id":"g","name":"Tammi","members":["m"],"plan":{"events":[]},"exceptions":[]}]}"""
        val g = GroupStore.decode(old).single()
        assertEquals(GroupKind.GROUP, g.kind)
        assertEquals("", g.parentId)
        assertEquals(emptyList<ActivitySession>(), g.sessions)
    }
}
