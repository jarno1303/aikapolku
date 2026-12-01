package fi.aikapolku.app.week

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R
import fi.aikapolku.app.cards.BuiltinCardPicker
import fi.aikapolku.app.cards.CardLibraryDialog
import fi.aikapolku.app.cards.CardPhoto
import fi.aikapolku.app.data.DayProgram
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekSchedule
import fi.aikapolku.app.ui.AppColors
import fi.aikapolku.app.timer.BackgroundTimer
import androidx.compose.material3.Switch
import java.util.UUID

/**
 * Tapahtuman lisäys tai muokkaus: kellonaika, sisältö (päiväohjelma tai kortti) ja
 * uudelle tapahtumalle päivät, joille se lisätään kerralla (esim. ma–pe).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeekEventDialog(
    initial: WeekEvent?,
    day: Int,
    week: Int,
    programs: List<DayProgram>,
    onSave: (List<WeekEvent>) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    /** Uuden kohdan ehdotettu aika (aikajanan "+"). */
    initialTime: String? = null,
    initialKind: EventKind? = null,
    /** Ryhmän rungossa vain kortit: Päiväohjelma-valintaa ei näytetä. */
    allowPrograms: Boolean = true,
    /** Muokattaessa: siirtotoiminnot (Siirrä ylös / alas / toiseen päivään). */
    extraActions: List<Pair<String, () -> Unit>> = emptyList(),
    profileId: String? = null,
    allowMoveDay: Boolean = false,
    allowCategoryEdit: Boolean = true,
    calendarDate: java.time.LocalDate? = null
) {
    val startMinutes = initial?.let { WeekSchedule.minutesOf(it.time) } ?: initialTime?.let { WeekSchedule.minutesOf(it) } ?: (8 * 60)
    var hour by remember { mutableIntStateOf(startMinutes / 60) }
    var minute by remember { mutableIntStateOf(startMinutes % 60) }
    var kind by remember {
        mutableStateOf(initial?.kind ?: initialKind ?: if (allowPrograms && programs.isNotEmpty()) EventKind.PROGRAM else EventKind.CARD)
    }
    var programId by remember { mutableStateOf(initial?.programId ?: "") }
    var cardName by remember { mutableStateOf(initial?.cardName ?: "") }
    var cardPhoto by remember { mutableStateOf(initial?.cardPhoto ?: "") }
    var days by remember { mutableStateOf(setOf(day)) }
    val supportsDates = calendarDate != null || initial?.onceDate?.isNotBlank() == true
    var once by remember { mutableStateOf(initial?.onceDate?.isNotBlank() == true) }
    var selectedDate by remember { mutableStateOf(initial?.scheduledDate() ?: calendarDate ?: java.time.LocalDate.now()) }
    var weekly by remember { mutableStateOf(initial?.everyWeek ?: (calendarDate != null)) }
    // Ilmoitus: korteille (esim. lääkkeet) oletuksena päällä, päiväohjelmille pois.
    var notify by remember { mutableStateOf(initial?.notify ?: (kind == EventKind.CARD)) }
    var notifyTouched by remember { mutableStateOf(initial != null) }
    var notifyBefore by remember { mutableIntStateOf(initial?.notifyBefore ?: 0) }
    var ongoing by remember { mutableStateOf(initial?.ongoing ?: false) }
    var until by remember { mutableStateOf(initial?.until.orEmpty()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var permissionsOk by remember {
        mutableStateOf(BackgroundTimer.notificationsAllowed(context) && BackgroundTimer.exactAlarmsAllowed(context))
    }
    var showLibrary by remember { mutableStateOf(false) }
    var showBuiltin by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    // Luokka (värikoodaus): koskee korttia tai päiväohjelmaa koko laitteella, ei vain tätä tapahtumaa.
    val selectedProgram = programs.firstOrNull { it.id == programId }
    val categoryKey = when {
        kind == EventKind.PROGRAM -> selectedProgram?.name?.takeIf { it.isNotBlank() }?.let { fi.aikapolku.app.data.CategoryStore.programKey(it) }
        cardName.isNotBlank() -> fi.aikapolku.app.data.CategoryStore.key(cardName, cardPhoto) { context.getString(it) }
        else -> null
    }
    val resolvedCategory = if (kind == EventKind.PROGRAM) {
        selectedProgram?.let { p ->
            val first = p.steps.firstOrNull()
            fi.aikapolku.app.data.CategoryStore.resolve(context, first?.name ?: p.name, first?.photo ?: "", title = p.name) { context.getString(it) }
        }
    } else if (cardName.isNotBlank()) {
        fi.aikapolku.app.data.CategoryStore.resolve(context, cardName, cardPhoto) { context.getString(it) }
    } else null
    // Valinta nollautuu, kun kortti tai ohjelma vaihtuu.
    var categoryChoice by remember(categoryKey) { mutableStateOf<Pair<Boolean, fi.aikapolku.app.data.Category?>>(false to null) }
    val shownCategory = if (categoryChoice.first) categoryChoice.second else resolvedCategory

    val needProgram = stringResource(R.string.week_need_program)
    val needCard = stringResource(R.string.week_need_card)
    val needDay = stringResource(R.string.week_need_day)
    val invalidEnd = stringResource(R.string.planner_event_invalid_end)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.week_add_title else R.string.week_edit_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Kellonaika: tunnit ja minuutit erikseen (minuutit 5 min välein), isot painikkeet.
                Text(stringResource(R.string.week_time), fontWeight = FontWeight.SemiBold)
                // Mahtuu kapeaan ikkunaan: rivi jakaa tilan, eikä viimeinen + jää reunan yli.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Stepper(stringResource(R.string.week_hour_down), "−") { hour = (hour + 23) % 24 }
                    Text("%02d".format(hour), fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    Stepper(stringResource(R.string.week_hour_up), "+") { hour = (hour + 1) % 24 }
                    Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Stepper(stringResource(R.string.week_minute_down), "−") { minute = ((minute / 5) * 5 + 55) % 60 }
                    Text("%02d".format(minute), fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    Stepper(stringResource(R.string.week_minute_up), "+") { minute = ((minute / 5) * 5 + 5) % 60 }
                }

                Text(stringResource(R.string.week_content), fontWeight = FontWeight.SemiBold)
                if (allowPrograms) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == EventKind.PROGRAM,
                        onClick = {
                            kind = EventKind.PROGRAM
                            if (!notifyTouched) notify = false
                            error = ""
                        },
                        label = { Text(stringResource(R.string.week_kind_program)) }
                    )
                    FilterChip(
                        selected = kind == EventKind.CARD,
                        onClick = {
                            kind = EventKind.CARD
                            if (!notifyTouched) notify = true
                            error = ""
                        },
                        label = { Text(stringResource(R.string.week_kind_card)) }
                    )
                }

                if (kind == EventKind.PROGRAM) {
                    if (programs.isEmpty()) {
                        Text(stringResource(R.string.week_no_programs), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    programs.forEach { program ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = programId == program.id, role = Role.RadioButton) {
                                    programId = program.id
                                    error = ""
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = programId == program.id, onClick = null)
                            Text(program.name, modifier = Modifier.padding(start = 8.dp), fontSize = 16.sp)
                        }
                    }
                } else {
                    if (calendarDate != null) androidx.compose.material3.OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it.take(80); error = "" },
                        label = { Text(stringResource(R.string.task_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (cardName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CardPhoto(cardName, cardPhoto, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
                            Text(cardName, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showLibrary = true }) { Text(stringResource(R.string.week_own_cards)) }
                        OutlinedButton(onClick = { showBuiltin = true }) { Text(stringResource(R.string.week_builtin_cards)) }
                    }
                }

                if (allowCategoryEdit && categoryKey != null) {
                    Text(stringResource(R.string.category_label), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.category_info), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    fi.aikapolku.app.cards.CategoryChooser(shownCategory) { categoryChoice = true to it }
                }

                // Kestävä tapahtuma (koulu, päivätoiminta): ei kuitata, päättyy seuraavaan.
                if (kind == EventKind.CARD) {
                    val ongoingLabel = stringResource(R.string.week_ongoing)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ongoingLabel, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.week_ongoing_info), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = ongoing,
                            onCheckedChange = { ongoing = it },
                            modifier = Modifier.semantics { contentDescription = ongoingLabel }
                        )
                    }
                    if (ongoing && (allowMoveDay || until.isNotBlank())) {
                        OutlinedButton(onClick = {
                            pickTime(context, until.ifBlank { WeekSchedule.formatTime((hour + 1) % 24, minute) }) { until = it }
                        }) {
                            Text(if (until.isBlank()) stringResource(R.string.planner_event_no_end)
                                else stringResource(R.string.planner_event_end, until))
                        }
                        if (until.isNotBlank()) TextButton(onClick = { until = "" }) {
                            Text(stringResource(R.string.planner_event_no_end))
                        }
                        if (until.isNotBlank() && WeekSchedule.minutesOf(until) <= hour * 60 + minute)
                            Text(stringResource(R.string.planner_event_invalid_end), color = MaterialTheme.colorScheme.error)
                    }
                }

                // Ilmoitus tapahtumasta: alkaessa tai ennakkoon.
                val notifyLabel = stringResource(R.string.reminder_label)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(notifyLabel, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.reminder_info), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = notify,
                        onCheckedChange = { notify = it; notifyTouched = true },
                        modifier = Modifier.semantics { contentDescription = notifyLabel }
                    )
                }
                if (notify) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeekSchedule.NOTIFY_BEFORE_CHOICES.forEach { minutes ->
                            FilterChip(
                                selected = notifyBefore == minutes,
                                onClick = { notifyBefore = minutes },
                                label = {
                                    Text(
                                        if (minutes == 0) stringResource(R.string.reminder_at_start)
                                        else stringResource(R.string.reminder_before, minutes)
                                    )
                                }
                            )
                        }
                    }
                    if (!permissionsOk) {
                        Text(stringResource(R.string.reminder_permission_needed), fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = {
                            BackgroundTimer.resetPermissionPrompts()
                            BackgroundTimer.requestPermissions(context)
                            permissionsOk = BackgroundTimer.notificationsAllowed(context) && BackgroundTimer.exactAlarmsAllowed(context)
                        }) { Text(stringResource(R.string.reminder_allow)) }
                    }
                    if (kind == EventKind.CARD) {
                        Text(stringResource(R.string.ack_disclaimer), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (supportsDates) {
                    Text(stringResource(R.string.task_repeat), fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = once, onClick = { once = true },
                            label = { Text(stringResource(R.string.task_once)) })
                        FilterChip(selected = !once && weekly, onClick = { once = false; weekly = true },
                            label = { Text(stringResource(R.string.task_weekly)) })
                        if (initial != null && !initial.everyWeek && initial.onceDate.isBlank())
                            FilterChip(selected = !once && !weekly, onClick = { once = false; weekly = false },
                                label = { Text(stringResource(R.string.task_original_repeat)) })
                    }
                    if (once) {
                        OutlinedButton(onClick = {
                            android.app.DatePickerDialog(context, { _, y, m, d ->
                                selectedDate = java.time.LocalDate.of(y, m + 1, d)
                            }, selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth).show()
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy")))
                        }
                    }
                }
                if (!once && (initial == null || allowMoveDay)) {
                    Text(stringResource(R.string.week_days), fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..7).forEach { d ->
                            val on = d in days
                            val full = dayName(d)
                            FilterChip(
                                selected = on,
                                onClick = { days = if (initial != null) setOf(d) else if (on) days - d else days + d; error = "" },
                                label = { Text(dayShort(d)) },
                                modifier = Modifier.widthIn(min = 48.dp).semantics { contentDescription = full }
                            )
                        }
                    }
                    if (initial == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { days = (1..5).toSet() }) { Text(stringResource(R.string.week_weekdays)) }
                        TextButton(onClick = { days = (1..7).toSet() }) { Text(stringResource(R.string.week_every_day)) }
                    }
                }

                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)

                if (initial != null && extraActions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        extraActions.forEach { (label, action) ->
                            fi.aikapolku.app.ui.SecondaryButton(label, action, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (initial != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.week_delete_event), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val time = WeekSchedule.formatTime(hour, minute)
                when {
                    kind == EventKind.PROGRAM && programs.none { it.id == programId } -> error = needProgram
                    kind == EventKind.CARD && cardName.isBlank() -> error = needCard
                    initial == null && !once && days.isEmpty() -> error = needDay
                    kind == EventKind.CARD && ongoing && until.isNotBlank() && WeekSchedule.minutesOf(until) <= WeekSchedule.minutesOf(time) -> error = invalidEnd
                    else -> {
                        fun build(id: String, d: Int) = WeekEvent(
                            id = id,
                            day = d,
                            week = week,
                            time = time,
                            kind = kind,
                            programId = if (kind == EventKind.PROGRAM) programId else "",
                            cardName = if (kind == EventKind.CARD) cardName.trim() else "",
                            cardPhoto = if (kind == EventKind.CARD) cardPhoto else "",
                            notify = notify,
                            notifyBefore = if (notify) notifyBefore else 0,
                            ongoing = kind == EventKind.CARD && ongoing,
                            until = if (kind == EventKind.CARD && ongoing) until else "",
                            onceDate = if (once) selectedDate.toString() else "",
                            everyWeek = !once && weekly
                        )
                        if (allowCategoryEdit && categoryChoice.first && categoryKey != null) {
                            fi.aikapolku.app.data.CategoryStore.set(context, categoryKey, categoryChoice.second)
                        }
                        onSave(
                            if (once) listOf(build(initial?.id ?: UUID.randomUUID().toString(), selectedDate.dayOfWeek.value))
                            else if (initial != null) listOf(build(initial.id, if (allowMoveDay) days.single() else initial.day))
                            else days.sorted().map { build(UUID.randomUUID().toString(), it) }
                        )
                    }
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    if (showLibrary) {
        CardLibraryDialog(
            profileId = profileId,
            onDismiss = { showLibrary = false },
            onSelect = { card ->
                cardName = card.name
                cardPhoto = card.photoPath
                error = ""
                showLibrary = false
            }
        )
    }
    if (showBuiltin) {
        BuiltinCardPicker(
            onDismiss = { showBuiltin = false },
            onSelect = { id, name ->
                cardName = name
                cardPhoto = "builtin:$id"
                error = ""
                showBuiltin = false
            }
        )
    }
}

@Composable
internal fun Stepper(description: String, symbol: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) { Text(symbol, fontSize = 22.sp, color = AppColors.Teal) }
}
