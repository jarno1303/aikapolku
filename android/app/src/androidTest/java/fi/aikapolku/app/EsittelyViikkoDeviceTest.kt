package fi.aikapolku.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fi.aikapolku.app.caregiver.RoleSession
import fi.aikapolku.app.data.ActivitySession
import fi.aikapolku.app.data.ChangeReveal
import fi.aikapolku.app.data.ChangeStore
import fi.aikapolku.app.data.ChangeType
import fi.aikapolku.app.data.ClientWeek
import fi.aikapolku.app.data.DayChanges
import fi.aikapolku.app.data.EventChange
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupSchedule
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.week.EventReminders
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Esittelyviikko (1.12.2026, skripti esittely-viikko.ps1): Villa Esimerkki ja kolme asukasta,
 * yhteinen päivätoiminta ma–pe (lähtö 9.00, toiminta 15.00 asti) ja Eerolle lääkäripäivä:
 * päivätoiminta päättyy 11.30, taksi lääkäriin, lääkäri 12.00 ja taksi kotiin 13.00.
 * Tiedot jäävät laitteeseen; laitteen omat tiedot palautetaan -palauta-ajolla
 * ([EsittelyPalautusDeviceTest]). Kuvat kansioon AikaPolku-esittely (skripti hakee PC:lle).
 * Ajetaan vain, kun pyydetään (-e esittely true).
 */
@RunWith(AndroidJUnit4::class)
class EsittelyViikkoDeviceTest : UiDeviceTest() {
    override val keepsData: Boolean get() = true

    private val dir = "/sdcard/Pictures/AikaPolku-esittely"

    private fun card(id: String, day: Int, time: String, name: String, photo: String) =
        WeekEvent(id, day, WeekSchedule.WEEK_A, time, EventKind.CARD, cardName = name, cardPhoto = photo)

    /** Tänään, jos arkipäivä; muuten seuraava maanantai (päivätoiminta on ma–pe). */
    private fun demoDate(): LocalDate {
        val today = LocalDate.now()
        return when (today.dayOfWeek) {
            DayOfWeek.SATURDAY -> today.plusDays(2)
            DayOfWeek.SUNDAY -> today.plusDays(1)
            else -> today
        }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(1_200)
        shell("mkdir -p $dir")
        shell("screencap -p $dir/$name.png")
    }

    /** Kuva ei saa kaataa esittelyä: tiedot ovat jo tallessa. */
    private fun tryShot(name: String, block: () -> Unit) {
        runCatching { block() }.onFailure { android.util.Log.w("AikaPolkuEsittely", "kuva $name: ${it.message}") }
    }

