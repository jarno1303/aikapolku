package fi.aikapolku.app.week

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R
import fi.aikapolku.app.cards.CardArt
import fi.aikapolku.app.cards.CardPhoto
import fi.aikapolku.app.data.ActivitySpec
import fi.aikapolku.app.data.ActivityView
import fi.aikapolku.app.data.ClientDay
import fi.aikapolku.app.data.ClientViewPrefs
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.MealSpec
import fi.aikapolku.app.data.NoteKind
import fi.aikapolku.app.data.RoundSpec
import fi.aikapolku.app.data.RoundTarget
import fi.aikapolku.app.data.ProfileScope
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.data.SubUnitSpec
import fi.aikapolku.app.data.TimelineMode
import fi.aikapolku.app.data.UnitSetup
import fi.aikapolku.app.data.UnitSpec
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.ui.AppColors
import fi.aikapolku.app.ui.BackOverride
import fi.aikapolku.app.ui.PrimaryButton
import fi.aikapolku.app.ui.SecondaryButton
import fi.aikapolku.app.ui.SegmentedChoice
import java.time.LocalDate
import java.util.UUID

/** Asukas ohjatussa aloituksessa: uusi (nimi) tai olemassa oleva profiili; [key] = tunnus tai "new:n". */
private data class WizardResident(val key: String, val name: String, val unitIndex: Int)

/** Asukkaan tuki: kuinka pitkälle hän näkee ja mitä toiminnan aikana (Y5). */
private data class WizardSupport(val timeline: TimelineMode = TimelineMode.FULL, val activity: ActivityView = ActivityView.CARD)

/**
 * Kohdejoukko (30.11.2026): alayksikkö ([subUnit] = indeksi) tai valitut asukkaat ([name], [members]
 * avaimina). Kohdat kuten yksikön ruokailut; tarkempi voittaa.
 */
private data class WizardRound(
    val subUnit: Int = -1,
    val name: String = "",
    val members: Set<String> = emptySet(),
    val items: List<MealSpec> = emptyList()
) {
    val selected: Boolean get() = subUnit < 0
}

private data class WizardActivity(
    val name: String,
    val photo: String,
    val sessions: List<fi.aikapolku.app.data.ActivitySession> = (1..5).map { fi.aikapolku.app.data.ActivitySession(it, "09:00", "14:00") },
    val members: Set<String> = emptySet()
)

