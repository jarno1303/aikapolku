package fi.aikapolku.app

import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.ActivitySpec
import fi.aikapolku.app.data.ClientDay
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.MealSpec
import fi.aikapolku.app.data.NoteKind
import fi.aikapolku.app.data.RoundSpec
import fi.aikapolku.app.data.RoundTarget
import fi.aikapolku.app.data.SubUnitSpec
import fi.aikapolku.app.data.UnitSetup
import fi.aikapolku.app.data.UnitSpec
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekPlan
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ohjattu aloitus (V4): rakentaa yksikön, alayksiköt, ruokailut ja toiminnat oikein. Puhdas JVM-testi. */
class UnitSetupTest {
    private val monday = LocalDate.of(2026, 11, 16)
    private var n = 0
    private fun id() = "id${n++}"

    private val spec = UnitSpec(
        name = "Villa Metsäketo",
        subUnits = listOf(SubUnitSpec("Omena", listOf("o1", "o2")), SubUnitSpec("Päärynä", listOf("p1"))),
        members = emptyList(),
        meals = UnitSetup.defaultMeals { it },
        activities = listOf(ActivitySpec(
            "Päivätoiminta", "builtin:schoolwork",
            (1..4).map { ActivitySession(it, "09:00", "14:00") } + ActivitySession(5, "09:00", "12:00"),
            setOf("o1", "p1")
        ))
    )

    @Test
    fun `yksikko alayksikot ja toiminta`() {
        val groups = UnitSetup.build(spec, ::id)
        val top = groups.first()
        assertEquals(GroupKind.UNIT, top.kind)
        assertTrue(top.members.isEmpty())
        assertEquals(5 * 5 + 5 * 2, top.plan.events.size)
        val subs = groups.filter { it.parentId == top.id }
        assertEquals(listOf("Omena", "Päärynä"), subs.map { it.name })
        val act = groups.single { it.kind == GroupKind.ACTIVITY }
        assertEquals(5, act.sessions.size)
    }

    @Test
    fun `rakennettu yksikko toimii asukkaan paivassa`() {
        val groups = UnitSetup.build(spec, ::id)
        fun day(m: String) = ClientDay(WeekPlan(), Units.groupsFor(groups, m), m).eventsFor(monday).map { it.cardName }
        assertTrue("lunch_meal" in day("o2"))
        assertFalse("lunch_meal" in day("o1"))
        assertTrue("Päivätoiminta" in day("p1"))
        // Viikonloppuna aamupala klo 9.
        val sat = ClientDay(WeekPlan(), Units.groupsFor(groups, "o1"), "o1").eventsFor(monday.plusDays(5))
        assertEquals("09:00", sat.first { it.cardName == "breakfast" }.time)
    }

    @Test
    fun `ilman alayksikoita asukkaat suoraan yksikossa`() {
        val groups = UnitSetup.build(spec.copy(subUnits = emptyList(), members = listOf("a", "b")), ::id)
        assertEquals(listOf("a", "b"), groups.first().members)
    }

    @Test
    fun `eri ajat eri paivina ja ruokailujen muistutus`() {
        val meals = UnitSetup.defaultMeals { it }.map { if (it.cardId == "lunch_meal") it.copy(notifyBefore = 10) else it }
        val groups = UnitSetup.build(spec.copy(meals = meals), ::id)
        val friday = ClientDay(WeekPlan(), Units.groupsFor(groups, "o1"), "o1").eventsFor(monday.plusDays(4))
        assertEquals("12:00", friday.first { it.cardName == "Päivätoiminta" }.until)
        val lunch = groups.first().plan.events.first { it.cardName == "lunch_meal" }
        assertTrue(lunch.notify)
        assertEquals(10, lunch.notifyBefore)
        assertFalse(groups.first().plan.events.first { it.cardName == "breakfast" }.notify)
    }

    // --- Kohdejoukot (30.11.2026): tarkempi kohde voittaa ---

    private fun dayOf(groups: List<fi.aikapolku.app.data.Group>, m: String, date: LocalDate = monday) =
        ClientDay(WeekPlan(), Units.groupsFor(groups, m), m).eventsFor(date)

    private val omenaBreakfast = RoundSpec(
        RoundTarget.SubUnit(0),
        listOf(MealSpec("breakfast", "breakfast", "07:30", null))
    )

