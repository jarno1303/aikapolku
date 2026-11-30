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
import fi.aikapolku.app.ui.windowSize
import fi.aikapolku.app.ui.WindowSize
import fi.aikapolku.app.ui.AdaptiveAlertDialog
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import fi.aikapolku.app.data.SelfSettings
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

    /** Avoimen kierroksen tallentava takaisin (yläpalkin nuoli kutsuu tätä). */
    var back: (() -> Unit)? = null
}

/**
 * Ohjatun aloituksen jälkeen: kenen asukaskierros tehdään ensin (muut myöhemmin).
 * Matalalla ruudulla koko näytön ikkuna ja nimet rinnakkain, jotta ne näkyvät heti (30.11.2026).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoundOfferDialog(ids: List<String>, profiles: List<Profile>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val low = windowSize() == WindowSize.LOW
    AdaptiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.round_offer_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.round_offer_text), fontSize = 15.sp)
                val unnamed = stringResource(R.string.profile_unnamed)
                fun nameOf(id: String) = profiles.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: unnamed
                if (low) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ids.forEach { id -> RoundPickButton(nameOf(id), Modifier.widthIn(min = 140.dp), oneLine = true) { onPick(id) } }
                    }
                } else {
                    ids.forEach { id -> RoundPickButton(nameOf(id), Modifier.fillMaxWidth(), oneLine = false) { onPick(id) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.round_later)) } }
    )
}

@Composable
private fun RoundPickButton(name: String, modifier: Modifier, oneLine: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp).testTag(ROUND_OFFER_PICK_TAG)) {
        // Rinnakkain (vaakatila) yhdellä rivillä; pystyssä pitkä nimi rivittyy kuten ennen.
        if (oneLine) Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) else Text(name)
    }
}

/** Asukaskierroksen tarjouksen nimipainikkeet (laitetesti tarkistaa, että ne näkyvät vaakatilassa). */
internal const val ROUND_OFFER_PICK_TAG = "round_offer_pick"

