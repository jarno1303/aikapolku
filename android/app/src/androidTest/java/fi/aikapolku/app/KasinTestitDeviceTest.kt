package fi.aikapolku.app

import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.MealSpec
import fi.aikapolku.app.data.ProfileScope
import fi.aikapolku.app.data.RunPreferences
import fi.aikapolku.app.data.UnitSetup
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.data.WeekStore
import fi.aikapolku.app.week.EventReminders
import fi.aikapolku.app.week.ResidentRoundSession
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Aiemmin käsin testatut kohdat automaattisesti (30.11.2026):
 *  1) muistutus saapuu ilmoituksena asukkaan omasta menosta,
 *  2) asukaskierroksen äänitys tallentuu (hiljaisuus, mutta koko ketju),
 *  3) vaakatilan kuvakaappaukset ohjatusta aloituksesta, poistoikkunasta ja asukaskierroksesta
 *     (/sdcard/Pictures/AikaPolku-vaaka, skripti hakee PC:lle). Kamera testataan käsin.
 */
@RunWith(AndroidJUnit4::class)
@org.junit.FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
class KasinTestitDeviceTest : UiDeviceTest() {

    private val pkg get() = ctx.packageName

    @Test
    fun a_muistutus_saapuu_ilmoituksena() {
        val ids = profiles("Muistutustesti")
        val id = ids.getValue("Muistutustesti")
        val grant = shell("pm grant $pkg android.permission.POST_NOTIFICATIONS").trim()
        shell("appops set $pkg POST_NOTIFICATION allow")
        shell("appops set $pkg SCHEDULE_EXACT_ALARM allow")
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()

        // Oma meno 3 minuutin päähän, muistutus 1 min ennen (asukaskierroksen oma toiminto).
        val today = LocalDate.now()
        val at = LocalTime.now().plusMinutes(3).withSecond(0).withNano(0)
        // Yön yli menevää aikaa ei testata (päivä vaihtuisi).
        org.junit.Assume.assumeTrue("Aja ennen klo 23.55", at.isAfter(LocalTime.now()))
        val name = "Muistutustesti ${UUID.randomUUID().toString().take(4)}"
        val time = WeekSchedule.formatTime(at.hour, at.minute)
        val spec = MealSpec("music", name, time, time, notifyBefore = 1, days = setOf(today.dayOfWeek.value))
        val events = UnitSetup.ownEvents(listOf(spec)) { UUID.randomUUID().toString() }
            .map { it.copy(week = WeekSchedule.weekOf(WeekPlan(), today)) }
        WeekStore(ctx, id).save(WeekPlan(events))
        EventReminders.reschedule(ctx)

        // Diagnostiikka virheilmoitukseen: luvat ja ajastettu hälytys.
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val exact = android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        val next = am.nextAlarmClock?.triggerTime?.let {
            java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalTime().withNano(0)
        }
        val diag = "ilmoitukset=${nm.areNotificationsEnabled()} tarkat=$exact seuraava=$next" +
            (if (grant.isNotBlank()) " pm grant: $grant" else "")
        // Ilmoitukset estetty puhelimen asetuksista: testi ei voi ohittaa käyttäjän valintaa.
        assertTrue("AikaPolun ilmoitukset ovat pois päältä puhelimen asetuksista: Asetukset → Sovellukset → AikaPolku → Ilmoitukset ($diag)", nm.areNotificationsEnabled())
        android.util.Log.i("AikaPolkuTesti", "Muistutustesti klo $time: $diag")
        // Näyttö pysyy päällä odotuksen ajan (ei virransäästötilaa); asetus palautetaan.
        val stayOn = shell("settings get global stay_on_while_plugged_in").trim()
        shell("svc power stayon true")
        // Odotus enintään 4 min: ilmoitus kanavalla aikapolku_events_v1 kortin nimellä.
        val end = SystemClock.elapsedRealtime() + 4 * 60_000L
        var found = false
        try {
            while (!found && SystemClock.elapsedRealtime() < end) {
                found = nm.activeNotifications.any { n ->
                    n.notification.channelId == "aikapolku_events_v1" &&
                        n.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.contains(name) == true
                }
                if (!found) Thread.sleep(2_000)
            }
        } finally {
            shell("settings put global stay_on_while_plugged_in ${stayOn.ifBlank { "0" }}")
        }
        nm.cancelAll()
        assertTrue("Muistutusta ei tullut 4 minuutissa (klo $time, muistutus 1 min ennen; $diag)", found)
    }

