package fi.aikapolku.app.week

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R
import fi.aikapolku.app.backup.AutoBackup
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.Profile
import fi.aikapolku.app.data.UnitDeletion
import fi.aikapolku.app.data.UnitDeletionChoice
import fi.aikapolku.app.ui.AdaptiveAlertDialog
import fi.aikapolku.app.ui.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Yksikön poisto kahdessa vaiheessa (30.11.2026): 1) mitä poistetaan (alayksiköt ja yksikön omat
 * ryhmät oletuksena, asukkaat eivät), viimeisin varmuuskopio; 2) yhteenveto ja vahvistus. Asukkaiden
 * poisto vaatii kirjoitetun vahvistuksen. [onConfirm] tekee poiston. Matalalla ruudulla
 * (vaakatila) molemmat vaiheet koko näytön ikkunana, painikkeet aina näkyvissä.
 */
@Composable
internal fun UnitDeleteDialog(
    unit: Group,
    groups: List<Group>,
    profiles: List<Profile>,
    /** Poisto käynnissä: painikkeet pois käytöstä (ei kahta poistoa). */
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (UnitDeletionChoice) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext
    var choice by remember { mutableStateOf(UnitDeletionChoice()) }
    var confirming by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    // Varmuuskopio kesken: poistoon ei voi edetä ennen kuin kopio on valmis.
    var backupRunning by remember { mutableStateOf(false) }
    val plan = remember(unit, groups, choice.subUnits) { UnitDeletion.plan(unit, groups, choice.subUnits) }
    val withSubs = remember(unit, groups) { UnitDeletion.plan(unit, groups, true) }
    fun nameOf(id: String) = profiles.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: context.getString(R.string.profile_unnamed)
    val word = stringResource(R.string.device_erase_word)

    val units = 1 + plan.subUnits.size
    val groupCount = if (choice.ownGroups) plan.ownGroups.size else 0
    val residentCount = if (choice.residents) plan.residents.size else 0
    val summary = stringResource(R.string.unit_delete_summary, units, groupCount, residentCount)

    if (!confirming) {
        AdaptiveAlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.unit_delete_title, unit.name)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.unit_delete_info), fontSize = 14.sp)
                    if (withSubs.subUnits.isNotEmpty()) {
                        ChoiceCheck(
                            stringResource(R.string.unit_delete_subunits),
                            withSubs.subUnits.joinToString(", ") { it.name },
                            choice.subUnits
                        ) { choice = choice.copy(subUnits = it) }
                        if (!choice.subUnits) Text(stringResource(R.string.unit_delete_subunits_kept), fontSize = 13.sp, color = AppColors.Muted)
                    }
                    if (plan.ownGroups.isNotEmpty()) {
                        ChoiceCheck(
                            stringResource(R.string.unit_delete_groups),
                            plan.ownGroups.joinToString(", ") { it.name },
                            choice.ownGroups
                        ) { choice = choice.copy(ownGroups = it) }
                    }
                    if (plan.sharedGroups.isNotEmpty()) {
                        Text(
                            stringResource(R.string.unit_delete_shared, plan.sharedGroups.joinToString(", ") { it.name }),
                            fontSize = 13.sp, color = AppColors.Muted
                        )
                    }
                    if (plan.residents.isNotEmpty()) {
                        ChoiceCheck(
                            stringResource(R.string.unit_delete_residents),
                            plan.residents.map(::nameOf).joinToString(", "),
                            choice.residents
                        ) { choice = choice.copy(residents = it) }
                        Text(
                            stringResource(if (choice.residents) R.string.unit_delete_residents_warning else R.string.unit_delete_residents_kept),
                            fontSize = 13.sp,
                            color = if (choice.residents) MaterialTheme.colorScheme.error else AppColors.Muted
                        )
                        if (choice.residents && profiles.isNotEmpty() && profiles.all { it.id in plan.residents }) {
                            Text(stringResource(R.string.unit_delete_last_profile), fontSize = 13.sp, color = AppColors.Muted)
                        }
                    }
                    if (plan.keptResidents.isNotEmpty()) {
                        Text(
                            stringResource(R.string.unit_delete_residents_elsewhere, plan.keptResidents.map(::nameOf).joinToString(", ")),
                            fontSize = 13.sp, color = AppColors.Muted
                        )
                    }
                    BackupLine(app, backupRunning) { backupRunning = it }
                    Text(summary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = !backupRunning && !busy, onClick = { typed = ""; confirming = true }) {
                    Text(stringResource(R.string.unit_delete_continue))
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
        )
    } else {
        // Vaihe 2: vahvistus. Asukkaiden tiedot: kirjoitettu vahvistus.
        val needsWord = choice.residents && plan.residents.isNotEmpty()
        AdaptiveAlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.unit_delete_confirm_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(summary, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.unit_delete_confirm_text))
                    if (needsWord) {
                        Text(stringResource(R.string.unit_delete_confirm_word, word), color = MaterialTheme.colorScheme.error)
                        OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && (!needsWord || typed.trim().equals(word, ignoreCase = true)),
                    onClick = { onConfirm(choice) }
                ) { Text(stringResource(R.string.unit_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { confirming = false }) { Text(stringResource(R.string.unit_delete_back)) } }
        )
    }
}

@Composable
private fun ChoiceCheck(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (detail.isNotBlank()) Text(detail, fontSize = 13.sp, color = AppColors.Muted)
        }
    }
}

/** Viimeisin automaattinen varmuuskopio ja mahdollisuus ottaa uusi ennen poistoa. */
@Composable
private fun BackupLine(app: android.content.Context, running: Boolean, setRunning: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    var last by remember { mutableLongStateOf(AutoBackup.last(app)) }
    var failed by remember { mutableStateOf(false) }
    if (!AutoBackup.enabled(app)) {
        Text(stringResource(R.string.unit_delete_backup_off), fontSize = 13.sp, color = AppColors.Change)
        return
    }
    val time = if (last > 0) DateTimeFormatter.ofPattern("d.M.yyyy 'klo' H.mm")
        .format(Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault())) else "–"
    Text(stringResource(R.string.unit_delete_backup_last, time), fontSize = 13.sp, color = AppColors.Ink)
    if (failed) Text(stringResource(R.string.unit_delete_backup_failed), fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
    OutlinedButton(
        enabled = !running,
        onClick = {
            setRunning(true)
            failed = false
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { AutoBackup.runNow(app) }.getOrDefault(false) }
                setRunning(false)
                failed = !ok
                last = AutoBackup.last(app)
            }
        },
        modifier = Modifier.heightIn(min = 48.dp)
    ) { Text(stringResource(if (running) R.string.unit_delete_backup_running else R.string.unit_delete_backup_now)) }
}
