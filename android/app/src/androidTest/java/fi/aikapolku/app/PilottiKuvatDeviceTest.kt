package fi.aikapolku.app

import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fi.aikapolku.app.data.*
import fi.aikapolku.app.planner.Planner
import fi.aikapolku.app.week.EventReminders
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Real app screenshots using fictional residents. UiDeviceTest restores preferences.
 * Explicitly selected with -e pilotti true. No device clock changes, no real resident data in images.
 */
@RunWith(AndroidJUnit4::class)
class PilottiKuvatDeviceTest : UiDeviceTest() {
    private val dir = "/sdcard/Pictures/AikaPolku-pilotti"
    private val names = listOf("Aino", "Eero", "Liisa", "Mikko", "Sari", "Oskari", "Emma", "Juhani", "Veera", "Kalle")

    // Real time: Compose idle does not guarantee that Android's window/rotation
    // animation or the system notification shade has finished.
    private val settleMs = 2_500L

    private fun appHasFocus(): Boolean {
        val focus = shell("dumpsys window").lineSequence()
            .filter { it.contains("mCurrentFocus=") }
            .toList()
        return focus.any { it.contains("${ctx.packageName}/") }
    }

    private fun settleForScreenshot() {
        shell("cmd statusbar collapse")
        val deadline = SystemClock.elapsedRealtime() + 15_000L
        while (true) {
            if (appHasFocus()) {
                compose.waitForIdle()
                Thread.sleep(settleMs)
                compose.waitForIdle()
                if (appHasFocus()) return
            }
            check(SystemClock.elapsedRealtime() < deadline) {
                "AikaPolku ei saanut näytön fokusta kuvausta varten"
            }
            Thread.sleep(300)
        }
    }

    private fun eventMatcher(text: String): SemanticsMatcher =
        hasText(text, substring = true, ignoreCase = true) or
            hasContentDescription(text, substring = true, ignoreCase = true)

    private fun visibleText(text: String): Boolean = runCatching {
        val matches = nodes(eventMatcher(text))
        matches.fetchSemanticsNodes().indices.any { index ->
            runCatching { matches[index].assertIsDisplayed(); true }.getOrDefault(false)
        }
    }.getOrDefault(false)

    // TodayRow merges its title and change summary into an accessibility
    // description. The whole day is composed in a vertically scrolling Column,
    // so target the actual row, even when it is below the viewport.
    private fun revealEvent(text: String) {
        settleForScreenshot()
        val matcher = hasContentDescription(text, substring = true, ignoreCase = true)
        waitFor(matcher, timeoutMs = 10_000L)
        val row = nodes(matcher).onFirst()
        row.performScrollTo()
        compose.waitForIdle()
        Thread.sleep(settleMs)
        row.assertIsDisplayed()
    }

    private fun shot(name: String, expectedText: String? = null) {
        settleForScreenshot()
        val path = "$dir/$name.png"
        shell("mkdir -p $dir")
        // UiAutomation executes a single command; shell operators such as && are not portable.
        // Delete the previous image so a stale file cannot satisfy the check.
        shell("rm -f $path")
        var detail = ""
        repeat(3) { attempt ->
            if (attempt > 0) settleForScreenshot()
            if (expectedText != null) {
                check(visibleText(expectedText)) {
                    "Kuvan $name odotettu sisältö ei näy: $expectedText"
                }
            }
            shell("rm -f $path")
            val capture = shell("screencap -p $path")
            val size = shell("stat -c %s $path").trim()
            val bytes = size.toLongOrNull() ?: 0L
            if (bytes > 8L && appHasFocus()) {
                android.util.Log.i("AikaPolkuPilotti", "$name: $bytes bytes")
                return
            }
            detail = "yritys ${attempt + 1}, screencap=$capture, stat=$size"
            Thread.sleep(1_000)
        }
        error("Kuvan tallennus epäonnistui: $name; $detail; ${shell("ls -ld $dir")}")
    }

    private fun card(id: String, d: Int, at: String, title: String, art: String) =
        WeekEvent(id, d, 0, at, EventKind.CARD, cardName = title, cardPhoto = "builtin:$art")

