package app.pixelpigeon

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import app.pixelpigeon.ui.AirmailStripe
import app.pixelpigeon.ui.Display
import app.pixelpigeon.ui.PixelPigeon
import app.pixelpigeon.ui.StampButton

@Composable
fun HomeScreen(app: AppViewModel, onSend: () -> Unit, onCatch: () -> Unit) {
    val urdu = LocalConfiguration.current.locales[0].language == "ur"
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        AirmailStripe()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(if (urdu) "en" else "ur"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.switch_language), color = colors.secondary) }
                }
                PixelPigeon(Modifier.width(112.dp))
                Spacer(Modifier.height(16.dp))
                // The name stays English in Urdu, so it keeps its own typeface.
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayMedium.copy(fontFamily = Display))
                Text(stringResource(R.string.tagline), style = MaterialTheme.typography.titleLarge, color = colors.primary)
                Text(stringResource(R.string.subtitle), color = colors.onSurfaceVariant)
                Spacer(Modifier.height(32.dp))
                StampButton(
                    stringResource(R.string.release), stringResource(R.string.release_hint), R.drawable.ic_file,
                    colors.primary, colors.onPrimary, onSend,
                )
                Spacer(Modifier.height(16.dp))
                StampButton(
                    stringResource(R.string.catch_pigeon), stringResource(R.string.catch_hint), R.drawable.ic_camera,
                    colors.onBackground, colors.background, onCatch,
                )
                Spacer(Modifier.height(24.dp))
                HomeLink(R.string.how) { app.open(Screen.HOW) }
                HomeLink(R.string.emergency) { app.open(Screen.EMERGENCY) }
                HomeLink(R.string.selftest) { app.open(Screen.SELFTEST) }
                HomeLink(R.string.why) { app.open(Screen.WHY) }
                Text(
                    stringResource(R.string.footer),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeLink(label: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
