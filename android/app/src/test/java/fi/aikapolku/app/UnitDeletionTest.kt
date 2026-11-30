package fi.aikapolku.app

import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.ExceptionKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.MemberException
import fi.aikapolku.app.data.UnitDeletion
import fi.aikapolku.app.data.UnitDeletionChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Yksikön poisto (30.11.2026): mitä poistetaan ja mikä säilyy. */
class UnitDeletionTest {
    private val villa = Group("villa", "Villa", kind = GroupKind.UNIT)
    private val omena = Group("omena", "Omena", listOf("a", "b"), kind = GroupKind.UNIT, parentId = "villa")
    private val paaryna = Group("paaryna", "Päärynä", listOf("c"), kind = GroupKind.UNIT, parentId = "villa")
    private val kolo = Group("kolo", "Kolo", listOf("d"), kind = GroupKind.UNIT, parentId = "omena")
    private val sauna = Group("sauna", "Saunavuoro", listOf("a", "b"), kind = GroupKind.GROUP, overrides = true)
    private val paja = Group(
        "paja", "Työpaja", listOf("a", "x"), kind = GroupKind.ACTIVITY,
        sessions = listOf(ActivitySession(1, "09:00", "14:00"))
    )
    private val toinen = Group("toinen", "Toinen yksikkö", listOf("x"), kind = GroupKind.UNIT)
    private val all = listOf(villa, omena, paaryna, kolo, sauna, paja, toinen)

    @Test
    fun `suunnitelma - alayksikot kaikilta tasoilta, omat ja jaetut ryhmat, asukkaat`() {
        val plan = UnitDeletion.plan(villa, all)
        assertEquals(setOf("omena", "paaryna", "kolo"), plan.subUnits.map { it.id }.toSet())
        assertEquals(listOf("sauna"), plan.ownGroups.map { it.id })
        assertEquals(listOf("paja"), plan.sharedGroups.map { it.id })
        assertEquals(setOf("a", "b", "c", "d"), plan.residents.toSet())
    }

    @Test
    fun `oletus - yksikko, alayksikot ja omat ryhmat pois, asukkaat ja jaettu ryhma sailyvat`() {
        val result = UnitDeletion.apply(all, villa, UnitDeletionChoice())
        assertEquals(setOf("villa", "omena", "paaryna", "kolo", "sauna"), result.removedGroupIds)
        assertEquals(setOf("paja", "toinen"), result.groups.map { it.id }.toSet())
        assertEquals(listOf("a", "x"), result.groups.single { it.id == "paja" }.members)
        assertTrue(result.residents.isEmpty())
    }

    @Test
    fun `asukkaat valittu - poistettavat asukkaat palautetaan`() {
        val result = UnitDeletion.apply(all, villa, UnitDeletionChoice(residents = true))
        assertEquals(setOf("a", "b", "c", "d"), result.residents.toSet())
    }

    @Test
    fun `alayksikot sailyvat - siirtyvat ylaykiskon alle, vain suorat asukkaat`() {
        val nested = listOf(Group("top", "Yläyksikkö", kind = GroupKind.UNIT), villa.copy(parentId = "top", members = listOf("v"))) +
            all.filterNot { it.id == "villa" }
        val plan = UnitDeletion.plan(villa.copy(parentId = "top", members = listOf("v")), nested, withSubUnits = false)
        assertTrue(plan.subUnits.isEmpty())
        assertEquals(listOf("v"), plan.residents)
        val result = UnitDeletion.apply(nested, villa.copy(parentId = "top", members = listOf("v")), UnitDeletionChoice(subUnits = false, residents = true))
        assertEquals(setOf("villa"), result.removedGroupIds)
        assertEquals("top", result.groups.single { it.id == "omena" }.parentId)
        assertEquals("top", result.groups.single { it.id == "paaryna" }.parentId)
        assertEquals("omena", result.groups.single { it.id == "kolo" }.parentId)
        assertEquals(listOf("v"), result.residents)
    }

    @Test
    fun `alayksikon poisto - vain sen haara`() {
        val plan = UnitDeletion.plan(omena, all)
        assertEquals(listOf("kolo"), plan.subUnits.map { it.id })
        assertEquals(setOf("a", "b", "d"), plan.residents.toSet())
        assertEquals(listOf("sauna"), plan.ownGroups.map { it.id })
        val result = UnitDeletion.apply(all, omena, UnitDeletionChoice())
        assertTrue(result.groups.any { it.id == "villa" } && result.groups.any { it.id == "paaryna" })
    }

    @Test
    fun `omat ryhmat sailyvat valittaessa - kohdejoukon korvaukset lasketaan uudelleen`() {
        val evening = fi.aikapolku.app.data.WeekEvent("e1", 4, fi.aikapolku.app.data.WeekSchedule.WEEK_A, "20:00", fi.aikapolku.app.data.EventKind.CARD, cardName = "Iltapala", cardPhoto = "builtin:evening_snack")
        val other = Group("muu", "Muu", listOf("y"), plan = fi.aikapolku.app.data.WeekPlan(listOf(evening)), kind = GroupKind.UNIT,
            exceptions = listOf(MemberException("e1", "y", ExceptionKind.SKIP, source = "poistunut")))
        val result = UnitDeletion.apply(all + other, villa, UnitDeletionChoice())
        assertTrue(result.groups.single { it.id == "muu" }.exceptions.isEmpty())
    }

    @Test
    fun `asukas, joka kuuluu myos sailyvaan yksikkoon, ei poistu`() {
        val a = Group("ua", "A", listOf("q", "r"), kind = GroupKind.UNIT)
        val b = Group("ub", "B", listOf("q"), kind = GroupKind.UNIT)
        val plan = UnitDeletion.plan(a, listOf(a, b))
        assertEquals(listOf("r"), plan.residents)
        assertEquals(listOf("q"), plan.keptResidents)
        assertEquals(listOf("r"), UnitDeletion.apply(listOf(a, b), a, UnitDeletionChoice(residents = true)).residents)
    }

    @Test
    fun `alayksikot sailyvat - suora asukas, joka on myos alayksikossa, ei poistu`() {
        val t = Group("t", "T", listOf("s", "u"), kind = GroupKind.UNIT)
        val c = Group("c", "C", listOf("s"), kind = GroupKind.UNIT, parentId = "t")
        val result = UnitDeletion.apply(listOf(t, c), t, UnitDeletionChoice(subUnits = false, residents = true))
        assertEquals(listOf("u"), result.residents)
        assertEquals("", result.groups.single { it.id == "c" }.parentId)
    }

    @Test
    fun `silmukka - sailyva alayksikko ei tule omaksi yla-yksikokseen`() {
        val x = Group("x", "X", kind = GroupKind.UNIT, parentId = "y")
        val y = Group("y", "Y", kind = GroupKind.UNIT, parentId = "x")
        val result = UnitDeletion.apply(listOf(x, y), x, UnitDeletionChoice(subUnits = false))
        assertEquals("", result.groups.single { it.id == "y" }.parentId)
    }
}