    private fun planner(ids: List<String>, all: List<Group>, monday: LocalDate): fi.aikapolku.app.planner.PlanWeek =
        Planner.week(ids, all, ids.associateWith { WeekStore(ctx, it).load() }, monday,
            personalChanges = { ChangeStore(ctx, it).load() },
            days = { ClientWeek.load(ctx, it) })

    /** Scroll to a specific text before capturing. Text fields are matched by their entered value. */
    private fun showWizardText(text: String) {
        val matcher = hasText(text, substring = false)
        waitFor(matcher)
        val node = nodes(matcher).onFirst()
        runCatching { node.performScrollTo() }
        compose.waitForIdle()
    }

    /** Exercise the real eight-step setup wizard, not just a programmatically seeded unit.
     * Save it and verify membership before preparing the separate scenario data.
     */
    private fun setupWizard(tablet: Boolean): Map<String, String> {
        val unit = "Villa Koivuranta (demo)"
        val next = t(R.string.wizard_next)
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.groups_title))
            showWizardText(t(R.string.wizard_open))
            shot("perusta-01-aloitus", t(R.string.wizard_open))
            click(t(R.string.wizard_open))
            waitText(t(R.string.wizard_unit_title))
            type(unit, 0)
            repeat(2) { click(t(R.string.wizard_add_sub_unit)) }
            type("Koivu", 1)
            type("Mänty", 2)
            showWizardText(unit)
            shot("perusta-02-yksikko", unit)
            click(next)
            waitText(t(R.string.wizard_residents_title))
            repeat(5) { click(t(R.string.wizard_add_resident), index = 0) }
            names.take(5).forEachIndexed { i, name -> type(name, i) }
            showWizardText(names.first())
            shot("perusta-03-koivu", names.first())
            repeat(5) { click(t(R.string.wizard_add_resident), index = 1) }
            names.drop(5).forEachIndexed { i, name -> type(name, i + 5) }
            showWizardText(names[5])
            shot("perusta-04-manty", names[5])
            click(next)
            waitText(t(R.string.wizard_meals_title))
            val whole = t(R.string.wizard_round_unit, unit)
            showWizardText(whole)
            shot("perusta-05-yhteiset", whole)
            click("+ Koivu")
            val different = t(R.string.wizard_item_different_time, t(R.string.card_breakfast))
            click(different)
            // Native time picker: set its hour/minute controls through Espresso.
            val original = t(R.string.wizard_weekdays, "08.00")
            val target = t(R.string.wizard_weekdays, "07.30")
            click(original, index = 1)
            androidx.test.espresso.Espresso.onView(
                androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(android.widget.TimePicker::class.java)
            ).perform(object : androidx.test.espresso.ViewAction {
                override fun getConstraints(): org.hamcrest.Matcher<android.view.View> =
                    androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom(android.widget.TimePicker::class.java)
                override fun getDescription() = "Set Koivu breakfast to 07:30"
                override fun perform(controller: androidx.test.espresso.UiController, view: android.view.View) {
                    (view as android.widget.TimePicker).apply { hour = 7; minute = 30 }
                    controller.loopMainThreadUntilIdle()
                }
            })
            androidx.test.espresso.Espresso.onView(
                androidx.test.espresso.matcher.ViewMatchers.withId(android.R.id.button1)
            ).perform(androidx.test.espresso.action.ViewActions.click())
            showWizardText(target)
            shot("perusta-06-alayksikon-ajat", target)
            click(next)
            waitText(t(R.string.wizard_activities_title))
            click("+ " + t(R.string.wizard_day_activity))
            listOf("Aino", "Eero", "Oskari", "Emma").forEach { click(it) }
            showWizardText("Aino")
            shot("perusta-07-paivatoiminta", "Aino")
            click("+ " + t(R.string.wizard_workshop))
            names.filterNot { it in listOf("Aino", "Eero", "Oskari", "Emma") }.forEach { click(it, index = 1) }
            // Show the selected participants for the second activity.
            val participant = nodes(hasText("Liisa") and hasClickAction())[1]
            participant.performScrollTo()
            shot("perusta-08-tyopaja", "Liisa")
            click(next)
            waitText(t(R.string.wizard_support_title))
            click(t(R.string.wizard_sees_now), index = 0)
            showWizardText("Aino")
            shot("perusta-09-tuki", "Aino")
            click(next)
            waitText(t(R.string.wizard_common_title))
            click(next)
            waitText(t(R.string.wizard_routines_title))
            click(next)
            waitText(t(R.string.wizard_preview_title))
            showWizardText(t(R.string.wizard_preview_title))
            shot("perusta-10-esikatselu", t(R.string.wizard_preview_title))
            click(t(R.string.wizard_save))
            waitText(t(R.string.round_offer_text))
            click(t(R.string.round_later))
        }
        val created = ProfileStore.list(ctx).filter { it.name in names }.associate { it.name to it.id }
        assertEquals(names.toSet(), created.keys)
        val groups = GroupStore(ctx).load()
        val root = groups.single { it.name == unit && it.parentId.isBlank() }
        val children = Units.children(root, groups)
        assertEquals(setOf("Koivu", "Mänty"), children.map { it.name }.toSet())
        assertEquals(names.take(5).map(created::getValue).toSet(), children.single { it.name == "Koivu" }.members.toSet())
        assertEquals(names.drop(5).map(created::getValue).toSet(), children.single { it.name == "Mänty" }.members.toSet())
        assertEquals(created.values.toSet(), Units.residents(root, groups).toSet())
        assertEquals("07:30", children.single { it.name == "Koivu" }.plan.events.single { it.cardPhoto == "builtin:breakfast" && it.day == 1 }.time)
        assertEquals("08:00", children.single { it.name == "Mänty" }.plan.events.single { it.cardPhoto == "builtin:breakfast" && it.day == 1 }.time)
        assertEquals(listOf("Aino", "Eero", "Oskari", "Emma").map(created::getValue).toSet(),
            groups.single { it.name == t(R.string.wizard_day_activity) }.members.toSet())
        assertEquals(names.filterNot { it in listOf("Aino", "Eero", "Oskari", "Emma") }.map(created::getValue).toSet(),
            groups.single { it.name == t(R.string.wizard_workshop) }.members.toSet())
        ProfileStore.switchTo(ctx, created.getValue(names.first()))
        ProfileStore.list(ctx).filter { it.name.isBlank() }.forEach { ProfileStore.delete(ctx, it.id) }
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.groups_title))
            showWizardText(unit)
            shot("perusta-11-valmis", unit)
        }
        return created
    }

    @Test fun pilotti_kuvat() {
        assumeTrue("Vain erillisessä kuva-ajossa", InstrumentationRegistry.getArguments().getString("pilotti") == "true")
        // Only this test-owned screenshot directory; avoid shell wildcard expansion.
        shell("rm -rf $dir")
        shell("mkdir -p $dir")
        val tablet = ctx.resources.configuration.smallestScreenWidthDp >= 600
        val ids = setupWizard(tablet)
        // The saved wizard unit was verified above. Replace only this isolated test fixture
        // with the richer four-week scenario used by the remaining screenshots.
        val people = names.map { ids.getValue(it) }
        // The richer scenario captures the full day, independently of the wizard's
        // demonstration of Aino's "Only now" setting.
        people.forEach { id ->
            ClientViewPrefs.setTimeline(ctx, TimelineMode.FULL, id)
            ClientViewPrefs.setActivityView(ctx, ActivityView.CARD, id)
        }
        val today = LocalDate.now()
        val monday = Planner.mondayOf(today)
        val day = today.dayOfWeek.value
        val root = Group("pilot-root", "Villa Koivuranta (demo)", kind = GroupKind.UNIT,
            plan = WeekPlan((1..7).flatMap { d -> listOf(
                card("dress-$d", d, "07:00", "Pukeutuminen", "dress"),
                card("breakfast-$d", d, "07:30", "Aamupala", "breakfast"),
                card("teeth-$d", d, "08:00", "Hampaiden pesu", "brush_teeth"),
                card("meeting-$d", d, "08:30", "Aamukokous", "morning_meeting"),
                card("lunch-$d", d, "12:15", "Lounas", "lunch_meal"),
                card("snack-$d", d, "16:15", "Välipala", "snack"),
                card("dinner-$d", d, "17:00", "Päivällinen", "dinner"),
                card("evening-$d", d, "19:30", "Iltapala", "evening_snack"),
                card("sleep-$d", d, "21:00", "Nukkumaan", "sleep")
            ) }))
        val koivu = Group("pilot-koivu", "Koivu", people.take(5), kind = GroupKind.UNIT, parentId = root.id)
        val manty = Group("pilot-manty", "Mänty", people.drop(5), kind = GroupKind.UNIT, parentId = root.id)
        val morning = listOf(people[0], people[1], people[5], people[6])
        val afternoon = people - morning.toSet()
        val days = ((1..5).toList() + day).distinct()
        val activity = Group("pilot-activity", "Päivätoiminta", morning, kind = GroupKind.ACTIVITY,
            sessions = days.map { ActivitySession(it, "09:00", "12:00") }, cardPhoto = "builtin:crafts",
            leaveCard = "Lähtö päivätoimintaan", returnCard = "Paluu kotiin")
        val workshop = Group("pilot-workshop", "Paja", afternoon, kind = GroupKind.ACTIVITY,
            sessions = days.map { ActivitySession(it, "13:00", "16:00") }, cardPhoto = "builtin:crafts",
            leaveCard = "Lähtö pajalle")
        val hobby = Group("pilot-hobby", "Musiikkiryhmä", listOf(people[0], people[6]),
            plan = WeekPlan(listOf(card("music", day, "18:00", "Musiikki", "music"))))
        val groups = listOf(root, koivu, manty, activity, workshop, hobby)
        GroupStore(ctx).save(groups)
        people.forEachIndexed { index, id ->
            WeekStore(ctx, id).save(WeekPlan((1..7).map { d ->
                card("own-$index-$d", d, "18:45", if (index == 2) "Pyykinpesu" else "Oma ulkoilu", "outdoors")
            }))
        }
        // First week covers all five demo situations; later weeks have different, isolated exceptions.
        val updates = people.associateWith { mutableListOf<EventChange>() }
        for (week in 0..3) {
            val date = today.plusWeeks(week.toLong())
            fun add(person: Int, change: EventChange) { updates.getValue(people[person]).add(change) }
            fun change(id: String, target: String, kind: ChangeType, at: String = "",
                       title: String = "", art: String = "", until: String = "") =
                EventChange("pilot-$week-$id", date, target, kind, cardName = title,
                    cardPhoto = if (art.isBlank()) "" else "builtin:$art", time = at, until = until)
            if (week == 0 || week == 2) add(0, change("cancel", "own-0-$day", ChangeType.CANCEL))
            if (week == 0 || week == 1) add(2, change("replace", "own-2-$day", ChangeType.REPLACE, title = "Lukeminen", art = "reading"))
            if (week == 0) add(1, change("end", GroupSchedule.eventId(activity.id, Units.sessionEventId(day)), ChangeType.END, until = "10:30"))
            if (week == 0) for ((key, time, title) in listOf(Triple("taxi1", "10:40", "Taksi lääkäriin"),
                Triple("doctor", "11:00", "Lääkärikäynti"), Triple("taxi2", "11:45", "Taksi kotiin"))) {
                val id = "pilot-$week-$key"
                add(1, EventChange(id, date, DayChanges.addedEventId(id), ChangeType.ADD, cardName = title,
                    cardPhoto = if (key == "doctor") "builtin:doctor" else "builtin:taxi", time = time))
            }
            if (week == 0 || week == 3) for (index in listOf(0, 6)) add(index, change("move-$index", GroupSchedule.eventId(root.id, "breakfast-$day"), ChangeType.MOVE, "06:30"))
            if (week == 0 || week == 3) GroupStore(ctx).upsertLeave(Leave("pilot-leave-$week", people[8], date.atStartOfDay(),
                date.plusDays(2).atTime(18, 0)))
        }
        updates.forEach { (id, changes) -> ChangeStore(ctx, id).save(changes) }
        EventReminders.reschedule(ctx)
        // Validate the actual data, including future weeks, before screenshots.
        for (week in 0..3) {
            val date = today.plusWeeks(week.toLong())
            val m = monday.plusWeeks(week.toLong())
            val p = planner(people, GroupStore(ctx).load(), m)
            val item = p.item(day, GroupSchedule.eventId(root.id, "breakfast-$day"))!!
            val breakfast = if (week == 0 || week == 3) "06:30" else "07:30"
            assertEquals(breakfast, item.forResident(people[0]).start)
            assertEquals(breakfast, item.forResident(people[6]).start)
            assertEquals("07:30", item.forResident(people[1]).start)
            val eero = ClientWeek.load(ctx, people[1])
            assertEquals(if (week == 0) "10:30" else "12:00", eero.spans(date).single().end)
            assertEquals(week == 0, eero.eventsFor(date).any { it.cardName == "Lääkärikäynti" })
            assertEquals(week == 0 || week == 3, ClientWeek.load(ctx, people[8]).eventsFor(date).any { it.id.startsWith(Leave.PREFIX) })
        }
        for ((key, name) in listOf("cancel" to "Aino", "doctor" to "Eero", "replace" to "Liisa",
            "move" to "Emma", "leave" to "Veera")) {
            ProfileStore.switchTo(ctx, ids.getValue(name))
            // Use the same native orientation for both roles on tablets.
            // Avoid capturing a partially rotated portrait window.
            launch(caregiver = false, landscape = tablet) {
                shot("$key-asukas", if (key == "cancel") "Oma ulkoilu" else null)
            }
            launch(caregiver = true, landscape = tablet) {
                val target = when (key) {
                    "cancel" -> t(R.string.change_summary_cancel, "Oma ulkoilu")
                    "replace" -> "Lukeminen"
                    "doctor" -> "Lääkärikäynti"
                    "move" -> t(R.string.change_time_was, "07.30")
                    "leave" -> "Lomalla"
                    else -> null
                }
                if (target != null) revealEvent(target)
                shot("$key-ohjaaja", target)
            }
        }
        ProfileStore.switchTo(ctx, people.first())
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.groups_title))
            click(t(R.string.planner_open))
            waitText(t(R.string.planner_units))
            click(root.name)
            waitText(t(R.string.planner_selected_n, 10))
            shot("yksikot-ja-asukkaat")
            if (!shown(androidx.compose.ui.test.hasContentDescription(t(R.string.planner_next_week)))) {
                click(t(R.string.planner_show_week))
            }
            waitFor(androidx.compose.ui.test.hasContentDescription(t(R.string.planner_next_week)))
            shot("viikko-1")
            repeat(3) { n ->
                clickDescription(t(R.string.planner_next_week))
                shot("viikko-${n+2}")
            }
            click(t(R.string.planner_compare_residents))
            shot("asukasvertailu")
        }

        // One actual dated planner week for each named fictional resident.
        // Unlike the recurring WeekView template, this includes dated exceptions.
        for (name in names) {
            ProfileStore.switchTo(ctx, ids.getValue(name))
            launch(caregiver = true, landscape = tablet) {
                click(t(R.string.groups_title))
                click(t(R.string.planner_open))
                waitText(t(R.string.planner_units))
                waitText(t(R.string.planner_selected_n, 0))
                click(name)
                waitText(t(R.string.planner_selected_n, 1))
                if (!shown(hasContentDescription(t(R.string.planner_next_week)))) {
                    click(t(R.string.planner_show_week))
                }
                waitFor(hasContentDescription(t(R.string.planner_next_week)))
                val heading = "$name · " + t(R.string.planner_week_title, 1, monday.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR))
                waitText(heading)
                shot("viikko-$name", heading)
            }
        }

        // Separate fictional profile for agency demonstrations, created only after the unit
        // screenshots so the unit still has exactly ten residents. PrefsSnapshot restores data.
        val demo = ProfileStore.add(ctx, "Toimijuus (demo)").id
        ProfileStore.switchTo(ctx, demo)
        DemoDay.fill(ctx, demo)
        OwnState.setEnabled(ctx, true)
        // Mock pairing metadata only for rendering the opt-in Tell caregiver button.
        // No real peer address, no message is sent. Actual transfer has its separate test.
        fi.aikapolku.app.link.ClientMessages.setEnabledForClient(ctx, true)
        check(fi.aikapolku.app.link.LinkStore(ctx).addPeer(
            fi.aikapolku.app.link.Peer("pilot-ui-only", "Ohjaajan demo (ei yhteyttä)", ByteArray(32), receiver = true)))
        MoreTime.setMinutes(ctx, 2)
        MoreTime.setCount(ctx, 1)
        ClientViewPrefs.save(ctx, ClientViewPrefs(timeline = TimelineMode.NEXT,
            showTimer = true, showFirstThen = true, showPrograms = true))
        val cards = CardStore(ctx)
        cards.saveSelection(cards.loadSelection().copy(firstName = "Hampaiden pesu",
            firstPhoto = "builtin:brush_teeth", nextName = "Musiikki", nextPhoto = "builtin:music"))
        launch(caregiver = false, landscape = tablet) {
            shot("toimijuus-oma-paiva", t(R.string.demo_program_name))
            click(t(R.string.today_start))
            waitText(t(R.string.program_start_count, 3))
            shot("toimijuus-paivaohjelma", t(R.string.program_start_count, 3))
            click(t(R.string.today_start))
            waitText(t(R.string.card_breakfast))
            shot("toimijuus-ohjelmavaihe", t(R.string.card_breakfast))
            click(t(R.string.support_break))
            shot("toimijuus-tauko", t(R.string.support_continue))
            click(t(R.string.own_state_open))
            shot("toimijuus-oma-tila", t(R.string.own_state_question_faces))
            click(t(R.string.own_state_skip))
            click(t(R.string.support_continue))
            click(t(R.string.support_help))
            click(t(R.string.support_not_understand_button))
            waitText(t(R.string.link_tell_helper, t(R.string.helper_caregiver_to)))
            shot("toimijuus-en-ymmarra", t(R.string.support_not_understand))
            click(t(R.string.support_continue))
            Thread.sleep(1_600)
            click(t(R.string.run_done_button))
            waitText(t(R.string.card_brush_teeth))
            waitReal(75_000L) {
                compose.mainClock.advanceTimeBy(500)
                visibleText(t(R.string.support_more_time))
            }
            shot("toimijuus-lisaaika", t(R.string.support_more_time))
        }
        // Clear only the demo profile's interrupted run before opening other tools.
        fi.aikapolku.app.programs.run.PrefsRunProgress(ctx).clear()
        launch(caregiver = false, landscape = tablet) {
            click(t(R.string.ensin_sitten))
            shot("toimijuus-ensin-sitten", "Hampaiden pesu")
        }
        launch(caregiver = false, landscape = tablet) {
            click(t(R.string.timer_title))
            shot("toimijuus-ajastin", t(R.string.timer_title))
        }
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.home_settings))
            click(t(R.string.support_level_title))
            val label = t(R.string.support_level_much)
            waitText(label)
            nodes(hasText(label)).onFirst().performScrollTo()
            shot("toimijuus-tuen-taso", label)
        }
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.home_settings))
            click(t(R.string.settings_messages))
            val label = t(R.string.settings_messages)
            nodes(hasText(label) and hasClickAction()).onFirst().performScrollTo()
            shot("toimijuus-viestiasetukset", label)
        }
        // Actual calendar control (not an invented mockup).
        launch(caregiver = true, landscape = tablet) {
            click(t(R.string.quick_title))
            val label = t(R.string.quick_pick_date, today.format(java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy")))
            waitText(label)
            nodes(hasText(label)).onFirst().performScrollTo()
            shot("muutos-paivamaaravalinta", label)
        }
    }
}
