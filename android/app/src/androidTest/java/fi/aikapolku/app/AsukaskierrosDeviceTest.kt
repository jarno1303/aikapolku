package fi.aikapolku.app

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import fi.aikapolku.app.data.ChangeReveal
import fi.aikapolku.app.data.ChangeStore
import fi.aikapolku.app.data.Decider
import fi.aikapolku.app.data.PhotoPreference
import fi.aikapolku.app.data.ProfileScope
import fi.aikapolku.app.data.ResidentInfo
import fi.aikapolku.app.data.ResidentInfoStore
import fi.aikapolku.app.data.ResidentRound
import fi.aikapolku.app.data.TimeDisplayPrefs
import fi.aikapolku.app.data.TimelineMode
import fi.aikapolku.app.data.WeekStore
import fi.aikapolku.app.week.ResidentRoundSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Asukaskierros ja Oikeudet ja päätökset (B6) puhelimella (30.11.2026). Äänitys, kamera ja
 * ilmoituksen todellinen saapuminen testataan käsin.
 */
@RunWith(AndroidJUnit4::class)
class AsukaskierrosDeviceTest : UiDeviceTest() {

    @Test
    fun asukaskierros_alusta_loppuun() {
        val ids = profiles("Aino", "Eero")
        val aino = ids.getValue("Aino")
        val eero = ids.getValue("Eero")
        val next = t(R.string.wizard_next)
        val addItem = "+ " + t(R.string.wizard_add_item)
        val card = t(R.string.card_brush_teeth)
        val note = "Testimuistiinpano kovat äänet ruokasalissa " + "x".repeat(200)

        launch(caregiver = true) {
            // Avaus asetuksista: Asukkaan omat asiat → Asukaskierros.
            click(t(R.string.home_settings))
            click(t(R.string.resident_section_title))
            waitText(t(R.string.resident_round_not_started))
            click(t(R.string.resident_round_open))

            // 1. Omat menot.
            waitText(t(R.string.round_q_own))
            click(addItem)
            click(card)
            click(next)
            assertTrue("oma kohta", WeekStore(ctx, aino).load().events.any { it.cardName == card && it.day == 1 && it.time == "12:00" })

            // 2. Kuvat ja äänet.
            waitText(t(R.string.round_q_media))
            click(t(R.string.round_photos_own))
            waitText(t(R.string.round_photos_own_info))
            click(next)
            assertEquals(PhotoPreference.OWN, ResidentInfoStore(ctx, aino).load().photos)

            // 3. Mieluisat asiat.
            waitText(t(R.string.round_q_favorites))
            click(addItem)
            click(card)
            waitText(card)
            click(next)
            assertEquals(listOf(card), ResidentInfoStore(ctx, aino).load().favorites.map { it.name })

            // 4. Mikä kuormittaa: ehdotukset ja vahvistus, vapaa teksti enintään 150 merkkiä.
            waitText(t(R.string.round_q_stress))
            click(t(R.string.stress_too_much))
            waitText(t(R.string.round_suggestions_title))
            waitText(t(R.string.sug_timeline_next))
            // Vahvistamatta mitään ei muutu.
            assertEquals(TimelineMode.FULL.key, prefs(ProfileScope.RUN_PREFS, aino).getString("client_timeline", TimelineMode.FULL.key))
            type(note)
            click(t(R.string.round_apply, 3))
            waitText(t(R.string.round_applied))
            assertEquals(TimelineMode.NEXT.key, prefs(ProfileScope.RUN_PREFS, aino).getString("client_timeline", null))
            assertFalse(prefs(ProfileScope.RUN_PREFS, aino).getBoolean("client_times", true))
            assertEquals(TimeDisplayPrefs.CALM, prefs(ProfileScope.TIMER_PREFS, aino).getString(TimeDisplayPrefs.KEY, null))
            click(next)
            val saved = ResidentInfoStore(ctx, aino).load()
            assertEquals(ResidentInfo.NOTE_MAX, saved.stressNote.length)
            assertTrue(saved.stressNote.startsWith("Testimuistiinpano"))

            // 5. Miten muutoksista kerrotaan.
            waitText(t(R.string.round_changes_info))
            click(t(R.string.round_reveal_evening))
            click(next)
            assertEquals(ChangeReveal.EVENING, ChangeStore(ctx, aino).lastReveal)

            // 6. Oikeudet: edustaja vaatii tarkistuksen ja muutos nimikirjaimet.
            waitText(t(R.string.rights_decider))
            click(t(R.string.rights_decider_rep))
            assertEnabled(next, false)
            click(t(R.string.rights_rep_checked))
            waitText(t(R.string.rights_initials_needed))
            assertEnabled(next, false)
            type("JL")
            click(t(R.string.rights_mark_reviewed))
            assertEnabled(next, true)
            // Kesken: tallennus ja paluu.
            click(t(R.string.round_continue_later))
            waitText(t(R.string.resident_section_title))
        }
        val paused = ResidentInfoStore(ctx, aino).load()
        assertEquals(ResidentRound.RIGHTS_STEP, paused.roundStep)
        assertEquals(Decider.REPRESENTATIVE, paused.rights.decider)
        assertTrue(paused.rights.representativeChecked)
        assertEquals("JL", paused.rights.log.first().by)

        // Etusivun muistutus jatkaa samasta kysymyksestä; Valmis päättää kierroksen.
        launch(caregiver = true) {
            waitText(t(R.string.home_round_pending, "Aino"))
            click(t(R.string.home_round_open))
            waitText(t(R.string.round_q_rights))
            click(next)
            waitText(t(R.string.round_q_summary))
            click(t(R.string.round_done))
            waitText(t(R.string.caregiver_home_title))
            // Mieluisat näkyvät korttivalinnassa ensimmäisinä.
            click(t(R.string.home_cards))
            waitText(t(R.string.favorites_title))
            click(t(R.string.cancel))
        }
        assertTrue(ResidentInfoStore(ctx, aino).load().roundDone)

        // Yläpalkin takaisin-nuoli tallentaa (Eeron kierros).
        launch(caregiver = true) {
            instrumentation.runOnMainSync { ResidentRoundSession.open(eero) }
            waitText(t(R.string.round_q_own))
            waitText("Eero", substring = true)
            click(addItem)
            click(card)
            clickDescription(t(R.string.back_a11y))
            waitText(t(R.string.caregiver_home_title))
        }
        assertTrue("takaisin tallensi", WeekStore(ctx, eero).load().events.any { it.cardName == card })
        assertTrue(ResidentInfoStore(ctx, eero).load().roundStarted)

        // Asukas ei näe ohjaajan muistiinpanoa.
        launch(caregiver = false) {
            compose.waitForIdle()
            Thread.sleep(1_000)
            assertFalse(shown(hasText("Testimuistiinpano", substring = true)))
        }
    }

    private fun prefs(base: String, id: String) = ProfileScope.prefs(ctx, base, id)
}