    @Test
    fun b_asukaskierroksen_aanitys_tallentuu() {
        val ids = profiles("Äänitestti")
        val id = ids.getValue("Äänitestti")
        shell("pm grant $pkg android.permission.RECORD_AUDIO")
        launch(caregiver = true) {
            instrumentation.runOnMainSync { ResidentRoundSession.open(id, 1) }
            waitText(t(R.string.round_q_media))
            click(t(R.string.round_soon_record))
            waitText(t(R.string.round_soon_stop))
            Thread.sleep(2_500)
            click(t(R.string.round_soon_stop))
            waitText(t(R.string.oma_aani_tallennettu))
            click(t(R.string.round_soon_play))
            Thread.sleep(1_000)
            click(t(R.string.round_continue_later))
        }
        val prefs = ProfileScope.prefs(ctx, ProfileScope.RUN_PREFS, id)
        val path = prefs.getString("recording_" + RunPreferences.SOON, "").orEmpty()
        assertTrue("äänitettä ei tallennettu", path.isNotBlank())
        assertTrue("äänitetiedosto puuttuu tai on tyhjä: $path", File(path).let { it.isFile && it.length() > 0 })
        assertEquals(RunPreferences.AUDIO_RECORDED, prefs.getString("audio_" + RunPreferences.SOON, null))
    }

    // --- Vaakatilan kuvat ---

