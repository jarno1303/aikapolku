package fi.aikapolku.app.week

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import fi.aikapolku.app.R
import fi.aikapolku.app.cards.CardPhoto
import fi.aikapolku.app.data.ChangeReveal
import fi.aikapolku.app.data.ChangeStore
import fi.aikapolku.app.data.Decider
import fi.aikapolku.app.data.Favorite
import fi.aikapolku.app.data.MealSpec
import fi.aikapolku.app.data.MoreTime
import fi.aikapolku.app.data.OwnState
import fi.aikapolku.app.data.PhotoPreference
import fi.aikapolku.app.data.Profile
import fi.aikapolku.app.data.ProfileScope
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.data.ResidentInfo
import fi.aikapolku.app.data.ResidentInfoStore
import fi.aikapolku.app.data.ResidentRound
import fi.aikapolku.app.data.RightsCard
import fi.aikapolku.app.data.RightsLogEntry
import fi.aikapolku.app.data.RunPreferences
import fi.aikapolku.app.data.StressSuggestions
import fi.aikapolku.app.data.Stressor
import fi.aikapolku.app.data.SuggestedSetting
import fi.aikapolku.app.data.Suggestion
import fi.aikapolku.app.data.TimeDisplayPrefs
import fi.aikapolku.app.data.TimelineMode
import fi.aikapolku.app.data.UnitSetup
import fi.aikapolku.app.data.WeekStore
import fi.aikapolku.app.ui.AppColors
import fi.aikapolku.app.ui.BackOverride
import fi.aikapolku.app.ui.PrimaryButton
import fi.aikapolku.app.ui.SecondaryButton
import fi.aikapolku.app.ui.SegmentedChoice
import fi.aikapolku.app.voice.VoicePlayer
import fi.aikapolku.app.voice.VoiceRecorder
import java.time.LocalDate
import java.util.UUID

/** Asukaskierroksen avaus mistä tahansa (ohjatun aloituksen jälkeen, asetuksista, etusivulta). */
internal object ResidentRoundSession {
    private val requested = mutableStateOf<String?>(null)
    val profileId: String? get() = requested.value
    /** Avattava kysymys (esim. oikeuksien tarkistus); null = kesken jäänyt tai alku. */
    var startAt: Int? = null
        private set

    fun open(id: String, at: Int? = null) {
        startAt = at
        requested.value = id
    }

    fun close() {
        startAt = null
        requested.value = null
    }
}

/** Ohjatun aloituksen jälkeen: kenen asukaskierros tehdään ensin (muut myöhemmin). */
@Composable
internal fun RoundOfferDialog(ids: List<String>, profiles: List<Profile>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.round_offer_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.round_offer_text), fontSize = 15.sp)
                ids.forEach { id ->
                    val name = profiles.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: stringResource(R.string.profile_unnamed)
                    OutlinedButton(onClick = { onPick(id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(name) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.round_later)) } }
    )
}

