package fi.aikapolku.app.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.EventChange
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.data.GroupKind
import fi.aikapolku.app.data.GroupSchedule
import fi.aikapolku.app.data.Units
import fi.aikapolku.app.ui.AdaptiveAlertDialog
import fi.aikapolku.app.ui.AppColors
import fi.aikapolku.app.ui.BackOverride
import fi.aikapolku.app.ui.PrimaryButton
import fi.aikapolku.app.ui.SecondaryButton
import fi.aikapolku.app.week.GroupSession
import fi.aikapolku.app.week.pickTime
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.util.UUID

/*
 * Suunnittelutila (30.11.2026, docs/SUUNNITTELUTILA.md): puu (yksiköt, asukkaat, joukot),
 * viikko ja valitun kohdan tiedot. Leveällä ruudulla (tabletti) kolme palaa rinnakkain,
 * kapealla (puhelin) yksi kerrallaan. Palat ovat erillisiä, jotta myöhempi tietokone- tai
 * selainversio voi käyttää samoja ([PlannerStore] erottaa tallennuksen).
 */

/** Lähteen värit: taustan ja tekstin kontrasti ≥ 4.5:1; lähteet eroavat myös vaaleudeltaan. */
internal object PlannerColors {
    fun fill(kind: SourceKind): Color = when (kind) {
        SourceKind.UNIT -> Color(0xFFE2E8F0)
        SourceKind.SUB_UNIT -> Color(0xFFCCFBF1)
        SourceKind.GROUP -> Color(0xFFDBEAFE)
        SourceKind.ACTIVITY -> Color(0xFFEDE9FE)
        SourceKind.OWN -> Color(0xFFFFEDD5)
        SourceKind.LEAVE -> Color(0xFFF1F5F9)
    }
    fun ink(kind: SourceKind): Color = when (kind) {
        SourceKind.UNIT -> Color(0xFF334155)
        SourceKind.SUB_UNIT -> Color(0xFF115E59)
        SourceKind.GROUP -> Color(0xFF1E3A8A)
        SourceKind.ACTIVITY -> Color(0xFF5B21B6)
        SourceKind.OWN -> Color(0xFF9A3412)
        SourceKind.LEAVE -> Color(0xFF475569)
    }
    val Conflict = Color(0xFFB91C1C)
    val ChangedInk = Color(0xFF9A3412)
    val ChangedFill = Color(0xFFFFF1E3)
}

@Composable
internal fun sourceLabel(kind: SourceKind): String = stringResource(
    when (kind) {
        SourceKind.UNIT -> R.string.planner_src_unit
        SourceKind.SUB_UNIT -> R.string.planner_src_sub_unit
        SourceKind.GROUP -> R.string.planner_src_group
        SourceKind.ACTIVITY -> R.string.planner_src_activity
        SourceKind.OWN -> R.string.planner_src_own
        SourceKind.LEAVE -> R.string.planner_src_leave
    }
)

private fun shown(time: String): String = time.replace(':', '.')

private enum class PlannerPane { TREE, WEEK, DETAIL }

/** Tallentamaton muutos ja sen vaikutus (näytetään ennen tallennusta). */
private data class PendingChange(val title: String, val after: List<Group>, val impact: PlanImpact,
    val own: Pair<String, WeekPlan>? = null,
    val dayChanges: Map<String, List<EventChange>>? = null,
    val targeted: Set<String> = emptySet(),
    val movePreview: List<MovePreview> = emptyList())

private data class MovePreview(val id: String, val before: String?, val after: String?)
private fun movePreview(before: PlanItem, after: PlanItem?, ids: Set<String>) = ids.map { id ->
    MovePreview(id, before.residentItems[id]?.start, after?.residentItems?.get(id)?.start)
}

internal object PlannerLaunch {
    private var ids: List<String>? = null
    fun select(residents: List<String>) { ids = residents.distinct() }
    fun take(): List<String> = ids.orEmpty().also { ids = null }
}

private data class ScopeRequest(val item: PlanItem, val resident: String?)

private data class OwnEdit(val id: String, val event: fi.aikapolku.app.data.WeekEvent?)

