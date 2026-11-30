package fi.aikapolku.app

import fi.aikapolku.app.data.Decider
import fi.aikapolku.app.data.Favorite
import fi.aikapolku.app.data.PhotoPreference
import fi.aikapolku.app.data.ProfileScope
import fi.aikapolku.app.data.ResidentInfo
import fi.aikapolku.app.data.ResidentInfoStore
import fi.aikapolku.app.data.RightsCard
import fi.aikapolku.app.data.RightsLogEntry
import fi.aikapolku.app.data.Stressor
import fi.aikapolku.app.link.ResidentPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Asukaskierroksen tiedot säilyvät tallennuksessa eivätkä siirry asukkaan puhelimeen. */
@RunWith(RobolectricTestRunner::class)
class ResidentInfoStoreTest {
    @get:org.junit.Rule
    val composeFlush = fi.aikapolku.app.ComposeStateFlush()

    @Test
    fun `tiedot sailyvat tallennusmuodossa`() {
        val info = ResidentInfo(
            stressors = setOf(Stressor.SOUNDS, Stressor.HURRY),
            stressNote = "kovat äänet ruokasalissa",
            favorites = listOf(Favorite("Musiikki", "builtin:music")),
            photos = PhotoPreference.OWN,
            roundStep = 3,
            rights = RightsCard(
                decider = Decider.REPRESENTATIVE, representativeChecked = true,
                lastReview = LocalDate.of(2026, 11, 30), reviewedBy = "JL", reviewMonths = 12,
                log = listOf(RightsLogEntry("2026-11-30T14:00", "JL", "Päättäjä: laillinen edustaja"))
            )
        )
        assertEquals(info, ResidentInfoStore.decode(ResidentInfoStore.encode(info)))
    }

    @Test
    fun `tyhja tai rikki - oletukset`() {
        assertEquals(ResidentInfo(), ResidentInfoStore.decode(null))
        assertEquals(ResidentInfo(), ResidentInfoStore.decode("{rikki"))
        assertFalse(ResidentInfo().roundStarted)
    }

    @Test
    fun `asukkaan tiedot eivat siirry asukkaan puhelimeen mutta poistuvat asukkaan mukana`() {
        assertFalse(ProfileScope.RESIDENT in ResidentPackage.BASES)
        assertTrue(ProfileScope.RESIDENT in ProfileScope.SCOPED)
    }
}