/**
 * Ohjattu aloitus (V4, Y8): yksikkö ja alayksiköt → asukkaat → yhteiset ruokailut → päivän
 * toiminnat → tuen taso → esikatselu asukkaana. Kerran tehtävä; hienosäätö myöhemmin
 * Yksiköt ja ryhmät -näkymässä.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnitWizard(onDone: (List<String>) -> Unit, onCancel: () -> Unit, quick: Boolean = false) {
    val context = LocalContext.current
    val app = context.applicationContext
    val existing = remember { ProfileStore.list(app) }
    fun cardName(id: String) = CardArt.templates.firstOrNull { it.id == id }?.let { context.getString(it.nameRes) } ?: id

    var step by remember { mutableIntStateOf(0) }
    var unitName by remember { mutableStateOf("") }
    var subUnits by remember { mutableStateOf(listOf<String>()) }
    var residents by remember { mutableStateOf(listOf<WizardResident>()) }
    var newCount by remember { mutableIntStateOf(0) }
    var bulkUnit by remember { mutableStateOf<Int?>(null) }
    var meals by remember {
        mutableStateOf(UnitSetup.defaultMeals(::cardName) + if (quick)
            listOf(MealSpec("morning_meeting", cardName("morning_meeting"), "08:30", null, days = (1..5).toSet()))
            else emptyList())
    }
    var activities by remember { mutableStateOf(listOf<WizardActivity>()) }
    var rounds by remember { mutableStateOf(listOf<WizardRound>()) }
    var support by remember { mutableStateOf(mapOf<String, WizardSupport>()) }
    // Yhteiset perusasetukset ja perusrutiinit kaikille kerralla (toisto pois käyttöönotosta).
    var common by remember { mutableStateOf(fi.aikapolku.app.data.CommonSettings()) }
    var routines by remember { mutableStateOf(listOf<fi.aikapolku.app.data.RoutineSpec>()) }
    val steps = if (quick) 4 else 8

    fun back() { if (step == 0) onCancel() else step-- }
    BackOverride(::back)
    BackHandler(onBack = ::back)

    // Asukas, jonka alayksikköä ei ole (poistettu tai nimetön), kuuluu suoraan yksikköön.
    fun inSubUnit(r: WizardResident) = r.unitIndex in subUnits.indices && subUnits[r.unitIndex].isNotBlank()
    fun spec(): UnitSpec = UnitSpec(
        name = unitName,
        subUnits = subUnits.mapIndexed { i, n -> SubUnitSpec(n, residents.filter { it.unitIndex == i }.map { it.key }) },
        members = residents.filterNot(::inSubUnit).map { it.key },
        meals = meals,
        activities = activities.map { ActivitySpec(it.name, it.photo, it.sessions, it.members) },
        rounds = rounds.map { r ->
            RoundSpec(if (r.selected) RoundTarget.Selected(r.name, r.members) else RoundTarget.SubUnit(r.subUnit), r.items)
        }
    )
    // Pikavalinnat "kuka": kaikki ja alayksiköittäin.
    val residentGroups: List<Pair<String, Set<String>>> = subUnits.indices.filter { subUnits[it].isNotBlank() }
        .map { i -> subUnits[i] to residents.filter { it.unitIndex == i }.map { it.key }.toSet() }
        .filter { it.second.isNotEmpty() }

    if (quick) Text(stringResource(R.string.quick_setup_info), fontSize = 14.sp, color = AppColors.Muted)
    Text(stringResource(R.string.wizard_step, step + 1, steps), fontSize = 14.sp, color = AppColors.Muted)
    val titles = listOf(
        R.string.wizard_unit_title, R.string.wizard_residents_title, R.string.wizard_meals_title,
        R.string.wizard_activities_title, R.string.wizard_support_title, R.string.wizard_common_title,
        R.string.wizard_routines_title, R.string.wizard_preview_title
    )
    Text(stringResource(titles[step]), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.Ink, modifier = Modifier.semantics { heading() })

    bulkUnit?.let { ui ->
        var input by remember(ui) { mutableStateOf("") }
        val names = input.split('\n', ',', ';').map { it.trim() }.filter { it.isNotBlank() }
        val valid = names.isNotEmpty() && names.size <= 50 && names.all { it.length <= 30 }
        fi.aikapolku.app.ui.AdaptiveAlertDialog(
            onDismissRequest = { bulkUnit = null },
            title = { Text(stringResource(R.string.quick_bulk_residents)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.quick_bulk_info))
                    OutlinedTextField(value = input, onValueChange = { input = it.take(1600) },
                        minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.wizard_residents_title)) })
                    Text(stringResource(R.string.planner_n_residents, names.size))
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    residents = residents + names.map { WizardResident("new:" + newCount++, it, ui) }
                    bulkUnit = null
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { bulkUnit = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    when (step) {
        // 1. Yksikkö ja alayksiköt.
        0 -> {
            Text(stringResource(R.string.wizard_unit_info), fontSize = 15.sp, color = AppColors.Muted)
            OutlinedTextField(
                value = unitName, onValueChange = { unitName = it.take(40) },
                label = { Text(stringResource(R.string.wizard_unit_name)) },
                placeholder = { Text(stringResource(R.string.wizard_unit_name_hint)) },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.wizard_sub_units), fontWeight = FontWeight.SemiBold)
            subUnits.forEachIndexed { i, n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = n, onValueChange = { v -> subUnits = subUnits.toMutableList().also { it[i] = v.take(30) } },
                        singleLine = true, modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.wizard_sub_unit_hint)) }
                    )
                    TextButton(onClick = {
                        subUnits = subUnits.filterIndexed { j, _ -> j != i }
                        // Asukkaat siirtyvät yksikköön (ei alayksikköä).
                        residents = residents.map { r -> if (r.unitIndex == i) r.copy(unitIndex = -1) else if (r.unitIndex > i) r.copy(unitIndex = r.unitIndex - 1) else r }
                        rounds = rounds.filterNot { it.subUnit == i }.map { if (it.subUnit > i) it.copy(subUnit = it.subUnit - 1) else it }
                    }) { Text(stringResource(R.string.wizard_remove)) }
                }
            }
            SecondaryButton(stringResource(R.string.wizard_add_sub_unit), { subUnits = subUnits + "" }, modifier = Modifier.fillMaxWidth())
        }

        // 2. Asukkaat alayksiköittäin.
        1 -> {
            Text(stringResource(R.string.wizard_residents_info), fontSize = 15.sp, color = AppColors.Muted)
            if (quick) Text(stringResource(R.string.quick_residents_optional), fontSize = 14.sp, color = AppColors.Muted)
            val unitsShown = subUnits.indices.filter { subUnits[it].isNotBlank() } +
                (if (subUnits.none { it.isNotBlank() } || residents.any { !inSubUnit(it) }) listOf(-1) else emptyList())
            unitsShown.forEach { ui ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (ui >= 0) subUnits[ui] else unitName.ifBlank { stringResource(R.string.unit_kind_unit) }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        residents.filter { if (ui >= 0) it.unitIndex == ui else !inSubUnit(it) }.forEach { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (r.key.startsWith("new:")) {
                                    OutlinedTextField(
                                        value = r.name,
                                        onValueChange = { v -> residents = residents.map { if (it.key == r.key) it.copy(name = v.take(30)) else it } },
                                        singleLine = true, modifier = Modifier.weight(1f),
                                        placeholder = { Text(stringResource(R.string.profile_name_label)) }
                                    )
                                } else {
                                    Text(r.name, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                }
                                TextButton(onClick = {
                                    residents = residents.filterNot { it.key == r.key }
                                    activities = activities.map { a -> a.copy(members = a.members - r.key) }
                                    rounds = rounds.map { x -> x.copy(members = x.members - r.key) }
                                    support = support - r.key
                                }) { Text(stringResource(R.string.wizard_remove)) }
                            }
                        }
                        SecondaryButton(stringResource(R.string.wizard_add_resident), {
                            residents = residents + WizardResident("new:${newCount++}", "", ui)
                        }, modifier = Modifier.fillMaxWidth())
                        if (quick) SecondaryButton(stringResource(R.string.quick_bulk_residents), {
                            bulkUnit = ui
                        }, modifier = Modifier.fillMaxWidth())
                        val free = existing.filter { p -> residents.none { it.key == p.id } }
                        if (free.isNotEmpty()) {
                            Text(stringResource(R.string.wizard_existing), fontSize = 13.sp, color = AppColors.Muted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                free.forEach { p ->
                                    FilterChip(selected = false, onClick = { residents = residents + WizardResident(p.id, p.name, ui) },
                                        label = { Text(p.name.ifBlank { stringResource(R.string.profile_unnamed) }) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Yhteiset kohdat kohdejoukoittain: koko yksikkö, alayksiköt ja valitut asukkaat (tarkempi voittaa).
        2 -> {
            Text(stringResource(R.string.wizard_meals_info), fontSize = 15.sp, color = AppColors.Muted)
            // Muistutus yhteisistä kohdista: sama kaikille kohdille, valinnainen.
            val remind = meals.firstOrNull { it.notifyBefore != null }?.notifyBefore
            fun setRemind(v: Int?) {
                meals = meals.map { it.copy(notifyBefore = v) }
                rounds = rounds.map { r -> r.copy(items = r.items.map { it.copy(notifyBefore = v) }) }
            }
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.wizard_meal_reminder), fontSize = 16.sp)
                    Text(stringResource(R.string.wizard_meal_reminder_info), fontSize = 13.sp, color = AppColors.Muted)
                }
                Switch(checked = remind != null, onCheckedChange = { on -> setRemind(if (on) 10 else null) })
            }
            if (remind != null) {
                SegmentedChoice(
                    options = listOf(0, 5, 10, 15).map { if (it == 0) stringResource(R.string.wizard_at_start) else stringResource(R.string.wizard_min_before, it) },
                    selected = listOf(0, 5, 10, 15).indexOf(remind).coerceAtLeast(0),
                    onSelect = { i -> setRemind(listOf(0, 5, 10, 15)[i]) }
                )
            }
            // Koko yksikkö.
            RoundCard(stringResource(R.string.wizard_round_unit, unitName.ifBlank { stringResource(R.string.unit_kind_unit) })) {
                meals.forEachIndexed { i, meal ->
                    // Valmiit ruokailut kytketään pois, itse lisätyt (oma kuva) voi poistaa.
                    ItemEditor(
                        meal,
                        onChange = { m -> meals = meals.toMutableList().also { it[i] = m } },
                        onRemove = if (meal.photo.isNotBlank()) ({ meals = meals.filterIndexed { j, _ -> j != i } }) else null
                    )
                }
                AddItemButton { item -> meals = meals + item.copy(notifyBefore = remind) }
            }
            // Alayksiköt ja valitut asukkaat.
            rounds.forEachIndexed { ri, round ->
                // Nimettömän alayksikön joukko odottaa piilossa (nimi voi palata); rakennuksessa se ohitetaan.
                if (!round.selected && subUnits.getOrElse(round.subUnit) { "" }.isBlank()) return@forEachIndexed
                fun update(x: WizardRound) { rounds = rounds.toMutableList().also { it[ri] = x } }
                key(ri, round.subUnit) {
                val title = if (round.selected) stringResource(R.string.wizard_round_selected) else subUnits.getOrElse(round.subUnit) { "" }
                RoundCard(title) {
                    if (round.selected) {
                        OutlinedTextField(
                            value = round.name, onValueChange = { update(round.copy(name = it.take(30))) },
                            label = { Text(stringResource(R.string.wizard_round_name)) },
                            placeholder = { Text(stringResource(R.string.wizard_round_name_hint)) },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        MemberPicker(residents, residentGroups, round.members) { update(round.copy(members = it)) }
                        if (round.items.isNotEmpty() && (round.name.isBlank() || round.members.isEmpty())) {
                            Text(stringResource(R.string.wizard_round_needs), color = AppColors.Change, fontSize = 13.sp)
                        }
                    }
                    round.items.forEachIndexed { ii, item ->
                        ItemEditor(
                            item,
                            onChange = { m -> update(round.copy(items = round.items.toMutableList().also { it[ii] = m })) },
                            onRemove = { update(round.copy(items = round.items.filterIndexed { j, _ -> j != ii })) }
                        )
                    }
                    // Yksikön kohta eri aikaan tälle joukolle (yleisin syy omaan joukkoon).
                    val copyable = meals.filter { (it.weekday != null || it.weekend != null) && round.items.none { x -> x.cardPhoto == it.cardPhoto } }
                    if (copyable.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            copyable.forEach { m ->
                                OutlinedButton(onClick = { update(round.copy(items = round.items + m)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.wizard_item_different_time, m.name))
                                }
                            }
                        }
                    }
                    AddItemButton { item -> update(round.copy(items = round.items + item.copy(notifyBefore = remind))) }
                    TextButton(onClick = { rounds = rounds.filterIndexed { j, _ -> j != ri } }) { Text(stringResource(R.string.wizard_remove_round)) }
                }
                }
            }
            // Uusi kohdejoukko: alayksikkö, jolla ei vielä ole omia kohtia, tai valitut asukkaat.
            Text(stringResource(R.string.wizard_add_round), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.wizard_add_round_info), fontSize = 13.sp, color = AppColors.Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                subUnits.indices.filter { i -> subUnits[i].isNotBlank() && rounds.none { it.subUnit == i } }.forEach { i ->
                    OutlinedButton(onClick = { rounds = rounds + WizardRound(subUnit = i) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("+ ${subUnits[i]}")
                    }
                }
                OutlinedButton(onClick = { rounds = rounds + WizardRound() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("+ " + stringResource(R.string.wizard_round_selected))
                }
            }
        }

        // 4. Päivän toiminnat ja kuka käy missä.
        3 -> {
            Text(stringResource(R.string.wizard_activities_info), fontSize = 15.sp, color = AppColors.Muted)
            activities.forEachIndexed { i, a ->
                fun update(x: WizardActivity) { activities = activities.toMutableList().also { it[i] = x } }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = a.name, onValueChange = { update(a.copy(name = it.take(30))) }, singleLine = true,
                                modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.wizard_activity_name)) })
                            TextButton(onClick = { activities = activities.filterIndexed { j, _ -> j != i } }) { Text(stringResource(R.string.wizard_remove)) }
                        }
                        ActivitySessionsEditor(a.sessions) { update(a.copy(sessions = it)) }
                        if (a.name.isBlank()) Text(stringResource(R.string.wizard_activity_name_needed), color = AppColors.Change, fontSize = 13.sp)
                        Text(stringResource(R.string.wizard_who), fontWeight = FontWeight.SemiBold)
                        MemberPicker(residents, residentGroups, a.members) { update(a.copy(members = it)) }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.wizard_day_activity to "builtin:schoolwork", R.string.wizard_workshop to "builtin:crafts", R.string.wizard_other_activity to "builtin:schoolwork")
                    .forEach { (label, photo) ->
                        val name = stringResource(label)
                        OutlinedButton(onClick = { activities = activities + WizardActivity(if (label == R.string.wizard_other_activity) "" else name, photo) },
                            modifier = Modifier.heightIn(min = 48.dp)) { Text("+ $name") }
                    }
            }
        }

        // 5. Tuen taso: kuinka pitkälle asukas näkee ja mitä toiminnan aikana.
        4 -> {
            Text(stringResource(R.string.wizard_support_info), fontSize = 15.sp, color = AppColors.Muted)
            residents.forEach { r ->
                val s = support[r.key] ?: WizardSupport()
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(r.name.ifBlank { stringResource(R.string.profile_unnamed) }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        val modes = listOf(TimelineMode.FULL, TimelineMode.NEXT, TimelineMode.NONE)
                        SegmentedChoice(
                            options = listOf(stringResource(R.string.wizard_sees_full), stringResource(R.string.wizard_sees_next), stringResource(R.string.wizard_sees_now)),
                            selected = modes.indexOf(s.timeline),
                            onSelect = { support = support + (r.key to s.copy(timeline = modes[it])) }
                        )
                        if (activities.any { r.key in it.members }) {
                            SegmentedChoice(
                                options = listOf(stringResource(R.string.client_view_activity_card), stringResource(R.string.client_view_activity_plan)),
                                selected = if (s.activity == ActivityView.CARD) 0 else 1,
                                onSelect = { support = support + (r.key to s.copy(activity = if (it == 0) ActivityView.CARD else ActivityView.PLAN)) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Yhteiset asetukset kaikille asukkaille (poikkeukset myöhemmin asukkaan omista asetuksista).
        5 -> {
            Text(stringResource(R.string.wizard_common_info), fontSize = 15.sp, color = AppColors.Muted)
            Text(stringResource(R.string.wizard_common_time), fontWeight = FontWeight.SemiBold)
            val modes = listOf(fi.aikapolku.app.data.TimeDisplayPrefs.NUMBERS, fi.aikapolku.app.data.TimeDisplayPrefs.RING, fi.aikapolku.app.data.TimeDisplayPrefs.CALM)
            SegmentedChoice(
                options = listOf(stringResource(R.string.wizard_time_numbers), stringResource(R.string.wizard_time_ring), stringResource(R.string.wizard_time_calm)),
                selected = modes.indexOf(common.timeMode).coerceAtLeast(0),
                onSelect = { common = common.copy(timeMode = modes[it]) }
            )
            Text(stringResource(R.string.wizard_common_warn), fontWeight = FontWeight.SemiBold)
            val warns = fi.aikapolku.app.data.TimeDisplayPrefs.WARN_OPTIONS
            SegmentedChoice(
                options = warns.map { if (it == 0) stringResource(R.string.wizard_none) else stringResource(R.string.wizard_minutes, it) },
                selected = warns.indexOf(common.warnMinutes).coerceAtLeast(0),
                onSelect = { common = common.copy(warnMinutes = warns[it]) }
            )
            Text(stringResource(R.string.wizard_common_more), fontWeight = FontWeight.SemiBold)
            val mores = fi.aikapolku.app.data.MoreTime.MINUTE_OPTIONS
            SegmentedChoice(
                options = mores.map { if (it == 0) stringResource(R.string.wizard_none) else stringResource(R.string.wizard_minutes, it) },
                selected = mores.indexOf(common.moreMinutes).coerceAtLeast(0),
                onSelect = { common = common.copy(moreMinutes = mores[it]) }
            )
            Text(stringResource(R.string.helper_label), fontWeight = FontWeight.SemiBold)
            val helpers = fi.aikapolku.app.data.Helper.entries
            SegmentedChoice(
                options = helpers.map { stringResource(it.label) },
                selected = helpers.indexOf(common.helper),
                onSelect = { common = common.copy(helper = helpers[it]) }
            )
            Row(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.wizard_common_own_state), fontSize = 16.sp)
                    Text(stringResource(R.string.wizard_common_own_state_info), fontSize = 13.sp, color = AppColors.Muted)
                }
                Switch(checked = common.ownState, onCheckedChange = { common = common.copy(ownState = it) })
            }
        }

        // 7. Perusrutiinit: valmis pohja, aika, päivät ja keille; jokainen saa oman kopion.
        6 -> {
            Text(stringResource(R.string.wizard_routines_info), fontSize = 15.sp, color = AppColors.Muted)
            fi.aikapolku.app.data.RoutineTemplates.all.forEach { template ->
                val index = routines.indexOfFirst { it.template == template }
                val routine = routines.getOrNull(index)
                fun update(x: fi.aikapolku.app.data.RoutineSpec) { routines = routines.toMutableList().also { it[index] = x } }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(template.nameRes), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(stringResource(template.descriptionRes), fontSize = 13.sp, color = AppColors.Muted)
                            }
                            Switch(checked = routine != null, onCheckedChange = { on ->
                                routines = if (on) routines + fi.aikapolku.app.data.RoutineSpec(
                                    template,
                                    time = when (template.nameRes) {
                                        R.string.template_morning -> "07:30"
                                        R.string.template_evening -> "20:00"
                                        else -> "09:00"
                                    },
                                    days = (1..7).toSet(),
                                    members = residents.map { it.key }.toSet()
                                ) else routines.filterNot { it.template == template }
                            })
                        }
                        if (routine != null) {
                            OutlinedButton(onClick = { pickTime(context, routine.time) { t -> update(routine.copy(time = t)) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.wizard_routine_time, formatClock(routine.time)))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..7).forEach { d ->
                                    FilterChip(
                                        selected = d in routine.days,
                                        onClick = { update(routine.copy(days = if (d in routine.days) routine.days - d else routine.days + d)) },
                                        label = { Text(dayShort(d)) }
                                    )
                                }
                            }
                            Text(stringResource(R.string.wizard_who), fontWeight = FontWeight.SemiBold)
                            MemberPicker(residents, residentGroups, routine.members) { update(routine.copy(members = it)) }
                        }
                    }
                }
            }
        }

        // 8. Esikatselu asukkaana.
        else -> {
            Text(stringResource(R.string.wizard_preview_info), fontSize = 15.sp, color = AppColors.Muted)
            var who by remember { mutableStateOf(residents.firstOrNull()?.key) }
            var day by remember { mutableIntStateOf(1) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                residents.forEach { r ->
                    FilterChip(selected = who == r.key, onClick = { who = r.key }, label = { Text(r.name.ifBlank { stringResource(R.string.profile_unnamed) }) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d -> FilterChip(selected = day == d, onClick = { day = d }, label = { Text(dayShort(d)) }) }
            }
            val build = remember(unitName, subUnits, residents, meals, activities, rounds) { var k = 0; UnitSetup.buildWithNotes(spec()) { "preview${k++}" } }
            SetupNotes(build.notes) { key -> residents.firstOrNull { it.key == key }?.name.orEmpty() }
            val key = who
            if (key != null) {
                val groups = build.groups
                val date = LocalDate.now().let { it.plusDays(((day - it.dayOfWeek.value + 7) % 7).toLong()) }
                val view = (support[key] ?: WizardSupport()).activity
                val events = ClientDay(WeekPlan(), Units.groupsFor(groups, key), key, activityView = view).eventsFor(date)
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AppColors.TealSoft)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (events.isEmpty()) Text(stringResource(R.string.client_no_events), color = AppColors.Muted)
                        events.forEach { e ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (e.until.isNotBlank()) rangeText(e.time, e.until) else formatClock(e.time), fontSize = 15.sp, color = AppColors.Muted)
                                CardPhoto(e.cardName, e.cardPhoto, Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)), showCategory = false)
                                Text(e.cardName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    val nameMissing = (step == 0 && unitName.isBlank()) || (step == 3 && activities.any { a ->
        a.name.isBlank() || a.sessions.isEmpty() || a.sessions.any { WeekSchedule.minutesOf(it.end) <= WeekSchedule.minutesOf(it.start) }
    })
    // Uusille asukkaille tarvitaan nimi; jo lisätty asiakas kelpaa sellaisenaan.
    val residentsMissing = step == 1 && ((!quick && residents.isEmpty()) || residents.any { it.key.startsWith("new:") && it.name.isBlank() })
    // Valittujen asukkaiden joukko tarvitsee nimen ja asukkaat, jos sillä on kohtia.
    val roundMissing = step == 2 && (
        rounds.any { it.selected && it.items.isNotEmpty() && (it.name.isBlank() || it.members.isEmpty()) } ||
            (meals + rounds.flatMap { it.items }).any { (it.weekday != null || it.weekend != null) && it.days.isEmpty() }
        )
    if (residentsMissing && residents.isNotEmpty()) Text(stringResource(R.string.wizard_names_needed), color = AppColors.Change, fontSize = 13.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        SecondaryButton(stringResource(if (step == 0) R.string.cancel else R.string.wizard_back), ::back, modifier = Modifier.weight(1f))
        if (step < steps - 1) {
            PrimaryButton(stringResource(R.string.wizard_next), { step++ }, modifier = Modifier.weight(1f), enabled = !nameMissing && !residentsMissing && !roundMissing)
        } else {
            PrimaryButton(stringResource(if (quick) R.string.quick_setup_save else R.string.wizard_save), {
                // Uudet asukkaat profiileiksi, sitten ryhmät oikeilla tunnuksilla ja asukkaiden asetukset.
                val ids = residents.associate { r -> r.key to (if (r.key.startsWith("new:")) ProfileStore.add(app, r.name.trim()).id else r.key) }
                val real = spec().let { s ->
                    s.copy(
                        subUnits = s.subUnits.map { u -> u.copy(members = u.members.mapNotNull { ids[it] }) },
                        members = s.members.mapNotNull { ids[it] },
                        activities = s.activities.map { a -> a.copy(members = a.members.mapNotNull { ids[it] }.toSet()) },
                        rounds = s.rounds.map { r ->
                            val t = r.target
                            if (t is RoundTarget.Selected) r.copy(target = t.copy(members = t.members.mapNotNull { ids[it] }.toSet())) else r
                        }
                    )
                }
                val store = GroupStore(app)
                store.save(store.load() + UnitSetup.build(real) { UUID.randomUUID().toString() })
                residents.forEach { r ->
                    if (quick && !r.key.startsWith("new:")) return@forEach
                    val s = support[r.key] ?: WizardSupport()
                    val id = ids.getValue(r.key)
                    ClientViewPrefs.setTimeline(app, s.timeline, id)
                    ClientViewPrefs.setActivityView(app, s.activity, id)
                    fi.aikapolku.app.data.ResidentCopy.applyCommon(app, id, common)
                }
                // Perusrutiinit: jokaiselle valitulle oma päiväohjelma ja viikon kohdat.
                fi.aikapolku.app.data.ResidentCopy.applyRoutines(
                    app, routines.filter { it.days.isNotEmpty() }, ids
                ) { context.getString(it) }
                EventReminders.reschedule(app)
                GroupSession.changed()
                fi.aikapolku.app.profiles.ProfileSession.changed()
                // Uudet ja valitut asukkaat asukaskierrosta varten.
                onDone(residents.map { ids.getValue(it.key) })
            }, modifier = Modifier.weight(1f), enabled = !nameMissing && !residentsMissing && !roundMissing)
        }
    }
}

/** Kohdejoukon kortti otsikolla. */
@Composable
private fun RoundCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppColors.Ink, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/**
 * Yhteinen kohta: kortti, ajat arkena ja viikonloppuna sekä viikonpäivät. [onRemove] = null:
 * kohdan voi vain kytkeä pois (yksikön valmiit ruokailut).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ItemEditor(item: MealSpec, onChange: (MealSpec) -> Unit, onRemove: (() -> Unit)?, showNotify: Boolean = false) {
    val context = LocalContext.current
    val on = item.weekday != null || item.weekend != null
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardPhoto(item.name, item.cardPhoto, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)), showCategory = false)
            Text(item.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (onRemove == null) {
                Switch(checked = on, onCheckedChange = { v ->
                    onChange(if (v) item.copy(weekday = item.weekday ?: "12:00", weekend = item.weekend ?: "12:00") else item.copy(weekday = null, weekend = null))
                })
            } else {
                TextButton(onClick = onRemove) { Text(stringResource(R.string.wizard_remove)) }
            }
        }
        if (on) {
            val weekdays = item.days.any { it in UnitSetup.WEEKDAYS }
            val weekend = item.days.any { it in UnitSetup.WEEKEND }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (weekdays) OutlinedButton(onClick = { pickTime(context, item.weekday ?: "12:00") { onChange(item.copy(weekday = it)) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wizard_weekdays, item.weekday?.let(::formatClock) ?: "–"))
                }
                if (weekend) OutlinedButton(onClick = { pickTime(context, item.weekend ?: "12:00") { onChange(item.copy(weekend = it)) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wizard_weekend, item.weekend?.let(::formatClock) ?: "–"))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d ->
                    val sel = d in item.days
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val days = if (sel) item.days - d else item.days + d
                            // Päivä, jolle ei ole aikaa, saa oletusajan.
                            onChange(item.copy(
                                days = days,
                                weekday = item.weekday ?: if (d in UnitSetup.WEEKDAYS) "12:00" else null,
                                weekend = item.weekend ?: if (d in UnitSetup.WEEKEND) "12:00" else null
                            ))
                        },
                        label = { Text(dayShort(d)) }
                    )
                }
            }
            if (item.days.isEmpty()) Text(stringResource(R.string.wizard_item_no_days), color = AppColors.Change, fontSize = 13.sp)
            // Asukaskierros: kohdan oma muistutus (10 min ennen).
            if (showNotify) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.round_item_notify), fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Switch(checked = item.notifyBefore != null, onCheckedChange = { onChange(item.copy(notifyBefore = if (it) 10 else null)) })
                }
            }
        }
    }
}

/** "Lisää kohta": kortti valitaan kirjastosta (omat ja valmiit), ajat ja päivät sen jälkeen. */
@Composable
internal fun AddItemButton(profileId: String? = null, onAdd: (MealSpec) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SecondaryButton("+ " + stringResource(R.string.wizard_add_item), { open = true }, modifier = Modifier.fillMaxWidth())
    if (open) {
        QuickCardDialog(
            initialTime = "12:00",
            allowPrograms = false,
            onCard = { _, name, photo ->
                open = false
                onAdd(MealSpec(photo.removePrefix("builtin:"), name, "12:00", "12:00", photo = photo))
            },
            onProgram = { open = false },
            onDismiss = { open = false },
            showTime = false,
            profileId = profileId
        )
    }
}

