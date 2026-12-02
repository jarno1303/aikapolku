package fi.aikapolku.app

import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.planner.NewItem
import fi.aikapolku.app.planner.Planner
import fi.aikapolku.app.planner.SourceKind
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Suunnittelutila (30.11.2026): usean asukkaan viikko, lähteet, kattavuus, päällekkäisyydet ja muutosten vaikutus. Puhdas JVM-testi. */
class PlannerTest {
    private val monday = LocalDate.of(2026, 11, 30)
    private var n = 0
    private fun id() = "n${n++}"

    private fun card(id: String, day: Int, time: String, name: String) =
        WeekEvent(id, day, WeekSchedule.WEEK_A, time, EventKind.CARD, cardName = name)

    private val unit = Group("u", "Villa", kind = GroupKind.UNIT,
        plan = WeekPlan((1..7).flatMap { d -> listOf(card("valipala$d", d, "14:30", "Välipala"), card("pv$d", d, "17:00", "Päivällinen")) }))
    private val omena = Group("om", "Omena", members = listOf("a", "e"), kind = GroupKind.UNIT, parentId = "u")
    private val paaryna = Group("pa", "Päärynä", members = listOf("l"), kind = GroupKind.UNIT, parentId = "u")
    private val sauna = Group("s", "Saunavuoro", members = listOf("a", "e"), plan = WeekPlan(listOf(card("sa", 4, "18:00", "Saunavuoro"))))
    private val all = listOf(unit, omena, paaryna, sauna)
    private val own = mapOf("a" to WeekPlan(listOf(card("mt", 4, "18:00", "Musiikkiterapia"))))
    private val selected = listOf("a", "e", "l")

    private fun week(groups: List<Group> = all) = Planner.week(selected, groups, own, monday)

    @Test
    fun `yksikon kohta on kaikilla ja joukon kohta osalla`() {
        val thu = week().days.getValue(4)
        val snack = thu.first { it.name == "Välipala" }
        assertEquals(SourceKind.UNIT, snack.source.kind)
        assertEquals("3/3", snack.coverage)
        val s = thu.first { it.name == "Saunavuoro" }
        assertEquals(SourceKind.GROUP, s.source.kind)
        assertEquals(listOf("a", "e"), s.residents)
        assertEquals("2/3", s.coverage)
        val own = thu.first { it.name == "Musiikkiterapia" }
        assertEquals(SourceKind.OWN, own.source.kind)
        assertEquals(listOf("a"), own.residents)
        assertEquals("own:a:mt", own.key)
    }

    @Test
    fun `paallekkaisyys loytyy vain asukkaalta jolla molemmat`() {
        val w = week()
        assertEquals(1, w.conflicts.size)
        val c = w.conflicts.single()
        assertEquals("a", c.residentId)
        assertEquals(4, c.day)
        assertTrue(w.conflictsOf(4, "grp:s:sa").isNotEmpty())
        assertTrue(w.conflictsOf(4, "own:a:mt").isNotEmpty())
    }

    @Test
    fun `ajan muutoksen vaikutus nakyy ennen tallennusta`() {
        val before = week()
        val after = week(Planner.moveGroupEvent(all, "s", "sa", "19:00"))
        val impact = Planner.impact(before, after)
        assertEquals(listOf("a", "e"), impact.affected)
        assertEquals(listOf("l"), impact.unaffected)
        assertEquals(1, impact.conflictsRemoved.size)
        assertTrue(impact.conflictsAdded.isEmpty())
    }

    @Test
    fun `toistuva poikkeus poistaa kohdan yhdelta ja paallekkaisyyden`() {
        val groups = Planner.skipForResident(all, "s", "sa", "a")
        val w = week(groups)
        val s = w.days.getValue(4).first { it.name == "Saunavuoro" }
        assertEquals(listOf("e"), s.residents)
        assertTrue(w.conflicts.isEmpty())
        assertEquals(listOf("e"), Planner.reachOf(groups.first { it.id == "s" }, "sa"))
    }

    @Test
    fun `lisays valituille tekee nimetyn joukon`() {
        val (groups, gid) = Planner.addForSelected(all, listOf("e", "l"), NewItem("Kerho", "", "16:00", setOf(2, 5)), "", "", ::id)
        val g = groups.first { it.id == gid }
        assertEquals("Kerho", g.name)
        assertEquals(GroupKind.GROUP, g.kind)
        assertEquals(listOf("e", "l"), g.members)
        assertEquals(setOf(2, 5), g.plan.events.map { it.day }.toSet())
        assertEquals(g.id, Planner.groupWithMembers(groups, listOf("l", "e"))?.id)
        assertNull(Planner.groupWithMembers(groups, listOf("a", "l")))
        val tue = week(groups).days.getValue(2).first { it.name == "Kerho" }
        assertEquals("2/3", tue.coverage)
    }

    @Test
    fun `lisays olemassa olevaan joukkoon lisaa kohdat ja jasenet`() {
        val (groups, gid) = Planner.addForSelected(all, listOf("a", "l"), NewItem("Saunavuoro", "", "18:00", setOf(1)), "s", "", ::id)
        assertEquals("s", gid)
        val g = groups.first { it.id == "s" }
        assertEquals(listOf("a", "e", "l"), g.members)
        assertEquals(2, g.plan.events.size)
    }

    @Test
    fun `jasenen poisto poistaa hanen poikkeuksensa`() {
        val withSkip = Planner.skipForResident(all, "s", "sa", "a")
        val groups = Planner.setMembers(withSkip, "s", listOf("e"))
        val g = groups.first { it.id == "s" }
        assertEquals(listOf("e"), g.members)
        assertTrue(g.exceptions.isEmpty())
    }

    @Test
    fun `toiminnan aikainen oma kohta on paallekkain mutta toiminnan oma kortti ei`() {
        val act = Group("t", "Päivätoiminta", members = listOf("e"), kind = GroupKind.ACTIVITY,
            sessions = listOf(ActivitySession(2, "09:00", "14:00")))
        val ownE = mapOf("e" to WeekPlan(listOf(card("fy", 2, "10:00", "Fysioterapia"))))
        val w = Planner.week(listOf("e"), all + act, ownE, monday)
        val tue = w.days.getValue(2)
        val session = tue.first { it.source.kind == SourceKind.ACTIVITY }
        assertEquals("14:00", session.end)
        assertEquals(1, w.conflicts.size)
        assertNotNull(w.conflictsOf(2, "own:e:fy").singleOrNull())
    }

    @Test
    fun `alayksikon kohta merkitaan alayksikoksi`() {
        val om = omena.copy(plan = WeekPlan(listOf(card("ap", 1, "07:30", "Aamupala"))))
        val w = week(listOf(unit, om, paaryna, sauna))
        val ap = w.days.getValue(1).first { it.name == "Aamupala" }
        assertEquals(SourceKind.SUB_UNIT, ap.source.kind)
        assertEquals("Omena", ap.source.name)
        assertEquals("2/3", ap.coverage)
    }
}