@Composable
internal fun PlannerScreen(store: PlannerStore? = null) {
    val context = LocalContext.current
    val planner = store ?: remember(context) { AndroidPlannerStore(context) }
    var rev by remember { mutableIntStateOf(0) }
    val groupRev = GroupSession.revision
    val groups = remember(rev, groupRev) { planner.groups() }
    val residents = remember(rev, groupRev) { planner.residents() }
    val names = remember(residents) { residents.associate { it.id to it.name.ifBlank { "?" } } }
    val residentLabels = remember(residents, groups) {
        residents.associate { resident ->
            val home = groups.filter { it.kind == GroupKind.UNIT && resident.id in it.members }
                .maxByOrNull { Units.ancestors(it, groups).size }
            resident.id to (names[resident.id].orEmpty() + (home?.let { " · " + it.name } ?: ""))
        }
    }
    val initial = remember { PlannerLaunch.take() }
    var selectedIds by rememberSaveable { mutableStateOf(initial) }
    val selected = selectedIds.filter { it in names }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    val monday = Planner.mondayOf(LocalDate.now()).plusWeeks(weekOffset.toLong())
    var focusDay by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    var focusKey by rememberSaveable { mutableStateOf<String?>(null) }
    var focusResident by rememberSaveable { mutableStateOf<String?>(null) }
    var pane by rememberSaveable { mutableStateOf(if (initial.isEmpty()) PlannerPane.TREE else PlannerPane.WEEK) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingChange?>(null) }
    var ownEdit by remember { mutableStateOf<OwnEdit?>(null) }
    var scoped by remember { mutableStateOf<ScopeRequest?>(null) }
    var saveFailed by remember { mutableStateOf(false) }

    fun weekOf(ids: List<String>, gs: List<Group>, at: LocalDate = monday,
               own: Map<String, WeekPlan> = planner.ownPlans(ids),
               changes: Map<String, List<EventChange>> = planner.ownChanges(ids)): PlanWeek =
        Planner.week(ids, gs, own, at, nameOf = planner::nameOf,
            personalChanges = { changes[it].orEmpty() },
            days = { id -> planner.daySource(id, gs, own[id] ?: WeekPlan(), changes[id].orEmpty()) })

    val plan = remember(groups, selected, monday, rev, groupRev) { weekOf(selected, groups) }
    fun propose(title: String, after: List<Group>) {
        val everyone = residents.map { it.id }
        pending = PendingChange(title, after, Planner.impact(weekOf(everyone, groups), weekOf(everyone, after)))
    }

    fun proposeOwn(id: String, after: fi.aikapolku.app.data.WeekPlan, title: String) {
        val everyone = residents.map { it.id }
        val before = planner.ownPlans(everyone)
        val next = before + (id to after)
        fun view(plans: Map<String, fi.aikapolku.app.data.WeekPlan>, week: LocalDate) =
            weekOf(everyone, groups, week, plans)
        val old = before.getValue(id)
        val changed = old.events.filter { e -> after.event(e.id) != e } +
            after.events.filter { e -> old.event(e.id) != e }
        val weeks = (listOf(monday, monday.plusWeeks(1)) + changed.mapNotNull { it.scheduledDate()?.let(Planner::mondayOf) }).distinct()
        val impacts = weeks.map { Planner.impact(view(before, it), view(next, it)) }
        val affected = (impacts.flatMap { it.affected } + if (old != after) listOf(id) else emptyList()).distinct()
        pending = PendingChange(title, groups,
            PlanImpact(affected, everyone.filterNot { it in affected },
                impacts.flatMap { it.conflictsAdded }.distinct(),
                impacts.flatMap { it.conflictsRemoved }.distinct()), id to after)
    }

    scoped?.let { request ->
        val item = request.item
        val date = monday.plusDays((item.day - 1).toLong())
        val everyone = residents.map { it.id }
        val own = planner.ownPlans(everyone)
        val changes = planner.ownChanges(everyone)
        val before = weekOf(everyone, groups, monday, own, changes)
        val visible = before.item(item.day, item.key)
        val ref = GroupSchedule.parse(item.key)
        val group = ref?.let { (gid, _) -> groups.firstOrNull { it.id == gid } }
        val weeklyIds = if (group != null && ref != null)
            ScopedMoves.participants(groups, group, ref.second).filter { it in names }
            else item.residents
        val recurring = if (group != null && ref != null) group.plan.event(ref.second)?.onceDate?.isBlank() == true
            else item.residentItems.values.firstOrNull()?.event?.onceDate?.isBlank() == true
        if (visible != null) ScopedMoveDialog(visible, request.resident, date, weeklyIds, residentLabels, recurring,
            group != null, onDismiss = { scoped = null }) { ids, time, once, whole ->
            val title = context.getString(R.string.planner_scope_summary, item.name, shown(time),
                context.getString(if (once) R.string.planner_scope_once else R.string.planner_scope_weekly))
            if (once) {
                val events = ids.mapNotNull { id -> visible.residentItems[id]?.event?.let { id to it } }.toMap()
                if (events.size != ids.size) false else {
                    val effective = ids.associateWith { id ->
                        planner.daySource(id, groups, own[id] ?: WeekPlan(), changes[id].orEmpty()).withGroupChanges(changes[id].orEmpty())
                    }
                    val result = ScopedMoves.dated(changes, effective, events, date, time, planner::reveal) { UUID.randomUUID().toString() }
                    if (result == null) false else {
                        val after = weekOf(everyone, groups, monday, own, changes + result)
                        val moved = after.item(item.day, item.key)
                        if (ids.any { moved?.residentItems?.get(it)?.start != time }) false else {
                            pending = PendingChange(title, groups, Planner.impact(before, after), dayChanges = result,
                                targeted = ids, movePreview = movePreview(visible, moved, ids))
                            scoped = null
                            true
                        }
                    }
                }
            } else if (group != null && ref != null) {
                val next = ScopedMoves.weekly(groups, group.id, ref.second, ids, time, whole)
                if (next == null) false else {
                    val after = weekOf(everyone, next, monday, own, changes)
                    val moved = after.item(item.day, item.key)
                    // Do not silently hide a selected resident's card during another activity.
                    if (ids.any { it in visible.residents && it !in moved?.residents.orEmpty() }) false
                    else {
                        val impacts = listOf(Planner.impact(before, after),
                            Planner.impact(weekOf(everyone, groups, monday.plusWeeks(1), own, changes),
                                weekOf(everyone, next, monday.plusWeeks(1), own, changes)))
                        val affected = (impacts.flatMap { it.affected } + ids).distinct()
                        pending = PendingChange(title, next, PlanImpact(affected, everyone - affected.toSet(),
                            impacts.flatMap { it.conflictsAdded }.distinct(), impacts.flatMap { it.conflictsRemoved }.distinct()),
                            targeted = ids, movePreview = movePreview(visible, moved, ids))
                        scoped = null
                        true
                    }
                }
            } else {
                val rid = ids.singleOrNull()
                val current = rid?.let { own[it] }
                val raw = rid?.let { current?.event(item.key.removePrefix("own:$it:")) }
                val moved = raw?.let { WeekSchedule.retime(it, time) }
                if (rid == null || current == null || moved == null) false else {
                    proposeOwn(rid, current.copy(events = current.events.map { if (it.id == moved.id) moved else it }), title)
                    scoped = null
                    true
                }
            }
        }
    }

    ownEdit?.let { edit ->
        androidx.compose.runtime.key(edit.id, edit.event?.id) {
            val current = planner.ownPlans(listOf(edit.id)).getValue(edit.id)
            val date = monday.plusDays((focusDay - 1).toLong())
            val week = edit.event?.week ?: fi.aikapolku.app.data.WeekSchedule.weekOf(current, date)
            fi.aikapolku.app.week.WeekEventDialog(
                initial = edit.event, day = edit.event?.day ?: focusDay, week = week,
                programs = planner.programs(edit.id), profileId = edit.id, allowMoveDay = true, allowCategoryEdit = false,
                calendarDate = date, initialKind = fi.aikapolku.app.data.EventKind.CARD,
                onSave = { entries ->
                    ownEdit = null
                    proposeOwn(edit.id, current.copy(events = current.events.filterNot { it.id == edit.event?.id } + entries),
                        context.getString(R.string.planner_own_edit_title, names[edit.id].orEmpty()))
                },
                onDelete = {
                    ownEdit = null
                    proposeOwn(edit.id, current.copy(events = current.events.filterNot { it.id == edit.event?.id }),
                        context.getString(R.string.planner_own_delete_title, names[edit.id].orEmpty()))
                },
                onDismiss = { ownEdit = null }
            )
        }
    }

    pending?.let { p ->
        ImpactDialog(p, if (p.movePreview.isNotEmpty()) residentLabels else names, selected, onDismiss = { pending = null }) {
            val result = runCatching {
                when {
                    p.dayChanges != null -> planner.saveDayChanges(p.dayChanges)
                    p.own != null -> planner.saveOwnPlan(p.own.first, p.own.second)
                    else -> planner.saveGroups(p.after)
                }
            }
            if (result.isSuccess && p.targeted.isNotEmpty()) {
                // A move may target a resident from a different subunit. Keep them visible.
                selectedIds = (selectedIds + p.targeted).distinct()
            }
            pending = null
            rev++
            GroupSession.changed()
            saveFailed = result.isFailure
        }
    }
    if (saveFailed) AdaptiveAlertDialog(onDismissRequest = { saveFailed = false },
        title = { Text(stringResource(R.string.planner_scope_error)) },
        text = { Text(stringResource(R.string.planner_scope_save_failed)) },
        confirmButton = { TextButton(onClick = { saveFailed = false }) { Text(stringResource(R.string.cancel)) } })
    if (adding) {
        AddForSelectedDialog(groups, selected, names, onDismiss = { adding = false }) { title, after ->
            adding = false
            propose(title, after)
        }
    }

    val tree: @Composable (Modifier) -> Unit = { m ->
        TreePane(groups, residents, selected, m,
            onSelect = { selectedIds = it; focusKey = null; focusResident = null },
            onAdd = { adding = true },
            onShowWeek = { pane = PlannerPane.WEEK })
    }
    val week: @Composable (Modifier, Boolean) -> Unit = { m, columns ->
        WeekPane(plan, names, columns, focusDay, focusKey, weekOffset, m,
            onWeek = { weekOffset = it; focusKey = null; focusResident = null },
            onAdd = { adding = true },
            onAddOwn = { id -> ownEdit = OwnEdit(id, null) },
            onDay = { focusDay = it; focusKey = null; focusResident = null },
            onItem = { d, k, rid -> focusDay = d; focusKey = k; focusResident = rid; pane = PlannerPane.DETAIL })
    }
    val detail: @Composable (Modifier) -> Unit = { m ->
        DetailPane(plan, groups, names, focusDay, focusKey, m, onPropose = ::propose,
            focusedResident = focusResident, onScopedMove = { item -> scoped = ScopeRequest(item, focusResident ?: item.residents.singleOrNull()) },
            onEditOwn = { item ->
                val rid = item.residents.singleOrNull()
                if (rid != null && item.source.kind == SourceKind.OWN) {
                    val event = planner.ownPlans(listOf(rid))[rid]?.event(item.key.removePrefix("own:$rid:"))
                    if (event != null) ownEdit = OwnEdit(rid, event)
                }
            })
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 1100.dp) {
            // Iso tabletti / tietokone: kolme palaa rinnakkain.
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                tree(Modifier.width(220.dp).fillMaxHeight())
                week(Modifier.weight(1f).fillMaxHeight(), true)
                detail(Modifier.width(300.dp).fillMaxHeight())
            }
        } else if (maxWidth >= 600.dp) {
            // Tabletti pystyssä / puhelin vaakatasossa: viikko ja vasemmalla puu tai valitun kohdan tiedot.
            val showDetail = pane == PlannerPane.DETAIL && focusKey != null
            if (showDetail) {
                BackOverride { pane = PlannerPane.WEEK }
                androidx.activity.compose.BackHandler { pane = PlannerPane.WEEK }
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.width(260.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showDetail) {
                        TextButton(onClick = { pane = PlannerPane.WEEK }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.planner_back_to_tree))
                        }
                        detail(Modifier.fillMaxWidth().weight(1f))
                    } else tree(Modifier.fillMaxWidth().weight(1f))
                }
                week(Modifier.weight(1f).fillMaxHeight(), true)
            }
        } else {
            // Puhelin: yksi pala kerrallaan; takaisin-nuoli palaa edelliseen palaan.
            val paneBack = { pane = if (pane == PlannerPane.DETAIL) PlannerPane.WEEK else PlannerPane.TREE }
            if (pane != PlannerPane.TREE) BackOverride(paneBack)
            androidx.activity.compose.BackHandler(enabled = pane != PlannerPane.TREE, onBack = paneBack)
            when (pane) {
                PlannerPane.TREE -> tree(Modifier.fillMaxSize())
                PlannerPane.WEEK -> week(Modifier.fillMaxSize(), false)
                PlannerPane.DETAIL -> detail(Modifier.fillMaxSize())
            }
        }
    }
}