/**
 * Asukaskierros (30.11.2026): yksi kysymys kerrallaan, asukas kerrallaan. Vastaukset tallentuvat
 * kunkin kysymyksen jälkeen, ja kesken jäänyt kierros jatkuu samasta kohdasta.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResidentRoundScreen(profileId: String, startAt: Int?, onClose: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val store = remember(profileId) { ResidentInfoStore(app, profileId) }
    var info by remember(profileId) { mutableStateOf(store.load()) }
    // Valmis kierros avautuu alusta (muokkaus), kesken jäänyt samasta kysymyksestä.
    var step by rememberSaveable(profileId) {
        mutableIntStateOf((startAt ?: if (info.roundDone) 0 else info.roundStep).coerceIn(0, ResidentRound.STEPS - 1))
    }
    val name = remember(profileId) { ProfileStore.list(app).firstOrNull { it.id == profileId }?.name.orEmpty() }

    // Kysymys 1: uudet omat kohdat (lisätään viikkoon, kun jatketaan).
    var ownItems by remember(profileId) { mutableStateOf(listOf<MealSpec>()) }
    val ownCount = remember(profileId, step) { WeekStore(app, profileId).load().events.size }
    // Kysymys 4: ehdotukset ja vahvistus.
    // Vain todelliset muutokset; äänitetty ennakkovaroitus ei vaihdu hiljaiseksi ilman ohjaajan rastia.
    fun suggestionsNow(stressors: Set<Stressor>) = StressSuggestions.forStressors(stressors)
        .filter { it.value != StressSuggestions.current(app, profileId, it.setting) }
    var chosen by remember(profileId) {
        mutableStateOf(suggestionsNow(info.stressors).filterNot { it.setting == SuggestedSetting.SOON_AUDIO && StressSuggestions.current(app, profileId, it.setting) == RunPreferences.AUDIO_RECORDED }.map { it.setting }.toSet())
    }
    // Vapaa teksti muistissa; tallennetaan kysymystä vaihdettaessa.
    var note by remember(profileId) { mutableStateOf(info.stressNote) }
    var applied by remember(profileId) { mutableStateOf(false) }
    // Kysymys 5: muutoksista kertominen.
    var reveal by remember(profileId) { mutableStateOf(ChangeStore(app, profileId).lastReveal) }
    // Kysymys 6: oikeudet (tallennetaan lokin kanssa).
    var rights by remember(profileId) { mutableStateOf(info.rights) }
    var self by remember(profileId) { mutableStateOf(SelfSettings.load(app, profileId)) }
    val selfSaved = remember(profileId) { mutableStateOf(SelfSettings.load(app, profileId)) }
    // Vahvistettu ehdotus (esim. lisäaika) näkyy heti myös kysymyksessä 6.
    androidx.compose.runtime.LaunchedEffect(applied) {
        if (applied) {
            val fresh = SelfSettings.load(app, profileId)
            self = fresh
            selfSaved.value = fresh
        }
    }
    // Muutoksen tekijän nimikirjaimet: aina tyhjänä (ei edellisen tarkistajan nimiä).
    var initials by remember(profileId) { mutableStateOf("") }
    val rightsChanged = rights != info.rights || self != selfSaved.value
    val rightsBlocked = (rights.decider == Decider.REPRESENTATIVE && !rights.representativeChecked) || (rightsChanged && initials.isBlank())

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
            3 -> if (ResidentRound.note(note) != info.stressNote) persist(info.copy(stressNote = ResidentRound.note(note)))
            4 -> ChangeStore(app, profileId).setDefaultReveal(reveal)
            // Kesken (edustajan määräys tarkistamatta tai nimikirjaimet puuttuvat): ei tallenneta.
            5 -> if (rightsChanged && !rightsBlocked) {
                val saved = saveRights(context, profileId, info.rights, rights, selfSaved.value, self, initials)
                persist(info.copy(rights = saved))
                selfSaved.value = self
                rights = saved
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
    val laterNow = androidx.compose.runtime.rememberUpdatedState(::later)
    DisposableEffect(profileId) {
        ResidentRoundSession.back = { laterNow.value() }
        onDispose { ResidentRoundSession.back = null }
    }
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
            AddItemButton(profileId) { item -> ownItems = ownItems + item.copy(days = setOf(1), weekend = null) }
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
                AddItemButton(profileId) { item ->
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
                            chosen = suggestionsNow(next).map { it.setting }.toSet()
                            applied = false
                        },
                        label = { Text(stressorLabel(s)) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(ResidentInfo.NOTE_MAX) },
                label = { Text(stringResource(R.string.round_stress_other)) },
                placeholder = { Text(stringResource(R.string.round_stress_other_hint)) },
                supportingText = { Text(stringResource(R.string.round_stress_other_rule, note.length, ResidentInfo.NOTE_MAX)) },
                modifier = Modifier.fillMaxWidth()
            )
            val suggestions = remember(info.stressors, applied) { suggestionsNow(info.stressors) }
            if (suggestions.isNotEmpty() || applied) {
                SuggestionList(profileId, suggestions, chosen, applied, onToggle = { s -> chosen = if (s in chosen) chosen - s else chosen + s; applied = false })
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
        5 -> RightsEditor(rights, self, initials, rightsChanged, onRights = { rights = it }, onSelf = { self = it }, onInitials = { initials = it.take(10) })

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
            enabled = !(step == 5 && rightsBlocked)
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
private fun SuggestionList(profileId: String, suggestions: List<Suggestion>, chosen: Set<SuggestedSetting>, applied: Boolean, onToggle: (SuggestedSetting) -> Unit) {
    val app = LocalContext.current.applicationContext
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.round_suggestions_title), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            suggestions.forEach { s ->
                val now = remember(s, applied) { StressSuggestions.current(app, profileId, s.setting) }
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
 * koottuna, puskurissa), mikä säilyy aina asukkaalla ja tarkistus. Tallennus ja loki:
 * [saveRights]. Muutos vaatii tekijän nimikirjaimet.
 */