    private val dir = "/sdcard/Pictures/AikaPolku-vaaka"
    private val shots = mutableListOf<String>()

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(700)
        shell("screencap -p $dir/$name.png")
        shots += name
    }

    /** Kuva näkymän alusta ja vieritettynä loppuun (viimeinen painike). */
    private fun shotTopAndBottom(name: String, lastButton: String) {
        shot("$name-a")
        val m = hasText(lastButton) and hasClickAction()
        if (shown(m)) {
            runCatching { nodes(m).onLast().performScrollTo() }
            shot("$name-b")
        }
    }

    @Test
    fun c_vaakatilan_kuvat() {
        shell("rm -rf $dir")
        shell("mkdir -p $dir")
        val ids = profiles("Aino", "Eero", "Liisa")
        val next = t(R.string.wizard_next)
        launch(caregiver = true, landscape = true) {
            // Varmistus: ruutu on todella vaakatasossa (muuten kuvat ja tarkistukset eivät koske vaakatilaa).
            compose.waitUntil(5_000) {
                runCatching { compose.onAllNodes(isRoot()).fetchSemanticsNodes().first().size.let { it.width > it.height } }.getOrDefault(false)
            }
            // Ohjaajan rooli näkyy kerran (aloitus: oma palkki; sivuilla yläpalkissa, 30.11.2026).
            assertRoleOnce()
            click(t(R.string.groups_title))
            assertRoleOnce()
            shot("y1-ylapalkki")
            click(t(R.string.wizard_open))
            waitText(t(R.string.wizard_unit_title))
            type("Vaakatesti", 0)
            click(t(R.string.wizard_add_sub_unit))
            click(t(R.string.wizard_add_sub_unit))
            type("Omena", 1)
            type("Päärynä", 2)
            shotTopAndBottom("o1-yksikko", next)
            click(next)
            waitText(t(R.string.wizard_residents_title))
            click("Aino", index = 0)
            click("Eero", index = 0)
            click("Liisa", index = 1)
            shotTopAndBottom("o2-asukkaat", next)
            click(next)
            waitText(t(R.string.wizard_meals_title))
            click("+ Omena")
            click(t(R.string.wizard_item_different_time, t(R.string.card_breakfast)))
            click("+ " + t(R.string.wizard_round_selected))
            type("Saunavuoro", 0)
            click(t(R.string.wizard_whole_sub, "Omena"))
            shotTopAndBottom("o3-yhteiset-kohdat", next)
            listOf("o4-toiminnat", "o5-tuki", "o6-yhteiset-asetukset", "o7-rutiinit").forEach { n ->
                click(next)
                Thread.sleep(500)
                shotTopAndBottom(n, next)
            }
            click(next)
            waitText(t(R.string.wizard_preview_title))
            shotTopAndBottom("o8-esikatselu", t(R.string.wizard_save))
            click(t(R.string.wizard_save))
            waitText(t(R.string.round_offer_text))
            shot("r0-kierroksen-tarjous")
            // Vaakatilassa nimet näkyvät heti (ennen 30.11.2026 ne jäivät ikkunan alle piiloon).
            assertOnScreen(hasTestTag(fi.aikapolku.app.week.ROUND_OFFER_PICK_TAG) and hasAnyAncestor(isDialog()), "nimi")
            assertOnScreen(hasText(t(R.string.round_later)) and hasClickAction() and hasAnyAncestor(isDialog()), "Myöhemmin")
            click(t(R.string.round_later))

            // Yksikön poisto: valinnat ja vahvistus (perutaan).
            clickLast("Vaakatesti")
            clickDescription(t(R.string.groups_actions, "Vaakatesti"))
            click(t(R.string.unit_delete))
            waitText(t(R.string.unit_delete_continue))
            shot("p1-poisto-valinnat")
            assertOnScreen(hasText(t(R.string.unit_delete_continue)) and hasClickAction() and hasAnyAncestor(isDialog()), "Jatka")
            click(t(R.string.unit_delete_residents))
            shot("p2-poisto-asukkaat")
            click(t(R.string.unit_delete_continue))
            waitText(t(R.string.unit_delete_confirm_title))
            shot("p3-poisto-vahvistus")
            val confirmInDialog = hasText(t(R.string.unit_delete_confirm)) and hasClickAction() and hasAnyAncestor(isDialog())
            assertOnScreen(confirmInDialog, "Poista")
            assertOnScreen(hasText(t(R.string.unit_delete_back)) and hasClickAction() and hasAnyAncestor(isDialog()), "Takaisin")
            // Vahvistussana näppäimistön kanssa: kenttä ja painikkeet näkyvissä.
            // Kenttä vieritetään näkyviin ennen napautusta (vierityksen alaosassa).
            nodes(hasSetTextAction() and hasAnyAncestor(isDialog())).onFirst().performScrollTo().performClick()
            Thread.sleep(1_500)
            shot("p4-poisto-nappaimisto")
            assertOnScreen(confirmInDialog, "Poista näppäimistön kanssa")
            assertOnScreen(hasSetTextAction() and hasAnyAncestor(isDialog()), "vahvistussanan kenttä")
            click(t(R.string.unit_delete_back))
            click(t(R.string.cancel))

            // Asukaskierros kysymys kerrallaan.
            instrumentation.runOnMainSync { ResidentRoundSession.open(ids.getValue("Aino")) }
            waitText(t(R.string.round_q_own))
            click("+ " + t(R.string.wizard_add_item))
            click(t(R.string.card_brush_teeth))
            shotTopAndBottom("k1-omat-menot", next)
            click(next)
            waitText(t(R.string.round_q_media))
            shotTopAndBottom("k2-kuvat-aanet", next)
            click(next)
            waitText(t(R.string.round_q_favorites))
            shotTopAndBottom("k3-mieluisat", next)
            click(next)
            waitText(t(R.string.round_q_stress))
            click(t(R.string.stress_too_much))
            waitText(t(R.string.round_suggestions_title))
            shotTopAndBottom("k4-kuormitus", next)
            click(next)
            waitText(t(R.string.round_changes_info))
            shotTopAndBottom("k5-muutokset", next)
            click(next)
            waitText(t(R.string.rights_decider))
            shotTopAndBottom("k6-oikeudet", next)
            click(next)
            waitText(t(R.string.round_q_summary))
            shotTopAndBottom("k7-yhteenveto", t(R.string.round_done))
            click(t(R.string.round_done))
        }
        assertTrue(GroupStore(ctx).load().any { it.name == "Vaakatesti" && it.kind == GroupKind.UNIT })
        println("Vaakatilan kuvat (${shots.size}): ${shots.joinToString(", ")}")
        assertTrue("kuvia ei syntynyt", shots.size >= 20)
    }

    /** Ohjaajan "Asiakkaaksi" näkyy täsmälleen kerran (ei kahta palkkia, ei kadonnut). */
    private fun assertRoleOnce() {
        val m = hasText(t(R.string.role_to_client)) and hasClickAction()
        waitFor(m)
        Thread.sleep(300)
        assertEquals("Asiakkaaksi-painikkeita", 1, nodes(m).fetchSemanticsNodes().size)
        nodes(m).onFirst().assertIsDisplayed()
    }

    /**
     * Koko painike ruudun sisällä (assertIsDisplayed ei huomaa, jos ikkuna itse on osin ruudun
     * ulkopuolella). Ruudun koko: `wm size` (luonnollinen pystyasento), vaakatasossa päinvastoin.
     */
    private fun assertOnScreen(m: SemanticsMatcher, what: String) {
        waitFor(m)
        val node = nodes(m).onFirst().fetchSemanticsNode()
        val nums = Regex("(\\d+)x(\\d+)").findAll(shell("wm size")).lastOrNull()?.groupValues
            ?: error("wm size ei vastannut")
        val w = maxOf(nums[1].toInt(), nums[2].toInt())
        val h = minOf(nums[1].toInt(), nums[2].toInt())
        val p = node.positionOnScreen
        val inside = p.x >= -1f && p.y >= -1f && p.x + node.size.width <= w + 1 && p.y + node.size.height <= h + 1
        assertTrue("$what ei mahdu ruudulle: x=${p.x.toInt()} y=${p.y.toInt()} koko=${node.size} ruutu=${w}x$h", inside)
    }
}