/**
 * Asukaskierros (30.11.2026): yksi kysymys kerrallaan, asukas kerrallaan. Vastaukset tallentuvat
 * kunkin kysymyksen jälkeen, ja kesken jäänyt kierros jatkuu samasta kohdasta.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResidentRoundScreen(profileId: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val store = remember(profileId) { ResidentInfoStore(app, profileId) }
    var info by remember(profileId) { mutableStateOf(store.load()) }
    // Valmis kierros avautuu alusta (muokkaus), kesken jäänyt samasta kysymyksestä.
    var step by remember(profileId) {
        mutableIntStateOf(ResidentRoundSession.startAt ?: if (info.roundDone) 0 else info.roundStep.coerceIn(0, ResidentRound.STEPS - 1))
    }
    val name = remember(profileId) { ProfileStore.list(app).firstOrNull { it.id == profileId }?.name.orEmpty() }

    // Kysymys 1: uudet omat kohdat (lisätään viikkoon, kun jatketaan).
    var ownItems by remember(profileId) { mutableStateOf(listOf<MealSpec>()) }
    val ownCount = remember(profileId, step) { WeekStore(app, profileId).load().events.size }
    // Kysymys 4: ehdotukset ja vahvistus.
    var chosen by remember(profileId) { mutableStateOf(StressSuggestions.forStressors(info.stressors).map { it.setting }.toSet()) }
    var applied by remember(profileId) { mutableStateOf(false) }
    // Kysymys 5: muutoksista kertominen.
    var reveal by remember(profileId) { mutableStateOf(ChangeStore(app, profileId).lastReveal) }
    // Kysymys 6: oikeudet (tallennetaan lokin kanssa).
    var rights by remember(profileId) { mutableStateOf(info.rights) }
    var reviewer by remember(profileId) { mutableStateOf(info.rights.reviewedBy) }

    fun persist(next: ResidentInfo) {
        info = next
        store.save(next)
    }

    fun saveStep() {
        when (step) {
            0 -> if (ownItems.isNotEmpty()) {
                val week = WeekStore(app, profileId)
                val plan = week.load()
                week.save(plan.copy(events = plan.events + UnitSetup.ownEvents(ownItems.filter { it.days.isNotEmpty() }) { UUID.randomUUID().toString() }))
                ownItems = emptyList()
                EventReminders.reschedule(app)
            }
            4 -> ChangeStore(app, profileId).setDefaultReveal(reveal)
            5 -> {
                persist(info.copy(rights = saveRights(context, info.rights, rights, reviewer)))
            }
        }
    }

    fun go(to: Int) {
        saveStep()
        step = to
        persist(info.copy(roundStep = if (to >= ResidentRound.STEPS || info.roundDone) ResidentRound.DONE else maxOf(info.roundStep, to)))
        if (to >= ResidentRound.STEPS) {
            GroupSession.changed()
            onClose()
        }
    }

    fun later() {
        saveStep()
        if (!info.roundDone) persist(info.copy(roundStep = maxOf(info.roundStep, step)))
        onClose()
    }
    // Yläpalkin ja laitteen takaisin: tallennetaan ja jatketaan myöhemmin.
    BackOverride(::later)
    BackHandler(onBack = ::later)

    Text(stringResource(R.string.round_progress, step + 1, ResidentRound.STEPS, name), fontSize = 14.sp, color = AppColors.Muted)
    val titles = listOf(
        R.string.round_q_own, R.string.round_q_media, R.string.round_q_favorites, R.string.round_q_stress,
        R.string.round_q_changes, R.string.round_q_rights, R.string.round_q_summary
    )
    Text(stringResource(titles[step]), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.Ink, modifier = Modifier.semantics { heading() })

    when (step) {
        // 1. Omat menot ja niiden muistutukset.
        0 -> {
            Text(stringResource(R.string.round_own_info, ownCount), fontSize = 15.sp, color = AppColors.Muted)
            ownItems.forEachIndexed { i, item ->
                ItemEditor(
                    item,
                    onChange = { m -> ownItems = ownItems.toMutableList().also { it[i] = m } },
                    onRemove = { ownItems = ownItems.filterIndexed { j, _ -> j != i } },
                    showNotify = true
                )
            }
            AddItemButton { item -> ownItems = ownItems + item.copy(days = setOf(1), weekend = null) }
        }

        // 2. Kuvat ja äänet.
        1 -> {
            Text(stringResource(R.string.round_media_info), fontSize = 15.sp, color = AppColors.Muted)
            SegmentedChoice(
                options = listOf(stringResource(R.string.round_photos_builtin), stringResource(R.string.round_photos_own)),
                selected = if (info.photos == PhotoPreference.OWN) 1 else 0,
                onSelect = { persist(info.copy(photos = if (it == 1) PhotoPreference.OWN else PhotoPreference.BUILTIN)) }
            )
            if (info.photos == PhotoPreference.OWN) Text(stringResource(R.string.round_photos_own_info), fontSize = 14.sp, color = AppColors.Ink)
            SoonRecording(profileId)
        }

        // 3. Mieluisat asiat.
        2 -> {
            Text(stringResource(R.string.round_favorites_info), fontSize = 15.sp, color = AppColors.Muted)
            info.favorites.forEachIndexed { i, f ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardPhoto(f.name, f.photo, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)), showCategory = false)
                    Text(f.name, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { persist(info.copy(favorites = info.favorites.filterIndexed { j, _ -> j != i })) }) {
                        Text(stringResource(R.string.wizard_remove))
                    }
                }
            }
            if (info.favorites.size < ResidentInfo.FAVORITES_MAX) {
                AddItemButton { item ->
                    if (info.favorites.none { it.photo == item.cardPhoto && it.name == item.name }) {
                        persist(info.copy(favorites = info.favorites + Favorite(item.name, item.cardPhoto)))
                    }
                }
            }
        }

        // 4. Mikä kuormittaa: valmiit vaihtoehdot → ehdotukset, ohjaaja vahvistaa; Muu = vapaa teksti.
        3 -> {
            Text(stringResource(R.string.round_stress_info), fontSize = 15.sp, color = AppColors.Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stressor.entries.forEach { s ->
                    val sel = s in info.stressors
                    FilterChip(
                        selected = sel,
                        onClick = {
                            val next = if (sel) info.stressors - s else info.stressors + s
                            persist(info.copy(stressors = next))
                            chosen = StressSuggestions.forStressors(next).map { it.setting }.toSet()
                            applied = false
                        },
                        label = { Text(stressorLabel(s)) }
                    )
                }
            }
            OutlinedTextField(
                value = info.stressNote,
                onValueChange = { persist(info.copy(stressNote = it.take(ResidentInfo.NOTE_MAX))) },
                label = { Text(stringResource(R.string.round_stress_other)) },
                placeholder = { Text(stringResource(R.string.round_stress_other_hint)) },
                supportingText = { Text(stringResource(R.string.round_stress_other_rule, info.stressNote.length, ResidentInfo.NOTE_MAX)) },
                modifier = Modifier.fillMaxWidth()
            )
            val suggestions = StressSuggestions.forStressors(info.stressors)
            if (suggestions.isNotEmpty()) {
                SuggestionList(profileId, suggestions, chosen, onToggle = { s -> chosen = if (s in chosen) chosen - s else chosen + s; applied = false })
                val picked = suggestions.filter { it.setting in chosen }
                PrimaryButton(
                    stringResource(R.string.round_apply, picked.size),
                    {
                        picked.forEach { StressSuggestions.apply(app, profileId, it) }
                        applied = true
                        // Kysymyksen 5 oletus seuraa vahvistettua ehdotusta.
                        reveal = ChangeStore(app, profileId).lastReveal
                    },
                    enabled = picked.isNotEmpty() && !applied
                )
                if (applied) Text(stringResource(R.string.round_applied), color = AppColors.Ink, fontWeight = FontWeight.SemiBold)
                else Text(stringResource(R.string.round_apply_info), fontSize = 13.sp, color = AppColors.Muted)
            }
        }

        // 5. Miten muutoksista kerrotaan.
        4 -> {
            Text(stringResource(R.string.round_changes_info), fontSize = 15.sp, color = AppColors.Muted)
            val options = listOf(ChangeReveal.EVENING, ChangeReveal.MORNING, ChangeReveal.AT_EVENT, ChangeReveal.NOW)
            options.forEach { r ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(selected = reveal == r, role = Role.RadioButton) { reveal = r },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = reveal == r, onClick = null)
                    Text(revealLabel(r), fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        // 6. Kuka päättää ja mitä asukas saa tehdä itse (B6).
        5 -> RightsEditor(profileId, rights, reviewer, onRights = { rights = it }, onReviewer = { reviewer = it.take(10) })

        // 7. Yhteenveto.
        else -> {
            Text(stringResource(R.string.round_summary_info), fontSize = 15.sp, color = AppColors.Muted)
            SummaryLine(stringResource(R.string.round_q_media), stringResource(if (info.photos == PhotoPreference.OWN) R.string.round_photos_own else R.string.round_photos_builtin))
            SummaryLine(stringResource(R.string.round_q_favorites), info.favorites.joinToString(", ") { it.name }.ifBlank { "–" })
            SummaryLine(
                stringResource(R.string.round_q_stress),
                (info.stressors.map { stressorLabel(it) } + listOfNotNull(info.stressNote.ifBlank { null })).joinToString(", ").ifBlank { "–" }
            )
            SummaryLine(stringResource(R.string.round_q_changes), revealLabel(ChangeStore(app, profileId).lastReveal))
            SummaryLine(stringResource(R.string.rights_decider), deciderLabel(info.rights.decider))
        }
    }

    // Siirtyminen: Takaisin, Jatka myöhemmin, Seuraava / Valmis.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        if (step > 0) SecondaryButton(stringResource(R.string.round_back), { go(step - 1) }, modifier = Modifier.weight(1f))
        PrimaryButton(
            stringResource(if (step == ResidentRound.STEPS - 1) R.string.round_done else R.string.wizard_next),
            { go(step + 1) },
            modifier = Modifier.weight(1f),
            enabled = !(step == 5 && rights.decider == Decider.REPRESENTATIVE && !rights.representativeChecked)
        )
    }
    TextButton(onClick = ::later, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.round_continue_later))
    }
}

@Composable
private fun SummaryLine(title: String, value: String) {
    Column {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(value, fontSize = 15.sp, color = AppColors.Ink)
    }
}

/** Ehdotetut asetukset valintaruutuina: mikä muuttuu ja mikä on nyt. */
@Composable
private fun SuggestionList(profileId: String, suggestions: List<Suggestion>, chosen: Set<SuggestedSetting>, onToggle: (SuggestedSetting) -> Unit) {
    val app = LocalContext.current.applicationContext
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.round_suggestions_title), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            suggestions.forEach { s ->
                val now = remember(s) { StressSuggestions.current(app, profileId, s.setting) }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = s.setting in chosen, role = Role.Checkbox, onValueChange = { onToggle(s.setting) }),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = s.setting in chosen, onCheckedChange = null)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(settingLabel(s.setting, s.value), fontSize = 15.sp)
                        Text(
                            stringResource(R.string.round_suggestion_now, settingLabel(s.setting, now), stressorLabel(s.from)),
                            fontSize = 12.sp, color = AppColors.Muted
                        )
                    }
                }
            }
        }
    }
}

