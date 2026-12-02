package fi.aikapolku.app

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.ExceptionKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.data.WeekStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Suunnittelutila (30.11.2026) puhelimella: asukkaiden valinta puusta, viikko, kohdan tiedot,
 * toistuva poikkeus vaikutuksineen ja kohdan lisäys valituille nimettyyn joukkoon. Lopuksi
 * kuvat pysty- ja vaakatilasta kansioon AikaPolku-vaaka (skripti hakee PC:lle).
 */
@RunWith(AndroidJUnit4::class)
class SuunnittelutilaDeviceTest : UiDeviceTest() {
    private val dir = "/sdcard/Pictures/AikaPolku-vaaka"
    /** Torstain Saunavuoro viikossa (sama tunniste kaikissa asetteluissa). */
    private val saunaChip = hasTestTag("planner_item_grp:t-s:sa") and hasClickAction()

    private fun card(id: String, day: Int, time: String, name: String) =
        WeekEvent(id, day, WeekSchedule.WEEK_A, time, EventKind.CARD, cardName = name)

    private fun setUpUnit(ids: Map<String, String>) {
        val a = ids.getValue("Aino"); val e = ids.getValue("Eero"); val l = ids.getValue("Liisa")
        GroupStore(ctx).save(listOf(
            Group("t-u", "Suunnittelutesti", kind = GroupKind.UNIT,
                plan = WeekPlan((1..7).map { d -> card("pv$d", d, "17:00", "Päivällinen") })),
            Group("t-om", "Omena", members = listOf(a, e), kind = GroupKind.UNIT, parentId = "t-u"),
            Group("t-pa", "Päärynä", members = listOf(l), kind = GroupKind.UNIT, parentId = "t-u"),
            Group("t-s", "Saunavuoro", members = listOf(a, e), plan = WeekPlan(listOf(card("sa", 4, "18:00", "Saunavuoro"))))
        ))
        WeekStore(ctx, a).save(WeekPlan(listOf(card("mt", 4, "18:00", "Musiikkiterapia"))))
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(700)
        shell("mkdir -p $dir")
        shell("screencap -p $dir/s-$name.png")
    }

    @Test
    fun suunnittelutila_poikkeus_ja_lisays_valituille() {
        // Edellisen ajon kuvat pois (keskeytetty ajo jättää ne kansioon).
        shell("rm -f $dir/s-*.png")
        val ids = profiles("Aino", "Eero", "Liisa")
        setUpUnit(ids)
        launch(caregiver = true) {
            click(t(R.string.groups_title))
            click(t(R.string.planner_open))
            waitText(t(R.string.planner_units))
            // Yksikön rasti valitsee kaikki sen asukkaat.
            click("Suunnittelutesti")
            waitText(t(R.string.planner_selected_n, 3))
            shot("1-puu")
            // Kapea ruutu (puhelin pystyssä): viikko omana palanaan ja päivä kerrallaan.
            // Leveä (tabletti, vaakatila): viikko näkyy jo puun vieressä kaikkine päivineen.
            if (!shown(saunaChip)) {
                click(t(R.string.planner_show_week))
                click("To")
            }
            waitFor(saunaChip)
            waitText(t(R.string.planner_conflict_short))
            shot("2-viikko-to")
            nodes(saunaChip).onFirst().performSemanticsAction(SemanticsActions.OnClick)
            waitText(t(R.string.planner_applies, "Aino, Eero"))
            waitText(t(R.string.planner_not_for, "Liisa"))
            shot("3-tiedot")
            // Toistuva poikkeus Ainolle: vaikutus ennen tallennusta.
            click(t(R.string.planner_skip_for))
            // Ikkunan rivi (leveällä ruudulla puussa on myös Aino).
            waitFor(hasText("Aino") and hasClickAction() and hasAnyAncestor(isDialog()))
            nodes(hasText("Aino") and hasClickAction() and hasAnyAncestor(isDialog())).onFirst().performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            click(t(R.string.planner_next))
            waitFor(hasTestTag("planner_impact"))
            waitText(t(R.string.planner_impact_removed, "Aino", "To"))
            shot("4-vaikutus")
            click(t(R.string.planner_save))
        }
        val sauna = GroupStore(ctx).load().first { it.id == "t-s" }
        assertTrue(sauna.exceptions.any { it.memberId == ids.getValue("Aino") && it.kind == ExceptionKind.SKIP && it.source.isBlank() })

        // Lisäys valituille: uusi nimetty joukko (Eero ja Liisa).
        launch(caregiver = true) {
            click(t(R.string.groups_title))
            click(t(R.string.planner_open))
            waitText(t(R.string.planner_units))
            click("Eero")
            click("Liisa")
            waitText(t(R.string.planner_selected_n, 2))
            click(t(R.string.planner_add_for_selected))
            waitText(t(R.string.planner_add_title))
            type("Kerho", 0)
            click("Ti")
            shot("5-lisays")
            click(t(R.string.planner_next))
            waitFor(hasTestTag("planner_impact"))
            click(t(R.string.planner_save))
            waitText(t(R.string.planner_groups))
            waitText("Kerho")
        }
        val kerho = GroupStore(ctx).load().first { it.name == "Kerho" }
        assertEquals(GroupKind.GROUP, kerho.kind)
        assertEquals(setOf(ids.getValue("Eero"), ids.getValue("Liisa")), kerho.members.toSet())
        assertEquals(listOf(2), kerho.plan.events.map { it.day })

        // Vaakatila (puhelin vaakatasossa): puu ja viikko rinnakkain; kohdan tiedot puun paikalle.
        launch(caregiver = true, landscape = true) {
            click(t(R.string.groups_title))
            click(t(R.string.planner_open))
            waitText(t(R.string.planner_units))
            click("Suunnittelutesti")
            waitText(t(R.string.planner_selected_n, 3))
            waitFor(saunaChip)
            shot("6-vaaka")
            // Semanttinen napautus: ei vaadi vieritystä sisäkkäisissä vierityksissä (aiempi ajo jumittui).
            nodes(saunaChip).onFirst().performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            // Ainolla toistuva poikkeus: sauna koskee enää Eeroa.
            waitText(t(R.string.planner_applies, "Eero"))
            shot("7-vaaka-tiedot")
        }
    }
}
