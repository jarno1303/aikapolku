package fi.aikapolku.app

import fi.aikapolku.app.data.ChangeReveal
import fi.aikapolku.app.data.ResidentInfo
import fi.aikapolku.app.data.ResidentRound
import fi.aikapolku.app.data.RightsCard
import fi.aikapolku.app.data.RightsLogEntry
import fi.aikapolku.app.data.StressSuggestions
import fi.aikapolku.app.data.Stressor
import fi.aikapolku.app.data.SuggestedSetting
import fi.aikapolku.app.data.TimeDisplayPrefs
import fi.aikapolku.app.data.TimelineMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Asukaskierros (30.11.2026): kuormitusehdotukset ja Oikeudet ja päätökset -kortin säännöt. */
class ResidentRoundTest {
    @Test
    fun `ei kuormittavia - ei ehdotuksia`() {
        assertTrue(StressSuggestions.forStressors(emptySet()).isEmpty())
    }

    @Test
    fun `liika tieto - aikajana nyt ja seuraava, kellonajat piiloon, rauhallinen aika`() {
        val s = StressSuggestions.forStressors(setOf(Stressor.TOO_MUCH)).associate { it.setting to it.value }
        assertEquals(TimelineMode.NEXT.key, s[SuggestedSetting.TIMELINE])
        assertEquals("false", s[SuggestedSetting.SHOW_TIMES])
        assertEquals(TimeDisplayPrefs.CALM, s[SuggestedSetting.TIME_MODE])
    }

    @Test
    fun `sama asetus vain kerran - ensimmainen voittaa`() {
        val s = StressSuggestions.forStressors(setOf(Stressor.WAITING, Stressor.TOO_MUCH, Stressor.HURRY))
        assertEquals(s.size, s.map { it.setting }.distinct().size)
        // TOO_MUCH on ennen WAITING:ia: rauhallinen eikä rengas.
        assertEquals(TimeDisplayPrefs.CALM, s.single { it.setting == SuggestedSetting.TIME_MODE }.value)
        assertEquals(Stressor.TOO_MUCH, s.single { it.setting == SuggestedSetting.TIME_MODE }.from)
    }

    @Test
    fun `yllattavat muutokset - edellisena iltana ja 5 min ennakkovaroitus`() {
        val s = StressSuggestions.forStressors(setOf(Stressor.CHANGES)).associate { it.setting to it.value }
        assertEquals(ChangeReveal.EVENING.key, s[SuggestedSetting.CHANGE_REVEAL])
        assertEquals("5", s[SuggestedSetting.WARN_MIN])
    }

    @Test
    fun `tarkistus - ei koskaan tai vali kulunut`() {
        val today = LocalDate.of(2026, 11, 30)
        assertTrue(ResidentRound.reviewDue(RightsCard(), today))
        assertFalse(ResidentRound.reviewDue(RightsCard(lastReview = today.minusMonths(5), reviewMonths = 6), today))
        assertTrue(ResidentRound.reviewDue(RightsCard(lastReview = today.minusMonths(6), reviewMonths = 6), today))
        assertTrue(ResidentRound.reviewDue(RightsCard(lastReview = today.minusMonths(3), reviewMonths = 3), today))
    }

    @Test
    fun `loki - uusin ensin, enintaan 50`() {
        var card = RightsCard()
        repeat(60) { card = ResidentRound.withLog(card, RightsLogEntry("t$it", "AB", "muutos $it")) }
        assertEquals(ResidentInfo.LOG_MAX, card.log.size)
        assertEquals("t59", card.log.first().at)
    }

    @Test
    fun `vapaa teksti - rivit yhdeksi ja enintaan 150 merkkia`() {
        assertEquals("kovat äänet ruokasalissa", ResidentRound.note("  kovat\näänet   ruokasalissa "))
        assertEquals(ResidentInfo.NOTE_MAX, ResidentRound.note("x".repeat(400)).length)
    }

    @Test
    fun `lokin muutokset - vain uudet kuvaukset`() {
        val describe: (RightsCard) -> List<String> = { listOf("päättäjä " + it.decider.key, "väli " + it.reviewMonths) }
        val changes = ResidentRound.diff(RightsCard(), RightsCard(reviewMonths = 12), describe)
        assertEquals(listOf("väli 12"), changes)
    }
}