/** Asukkaan oma "Pian vaihtuu" -ennakkovaroitusfraasi (asukaskohtainen äänite). */
@Composable
private fun SoonRecording(profileId: String) {
    val context = LocalContext.current
    val app = context.applicationContext
    val prefs = remember(profileId) { ProfileScope.prefs(app, ProfileScope.RUN_PREFS, profileId) }
    val recorder = remember(profileId) { VoiceRecorder(app, "support") }
    var file by remember(profileId) { mutableStateOf(prefs.getString("recording_" + RunPreferences.SOON, "") ?: "") }
    var recording by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    DisposableEffect(recorder) { onDispose { recorder.cancel() } }

    fun start() {
        try {
            VoicePlayer.stop()
            recorder.start()
            recording = true
            message = context.getString(R.string.aanitys_kaynnissa_paina_lopeta_tallennus)
        } catch (_: Exception) {
            recording = false
            message = context.getString(R.string.aanitys_ei_kaynnistynyt_tarkista_mikrofonin)
        }
    }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else message = context.getString(R.string.mikrofonin_kayttooikeutta_ei_annettu)
    }

    Text(stringResource(R.string.round_soon_title), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
    Text(stringResource(R.string.round_soon_info), fontSize = 14.sp, color = AppColors.Muted)
    if (!recording) {
        SecondaryButton(stringResource(if (file.isBlank()) R.string.round_soon_record else R.string.round_soon_rerecord), {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
            else {
                fi.aikapolku.app.caregiver.CaregiverSession.keepOpenForOwnPicker()
                mic.launch(Manifest.permission.RECORD_AUDIO)
            }
        }, modifier = Modifier.fillMaxWidth())
    } else {
        PrimaryButton(stringResource(R.string.round_soon_stop), {
            try {
                val saved = recorder.finish()
                prefs.edit().putString("recording_" + RunPreferences.SOON, saved)
                    .putString("audio_" + RunPreferences.SOON, RunPreferences.AUDIO_RECORDED).commit()
                file = saved
                message = context.getString(R.string.oma_aani_tallennettu)
            } catch (_: Exception) {
                message = context.getString(R.string.tallennus_epaonnistui)
            }
            recording = false
        })
    }
    if (file.isNotBlank() && !recording) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { VoicePlayer.play(app, file) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.round_soon_play)) }
            TextButton(onClick = {
                prefs.edit().putString("recording_" + RunPreferences.SOON, "")
                    .putString("audio_" + RunPreferences.SOON, RunPreferences.AUDIO_SILENT).commit()
                file = ""
            }) { Text(stringResource(R.string.wizard_remove)) }
        }
    }
    if (message.isNotBlank()) Text(message, fontSize = 13.sp, color = AppColors.Muted)
}