@Composable
internal fun RightsEditor(
    rights: RightsCard,
    self: SelfSettings,
    initials: String,
    changed: Boolean,
    onRights: (RightsCard) -> Unit,
    onSelf: (SelfSettings) -> Unit,
    onInitials: (String) -> Unit
) {
    Text(stringResource(R.string.rights_info), fontSize = 14.sp, color = AppColors.Muted)
    Text(stringResource(R.string.rights_decider), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    Decider.entries.forEach { d ->
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .selectable(selected = rights.decider == d, role = Role.RadioButton) {
                    // Edustajan tarkistus koskee vain edustajaa: muu valinta nollaa sen.
                    onRights(rights.copy(decider = d, representativeChecked = d == Decider.REPRESENTATIVE && rights.representativeChecked))
                },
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
    Text(stringResource(R.string.rights_done), fontSize = 15.sp)
    val doneModes = listOf(RunPreferences.DONE_ALWAYS, RunPreferences.DONE_CONFIRM, RunPreferences.DONE_AFTER_TIME)
    SegmentedChoice(
        options = listOf(stringResource(R.string.rights_done_always), stringResource(R.string.rights_done_confirm), stringResource(R.string.rights_done_after)),
        selected = doneModes.indexOf(self.doneMode).coerceAtLeast(0),
        onSelect = { onSelf(self.copy(doneMode = doneModes[it])) }
    )
    SwitchRow(stringResource(R.string.rights_more), self.moreAllowed) { on ->
        onSelf(self.copy(moreMinutes = if (on) MoreTime.MINUTES_DEFAULT else 0))
    }
    SwitchRow(stringResource(R.string.rights_own_state), self.ownState) { onSelf(self.copy(ownState = it)) }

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
        value = initials, onValueChange = onInitials, singleLine = true,
        label = { Text(stringResource(R.string.rights_initials)) },
        supportingText = { if (changed && initials.isBlank()) Text(stringResource(R.string.rights_initials_needed), color = AppColors.Change) },
        modifier = Modifier.fillMaxWidth()
    )
    SecondaryButton(
        stringResource(R.string.rights_mark_reviewed),
        { onRights(rights.copy(lastReview = LocalDate.now(), reviewedBy = initials.trim().take(10))) },
        modifier = Modifier.fillMaxWidth(),
        enabled = initials.isNotBlank()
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

/** Tallentaa kortin ja asukkaan omat asetukset ja kirjaa muutokset lokiin (kuka = nimikirjaimet, milloin). */
internal fun saveRights(
    context: android.content.Context,
    profileId: String,
    old: RightsCard,
    new: RightsCard,
    oldSelf: SelfSettings,
    newSelf: SelfSettings,
    by: String
): RightsCard {
    fun describe(c: RightsCard, s: SelfSettings): List<String> = listOfNotNull(
        context.getString(R.string.rights_log_decider, context.getString(deciderRes(c.decider))),
        if (c.decider == Decider.REPRESENTATIVE && c.representativeChecked) context.getString(R.string.rights_rep_checked) else null,
        context.getString(R.string.rights_log_interval, c.reviewMonths),
        c.lastReview?.let { context.getString(R.string.rights_log_reviewed, "${it.dayOfMonth}.${it.monthValue}.${it.year}") },
        context.getString(R.string.rights_log_done, context.getString(doneRes(s.doneMode))),
        context.getString(if (s.moreAllowed) R.string.rights_log_more_on else R.string.rights_log_more_off),
        context.getString(if (s.ownState) R.string.rights_log_own_on else R.string.rights_log_own_off)
    )
    if (newSelf != oldSelf) SelfSettings.save(context.applicationContext, profileId, oldSelf, newSelf)
    val before = describe(old, oldSelf)
    val changes = describe(new, newSelf).filter { it !in before }
    if (changes.isEmpty()) return new.copy(log = old.log)
    return ResidentRound.withLog(new.copy(log = old.log), RightsLogEntry(ResidentInfoStore.now(), by.trim().take(10), changes.joinToString("; ")))
}

private fun doneRes(mode: String): Int = when (mode) {
    RunPreferences.DONE_ALWAYS -> R.string.rights_done_always
    RunPreferences.DONE_AFTER_TIME -> R.string.rights_done_after
    else -> R.string.rights_done_confirm
}

/** Oikeudet ja päätökset -kortti erillisenä ikkunana (asukkaan asetuksista), loki mukana. Peruuta ei muuta mitään. */
@Composable
internal fun RightsCardDialog(profileId: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val store = remember(profileId) { ResidentInfoStore(app, profileId) }
    val info = remember(profileId) { store.load() }
    val savedSelf = remember(profileId) { SelfSettings.load(app, profileId) }
    var rights by remember(profileId) { mutableStateOf(info.rights) }
    var self by remember(profileId) { mutableStateOf(savedSelf) }
    var initials by remember(profileId) { mutableStateOf("") }
    val changed = rights != info.rights || self != savedSelf
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rights_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RightsEditor(rights, self, initials, changed, onRights = { rights = it }, onSelf = { self = it }, onInitials = { initials = it.take(10) })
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
                enabled = changed && initials.isNotBlank() && !(rights.decider == Decider.REPRESENTATIVE && !rights.representativeChecked),
                onClick = {
                    store.save(store.load().copy(rights = saveRights(context, profileId, info.rights, rights, savedSelf, self, initials)))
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
