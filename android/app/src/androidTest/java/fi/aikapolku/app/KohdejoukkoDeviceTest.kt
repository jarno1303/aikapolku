package fi.aikapolku.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import fi.aikapolku.app.data.ClientDay
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekPlan
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ohjattu aloitus kohdejoukoittain puhelimella (30.11.2026): Omenan oma aamupala, Saunavuoron
 * iltapala, puuttuvan nimen esto, pikavalinnat, esikatselun huomiot, tallennus ja jäsenen poisto.
 */
@RunWith(AndroidJUnit4::class)
class KohdejoukkoDeviceTest : UiDeviceTest() {

    private fun day(groups: List<fi.aikapolku.app.data.Group>, member: String, date: LocalDate) =
        ClientDay(WeekPlan(), Units.groupsFor(groups, member), member).eventsFor(date)

    @Test
    fun ohjattu_aloitus_kohdejoukoittain() {
        val ids = profiles("Aino", "Eero", "Liisa")
        val next = t(R.string.wizard_next)
        val breakfast = t(R.string.card_breakfast)
        val evening = t(R.string.card_evening_snack)

        launch(caregiver = true) {
            click(t(R.string.groups_title))
            click(t(R.string.wizard_open))
            // 1. Yksikkö ja alayksiköt.
            waitText(t(R.string.wizard_unit_title))
            type("Kohdetesti", 0)
            click(t(R.string.wizard_add_sub_unit))
            click(t(R.string.wizard_add_sub_unit))
            type("Omena", 1)
            type("Päärynä", 2)
            click(next)
            // 2. Asukkaat: olemassa olevat asiakkaat alayksiköiden korteista (0 = Omena, 1 = Päärynä).
            waitText(t(R.string.wizard_residents_title))
            click("Aino", index = 0)
            click("Eero", index = 0)
            click("Liisa", index = 1)
            click(next)
            // 3. Yhteiset kohdat: Omenan oma aamupala ja Saunavuoro.
            waitText(t(R.string.wizard_meals_title))
            click("+ Omena")
            click(t(R.string.wizard_item_different_time, breakfast))
            click("+ " + t(R.string.wizard_round_selected))
            // Omenan kortissa on oma "Iltapala eri aikaan" (0), valittujen asukkaiden kortissa toinen (1).
            click(t(R.string.wizard_item_different_time, evening), index = 1)
            waitText(t(R.string.wizard_round_needs))
            assertEnabled(next, false)
            type("Saunavuoro", 0)
            click(t(R.string.wizard_whole_sub, "Omena"))
            assertEnabled(next, true)
            click(next)
            // 4. Toiminnat: pikavalinta Koko Omena.
            waitText(t(R.string.wizard_activities_title))
            click("+ " + t(R.string.wizard_day_activity))
            click(t(R.string.wizard_whole_sub, "Omena"))
            click(next)
            waitText(t(R.string.wizard_support_title))
            click(next)
            waitText(t(R.string.wizard_common_title))
            click(next)
            waitText(t(R.string.wizard_routines_title))
            click(next)
            // 8. Esikatselu: huomiot näkyvät.
            waitText(t(R.string.wizard_preview_title))
            waitText(t(R.string.wizard_notes_title))
            waitText("Omena: $breakfast", substring = true)
            waitText("Saunavuoro: $evening", substring = true)
            click(t(R.string.wizard_save))
            // Tallennuksen jälkeen tarjotaan asukaskierrosta.
            waitText(t(R.string.round_offer_text))
            click(t(R.string.round_later))
        }

        val groups = GroupStore(ctx).load()
        val top = groups.single { it.name == "Kohdetesti" }
        val omena = groups.single { it.name == "Omena" }
        val paaryna = groups.single { it.name == "Päärynä" }
        val sauna = groups.single { it.name == "Saunavuoro" }
        // Tarkempi voittaa: aamupala siirtyi alayksiköille, yksikössä ei enää ole sitä.
        assertTrue(top.plan.events.none { it.cardPhoto == "builtin:breakfast" })
        assertEquals(7, omena.plan.events.count { it.cardPhoto == "builtin:breakfast" })
        assertEquals(7, paaryna.plan.events.count { it.cardPhoto == "builtin:breakfast" })
        assertEquals(GroupKind.GROUP, sauna.kind)
        assertTrue(sauna.overrides)
        assertEquals(setOf(ids.getValue("Aino"), ids.getValue("Eero")), sauna.members.toSet())
        assertTrue(groups.any { it.kind == GroupKind.ACTIVITY && it.members.toSet() == sauna.members.toSet() })

        // Jokaisella yksi aamupala ja yksi iltapala (ei tuplia).
        val monday = LocalDate.now().with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY))
        ids.values.forEach { id ->
            val d = day(groups, id, monday)
            assertEquals("aamupala $id", 1, d.count { it.cardPhoto == "builtin:breakfast" })
            assertEquals("iltapala $id", 1, d.count { it.cardPhoto == "builtin:evening_snack" })
        }

        // Eero pois Saunavuorosta (sama tallennus kuin Ryhmät-näkymässä): yksikön iltapala palaa.
        val store = GroupStore(ctx)
        store.upsert(sauna.copy(members = listOf(ids.getValue("Aino"))))
        val after = store.load()
        val eero = day(after, ids.getValue("Eero"), monday).filter { it.cardPhoto == "builtin:evening_snack" }
        assertEquals(1, eero.size)
        // Ryhmän kohdan tunnus on muotoa grp:<ryhmä>:<kohta>: Eeron iltapala tulee yksiköstä, Ainon Saunavuorosta.
        assertTrue(eero.single().id, !eero.single().id.contains(sauna.id))
        val aino = day(after, ids.getValue("Aino"), monday).filter { it.cardPhoto == "builtin:evening_snack" }
        assertEquals(1, aino.size)
        assertTrue(aino.single().id, aino.single().id.contains(sauna.id))
    }
}
