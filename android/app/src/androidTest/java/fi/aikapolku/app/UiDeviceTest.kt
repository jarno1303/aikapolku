package fi.aikapolku.app

import android.content.Context
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.IdlingPolicies
import androidx.test.platform.app.InstrumentationRegistry
import fi.aikapolku.app.caregiver.RoleSession
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.week.EventReminders
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Before
import org.junit.Rule

/**
 * Yhteinen pohja puhelimessa ajettaville käyttöliittymätesteille (30.11.2026).
 * Puhelimen omat tiedot otetaan talteen ennen testiä ja palautetaan sen jälkeen ([PrefsSnapshot]),
 * joten testi alkaa tyhjästä eikä jätä jälkiä. Testi ajetaan testitilassa ohjaajana.
 */
abstract class UiDeviceTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    protected val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    protected val ctx: Context get() = instrumentation.targetContext
    protected fun t(id: Int, vararg args: Any): String = ctx.getString(id, *args)

    /**
     * Esittely (1.12.2026): tiedot jäävät laitteeseen testin jälkeen. Laitteen omat tiedot otetaan
     * talteen omaan tiedostoonsa vain ensimmäisellä kerralla ([PrefsSnapshot.ESITTELY]).
     */
    protected open val keepsData: Boolean get() = false

    @Before
    fun baseSetUp() {
        IdlingPolicies.setMasterPolicyTimeout(30, TimeUnit.SECONDS)
        IdlingPolicies.setIdlingResourceTimeout(30, TimeUnit.SECONDS)
        if (keepsData) {
            // Vain pyydettäessä: muuten (esim. "aja kaikki" Android Studiossa) laitteen tiedot jäisivät tyhjiksi.
            org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("esittely") == "true")
            // Keskeytyneen testiajon talteenotto ensin: esittelyn talteen tulevat laitteen omat tiedot.
            PrefsSnapshot.restoreLeftover(ctx)
            if (PrefsSnapshot.has(ctx, PrefsSnapshot.ESITTELY)) PrefsSnapshot.clearAll(ctx)
            else PrefsSnapshot.save(ctx, PrefsSnapshot.ESITTELY)
        } else {
            PrefsSnapshot.restoreLeftover(ctx)
            PrefsSnapshot.save(ctx)
        }
        RoleSession.load(ctx)
        RoleSession.setTestMode(ctx, true)
        // Ohjaajan näkymät näkyviin kuvakaappauksissa (asetus palautuu talteenotosta).
        fi.aikapolku.app.caregiver.PrivacyPrefs.setSecureScreens(ctx, false)
    }

    @After
    fun baseTearDown() {
        RoleSession.toClient()
        Thread.sleep(1_000)
        if (!keepsData) PrefsSnapshot.restore(ctx)
        RoleSession.load(ctx)
        EventReminders.reschedule(ctx)
    }

    /** Testin asiakkaat (nimi → tunnus); nimetön oletusprofiili pois, valituksi ensimmäinen. */
    protected fun profiles(vararg names: String): Map<String, String> {
        val ids = names.associateWith { ProfileStore.add(ctx, it).id }
        ProfileStore.list(ctx).filter { it.name.isBlank() }.forEach { ProfileStore.delete(ctx, it.id) }
        ProfileStore.switchTo(ctx, ids.getValue(names.first()))
        return ids
    }

    /** Komento puhelimen shellissä (luvat, kuvakaappaukset). */
    protected fun shell(command: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(command)
        return android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { String(it.readBytes()) }
    }

    /** Sovellus käyntiin roolissa; [block] ajetaan avoimessa näkymässä. [landscape] = vaakatila. */
    protected fun launch(caregiver: Boolean, landscape: Boolean = false, block: () -> Unit) {
        if (caregiver) RoleSession.toCaregiver() else RoleSession.toClient()
        // Näyttö päälle ja lukitusnäkymä pois (esim. pitkän odotuksen jälkeen).
        shell("input keyevent KEYCODE_WAKEUP")
        shell("wm dismiss-keyguard")
        Thread.sleep(500)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity {
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                it.requestedOrientation = if (landscape) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            compose.waitForIdle()
            Thread.sleep(800)
            try {
                block()
            } catch (e: Throwable) {
                // Kuvakaappaus virhehetkestä: skripti hakee kansion PC:lle.
                runCatching {
                    shell("mkdir -p /sdcard/Pictures/AikaPolku-vaaka")
                    shell("screencap -p /sdcard/Pictures/AikaPolku-vaaka/VIRHE-${javaClass.simpleName}-${SystemClock.uptimeMillis()}.png")
                }
                throw e
            }
        }
    }

    protected fun nodes(m: SemanticsMatcher) = compose.onAllNodes(m)
    protected fun shown(m: SemanticsMatcher) = nodes(m).fetchSemanticsNodes().isNotEmpty()

    /** Odottaa; hetkellinen "ei näkymää" (esim. aktiviteetti vasta käynnistyy) ei kaada testiä. */
    protected fun waitFor(m: SemanticsMatcher, timeoutMs: Long = 10_000L) {
        compose.waitUntil(timeoutMs) { runCatching { shown(m) }.getOrDefault(false) }
    }

    protected fun waitText(text: String, timeoutMs: Long = 10_000L, substring: Boolean = false) =
        waitFor(hasText(text, substring = substring), timeoutMs)

    protected fun clickable(text: String, index: Int = 0, substring: Boolean = false): SemanticsNodeInteraction {
        val m = hasText(text, substring = substring) and hasClickAction()
        waitFor(m)
        return nodes(m)[index]
    }

    protected fun click(text: String, index: Int = 0, substring: Boolean = false) {
        val node = clickable(text, index, substring)
        runCatching { node.performScrollTo() }
        node.performClick()
        compose.waitForIdle()
        Thread.sleep(400)
    }

    /** Viimeinen samanniminen painike (esim. listan rivi, kun yläpuolella on samanniminen valinta). */
    protected fun clickLast(text: String) {
        val m = hasText(text) and hasClickAction()
        waitFor(m)
        click(text, index = nodes(m).fetchSemanticsNodes().size - 1)
    }

    protected fun clickDescription(description: String) {
        val m = hasContentDescription(description) and hasClickAction()
        waitFor(m)
        // Näkyviin ennen napautusta (esim. vaakatilassa sivu voi olla vieritetty alas).
        runCatching { nodes(m).onFirst().performScrollTo() }
        nodes(m).onFirst().performClick()
        compose.waitForIdle()
        Thread.sleep(400)
    }

    /** Tekstikenttä järjestyksessä [index] (näkymän kentät ylhäältä alas). */
    protected fun type(value: String, index: Int = 0) {
        waitFor(hasSetTextAction())
        val node = nodes(hasSetTextAction())[index]
        runCatching { node.performScrollTo() }
        node.performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(value)) }
        compose.waitForIdle()
        Thread.sleep(300)
    }

    protected fun assertEnabled(text: String, enabled: Boolean) {
        val node = clickable(text)
        if (enabled) node.assertIsEnabled() else node.assertIsNotEnabled()
    }

    /** Odottaa todellista ehtoa (esim. taustasäikeen tallennus). */
    protected fun waitReal(timeoutMs: Long = 10_000L, condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (!condition()) {
            if (SystemClock.elapsedRealtime() > end) throw AssertionError("Odotus ylittyi (${timeoutMs / 1000} s)")
            Thread.sleep(300)
            compose.waitForIdle()
        }
    }
}
