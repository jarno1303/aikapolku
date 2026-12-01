@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package fi.aikapolku.app.cards

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import fi.aikapolku.app.ui.AppColors
import fi.aikapolku.app.ui.AppIcons
import fi.aikapolku.app.ui.ChoiceRow
import fi.aikapolku.app.ui.OverflowMenu
import fi.aikapolku.app.ui.SecondaryButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R
import fi.aikapolku.app.caregiver.CaregiverSession
import fi.aikapolku.app.data.CardItem
import fi.aikapolku.app.data.CardStore
import fi.aikapolku.app.data.DayTime
import fi.aikapolku.app.data.importCardPhoto
import fi.aikapolku.app.voice.VoiceControls
import java.util.UUID

@Composable
internal fun CardLibraryDialog(onDismiss: () -> Unit, onSelect: (CardItem) -> Unit) =
    CardLibraryDialog(onDismiss, onSelect, null)

@Composable
internal fun CardLibraryDialog(
    onDismiss: () -> Unit,
    onSelect: (CardItem) -> Unit,
    profileId: String?
) {
    val context = LocalContext.current
    val store = remember(context, profileId) {
        CardStore(context.applicationContext, profileId ?: fi.aikapolku.app.data.ProfileStore.currentId(context))
    }

    var cards by remember {
        mutableStateOf(store.loadCards())
    }

    var editing by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }
    var voicePath by remember { mutableStateOf("") }
    var autoPlayVoice by remember { mutableStateOf(false) }
    var dayTime by remember { mutableStateOf(DayTime.ANYTIME) }
    var showBuiltinPicker by remember { mutableStateOf(false) }
    var fromTemplate by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    // Luokka (värikoodaus): null = ei valintaa (oletus), muuten ohjaajan valinta.
    var categoryChoice by remember { mutableStateOf<Pair<Boolean, fi.aikapolku.app.data.Category?>>(false to null) }
    // Muokattavan kortin alkuperäinen nimi: nimen vaihtuessa luokka siirtyy uudelle nimelle.
    var originalName by remember { mutableStateOf("") }
    var deleteCandidate by remember {
        mutableStateOf<CardItem?>(null)
    }

    fun openEditor(card: CardItem?) {
        editingId = card?.id?.takeIf { it.isNotBlank() }
        name = card?.name ?: ""
        description = card?.description ?: ""
        photoPath = card?.photoPath ?: ""
        voicePath = card?.voicePath ?: ""
        autoPlayVoice = card?.autoPlayVoice ?: false
        dayTime = card?.dayTime ?: DayTime.ANYTIME
        categoryChoice = false to null
        originalName = card?.name ?: ""
        errorMessage = ""
        editing = true
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                photoPath = importCardPhoto(context, uri)
                errorMessage = ""
            } catch (error: Exception) {
                errorMessage = context.getString(R.string.kuvan_tallentaminen_ei_onnistunut)
            }
        }
    }

    val takePhoto = rememberTakePhoto(
        onSaved = { photoPath = it; errorMessage = "" },
        onError = { errorMessage = context.getString(R.string.camera_failed) }
    )

    if (!editing && deleteCandidate == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.omat_kortit)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.uusi_kortti),
                        icon = Icons.Rounded.Add,
                        onClick = { openEditor(null) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Rivin napautus valitsee kortin; harvinaiset toiminnot ⋮-valikossa.
                    val menuLabel = stringResource(R.string.muut_toiminnot)
                    val editLabel = stringResource(R.string.edit)
                    val copyLabel = stringResource(R.string.kopioi)
                    val deleteLabel = stringResource(R.string.delete)
                    // Asukkaan mieluisat asiat (asukaskierros) ensimmäisinä, samassa vierityksessä korttien kanssa.
                    val favorites = remember(profileId) {
                        if (profileId == null || profileId == fi.aikapolku.app.data.ProfileStore.currentId(context))
                            fi.aikapolku.app.data.ResidentInfoStore(context.applicationContext).load().favorites else emptyList()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (favorites.isNotEmpty()) {
                            Text(stringResource(R.string.favorites_title), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            favorites.forEach { f ->
                                // Saman niminen oma kortti (ääni, kuvaus) mukaan, jos sellainen on.
                                val own = cards.firstOrNull { it.name == f.name && it.photoPath == f.photo }
                                ChoiceRow(
                                    title = f.name,
                                    onClick = { onSelect(own ?: CardItem("", f.name, "", f.photo)) },
                                    leading = {
                                        CardPhoto(name = f.name, imagePath = f.photo, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)), showCategory = false)
                                    }
                                )
                            }
                        }
                        if (cards.isEmpty()) {
                            Text(
                                stringResource(R.string.ei_viela_tallennettuja_kortteja_luo),
                                color = AppColors.Muted
                            )
                        }
                        run {
                            cards.forEach { card ->
                                ChoiceRow(
                                    title = card.name,
                                    subtitle = card.description,
                                    onClick = { onSelect(card) },
                                    leading = {
                                        CardPhoto(
                                            name = card.name,
                                            imagePath = card.photoPath,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    },
                                    trailing = {
                                        OverflowMenu(
                                            contentDescription = "$menuLabel: ${card.name}",
                                            items = listOf(
                                                editLabel to { openEditor(card) },
                                                copyLabel to { openEditor(card.copy(id = "")) },
                                                deleteLabel to { deleteCandidate = card }
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = {
                Text(
                    if (editingId == null) stringResource(R.string.uusi_kortti)
                    else stringResource(R.string.muokkaa_korttia)
                )
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text(stringResource(R.string.toiminnon_nimi)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            description = it.take(240)
                        },
                        label = { Text(stringResource(R.string.kuvaus_valinnainen)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (photoPath.isNotBlank()) {
                        CardPhoto(
                            name = name,
                            imagePath = photoPath,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    // Oma kuva: ota heti kameralla tai valitse puhelimen kuvista. Valmis kuva erikseen.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton(
                            text = stringResource(R.string.take_photo),
                            icon = AppIcons.Camera,
                            modifier = Modifier.weight(1f),
                            onClick = takePhoto
                        )
                        SecondaryButton(
                            text = stringResource(R.string.photo_short),
                            icon = AppIcons.Image,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CaregiverSession.keepOpenForOwnPicker()
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                    SecondaryButton(
                        text = stringResource(R.string.valmis_kuva_short),
                        icon = Icons.Rounded.Face,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            fromTemplate = false
                            showBuiltinPicker = true
                        }
                    )

                    if (photoPath.isNotBlank()) {
                        TextButton(onClick = { photoPath = "" }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(stringResource(R.string.poista_kortin_kuva), modifier = Modifier.padding(start = 6.dp))
                        }
                    }

                    // Ajankohta: missä ryhmässä kortti näkyy valinnassa (aamu, päivä, ilta, milloin tahansa).
                    Text(
                        stringResource(R.string.card_day_time_label),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Ink
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DayTime.entries.forEach { option ->
                            FilterChip(
                                selected = dayTime == option,
                                onClick = { dayTime = option },
                                label = { Text(stringResource(option.labelRes()), fontSize = 15.sp) }
                            )
                        }
                    }

                    if (name.isNotBlank()) {
                        Text(
                            stringResource(R.string.category_label),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Ink
                        )
                        val resolved = fi.aikapolku.app.data.CategoryStore.resolve(context, name, photoPath) { context.getString(it) }
                        CategoryChooser(if (categoryChoice.first) categoryChoice.second else resolved) { categoryChoice = true to it }
                    }

                    VoiceControls(
                        voicePath = voicePath,
                        autoPlay = autoPlayVoice,
                        onVoicePathChange = { voicePath = it },
                        onAutoPlayChange = { autoPlayVoice = it }
                    )

                    if (errorMessage.isNotBlank()) {
                        Text(
                            errorMessage,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val savedCard = CardItem(
                            id = editingId
                                ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            description = description.trim(),
                            photoPath = photoPath,
                            voicePath = voicePath,
                            autoPlayVoice = autoPlayVoice,
                            dayTime = dayTime
                        )
                        val newKey = fi.aikapolku.app.data.CategoryStore.key(savedCard.name, savedCard.photoPath) { context.getString(it) }
                        if (categoryChoice.first) {
                            fi.aikapolku.app.data.CategoryStore.set(context, newKey, categoryChoice.second)
                        } else if (editingId != null && originalName.isNotBlank() && originalName != savedCard.name) {
                            fi.aikapolku.app.data.CategoryStore.rekey(
                                context,
                                fi.aikapolku.app.data.CategoryStore.key(originalName, savedCard.photoPath) { context.getString(it) },
                                newKey
                            )
                        }

                        store.upsert(savedCard)
                        cards = store.loadCards()
                        editing = false

                        // Paivitetaan myos aktiivinen kortti.
                        onSelect(savedCard)
                    }
                ) {
                    Text(stringResource(R.string.tallenna_ja_valitse))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editing = false }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showBuiltinPicker) {
        BuiltinCardPicker(
            onDismiss = { showBuiltinPicker = false },
            onSelect = { templateId, templateName ->
                if (fromTemplate) {
                    openEditor(null)
                    name = templateName
                    // Valmiin kortin pohjalta tehty kortti saa saman ajankohdan.
                    dayTime = CardArt.templates.firstOrNull { it.id == templateId }?.dayTime ?: DayTime.ANYTIME
                }
                photoPath = "builtin:$templateId"
                showBuiltinPicker = false
                fromTemplate = false
            }
        )
    }

    val target = deleteCandidate

    if (target != null) {
        AlertDialog(
            onDismissRequest = {
                deleteCandidate = null
            },
            title = {
                Text(stringResource(R.string.poistetaanko_kortti))
            },
            text = {
                Text(
                    stringResource(R.string.kortti_poistetaan_korttikirjastosta, target.name)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.delete(target.id)
                        cards = store.loadCards()
                        deleteCandidate = null
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteCandidate = null
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
