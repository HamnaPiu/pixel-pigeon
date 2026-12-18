package app.pixelpigeon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.pixelpigeon.ui.Page
import app.pixelpigeon.ui.Panel
import app.pixelpigeon.ui.PrimaryButton
import app.pixelpigeon.ui.SecondaryButton
import app.pixelpigeon.ui.StampShape

@Composable
private fun Card(badge: String, color: Color, title: Int, body: Int) {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(56.dp).background(color, StampShape(3f)), contentAlignment = Alignment.Center) {
                Text(badge, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun HowScreen(onBack: () -> Unit) {
    Page(stringResource(R.string.how), onBack) {
        Card("1", Color(0xFFBC3A22), R.string.how_1_title, R.string.how_1_body)
        Card("2", Color(0xFF2C5698), R.string.how_2_title, R.string.how_2_body)
        Card("3", Color(0xFF226B45), R.string.how_3_title, R.string.how_3_body)
    }
}

/** Badge colours follow each goal's official SDG colour, darkened where white text needs contrast. */
@Composable
fun WhyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Page(stringResource(R.string.why), onBack) {
        Text(stringResource(R.string.why_lead), style = MaterialTheme.typography.headlineSmall)
        Card("9", Color(0xFFB85412), R.string.sdg9_title, R.string.sdg9_body)
        Card("10", Color(0xFFC01F63), R.string.sdg10_title, R.string.sdg10_body)
        Card("11", Color(0xFF9A6300), R.string.sdg11_title, R.string.sdg11_body)
        Card("13", Color(0xFF3F7E44), R.string.sdg13_title, R.string.sdg13_body)
        Card("4", Color(0xFFC5192D), R.string.sdg4_title, R.string.sdg4_body)
        Text(stringResource(R.string.why_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.privacy_body))
        SecondaryButton(stringResource(R.string.open_settings), { openAppSettings(context) })
        Text(
            stringResource(R.string.font_credit) + "  v" + appVersion(context),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SelfTestScreen(onBack: () -> Unit, onSend: (Int) -> Unit) {
    Page(stringResource(R.string.selftest), onBack) {
        Text(stringResource(R.string.selftest_body))
        for (size in listOf(20, 100, 500)) {
            PrimaryButton(stringResource(R.string.selftest_send, size), { onSend(size) })
        }
    }
}

@Composable
fun EmergencyScreen(onBack: () -> Unit, onReady: (String) -> Unit) {
    var meeting by rememberSaveable { mutableStateOf("") }
    var contacts by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    val headings = listOf(
        stringResource(R.string.emergency),
        stringResource(R.string.em_meeting),
        stringResource(R.string.em_contacts),
        stringResource(R.string.em_notes),
    )
    Page(headings[0], onBack) {
        Text(stringResource(R.string.em_intro))
        OutlinedTextField(meeting, { meeting = it }, Modifier.fillMaxWidth(), label = { Text(headings[1]) })
        OutlinedTextField(contacts, { contacts = it }, Modifier.fillMaxWidth(), label = { Text(headings[2]) }, minLines = 3)
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text(headings[3]) }, minLines = 3)
        PrimaryButton(
            stringResource(R.string.em_create),
            {
                val sections = listOf(meeting, contacts, notes).mapIndexed { i, value ->
                    if (value.isBlank()) "" else "\n${headings[i + 1]}\n${value.trim()}\n"
                }
                onReady(headings[0] + "\n" + sections.joinToString(""))
            },
            enabled = meeting.isNotBlank() || contacts.isNotBlank() || notes.isNotBlank(),
        )
    }
}
