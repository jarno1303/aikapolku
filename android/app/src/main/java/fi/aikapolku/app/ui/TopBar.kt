package fi.aikapolku.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.aikapolku.app.R

/**
 * Sovelluksen yläpalkki kaikissa näkymissä aloitusta lukuun ottamatta: takaisin-nuoli,
 * sivun otsikko ja (kun ohjaajan toiminnot ovat lukossa) lukkopainike aina samassa paikassa.
 */
@Composable
internal fun AppTopBar(
    title: String,
    onBack: () -> Unit,
    showLock: Boolean,
    onUnlock: () -> Unit,
    action: (@Composable () -> Unit)? = null
) {
    val backLabel = stringResource(R.string.back_a11y)
    val lockLabel = stringResource(R.string.ohjaajan_toiminnot_lukittu_avaa_pin)
    // Matalalla ruudulla (puhelin vaakatasossa) ohuempi palkki: sisällölle jää tilaa.
    val low = windowSize() == WindowSize.LOW
    // Ohjaajan rooli samalle riville (vaakatila, havainto 30.11.2026): erillinen ohjaajan palkki
    // jää pois, kun sivun yläpalkki on näkyvissä. Palkki on silloin tumma kuten ohjaajan palkki.
    val role = LocalCompactRoleBar.current
    RegisterPageBar(role)
    val inline = role?.content
    val dark = inline != null
    val ink = if (dark) Color.White else AppColors.Ink
    Surface(color = if (dark) fi.aikapolku.app.caregiver.RoleColors.caregiverBar else AppColors.Background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Ylä- ja sivureunat: vaakatasossa navigointipalkki tai kameran kohta voi olla sivulla.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = if (low) 44.dp else 56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).semantics { contentDescription = backLabel }
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = ink)
            }
            Text(
                title,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
                fontSize = if (low) 18.sp else 21.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CompositionLocalProvider(LocalOnDarkBar provides dark) {
                action?.invoke()
            }
            if (showLock) {
                IconButton(
                    onClick = onUnlock,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = lockLabel }
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = if (dark) fi.aikapolku.app.caregiver.RoleColors.caregiverAccent else AppColors.Teal)
                }
            }
            if (inline != null) {
                // Rooli enintään 60 % rivistä: otsikko ei katoa kapealla matalalla ruudulla.
                Box(Modifier.weight(1.5f, fill = false)) { inline() }
            }
        }
    }
}

/** Sivupalkin kirjanpito: isäntä jättää erillisen ohjaajan palkin pois, kun palkki on näkyvissä. */
@Composable
private fun RegisterPageBar(role: CompactRoleBar?) {
    if (role == null) return
    DisposableEffect(role.pageBars) {
        role.pageBars.intValue++
        onDispose { role.pageBars.intValue-- }
    }
}

/**
 * Aloitussivun yläpalkin paikka (ei sivun otsikkoa). Matalalla ruudulla ohjaajan tilassa tässä
 * näkyy ohjaajan rooli. Paikka on aina samassa Scaffoldin kohdassa kuin [AppTopBar], joten
 * siirryttäessä aloitukseen ja takaisin ohjaajan palkki ei välähdä kahtena tai katoa hetkeksi.
 */
@Composable
internal fun HomeRoleBar() {
    val role = LocalCompactRoleBar.current
    RegisterPageBar(role)
    val inline = role?.content ?: return
    Surface(color = fi.aikapolku.app.caregiver.RoleColors.caregiverBar, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = 44.dp)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { inline() }
    }
}

/**
 * Ohjaajan roolin tiivis esitys sivun yläpalkissa (puhelin vaakatasossa, 30.11.2026).
 * [content] = roolin tiedot ja "Asiakkaaksi" (null = erillinen palkki on käytössä).
 * [pageBars] = näkyvien sivupalkkien määrä; laskuri, koska sivua vaihdettaessa uusi palkki voi
 * rekisteröityä ennen vanhan poistumista. Isäntä jättää erillisen palkin pois, kun määrä > 0.
 */
internal class CompactRoleBar(
    val pageBars: MutableIntState,
    val content: (@Composable () -> Unit)?
)

internal val LocalCompactRoleBar = compositionLocalOf<CompactRoleBar?> { null }

/** Yläpalkin toiminto tummalla pohjalla (ohjaajan tila vaakatasossa): kuvakkeiden väri. */
internal val LocalOnDarkBar = compositionLocalOf { false }

/**
 * Sisäkkäiset näkymät (esim. päiväohjelman muokkain) voivat vaihtaa yläpalkin otsikon:
 * `ScreenTitle("Uusi päiväohjelma")`. Otsikko palautuu, kun näkymä poistuu.
 */
internal val LocalTitleOverride = compositionLocalOf<MutableState<String?>?> { null }

@Composable
internal fun ScreenTitle(title: String) {
    val holder = LocalTitleOverride.current ?: return
    DisposableEffect(title) {
        holder.value = title
        onDispose { if (holder.value == title) holder.value = null }
    }
}

/**
 * Sisäkkäinen näkymä voi ottaa yläpalkin takaisin-nuolen omaan käyttöönsä (esim. muokkain:
 * edelliseen vaiheeseen tai "Hylätäänkö muutokset?"), jottei nuoli ohita sen omaa logiikkaa.
 */
internal val LocalBackOverride = compositionLocalOf<MutableState<(() -> Unit)?>?> { null }

@Composable
internal fun BackOverride(action: () -> Unit) {
    val holder = LocalBackOverride.current ?: return
    val current = androidx.compose.runtime.rememberUpdatedState(action)
    DisposableEffect(Unit) {
        val wrapper: () -> Unit = { current.value() }
        holder.value = wrapper
        onDispose { if (holder.value === wrapper) holder.value = null }
    }
}

/** Näkymäkohtainen toiminto yläpalkin oikeaan reunaan (esim. ohjeen ⓘ). */
internal val LocalTopBarAction = compositionLocalOf<MutableState<(@Composable () -> Unit)?>?> { null }

@Composable
internal fun TopBarAction(content: @Composable () -> Unit) {
    val holder = LocalTopBarAction.current ?: return
    val current = androidx.compose.runtime.rememberUpdatedState(content)
    DisposableEffect(Unit) {
        val wrapper: @Composable () -> Unit = { current.value() }
        holder.value = wrapper
        onDispose { if (holder.value === wrapper) holder.value = null }
    }
}

/**
 * Sivun vieritys sisäkkäisille näkymille: aikajanan raahaus vierittää sivua, kun kohta
 * viedään lähelle näkyvän alueen ylä- tai alareunaa. [viewportTop]/[viewportBottom] =
 * vieritettävän alueen rajat ikkunassa (pikseleinä).
 */
internal class PageScroll(val state: androidx.compose.foundation.ScrollState) {
    var viewportTop by androidx.compose.runtime.mutableFloatStateOf(0f)
    var viewportBottom by androidx.compose.runtime.mutableFloatStateOf(0f)
}

internal val LocalPageScroll = compositionLocalOf<PageScroll?> { null }