// --- Puu: yksiköt, alayksiköt, asukkaat ja joukot ---

@Composable
private fun TreePane(
    groups: List<Group>,
    residents: List<ResidentRef>,
    selected: List<String>,
    modifier: Modifier,
    onSelect: (List<String>) -> Unit,
    onAdd: () -> Unit,
    onShowWeek: () -> Unit
) {
    val byId = residents.associateBy { it.id }
    fun toggle(ids: List<String>, on: Boolean) =
        onSelect(if (on) (selected + ids).distinct() else selected - ids.toSet())
    Column(
        modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(8.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val units = groups.filter { it.kind == GroupKind.UNIT }
        val top = units.filter { u -> u.parentId.isBlank() || units.none { it.id == u.parentId } }
        val inUnits = top.flatMap { Units.residents(it, groups) }.toSet()
        if (units.isNotEmpty()) Text(stringResource(R.string.planner_units), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Muted, modifier = Modifier.padding(6.dp))
        top.forEach { UnitBlock(it, 0, groups, byId, selected, ::toggle, emptySet()) }
        val others = residents.filter { it.id !in inUnits }
        if (others.isNotEmpty()) {
            Text(stringResource(R.string.planner_other_residents), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Muted, modifier = Modifier.padding(6.dp))
            others.forEach { r -> ResidentCheck(r.name, r.id in selected, 0) { toggle(listOf(r.id), it) } }
        }
        val joukot = groups.filter { it.kind == GroupKind.GROUP }
        if (joukot.isNotEmpty()) {
            Text(stringResource(R.string.planner_groups), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Muted, modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 2.dp))
            joukot.forEach { g ->
                val members = g.members.mapNotNull { byId[it]?.name }
                val who = if (members.size <= 3) members.joinToString(", ") else stringResource(R.string.planner_n_residents, members.size)
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button) { onSelect(g.members.filter { it in byId }) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(g.name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(who.ifBlank { stringResource(R.string.planner_no_members) }, fontSize = 13.sp, color = AppColors.Muted)
                }
            }
        }
        Text(stringResource(R.string.planner_selected_n, selected.size), fontSize = 13.sp, color = AppColors.Muted, modifier = Modifier.padding(start = 6.dp, top = 10.dp))
        PrimaryButton(stringResource(R.string.planner_add_for_selected), onAdd, enabled = selected.isNotEmpty(), modifier = Modifier.testTag("planner_add"))
        SecondaryButton(stringResource(R.string.planner_show_week), onShowWeek, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth())
    }
}