    @Test
    fun `alayksikon aamiainen korvaa yksikon aamiaisen vain sen asukkailla`() {
        val build = UnitSetup.buildWithNotes(spec.copy(rounds = listOf(omenaBreakfast)), ::id)
        val o2 = dayOf(build.groups, "o2").filter { it.cardName == "breakfast" }
        assertEquals(listOf("07:30"), o2.map { it.time })
        val p1 = dayOf(build.groups, "p1").filter { it.cardName == "breakfast" }
        assertEquals(listOf("08:00"), p1.map { it.time })
        // Viikonloppuna Omenalla ei omaa aamiaista: yksikön 9.00 pysyy.
        val sat = dayOf(build.groups, "o2", monday.plusDays(5)).filter { it.cardName == "breakfast" }
        assertEquals(listOf("09:00"), sat.map { it.time })
        val note = build.notes.single()
        assertEquals(NoteKind.REPLACES, note.kind)
        assertEquals("Omena", note.group)
        assertEquals("Villa Metsäketo", note.other)
        assertEquals((1..5).toSet(), note.days)
    }

    @Test
    fun `alayksikon korvaus siirtyy muille alayksikoille, joten myohemmin lisatty asukas saa oikean ajan`() {
        val groups = UnitSetup.build(spec.copy(rounds = listOf(omenaBreakfast)), ::id)
        val top = groups.first()
        assertTrue(top.plan.events.none { it.cardName == "breakfast" && it.day in 1..5 })
        assertTrue(top.exceptions.isEmpty())
        // Uusi asukas Omenaan ja Päärynään ilman poikkeuksia.
        val later = groups.map { g ->
            when (g.name) { "Omena" -> g.copy(members = g.members + "o9"); "Päärynä" -> g.copy(members = g.members + "p9"); else -> g }
        }
        assertEquals(listOf("07:30"), dayOf(later, "o9").filter { it.cardName == "breakfast" }.map { it.time })
        assertEquals(listOf("08:00"), dayOf(later, "p9").filter { it.cardName == "breakfast" }.map { it.time })
    }

    @Test
    fun `yksikossa asukkaita ilman alayksikkoa - korvaus asukaskohtaisena poikkeuksena`() {
        val groups = UnitSetup.build(spec.copy(members = listOf("d1"), rounds = listOf(omenaBreakfast)), ::id)
        assertEquals(listOf("08:00"), dayOf(groups, "d1").filter { it.cardName == "breakfast" }.map { it.time })
        assertEquals(listOf("07:30"), dayOf(groups, "o1").filter { it.cardName == "breakfast" }.map { it.time })
        assertEquals(listOf("08:00"), dayOf(groups, "p1").filter { it.cardName == "breakfast" }.map { it.time })
    }

    private val sauna = RoundSpec(
        RoundTarget.Selected("Saunavuoro", setOf("o1", "p1")),
        listOf(
            MealSpec("sauna", "Sauna", "18:00", null, days = setOf(4)),
            MealSpec("evening_snack", "evening_snack", "19:30", null, days = setOf(4))
        )
    )

    @Test
    fun `valitut asukkaat saavat oman kohdan ja korvaavat yksikon saman kortin`() {
        val build = UnitSetup.buildWithNotes(spec.copy(rounds = listOf(omenaBreakfast, sauna)), ::id)
        val thursday = monday.plusDays(3)
        val o1 = dayOf(build.groups, "o1", thursday)
        assertTrue(o1.any { it.cardName == "Sauna" && it.time == "18:00" })
        assertEquals(listOf("19:30"), o1.filter { it.cardName == "evening_snack" }.map { it.time })
        // o2 ei ole saunavuorossa: yksikön iltapala klo 20.
        val o2 = dayOf(build.groups, "o2", thursday)
        assertFalse(o2.any { it.cardName == "Sauna" })
        assertEquals(listOf("20:00"), o2.filter { it.cardName == "evening_snack" }.map { it.time })
        // Muina päivinä o1:n iltapala on yksikön.
        assertEquals(listOf("20:00"), dayOf(build.groups, "o1", monday).filter { it.cardName == "evening_snack" }.map { it.time })
        val group = build.groups.single { it.name == "Saunavuoro" }
        assertEquals(GroupKind.GROUP, group.kind)
        assertTrue(build.notes.any { it.kind == NoteKind.REPLACES && it.group == "Saunavuoro" && it.card == "evening_snack" && it.days == setOf(4) })
    }

    @Test
    fun `yhta tarkat joukot samalla kortilla - varoitus, molemmat nakyvat`() {
        val other = RoundSpec(RoundTarget.Selected("Iltaryhmä", setOf("o1")), listOf(MealSpec("evening_snack", "evening_snack", "19:00", null, days = setOf(4))))
        val build = UnitSetup.buildWithNotes(spec.copy(rounds = listOf(sauna, other)), ::id)
        val dup = build.notes.single { it.kind == NoteKind.DUPLICATE }
        assertEquals(setOf("o1"), dup.members)
        assertEquals(setOf(4), dup.days)
        assertEquals(2, dayOf(build.groups, "o1", monday.plusDays(3)).count { it.cardName == "evening_snack" })
    }

