package fi.aikapolku.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * AikaPolun yhteiset käyttöliittymäosat. Säännöt (ks. docs/UX_TARKISTUSLISTA.md):
 * - yksi päätoiminto näkymää kohden: PrimaryButton
 * - muut toiminnot: SecondaryButton tai valintarivi (ChoiceRow), ei tekstilinkkilistoja
 * - 2–3 vaihtoehdon valinta: SegmentedChoice
 * - harvinaiset rivikohtaiset toiminnot: OverflowMenu (⋮)
 * - kuvakkeet: Icons.Rounded ja AppIcons, ei emojeja
 */

/** Näkymän päätoiminto: täytetty, 56 dp korkea. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Teal, contentColor = Color.White)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Box(Modifier.width(8.dp))
        }
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Toissijainen toiminto: ääriviivapainike, valinnainen kuvake. */
@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Teal)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Box(Modifier.width(8.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Valinta kahdesta tai kolmesta vaihtoehdosta: yhtenäinen "segmentoitu" valitsin. Jos jokin
 * vaihtoehto ei mahdu riville kokonaan (esim. "Automaattinen" neljän joukossa), vaihtoehdot
 * näytetään allekkain: tekstiä ei katkaista ("Aut…") eikä sanaa rivitetä kesken.
 */
@Composable
internal fun SegmentedChoice(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val fontSize = if (options.size > 2) 15.sp else 16.sp
    val style = androidx.compose.ui.text.TextStyle(fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        // Lohkon leveys: koko leveys − reunat (2 × 4 dp) − välit (4 dp) jaettuna; tekstille jää − 2 × 8 dp.
        val slot = (maxWidth - 8.dp - 4.dp * (options.size - 1)) / options.size - 16.dp
        val widest = options.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0
        val fits = with(density) { widest.toDp() } <= slot
        val item: @Composable (Int, String, Modifier) -> Unit = { index, label, itemModifier ->
            val isSelected = index == selected
            Box(
                modifier = itemModifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) AppColors.Teal else Color.Transparent)
                    .clickable { onSelect(index) }
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    },
                contentAlignment = if (fits) Alignment.Center else Alignment.CenterStart
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = if (fits) 8.dp else 14.dp, vertical = 6.dp),
                    color = if (isSelected) Color.White else AppColors.Teal,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (fits) TextAlign.Center else TextAlign.Start
                )
            }
        }
        if (fits) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(shape).background(AppColors.TealSoft).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { index, label -> item(index, label, Modifier.weight(1f)) }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().clip(shape).background(AppColors.TealSoft).padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { index, label -> item(index, label, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/** Rivi, jossa on kuva tai kuvake, otsikko ja valinnainen alateksti; koko rivi on painike. */
@Composable
internal fun ChoiceRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = AppColors.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 13.sp, color = AppColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
}

/** Kuvake ympyrässä rivin alkuun (esim. valintaikkunan toiminnot). */
@Composable
internal fun RowIcon(icon: ImageVector) {
    Box(
        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(AppColors.TealSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AppColors.Teal, modifier = Modifier.size(24.dp))
    }
}

/** Rivin harvinaiset toiminnot (Muokkaa, Kopioi, Poista …) ⋮-valikon takana. */
@Composable
internal fun OverflowMenu(
    contentDescription: String,
    items: List<Pair<String, () -> Unit>>
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.size(48.dp).semantics { this.contentDescription = contentDescription }
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = AppColors.Muted)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 17.sp) },
                    onClick = {
                        open = false
                        action()
                    }
                )
            }
        }
    }
}

/** Ohjeen avaus: ⓘ-kuvake. Pidemmät selitykset ovat tämän takana, eivät näkymässä. */
@Composable
internal fun InfoButton(contentDescription: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { this.contentDescription = contentDescription }
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = if (LocalOnDarkBar.current) fi.aikapolku.app.caregiver.RoleColors.caregiverAccent else AppColors.Teal, modifier = Modifier.size(26.dp))
    }
}

/** Kuvakepainike pyöreällä taustalla (esim. ajastimen ohjaimet). */
@Composable
internal fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    container: Color = Color.Transparent,
    tint: Color = AppColors.Ink
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}