/** Yksikkö, sen suorat asukkaat ja alayksiköt (sisäkkäin). Yksikön rasti valitsee kaikki sen asukkaat. */
@Composable
private fun UnitBlock(
    u: Group,
    depth: Int,
    groups: List<Group>,
    byId: Map<String, ResidentRef>,
    selected: List<String>,
    toggle: (List<String>, Boolean) -> Unit,
    seen: Set<String>
) {
    if (u.id in seen) return
    val ids = Units.residents(u, groups).filter { it in byId }
    val state = when {
        ids.isEmpty() || ids.none { it in selected } -> ToggleableState.Off
        ids.all { it in selected } -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = (depth * 12).dp)
            .triStateToggleable(state = state, enabled = ids.isNotEmpty(), role = Role.Checkbox) { toggle(ids, state != ToggleableState.On) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        TriStateCheckbox(state = state, onClick = null)
        Text(u.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp), maxLines = 2)
    }
    u.members.filter { it in byId }.forEach { id -> ResidentCheck(byId.getValue(id).name, id in selected, depth + 1) { toggle(listOf(id), it) } }
    Units.children(u, groups).filter { it.kind == GroupKind.UNIT }.forEach { UnitBlock(it, depth + 1, groups, byId, selected, toggle, seen + u.id) }
}