    @Test
    fun `valittujen asukkaiden kohta toiminnan aikana - huomautus`() {
        val coffee = RoundSpec(RoundTarget.Selected("Kahviryhmä", setOf("o1", "o2")), listOf(MealSpec("snack", "Kahvi", "10:00", null, days = setOf(1))))
        val build = UnitSetup.buildWithNotes(spec.copy(rounds = listOf(coffee)), ::id)
        val note = build.notes.single { it.kind == NoteKind.DURING_ACTIVITY }
        assertEquals(setOf("o1"), note.members)
        assertEquals("Päivätoiminta", note.other)
    }

    @Test
    fun `tyhja tai nimeton valittu joukko ei tee ryhmaa`() {
        val empty = RoundSpec(RoundTarget.Selected("", setOf("o1")), listOf(MealSpec("sauna", "Sauna", "18:00", null)))
        val noMembers = RoundSpec(RoundTarget.Selected("X", emptySet()), listOf(MealSpec("sauna", "Sauna", "18:00", null)))
        val groups = UnitSetup.build(spec.copy(rounds = listOf(empty, noMembers)), ::id)
        assertTrue(groups.none { it.kind == GroupKind.GROUP })
    }

    @Test
    fun `ilman kohdejoukkoja rakenne on ennallaan`() {
        val groups = UnitSetup.build(spec, ::id)
        assertEquals(35, groups.first().plan.events.size)
        assertTrue(groups.filter { it.kind == GroupKind.UNIT }.all { it.exceptions.isEmpty() })
        assertTrue(groups.drop(1).filter { it.kind == GroupKind.UNIT }.all { it.plan.events.isEmpty() })
    }

    // --- Korvaukset pysyvät oikein myöhemmissä muutoksissa (UnitOverrides) ---

    private fun eveningSnack(groups: List<fi.aikapolku.app.data.Group>, m: String) =
        dayOf(groups, m, monday.plusDays(3)).filter { it.cardName == "evening_snack" }.map { it.time }

    @Test
    fun `jasen poistetaan valitusta joukosta - yksikon kohta palaa`() {
        val groups = UnitSetup.build(spec.copy(rounds = listOf(sauna)), ::id)
        assertEquals(listOf("19:30"), eveningSnack(groups, "o1"))
        val edited = fi.aikapolku.app.data.UnitOverrides.reconcile(groups.map { if (it.name == "Saunavuoro") it.copy(members = listOf("p1")) else it })
        assertEquals(listOf("20:00"), eveningSnack(edited, "o1"))
        assertEquals(listOf("19:30"), eveningSnack(edited, "p1"))
    }

    @Test
    fun `uusi jasen valittuun joukkoon - ei kahta iltapalaa`() {
        val groups = UnitSetup.build(spec.copy(rounds = listOf(sauna)), ::id)
        val edited = fi.aikapolku.app.data.UnitOverrides.reconcile(groups.map { if (it.name == "Saunavuoro") it.copy(members = it.members + "o2") else it })
        assertEquals(listOf("19:30"), eveningSnack(edited, "o2"))
    }

    @Test
    fun `valittu joukko poistetaan - poikkeukset poistuvat, ohjaajan oma poikkeus sailyy`() {
        val groups = UnitSetup.build(spec.copy(rounds = listOf(sauna)), ::id)
        val top = groups.first()
        val lunch = top.plan.events.first { it.cardName == "lunch_meal" && it.day == 1 }
        val manual = fi.aikapolku.app.data.MemberException(lunch.id, "o2", fi.aikapolku.app.data.ExceptionKind.SKIP)
        val withManual = groups.map { if (it.id == top.id) it.copy(exceptions = it.exceptions + manual) else it }
        val edited = fi.aikapolku.app.data.UnitOverrides.reconcile(withManual.filterNot { it.name == "Saunavuoro" })
        val exceptions = edited.flatMap { it.exceptions }
        assertEquals(listOf(manual), exceptions)
        assertEquals(listOf("20:00"), eveningSnack(edited, "o1"))
    }

    @Test
    fun `korvaus on idempotentti ja kulkee tallennusmuodossa`() {
        val groups = UnitSetup.build(spec.copy(rounds = listOf(sauna)), ::id)
        assertEquals(groups, fi.aikapolku.app.data.UnitOverrides.reconcile(groups))
        val decoded = fi.aikapolku.app.data.GroupStore.decode(fi.aikapolku.app.data.GroupStore.encode(groups))
        assertEquals(groups, decoded)
    }
}