    @Test
    fun esittelyviikko() {
        assumeTrue("Ajetaan vain esittelynä (-e esittely true)",
            InstrumentationRegistry.getArguments().getString("esittely") == "true")
        shell("rm -rf $dir")
        val ids = profiles("Aino", "Eero", "Liisa")
        val aino = ids.getValue("Aino"); val eero = ids.getValue("Eero"); val liisa = ids.getValue("Liisa")
        val all = listOf(aino, eero, liisa)

        // Asumisyksikkö: ateriat. Arkipäivän lounas on päivätoiminnassa, joten yksikön lounas vain la–su.
        val unitEvents = (1..7).flatMap { d ->
            listOf(
                card("aamupala-$d", d, "08:00", t(R.string.card_breakfast), "builtin:breakfast"),
                card("valipala-$d", d, "15:30", t(R.string.card_snack), "builtin:snack"),
                card("paivallinen-$d", d, "17:00", t(R.string.card_dinner), "builtin:dinner"),
                card("iltapala-$d", d, "20:30", t(R.string.card_evening_snack), "builtin:evening_snack")
            )
        } + (6..7).map { d -> card("lounas-$d", d, "12:00", t(R.string.card_lunch_meal), "builtin:lunch_meal") }
        val unit = Group("esittely-yksikko", "Villa Esimerkki", members = all, kind = GroupKind.UNIT, plan = WeekPlan(unitEvents))
        // Päivätoiminta ma–pe 9.10–15.00; lähtökortti 10 min ennen eli klo 9.00.
        val start = WeekSchedule.minutesOf("09:00") + fi.aikapolku.app.data.ClientDay.TRANSITION_LEAD_MIN
        val activity = Group(
            "esittely-pt", t(R.string.wizard_day_activity), members = all, kind = GroupKind.ACTIVITY,
            sessions = (1..5).map { ActivitySession(it, WeekSchedule.formatTime(start / 60, start % 60), "15:00") },
            cardPhoto = "builtin:crafts",
            leaveCard = t(R.string.card_leaving)
        )
        GroupStore(ctx).save(listOf(unit, activity))

        // Eeron lääkäripäivä: päivätoiminta päättyy 11.30 ja kolme kertakohtaa.
        val date = demoDate()
        val session = GroupSchedule.eventId(activity.id, Units.sessionEventId(date.dayOfWeek.value))
        fun add(id: String, time: String, name: String, photo: String) = EventChange(
            id = id, date = date, eventId = DayChanges.addedEventId(id), type = ChangeType.ADD,
            kind = EventKind.CARD, cardName = name, cardPhoto = photo, time = time,
            reveal = ChangeReveal.NOW, showOriginal = false
        )
        ChangeStore(ctx, eero).save(listOf(
            EventChange("esittely-loppu", date, session, ChangeType.END, until = "11:30",
                reason = "Lääkäriaika", reveal = ChangeReveal.NOW, showOriginal = true),
            add("esittely-taksi-1", "11:30", "Taksi lääkäriin", "builtin:taxi"),
            add("esittely-laakari", "12:00", t(R.string.card_doctor), "builtin:doctor"),
            add("esittely-taksi-2", "13:00", "Taksi kotiin", "builtin:taxi")
        ))
        EventReminders.reschedule(ctx)

        // Tarkistus: Eeron päivässä lääkäri, Ainon ja Liisan päivä ennallaan.
        val eeroDay = ClientWeek.load(ctx, eero).eventsFor(date).map { it.time to it.cardName }
        assertTrue(eeroDay.toString(), eeroDay.contains("12:00" to t(R.string.card_doctor)))
        assertTrue(ClientWeek.load(ctx, aino).eventsFor(date).none { DayChanges.isAddedId(it.id) })
        assertEquals("Eeron toiminta päättyy 11.30", "11:30", ClientWeek.load(ctx, eero).spans(date).single().end)

        // Kuvat: asukkaiden päivät (asukkaan näkymä), ohjaajan etusivu Eerolle ja suunnittelun viikko.
        val tablet = ctx.resources.configuration.smallestScreenWidthDp >= 600
        for ((name, id) in listOf("1-aino" to aino, "2-eero" to eero, "3-liisa" to liisa)) {
            ProfileStore.switchTo(ctx, id)
            tryShot(name) { launch(caregiver = false, landscape = tablet) { shot("$name-asukas") } }
        }
        ProfileStore.switchTo(ctx, eero)
        tryShot("4-eero-ohjaaja") { launch(caregiver = true, landscape = tablet) { shot("4-eero-ohjaaja") } }
        tryShot("5-viikko") {
            launch(caregiver = true, landscape = tablet) {
                click(t(R.string.groups_title))
                click(t(R.string.planner_open))
                waitText(t(R.string.planner_units))
                click("Villa Esimerkki")
                waitText(t(R.string.planner_selected_n, 3))
                shot("5-viikko")
            }
        }
        // Esittely alkaa Eeron päivästä ohjaajana; testitila (Asiakas / Ohjaaja) on päällä.
        ProfileStore.switchTo(ctx, eero)
        RoleSession.setTestMode(ctx, true)
    }
}

/** Esittelyn jälkeen laitteen omat tiedot takaisin (-e esittely palauta). */
@RunWith(AndroidJUnit4::class)
class EsittelyPalautusDeviceTest {
    @Test
    fun palauta() {
        assumeTrue("Ajetaan vain palautuksena (-e esittely palauta)",
            InstrumentationRegistry.getArguments().getString("esittely") == "palauta")
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue("Esittelyä edeltäviä tietoja ei ole tallessa", PrefsSnapshot.has(ctx, PrefsSnapshot.ESITTELY))
        PrefsSnapshot.restore(ctx, PrefsSnapshot.ESITTELY)
        RoleSession.load(ctx)
        EventReminders.reschedule(ctx)
    }
}
