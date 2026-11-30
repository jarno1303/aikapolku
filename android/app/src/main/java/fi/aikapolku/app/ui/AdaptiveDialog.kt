package fi.aikapolku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Vahvistusikkuna, joka mahtuu myös matalalle ruudulle (havainto 30.11.2026: puhelimen
 * vaakatilassa asukaskierroksen tarjouksen nimet ja poiston varoitus jäivät piiloon).
 *
 * Tavallisesti sama kuin [AlertDialog]. Matalalla ruudulla ([WindowSize.LOW]) ikkuna täyttää
 * näytön: ohjaajan rooli ylhäällä (ohjaajan tilassa), otsikko ja sisältö vasemmalla ja painikkeet
 * oikealla allekkain aina näkyvissä.
 *
 * [text] saa rajatun korkeuden; pitkä sisältö vierittää itse (`verticalScroll`) kuten
 * tavallisessa ikkunassakin. Ikkuna perii FLAG_SECURE-asetuksen sovelluksen ikkunasta.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdaptiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    if (windowSize() != WindowSize.LOW) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            dismissButton = dismissButton,
            title = title,
            text = text
        )
        return
    }
    val role = LocalCompactRoleBar.current?.content
    Dialog(
        onDismissRequest = onDismissRequest,
        // Ikkuna koko näytölle reunasta reunaan; järjestelmäalueet ja näppäimistö väistetään itse
        // (windowInsetsPadding). Ilman tätä ikkuna siirtyi tilarivin ja kameran verran ja painikkeet
        // jäivät osin ruudun ulkopuolelle (laitetesti 30.11.2026).
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = AlertDialogDefaults.containerColor,
            contentColor = AlertDialogDefaults.textContentColor
        ) {
            Column(Modifier.fillMaxSize()) {
                // Ohjaajan rooli ja "Asiakkaaksi" näkyvät myös ikkunan ollessa auki (ikkuna peittää palkit).
                if (role != null) {
                    Surface(color = fi.aikapolku.app.caregiver.RoleColors.caregiverBar, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                                .heightIn(min = 44.dp)
                                .padding(start = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) { role() }
                    }
                }
                // Sisältö vasemmalla, painikkeet oikealla allekkain: matalalla ruudulla sisällölle
                // jää korkeutta myös näppäimistön ollessa auki (otsikko piiloon kirjoitettaessa).
                val imeOpen = WindowInsets.isImeVisible
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .windowInsetsPadding(
                            if (role != null) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            else WindowInsets.safeDrawing
                        )
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = Adaptive.MAX_CONTENT_WIDTH + 200.dp)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (title != null && !imeOpen) {
                            Box(Modifier.semantics { heading() }) {
                                CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.titleContentColor) {
                                    ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            if (text != null) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.widthIn(min = 140.dp, max = 220.dp).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.End
                    ) {
                        confirmButton()
                        dismissButton?.invoke()
                    }
                }
            }
        }
    }
}