/** Kuka: pikavalinnat (kaikki, alayksiköt) ja asukkaat yksitellen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberPicker(
    residents: List<WizardResident>,
    groups: List<Pair<String, Set<String>>>,
    selected: Set<String>,
    onChange: (Set<String>) -> Unit
) {
    val all = residents.map { it.key }.toSet()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = all.isNotEmpty() && selected.containsAll(all), onClick = {
            onChange(if (selected.containsAll(all)) selected - all else selected + all)
        }, label = { Text(stringResource(R.string.wizard_all_residents)) })
        groups.forEach { (name, members) ->
            val sel = selected.containsAll(members)
            FilterChip(selected = sel, onClick = { onChange(if (sel) selected - members else selected + members) },
                label = { Text(stringResource(R.string.wizard_whole_sub, name)) })
        }
    }
    residents.forEach { r ->
        val checked = r.key in selected
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Checkbox) {
                onChange(if (checked) selected - r.key else selected + r.key)
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            Text(r.name.ifBlank { stringResource(R.string.profile_unnamed) }, fontSize = 16.sp)
        }
    }
}

/** Esikatselun huomiot: mikä korvaa minkä (tieto) ja päällekkäisyydet (varoitus). */
@Composable
private fun SetupNotes(notes: List<fi.aikapolku.app.data.SetupNote>, nameOf: (String) -> String) {
    if (notes.isEmpty()) return
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.wizard_notes_title), fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            notes.sortedBy { it.kind != NoteKind.REPLACES }.forEach { n ->
                val days = daysText(n.days)
                val who = n.members.map(nameOf).filter { it.isNotBlank() }.sorted().joinToString(", ")
                val text = when (n.kind) {
                    NoteKind.REPLACES -> stringResource(R.string.wizard_note_replaces, n.group, n.card, days, n.other)
                    NoteKind.DUPLICATE -> stringResource(R.string.wizard_note_duplicate, n.card, days, n.group, n.other)
                    NoteKind.DURING_ACTIVITY -> stringResource(R.string.wizard_note_during, n.group, n.card, days, n.other)
                }
                Text(
                    text + if (who.isNotBlank()) " " + stringResource(R.string.wizard_note_members, who) else "",
                    fontSize = 14.sp,
                    color = if (n.kind == NoteKind.REPLACES) AppColors.Ink else AppColors.Change
                )
            }
        }
    }
}

/** Viikonpäivät tiiviisti: "ma–pe", "to", "ma, ke, la", "joka päivä". */
@Composable
private fun daysText(days: Set<Int>): String {
    if (days.size == 7) return stringResource(R.string.wizard_days_all)
    val sorted = days.sorted()
    val runs = mutableListOf<MutableList<Int>>()
    sorted.forEach { d -> if (runs.isNotEmpty() && runs.last().last() == d - 1) runs.last() += d else runs += mutableListOf(d) }
    return runs.joinToString(", ") { r ->
        when {
            r.size >= 3 -> dayShort(r.first()).lowercase() + "–" + dayShort(r.last()).lowercase()
            else -> r.joinToString(", ") { dayShort(it).lowercase() }
        }
    }
}

