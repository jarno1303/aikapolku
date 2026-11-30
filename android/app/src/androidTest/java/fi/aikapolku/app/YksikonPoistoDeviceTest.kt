package fi.aikapolku.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.ProfileStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Yksikön poisto puhelimella (30.11.2026): valinnat ja yhteenveto, kirjoitettu vahvistus,
 * toiseen yksikköön kuuluvan asukkaan säilyminen, jaetun toiminnan säilyminen ja tavallisen
 * ryhmän poisto.
 */
@RunWith(AndroidJUnit4::class)
class YksikonPoistoDeviceTest : UiDeviceTest() {

    @Test
    fun yksikon_poisto_valinnoin_ja_vahvistuksin() {
        // Valittuna X (säilyy): valitun asiakkaan poisto rakentaisi näkymän uudelleen kesken testin.
        val ids = profiles("X", "A1", "A2", "B1")
        val a1 = ids.getValue("A1"); val a2 = ids.getValue("A2"); val b1 = ids.getValue("B1"); val x = ids.getValue("X")
        // Poistotesti: alayksiköt A (A1, A2) ja B (B1). B1 kuuluu myös Muuhun yksikköön.
        // Kerho (A1, A2) on yksikön oma, Paja (A1, X) jaettu.
        GroupStore(ctx).save(
            listOf(
                Group("pt", "Poistotesti", kind = GroupKind.UNIT),
                Group("pt-a", "A", listOf(a1, a2), kind = GroupKind.UNIT, parentId = "pt"),
                Group("pt-b", "B", listOf(b1), kind = GroupKind.UNIT, parentId = "pt"),
                Group("muu", "Muu yksikkö", listOf(b1, x), kind = GroupKind.UNIT),
                Group("kerho", "Kerho", listOf(a1, a2), kind = GroupKind.GROUP),
                Group("paja", "Paja", listOf(a1, x), kind = GroupKind.ACTIVITY, sessions = listOf(ActivitySession(1, "09:00", "14:00"))),
                Group("tavallinen", "Tavallinen", listOf(x), kind = GroupKind.GROUP)
            )
        )

        launch(caregiver = true) {
            click(t(R.string.groups_title))
            // Yksikön rajausrivillä on samanniminen painike ennen listaa: listan rivi on toinen.
            click("Poistotesti", index = 1)
            clickDescription(t(R.string.groups_actions, "Poistotesti"))
            click(t(R.string.unit_delete))
            // Oletus: yksikkö ja 2 alayksikköä, oma ryhmä Kerho, ei asukkaita. Paja säilyy.
            waitText(t(R.string.unit_delete_summary, 3, 1, 0))
            waitText(t(R.string.unit_delete_shared, "Paja"))
            click(t(R.string.unit_delete_residents))
            waitText(t(R.string.unit_delete_residents_warning))
            // B1 kuuluu myös Muuhun yksikköön: säilyy, ei lasketa.
            waitText(t(R.string.unit_delete_summary, 3, 1, 2))
            waitText(t(R.string.unit_delete_residents_elsewhere, "B1"))
            click(t(R.string.unit_delete_continue))
            // Vahvistus: asukkaiden poisto vaatii kirjoitetun sanan.
            waitText(t(R.string.unit_delete_confirm_title))
            assertEnabled(t(R.string.unit_delete_confirm), false)
            type(t(R.string.device_erase_word))
            assertEnabled(t(R.string.unit_delete_confirm), true)
            click(t(R.string.unit_delete_confirm))
            waitReal { GroupStore(ctx).load().none { it.id == "pt" } && ProfileStore.list(ctx).none { it.id == a1 } }
            compose.waitForIdle()

            // Tavallisen ryhmän poisto kuten ennen.
            click("Tavallinen")
            clickDescription(t(R.string.groups_actions, "Tavallinen"))
            click(t(R.string.groups_delete))
            // Vahvistusikkunan painike (sama teksti kuin valikossa): odotetaan ikkunan tekstiä ensin.
            waitText(t(R.string.groups_delete_text))
            click(t(R.string.groups_delete))
            waitReal { GroupStore(ctx).load().none { it.id == "tavallinen" } }
        }

        val groups = GroupStore(ctx).load()
        val left = groups.map { it.id }.toSet()
        assertEquals(setOf("muu", "paja"), left)
        assertEquals(listOf(x), groups.single { it.id == "paja" }.members)
        assertEquals(setOf(b1, x), groups.single { it.id == "muu" }.members.toSet())
        val profiles = ProfileStore.list(ctx).map { it.id }.toSet()
        assertFalse(a1 in profiles)
        assertFalse(a2 in profiles)
        assertTrue(b1 in profiles)
        assertTrue(x in profiles)
    }
}