@Composable
private fun ResidentCheck(name: String, checked: Boolean, depth: Int, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = (depth * 12).dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(name.ifBlank { "?" }, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

// --- Viikko ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekPane(
    plan: PlanWeek,
    names: Map<String, String>,
    columns: Boolean,
    focusDay: Int,
    focusKey: String?,
    weekOffset: Int,
    modifier: Modifier,
    onWeek: (Int) -> Unit,
    onAdd: () -> Unit,
    onAddOwn: (String) -> Unit,
    onDay: (Int) -> Unit,
    onItem: (Int, String, String?) -> Unit
) {
    val dayNames = stringResource(R.string.planner_day_names).split(',')
    var compare by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Otsikko ja viikon vaihto samalla rivillä: matalalla ruudulla viikolle jää tilaa.
        val prevLabel = stringResource(R.string.planner_prev_week)
        val nextLabel = stringResource(R.string.planner_next_week)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (plan.residents.singleOrNull()?.let { names[it] }?.let { "$it · " } ?: "") +
                    stringResource(R.string.planner_week_title, plan.residents.size, plan.monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)),
                fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            IconButton(onClick = { onWeek(weekOffset - 1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = prevLabel }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = AppColors.Teal)
            }
            IconButton(onClick = { onWeek(weekOffset + 1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = nextLabel }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AppColors.Teal)
            }
        }
        if (plan.residents.isEmpty()) {
            Text(stringResource(R.string.planner_pick_residents), color = AppColors.Muted)
            return@Column
        }
        // Keep adding available directly in the week view, even on a narrow tablet.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onAdd, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                Text(stringResource(R.string.planner_add_for_selected))
            }
            TextButton(onClick = { compare = !compare }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                Text(stringResource(if (compare) R.string.planner_compare_week else R.string.planner_compare_residents))
            }
        }
        if (plan.residents.size == 1) TextButton(onClick = { onAddOwn(plan.residents.single()) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.planner_add_own))
        }
        // Selite yhdellä rivillä (vierii sivuttain), ei vie korkeutta viikolta.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.planner_time_changed), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PlannerColors.ChangedInk,
                modifier = Modifier.background(PlannerColors.ChangedFill, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp))
            listOf(SourceKind.UNIT, SourceKind.SUB_UNIT, SourceKind.GROUP, SourceKind.ACTIVITY, SourceKind.OWN, SourceKind.LEAVE).forEach { k ->
                Text(sourceLabel(k), fontSize = 12.sp, color = PlannerColors.ink(k),
                    modifier = Modifier.background(PlannerColors.fill(k), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp))
            }
        }
        if (compare || !columns) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (d in 1..7) {
                    val on = d == focusDay
                    OutlinedButton(
                        onClick = { onDay(d) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            containerColor = if (on) AppColors.Teal else Color.White, contentColor = if (on) Color.White else AppColors.Ink)
                    ) { Text(dayNames.getOrElse(d - 1) { "$d" }, fontSize = 13.sp, maxLines = 1) }
                }
            }
        }
        if (compare) BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val width = maxOf(136.dp, (maxWidth - 6.dp * (plan.residents.size - 1)) / plan.residents.size)
            Row(
                Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                plan.residents.forEach { rid ->
                    Column(Modifier.width(width).background(Color.White, RoundedCornerShape(12.dp)).padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(names[rid] ?: "?", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth().padding(4.dp))
                        TextButton(onClick = { onAddOwn(rid) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.planner_add_own), fontSize = 12.sp)
                        }
                        plan.days[focusDay].orEmpty().filter { rid in it.residents }
                            .map { it.forResident(rid) }.sortedBy { it.start }.forEach { item ->
                                ItemChip(item, plan, names, item.key == focusKey, compact = true, resident = rid) {
                                    onItem(focusDay, item.key, rid)
                                }
                            }
                    }
                }
            }
        } else if (columns) BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            // Sarake vähintään 100 dp (sanat eivät katkea); kapeammalla viikko vierii sivuttain.
            val colWidth = maxOf(140.dp, (maxWidth - 36.dp) / 7)
            val scrollX = colWidth * 7 + 36.dp > maxWidth
            Row(
                Modifier.fillMaxSize().then(if (scrollX) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (d in 1..7) {
                    Column(
                        Modifier.width(colWidth).background(Color.White, RoundedCornerShape(12.dp))
                            .then(if (d == focusDay) Modifier.border(2.dp, AppColors.Teal, RoundedCornerShape(12.dp)) else Modifier)
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val date = plan.monday.plusDays((d - 1).toLong())
                        Text(dayNames.getOrElse(d - 1) { "$d" } + " " + date.dayOfMonth + "." + date.monthValue + ".",
                            fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            plan.days[d].orEmpty().forEach { item -> ItemChip(item, plan, names, item.key == focusKey && d == focusDay, compact = true) { onItem(d, item.key, null) } }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                plan.days[focusDay].orEmpty().forEach { item -> ItemChip(item, plan, names, item.key == focusKey, compact = false) { onItem(focusDay, item.key, null) } }
            }
        }
    }
}

@Composable
private fun ItemChip(item: PlanItem, plan: PlanWeek, names: Map<String, String>, focused: Boolean, compact: Boolean, resident: String? = null, onClick: () -> Unit) {
    val conflict = plan.conflictsOf(item.day, item.key).any { resident == null || it.residentId == resident }
    val who = if (item.allSelected || resident != null) item.coverage
        else item.coverage + " · " + item.residents.joinToString(", ") { names[it] ?: "?" }
    val relevant = item.residentItems.filterKeys { resident == null || it == resident }
    val changed = relevant.values.any { it.timeChange != null }
    val showPeople = resident == null && (changed || item.timesDiffer)
    val time = shown(item.start) + if (item.end.isNotBlank()) "–" + shown(item.end) else ""
    val conflictText = stringResource(R.string.planner_conflict_short)
    Column(
        Modifier.fillMaxWidth()
            .testTag("planner_item_${item.key}")
            .semantics { if (conflict) stateDescription = conflictText }
            .background(if (changed) PlannerColors.ChangedFill else PlannerColors.fill(item.source.kind), RoundedCornerShape(10.dp))
            .border(
                BorderStroke(if (conflict || focused || changed) 2.dp else 1.dp, if (conflict) PlannerColors.Conflict else if (focused) AppColors.Teal else if (changed) PlannerColors.ChangedInk else Color.Transparent),
                RoundedCornerShape(10.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 5.dp)
    ) {
        if (changed) Text(stringResource(R.string.planner_time_changed), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlannerColors.ChangedInk)
        if (!showPeople && !changed) Text(time, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PlannerColors.ink(item.source.kind))
        Text(item.name, fontSize = if (compact) 14.sp else 16.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Ink, lineHeight = if (compact) 17.sp else 20.sp)
        if (showPeople) {
            // Group people who share the same effective time and change history.
            val rows = relevant.entries.groupBy { (_, r) -> Triple(r.start, r.end, r.timeChange) }
                .entries.sortedBy { it.key.first }
            rows.forEach { (key, people) ->
                val (start, end, change) = key
                val at = shown(start) + if (end.isNotBlank()) "–" + shown(end) else ""
                Text(if (change != null) shown(change.previousStart) + " → " + at else at,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = if (change != null) PlannerColors.ChangedInk else AppColors.Ink)
                Text(people.joinToString(", ") { names[it.key] ?: "?" },
                    fontSize = 12.sp, color = AppColors.Ink)
                if (change != null) Text(stringResource(if (change.kind == TimeChangeKind.DATED)
                    R.string.planner_time_changed_date else R.string.planner_time_changed_recurring),
                    fontSize = 11.sp, color = PlannerColors.ChangedInk)
            }
        } else if (changed) {
            val change = relevant.values.firstNotNullOfOrNull { it.timeChange }
            if (change != null) {
                Text(shown(change.previousStart) + " → " + time, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PlannerColors.ChangedInk)
                Text(stringResource(if (change.kind == TimeChangeKind.DATED) R.string.planner_time_changed_date else R.string.planner_time_changed_recurring),
                    fontSize = 11.sp, color = PlannerColors.ChangedInk)
            }
        }
        Text(sourceLabel(item.source.kind) + " · " + if (showPeople) item.coverage else who, fontSize = 11.sp, color = PlannerColors.ink(item.source.kind), maxLines = if (compact) 5 else 3, overflow = TextOverflow.Ellipsis)
        val date = relevant.values.firstOrNull()?.event?.scheduledDate()
        if (date != null) Text(stringResource(R.string.task_once), fontSize = 11.sp, color = PlannerColors.ink(item.source.kind))
        if (conflict) Text(conflictText, fontSize = if (compact) 11.sp else 12.sp, color = PlannerColors.Conflict, fontWeight = FontWeight.Bold)
    }
}

// --- Valitun kohdan tiedot ja toiminnot ---

@Composable
private fun DetailPane(
    plan: PlanWeek,
    groups: List<Group>,
    names: Map<String, String>,
    day: Int,
    key: String?,
    modifier: Modifier,
    onPropose: (String, List<Group>) -> Unit,
    onEditOwn: (PlanItem) -> Unit,
    focusedResident: String?,
    onScopedMove: (PlanItem) -> Unit
) {
    val context = LocalContext.current
    val item = key?.let { plan.item(day, it) }?.let { if (focusedResident != null) it.forResident(focusedResident) else it }
    val dayNames = stringResource(R.string.planner_day_names).split(',')
    var skipping by rememberSaveable(key) { mutableStateOf(false) }
    var editingMembers by rememberSaveable(key) { mutableStateOf(false) }
    var editingActivity by rememberSaveable(key) { mutableStateOf(false) }
    Column(
        modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(14.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (item == null) {
            Text(stringResource(R.string.planner_pick_item), color = AppColors.Muted)
            return@Column
        }
        Text(stringResource(R.string.planner_selected_item), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Muted)
        Text(item.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        val time = shown(item.start) + if (item.end.isNotBlank()) "–" + shown(item.end) else ""
        Text("${dayNames.getOrElse(day - 1) { "" }} $time", fontSize = 15.sp)
        if (item.source.kind == SourceKind.OWN) {
            val event = item.residentItems.values.firstOrNull()?.event
            val date = event?.scheduledDate()
            Text(if (date != null) stringResource(R.string.task_once) + " · " +
                date.format(java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy"))
                else stringResource(if (event?.everyWeek == true) R.string.task_weekly else R.string.task_original_repeat),
                fontSize = 13.sp, color = AppColors.Muted)
        }
        val sourceName = item.source.name
        Text(stringResource(R.string.planner_from, sourceLabel(item.source.kind) + if (sourceName.isNotBlank()) " $sourceName" else ""), fontSize = 15.sp)
        Text(stringResource(R.string.planner_applies, item.residents.joinToString(", ") { names[it] ?: "?" }), fontSize = 15.sp)
        val notFor = plan.residents.filter { it !in item.residents }
        if (notFor.isNotEmpty()) Text(stringResource(R.string.planner_not_for, notFor.joinToString(", ") { names[it] ?: "?" }), fontSize = 15.sp, color = AppColors.Muted)
        if (item.residents.size > 1 || item.residentItems.values.any { it.timeChange != null }) {
            Text(stringResource(R.string.planner_scope_resident_times), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            item.residents.forEach { id ->
                val row = item.residentItems[id]
                if (row != null) {
                    val change = row.timeChange
                    val at = shown(row.start) + if (row.end.isNotBlank()) "–" + shown(row.end) else ""
                    Text((names[id] ?: "?") + " · " + (if (change != null) shown(change.previousStart) + " → " else "") + at,
                        fontSize = 15.sp, fontWeight = if (change != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (change != null) PlannerColors.ChangedInk else AppColors.Ink)
                    if (change != null) Text(stringResource(if (change.kind == TimeChangeKind.DATED)
                        R.string.planner_time_changed_date else R.string.planner_time_changed_recurring),
                        fontSize = 12.sp, color = PlannerColors.ChangedInk)
                }
            }
        }
        if (item.timesDiffer) Text(stringResource(R.string.planner_times_differ), fontSize = 13.sp, color = AppColors.Muted)
        plan.conflictsOf(day, item.key).forEach { c ->
            val other = plan.item(day, if (c.first == item.key) c.second else c.first)
            Text(
                stringResource(R.string.planner_conflict_line, names[c.residentId] ?: "?", other?.name.orEmpty(), shown(other?.start.orEmpty())),
                fontSize = 14.sp, color = Color(0xFF991B1B),
                modifier = Modifier.fillMaxWidth().background(Color(0xFFFEF2F2), RoundedCornerShape(10.dp)).padding(10.dp)
            )
        }
        val ref = GroupSchedule.parse(item.key)
        val group = ref?.let { (gid, _) -> groups.firstOrNull { it.id == gid } }
        val editable = ref != null && group != null && group.kind != GroupKind.ACTIVITY && group.plan.event(ref.second) != null
        val session = if (group?.kind == GroupKind.ACTIVITY && ref != null &&
            Units.isSessionEvent(ref.second)) group.sessions.filter { it.day == day }.singleOrNull() else null
        if (item.source.kind == SourceKind.OWN) {
            SecondaryButton(stringResource(R.string.planner_change_time), { onScopedMove(item) }, modifier = Modifier.fillMaxWidth())
            if (item.residentItems.values.none { fi.aikapolku.app.data.DayChanges.isAddedId(it.event.id) })
                SecondaryButton(stringResource(R.string.week_edit_title), { onEditOwn(item) }, modifier = Modifier.fillMaxWidth())
        } else if (session != null && group != null) {
            SecondaryButton(stringResource(R.string.planner_scope_whole_activity), {
                editingActivity = true
            }, modifier = Modifier.fillMaxWidth())
            if (editingActivity) {
                var start by rememberSaveable(key, day) { mutableStateOf(session.start) }
                var end by rememberSaveable(key, day) { mutableStateOf(session.end) }
                val after = remember(groups, group.id, day, start, end) {
                    Planner.changeActivityTime(groups, group.id, day, start, end)
                }
                AdaptiveAlertDialog(
                    onDismissRequest = { editingActivity = false },
                    title = { Text(stringResource(R.string.planner_scope_whole_activity)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.planner_activity_edit_explain))
                            OutlinedButton(onClick = { pickTime(context, start) { start = it } }) {
                                Text(stringResource(R.string.planner_activity_start, shown(start)))
                            }
                            OutlinedButton(onClick = { pickTime(context, end) { end = it } }) {
                                Text(stringResource(R.string.planner_activity_end, shown(end)))
                            }
                            if (after == null) Text(stringResource(R.string.planner_activity_invalid), color = PlannerColors.Conflict)
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = after != null && (start != session.start || end != session.end), onClick = {
                            editingActivity = false
                            after?.let { onPropose(context.getString(R.string.planner_title_move, item.name, shown(start) + "–" + shown(end)), it) }
                        }) { Text(stringResource(R.string.planner_next)) }
                    },
                    dismissButton = { TextButton(onClick = { editingActivity = false }) { Text(stringResource(R.string.cancel)) } }
                )
            }
        } else if (editable && ref != null && group != null) {
            val (gid, eid) = ref
            SecondaryButton(stringResource(R.string.planner_change_time), { onScopedMove(item) }, modifier = Modifier.fillMaxWidth())
            SecondaryButton(stringResource(R.string.planner_skip_for), { skipping = true }, modifier = Modifier.fillMaxWidth(), enabled = item.residents.isNotEmpty())
            if (group.kind == GroupKind.GROUP) {
                SecondaryButton(stringResource(R.string.planner_edit_members), { editingMembers = true }, modifier = Modifier.fillMaxWidth())
            }
            if (skipping) {
                PickResidentsDialog(
                    title = stringResource(R.string.planner_skip_title, item.name),
                    options = item.residents, names = names, initial = emptyList(),
                    onDismiss = { skipping = false }
                ) { picked ->
                    skipping = false
                    if (picked.isNotEmpty()) {
                        val after = picked.fold(groups) { acc, rid -> Planner.skipForResident(acc, gid, eid, rid) }
                        onPropose(context.getString(R.string.planner_title_skip, item.name, picked.joinToString(", ") { names[it] ?: "?" }), after)
                    }
                }
            }
            if (editingMembers) {
                PickResidentsDialog(
                    title = stringResource(R.string.planner_members_title, group.name),
                    options = names.keys.toList(), names = names, initial = group.members,
                    onDismiss = { editingMembers = false }
                ) { picked ->
                    editingMembers = false
                    // Viimeinen jäsen pois: joukko poistetaan (vaikutus näkyy ennen tallennusta).
                    if (picked.isEmpty()) onPropose(context.getString(R.string.planner_title_delete_group, group.name), Planner.deleteGroup(groups, gid))
                    else onPropose(context.getString(R.string.planner_title_members, group.name), Planner.setMembers(groups, gid, picked))
                }
            }
        } else {
            Text(
                stringResource(when (item.source.kind) {
                    SourceKind.OWN -> R.string.planner_own_hint
                    SourceKind.LEAVE -> R.string.planner_leave_hint
                    else -> R.string.planner_activity_hint
                }),
                fontSize = 13.sp, color = AppColors.Muted
            )
        }
        // Näin asukas näkee päivän (ensimmäinen asukas, jolla kohta on).
        (focusedResident ?: item.residents.firstOrNull())?.let { rid ->
            HorizontalDivider()
            Text(stringResource(R.string.planner_preview, names[rid] ?: "?"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Muted)
            plan.days[day].orEmpty().filter { rid in it.residents }.map { it.forResident(rid) }.sortedBy { it.start }.forEach { i ->
                Text("${shown(i.start)}  ${i.name}", fontSize = 14.sp, fontWeight = if (i.key == item.key) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun PickResidentsDialog(
    title: String,
    options: List<String>,
    names: Map<String, String>,
    initial: List<String>,
    onDismiss: () -> Unit,
    onDone: (List<String>) -> Unit
) {
    var picked by remember { mutableStateOf(initial) }
    AdaptiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { id ->
                    ResidentCheck(names[id] ?: "?", id in picked, 0) { on -> picked = if (on) picked + id else picked - id }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(picked) }) { Text(stringResource(R.string.planner_next)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Lisää valituille: aina nimettyyn joukkoon; samoilla jäsenillä oleva joukko ehdotetaan ensin. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddForSelectedDialog(
    groups: List<Group>,
    selected: List<String>,
    names: Map<String, String>,
    onDismiss: () -> Unit,
    onPropose: (String, List<Group>) -> Unit
) {
    val context = LocalContext.current
    val existing = remember(groups, selected) { Planner.groupWithMembers(groups, selected) }
    var name by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("18:00") }
    var days by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var useExisting by rememberSaveable { mutableStateOf(existing != null) }
    var groupName by rememberSaveable { mutableStateOf("") }
    val dayNames = stringResource(R.string.planner_day_names).split(',')
    val ready = name.isNotBlank() && days.isNotEmpty()
    AdaptiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.planner_add_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.planner_add_for, selected.joinToString(", ") { names[it] ?: "?" }), fontSize = 14.sp)
                OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                    label = { Text(stringResource(R.string.planner_item_name)) }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { pickTime(context, time) { time = it } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.planner_time, shown(time)))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in 1..7) {
                        val on = d in days
                        OutlinedButton(
                            onClick = { days = if (on) days - d else days + d },
                            modifier = Modifier.heightIn(min = 44.dp),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                containerColor = if (on) AppColors.Teal else Color.White, contentColor = if (on) Color.White else AppColors.Ink)
                        ) { Text(dayNames.getOrElse(d - 1) { "$d" }) }
                    }
                }
                Text(stringResource(R.string.planner_group_choice), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (existing != null) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.RadioButton) { useExisting = true }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = useExisting, onClick = null)
                        Text(stringResource(R.string.planner_use_existing, existing.name), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.RadioButton) { useExisting = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !useExisting || existing == null, onClick = null)
                    Text(stringResource(R.string.planner_new_group), modifier = Modifier.padding(start = 6.dp))
                }
                if (!useExisting || existing == null) {
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it.take(40) }, singleLine = true,
                        label = { Text(stringResource(R.string.planner_group_name)) },
                        placeholder = { Text(name.ifBlank { stringResource(R.string.planner_group_name_hint) }) },
                        modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ready, onClick = {
                val targetId = if (useExisting && existing != null) existing.id else ""
                val (after, _) = Planner.addForSelected(
                    groups, selected, NewItem(name.trim(), "", time, days.toSet()), targetId, groupName.ifBlank { name }, { UUID.randomUUID().toString() }
                )
                onPropose(context.getString(R.string.planner_title_add, name.trim()), after)
            }) { Text(stringResource(R.string.planner_next)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Vaikutus ennen tallennusta: ketä koskee, ketä ei, päällekkäisyydet. */
@Composable
private fun ImpactDialog(p: PendingChange, names: Map<String, String>, selected: List<String>, onDismiss: () -> Unit, onSave: () -> Unit) {
    fun who(ids: List<String>) = ids.joinToString(", ") { names[it] ?: "?" }
    val dayNames = stringResource(R.string.planner_day_names).split(',')
    AdaptiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(p.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("planner_impact"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val allAffected = (p.impact.affected + p.targeted).distinct()
                val notMine = selected.filter { it !in allAffected }
                Text(stringResource(R.string.planner_impact_applies, who(allAffected).ifBlank { "–" }), fontSize = 15.sp)
                if (p.movePreview.isNotEmpty()) {
                    Text(stringResource(R.string.planner_scope_resident_times), fontWeight = FontWeight.Bold)
                    p.movePreview.forEach { row ->
                        val old = row.before?.let(::shown) ?: "–"
                        val next = row.after?.let(::shown) ?: "–"
                        Text((names[row.id] ?: "?") + " · " + old + " → " + next, fontSize = 15.sp)
                    }
                    val outside = p.targeted.filter { it !in selected }
                    if (outside.isNotEmpty()) Text(stringResource(R.string.planner_scope_show_added, who(outside)),
                        color = AppColors.Muted, fontSize = 13.sp)
                }
                if (notMine.isNotEmpty()) Text(stringResource(R.string.planner_impact_not, who(notMine)), fontSize = 15.sp, color = AppColors.Muted)
                p.impact.conflictsRemoved.forEach { c ->
                    Text(stringResource(R.string.planner_impact_removed, names[c.residentId] ?: "?", dayNames.getOrElse(c.day - 1) { "" }),
                        fontSize = 14.sp, color = Color(0xFF14532D), modifier = Modifier.fillMaxWidth().background(Color(0xFFF0FDF4), RoundedCornerShape(10.dp)).padding(10.dp))
                }
                p.impact.conflictsAdded.forEach { c ->
                    Text(stringResource(R.string.planner_impact_added, names[c.residentId] ?: "?", dayNames.getOrElse(c.day - 1) { "" }),
                        fontSize = 14.sp, color = Color(0xFF991B1B), modifier = Modifier.fillMaxWidth().background(Color(0xFFFEF2F2), RoundedCornerShape(10.dp)).padding(10.dp))
                }
                if (p.impact.affected.isEmpty()) Text(stringResource(R.string.planner_impact_none), fontSize = 14.sp, color = AppColors.Muted)
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.planner_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}


/** Explicit scope; no shared edit is selected implicitly. */
@Composable
private fun ScopedMoveDialog(item: PlanItem, focusedResident: String?, date: LocalDate,
                             weeklyIds: List<String>, names: Map<String, String>, recurring: Boolean,
                             shared: Boolean, onDismiss: () -> Unit,
                             onSubmit: (Set<String>, String, Boolean, Boolean) -> Boolean) {
    val context = LocalContext.current
    val focused = focusedResident?.takeIf { it in item.residents }
    val initial = focused ?: item.residents.singleOrNull()
    var scope by remember { mutableStateOf(if (initial != null) "one" else "selected") }
    var picked by remember { mutableStateOf(initial?.let { setOf(it) } ?: emptySet()) }
    var once by remember { mutableStateOf(true) }
    var time by remember { mutableStateOf(initial?.let { item.forResident(it).start } ?: item.start) }
    var error by remember { mutableStateOf(false) }
    val options = item.residents.filter { once || it in weeklyIds }
    val ids = when (scope) {
        "one" -> setOfNotNull(initial).intersect(options.toSet())
        "all" -> if (once) options.toSet() else weeklyIds.toSet()
        else -> picked.intersect(options.toSet())
    }
    val whole = shared && scope == "all" && !once
    AdaptiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.planner_scope_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold)
                Text(date.format(java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy")))
                OutlinedButton(onClick = { pickTime(context, time) { time = it; error = false } },
                    modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.planner_scope_new_time, shown(time))) }
                Text(stringResource(R.string.planner_scope_who), fontWeight = FontWeight.SemiBold)
                if (initial != null) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) { scope = "one"; error = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = scope == "one", onClick = null)
                    Text(stringResource(R.string.planner_scope_one, names[initial] ?: "?"))
                }
                if (shared) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.RadioButton) { scope = "selected"; error = false }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = scope == "selected", onClick = null)
                        Text(stringResource(R.string.planner_scope_selected))
                    }
                    if (scope == "selected") options.forEach { id ->
                        ResidentCheck(names[id] ?: "?", id in picked, 1) { on ->
                            picked = if (on) picked + id else picked - id; error = false
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.RadioButton) { scope = "all"; error = false }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = scope == "all", onClick = null)
                        Text(stringResource(R.string.planner_scope_all))
                    }
                }
                Text(stringResource(R.string.planner_scope_repeat), fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) { once = true; error = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = once, onClick = null)
                    Text(stringResource(R.string.planner_scope_once))
                }
                if (recurring) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.RadioButton) { once = false; error = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !once, onClick = null)
                    Text(stringResource(R.string.planner_scope_weekly))
                }
                if (whole) Text(stringResource(R.string.planner_scope_whole_warning), color = PlannerColors.Conflict)
                HorizontalDivider()
                Text(stringResource(R.string.planner_scope_affected, ids.size), fontWeight = FontWeight.Bold)
                ids.forEach { id ->
                    val old = item.residentItems[id]?.start
                    Text((names[id] ?: "?") + " · " + (old?.let { shown(it) + " → " } ?: "") + shown(time))
                }
                if (error) Text(stringResource(R.string.planner_scope_invalid), color = PlannerColors.Conflict)
            }
        },
        confirmButton = {
            TextButton(enabled = ids.isNotEmpty(), onClick = { error = !onSubmit(ids, time, once, whole) }) {
                Text(stringResource(R.string.planner_next))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