/**
 * Oikeudet ja päätökset (B6): kuka päättää, mitä asukas saa tehdä itse (nykyiset asetukset
 * koottuna), mikä säilyy aina asukkaalla ja tarkistus. Asetukset tallentuvat heti; kortti ja
 * loki tallentuvat kutsujan [saveRights]-kutsussa.
 */
@Composable
internal fun RightsEditor(
    profileId: String,
    rights: RightsCard,
    reviewer: String,
    onRights: (RightsCard) -> Unit,
    onReviewer: (String) -> Unit
) {
    val app = LocalContext.current.applicationContext
    val run = remember(profileId) { ProfileScope.prefs(app, ProfileScope.RUN_PREFS, profileId) }
    val timer = remember(profileId) { ProfileScope.prefs(app, ProfileScope.TIMER_PREFS, profileId) }

    Text(stringResource(R.string.rights_info), fontSize = 14.sp, color = AppColors.Muted)
    Text(stringResource(R.string.rights_decider), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    Decider.entries.forEach { d ->
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .selectable(selected = rights.decider == d, role = Role.RadioButton) { onRights(rights.copy(decider = d)) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = rights.decider == d, onClick = null)
            Column(Modifier.padding(start = 8.dp)) {
                Text(deciderLabel(d), fontSize = 16.sp)
                Text(deciderInfo(d), fontSize = 12.sp, color = AppColors.Muted)
            }
        }
    }
    if (rights.decider == Decider.REPRESENTATIVE) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(value = rights.representativeChecked, role = Role.Checkbox, onValueChange = { onRights(rights.copy(representativeChecked = it)) }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = rights.representativeChecked, onCheckedChange = null)
            Text(stringResource(R.string.rights_rep_checked), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }

    Text(stringResource(R.string.rights_self), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
    var done by remember(profileId) { mutableStateOf(run.getString("done_mode", RunPreferences.DONE_CONFIRM) ?: RunPreferences.DONE_CONFIRM) }
    Text(stringResource(R.string.rights_done), fontSize = 15.sp)
    val doneModes = listOf(RunPreferences.DONE_ALWAYS, RunPreferences.DONE_CONFIRM, RunPreferences.DONE_AFTER_TIME)
    SegmentedChoice(
        options = listOf(stringResource(R.string.rights_done_always), stringResource(R.string.rights_done_confirm), stringResource(R.string.rights_done_after)),
        selected = doneModes.indexOf(done).coerceAtLeast(0),
        onSelect = { done = doneModes[it]; run.edit().putString("done_mode", done).apply() }
    )
    var more by remember(profileId) { mutableStateOf(timer.getInt(MoreTime.MINUTES_KEY, MoreTime.MINUTES_DEFAULT) > 0) }
    SwitchRow(stringResource(R.string.rights_more), more) {
        more = it
        timer.edit().putInt(MoreTime.MINUTES_KEY, if (it) MoreTime.MINUTES_DEFAULT else 0).apply()
    }
    var own by remember(profileId) { mutableStateOf(run.getBoolean(OwnState.KEY_ENABLED, false)) }
    SwitchRow(stringResource(R.string.rights_own_state), own) {
        own = it
        run.edit().putBoolean(OwnState.KEY_ENABLED, it).apply()
    }

    Text(stringResource(R.string.rights_always), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
    Text(stringResource(R.string.rights_always_list), fontSize = 14.sp)

    Text(stringResource(R.string.rights_review), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
    Text(
        rights.lastReview?.let { stringResource(R.string.rights_review_last, "${it.dayOfMonth}.${it.monthValue}.${it.year}", rights.reviewedBy.ifBlank { "–" }) }
            ?: stringResource(R.string.rights_review_never),
        fontSize = 14.sp
    )
    SegmentedChoice(
        options = ResidentRound.REVIEW_CHOICES.map { stringResource(R.string.rights_review_months, it) },
        selected = ResidentRound.REVIEW_CHOICES.indexOf(rights.reviewMonths).coerceAtLeast(0),
        onSelect = { onRights(rights.copy(reviewMonths = ResidentRound.REVIEW_CHOICES[it])) }
    )
    OutlinedTextField(
        value = reviewer, onValueChange = onReviewer, singleLine = true,
        label = { Text(stringResource(R.string.rights_reviewer)) },
        modifier = Modifier.fillMaxWidth()
    )
    SecondaryButton(
        stringResource(R.string.rights_mark_reviewed),
        { onRights(rights.copy(lastReview = LocalDate.now(), reviewedBy = reviewer.trim().take(10))) },
        modifier = Modifier.fillMaxWidth(),
        enabled = reviewer.isNotBlank()
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Tallentaa kortin ja kirjaa muutokset lokiin (kuka = nimikirjaimet, milloin). */
internal fun saveRights(context: android.content.Context, old: RightsCard, new: RightsCard, by: String): RightsCard {
    fun describe(c: RightsCard): List<String> = listOfNotNull(
        context.getString(R.string.rights_log_decider, context.getString(deciderRes(c.decider))),
        if (c.decider == Decider.REPRESENTATIVE && c.representativeChecked) context.getString(R.string.rights_rep_checked) else null,
        context.getString(R.string.rights_log_interval, c.reviewMonths),
        c.lastReview?.let { context.getString(R.string.rights_log_reviewed, "${it.dayOfMonth}.${it.monthValue}.${it.year}") }
    )
    val changes = ResidentRound.diff(old, new, ::describe)
    if (changes.isEmpty()) return new.copy(log = old.log)
    return ResidentRound.withLog(new.copy(log = old.log), RightsLogEntry(ResidentInfoStore.now(), by.trim().take(10), changes.joinToString("; ")))
}

/** Oikeudet ja päätökset -kortti erillisenä ikkunana (asukkaan asetuksista), loki mukana. */
@Composable
internal fun RightsCardDialog(profileId: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val store = remember(profileId) { ResidentInfoStore(app, profileId) }
    val info = remember(profileId) { store.load() }
    var rights by remember(profileId) { mutableStateOf(info.rights) }
    var reviewer by remember(profileId) { mutableStateOf(info.rights.reviewedBy) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rights_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RightsEditor(profileId, rights, reviewer, onRights = { rights = it }, onReviewer = { reviewer = it.take(10) })
                if (info.rights.log.isNotEmpty()) {
                    Text(stringResource(R.string.rights_log), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
                    info.rights.log.take(10).forEach { e ->
                        Text("${e.at.replace('T', ' ')} ${e.by}: ${e.text}", fontSize = 12.sp, color = AppColors.Muted)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !(rights.decider == Decider.REPRESENTATIVE && !rights.representativeChecked),
                onClick = {
                    store.save(store.load().copy(rights = saveRights(context, info.rights, rights.copy(reviewedBy = rights.reviewedBy), reviewer)))
                    onDismiss()
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Ohjaajan etusivulle: keskeneräiset asukaskierrokset ja myöhässä olevat tarkistukset. */
internal data class RoundReminder(val profileId: String, val name: String, val roundPending: Boolean, val reviewDue: Boolean)

internal fun roundReminders(context: android.content.Context, today: LocalDate = LocalDate.now()): List<RoundReminder> {
    val app = context.applicationContext
    return ProfileStore.list(app).mapNotNull { p ->
        val info = ResidentInfoStore(app, p.id).load()
        // Vain asukkaat, joiden kierros on aloitettu tai kortti täytetty (ei vanhoja profiileja kesken).
        val pending = info.roundStarted && !info.roundDone
        val due = info.rights.lastReview != null && ResidentRound.reviewDue(info.rights, today)
        if (pending || due) RoundReminder(p.id, p.name, pending, due) else null
    }
}

@Composable
private fun stressorLabel(s: Stressor): String = stringResource(
    when (s) {
        Stressor.SOUNDS -> R.string.stress_sounds
        Stressor.TOO_MUCH -> R.string.stress_too_much
        Stressor.WAITING -> R.string.stress_waiting
        Stressor.CHANGES -> R.string.stress_changes
        Stressor.HURRY -> R.string.stress_hurry
    }
)

@Composable
private fun revealLabel(r: ChangeReveal): String = stringResource(
    when (r) {
        ChangeReveal.EVENING -> R.string.round_reveal_evening
        ChangeReveal.MORNING -> R.string.round_reveal_morning
        ChangeReveal.AT_EVENT -> R.string.round_reveal_event
        ChangeReveal.NOW -> R.string.round_reveal_now
    }
)

private fun deciderRes(d: Decider): Int = when (d) {
    Decider.SELF -> R.string.rights_decider_self
    Decider.SUPPORTED -> R.string.rights_decider_supported
    Decider.GUARDIAN -> R.string.rights_decider_guardian
    Decider.REPRESENTATIVE -> R.string.rights_decider_rep
}

@Composable
private fun deciderLabel(d: Decider): String = stringResource(deciderRes(d))

@Composable
private fun deciderInfo(d: Decider): String = stringResource(
    when (d) {
        Decider.SELF -> R.string.rights_decider_self_info
        Decider.SUPPORTED -> R.string.rights_decider_supported_info
        Decider.GUARDIAN -> R.string.rights_decider_guardian_info
        Decider.REPRESENTATIVE -> R.string.rights_decider_rep_info
    }
)

/** Ehdotetun asetuksen arvo luettavana tekstinä. */
@Composable
private fun settingLabel(setting: SuggestedSetting, value: String): String = when (setting) {
    SuggestedSetting.END_SOUND -> stringResource(if (value == TimeDisplayPrefs.SOUND_OFF) R.string.sug_end_sound_off else R.string.sug_end_sound_on)
    SuggestedSetting.SOON_AUDIO -> stringResource(if (value == RunPreferences.AUDIO_SILENT) R.string.sug_soon_silent else R.string.sug_soon_audio)
    SuggestedSetting.TIMELINE -> stringResource(
        when (TimelineMode.from(value)) {
            TimelineMode.FULL -> R.string.sug_timeline_full
            TimelineMode.NEXT -> R.string.sug_timeline_next
            TimelineMode.NONE -> R.string.sug_timeline_none
        }
    )
    SuggestedSetting.SHOW_TIMES -> stringResource(if (value.toBoolean()) R.string.sug_times_on else R.string.sug_times_off)
    SuggestedSetting.TIME_MODE -> stringResource(
        R.string.sug_time_mode,
        stringResource(
            when (value) {
                TimeDisplayPrefs.CALM -> R.string.wizard_time_calm
                TimeDisplayPrefs.RING -> R.string.wizard_time_ring
                else -> R.string.wizard_time_numbers
            }
        )
    )
    SuggestedSetting.GAP_CARD -> stringResource(if (value == fi.aikapolku.app.data.ClientViewPrefs.GAP_FREE) R.string.sug_gap_free else R.string.sug_gap_other)
    SuggestedSetting.CHANGE_REVEAL -> stringResource(R.string.sug_reveal, revealLabel(ChangeReveal.from(value)))
    SuggestedSetting.WARN_MIN -> stringResource(R.string.sug_warn, value.toIntOrNull() ?: 0)
    SuggestedSetting.MORE_TIME -> stringResource(R.string.sug_more, value.toIntOrNull() ?: 0)
}
