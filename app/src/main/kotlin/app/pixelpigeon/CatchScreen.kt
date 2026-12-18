package app.pixelpigeon

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.pixelpigeon.core.isRiskyFile
import app.pixelpigeon.ui.Page
import app.pixelpigeon.ui.PassphraseField
import app.pixelpigeon.ui.Panel
import app.pixelpigeon.ui.PrimaryButton
import app.pixelpigeon.ui.SecondaryButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

private const val STALL_MILLIS = 8_000L

fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}

private fun cameraGranted(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
fun CatchScreen(vm: ReceiveViewModel, onBack: () -> Unit) {
    Page(stringResource(R.string.catch_pigeon), onBack) {
        when (vm.phase) {
            Phase.SCANNING -> Scanning(vm)
            Phase.VERIFYING -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(stringResource(R.string.verifying), Modifier.padding(16.dp))
            }
            Phase.LOCKED -> Locked(vm)
            Phase.DONE -> Done(vm)
            Phase.CORRUPT -> {
                Text(
                    stringResource(R.string.corrupt_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(stringResource(R.string.corrupt_body))
                PrimaryButton(stringResource(R.string.scan_again), vm::reset)
            }
        }
    }
}

@Composable
private fun Scanning(vm: ReceiveViewModel) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(cameraGranted(context)) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    var torch by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        blocked = !ok && !ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, Manifest.permission.CAMERA)
    }
    // The user may come back from the settings page with the permission switched on.
    LifecycleResumeEffect(Unit) {
        granted = cameraGranted(context)
        onPauseOrDispose {}
    }

    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
        Text(stringResource(R.string.no_camera))
        return
    }
    if (!granted) {
        Panel {
            Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.permission_body))
            if (blocked) Text(stringResource(R.string.permission_blocked), color = MaterialTheme.colorScheme.error)
        }
        if (blocked) {
            PrimaryButton(stringResource(R.string.open_settings), { openAppSettings(context) })
        } else {
            PrimaryButton(stringResource(R.string.allow_camera), { ask.launch(Manifest.permission.CAMERA) })
        }
        return
    }

    val window = (context as Activity).window
    DisposableEffect(Unit) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val view = LocalView.current
    LaunchedEffect(vm.received) {
        if (vm.vibrate && vm.received > 0) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    if (failed) {
        Text(stringResource(R.string.camera_failed), color = MaterialTheme.colorScheme.error)
        PrimaryButton(stringResource(R.string.try_again), { failed = false })
    } else {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.large)) {
            Scanner(torch, vm::onCode, { failed = true }, Modifier.fillMaxSize())
            ScanCorners(Modifier.fillMaxSize().padding(24.dp))
            val label = stringResource(R.string.torch)
            Surface(
                onClick = { torch = !torch },
                shape = MaterialTheme.shapes.large,
                color = if (torch) Color(0xFFFFD466) else Color(0xAA000000),
                contentColor = if (torch) Color.Black else Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).size(48.dp)
                    .semantics { contentDescription = label },
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_torch), null) }
            }
        }
    }

    if (vm.foreignSeen) Text(stringResource(R.string.foreign), color = MaterialTheme.colorScheme.error)
    if (vm.unreadable) Text(stringResource(R.string.unreadable), color = MaterialTheme.colorScheme.error)

    val manifest = vm.manifest
    when {
        manifest != null -> Progress(vm, manifest.chunks)
        vm.received > 0 -> Text(stringResource(R.string.waiting_manifest))
        else -> {
            Text(stringResource(R.string.aim), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.tips), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.vibrate), Modifier.weight(1f))
        Switch(vm.vibrate, vm::updateVibrate)
    }
    if (vm.received > 0 || vm.foreignSeen) SecondaryButton(stringResource(R.string.reset), vm::reset)
}

@Composable
private fun ScanCorners(modifier: Modifier) {
    Canvas(modifier) {
        val length = size.minDimension * 0.12f
        val stroke = 4.dp.toPx()
        for ((x, dx) in listOf(0f to 1f, size.width to -1f)) {
            for ((y, dy) in listOf(0f to 1f, size.height to -1f)) {
                drawLine(Color.White, Offset(x, y), Offset(x + dx * length, y), stroke, StrokeCap.Round)
                drawLine(Color.White, Offset(x, y), Offset(x, y + dy * length), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun Progress(vm: ReceiveViewModel, total: Int) {
    val received = vm.received
    val text = stringResource(R.string.pieces, received, total)
    val percent = if (total == 0) 100 else received * 100 / total
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("$percent%", style = MaterialTheme.typography.displayMedium)
        // TalkBack is told every ten percent, not on every piece.
        val spoken = "${percent / 10 * 10}%"
        Column(
            Modifier.padding(bottom = 6.dp).semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = spoken
            },
        ) {
            Text(text, style = MaterialTheme.typography.titleMedium)
            val elapsed = (SystemClock.elapsedRealtime() - vm.startedAt) / 1000.0
            if (received in 3 until total && elapsed > 1) {
                val left = ceil((total - received) * elapsed / received).toInt()
                Text(
                    stringResource(R.string.time_left, formatDuration(left)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    PieceSheet(total, received, vm::has, text)
    var stalled by remember { mutableStateOf(false) }
    LaunchedEffect(received) {
        stalled = false
        delay(STALL_MILLIS)
        stalled = true
    }
    if (stalled) Text(stringResource(R.string.stalled), color = MaterialTheme.colorScheme.error)
}

/** One cell per piece. Caught pieces are solid; missing ones are small dots, so colour is not the only cue. */
@Composable
private fun PieceSheet(total: Int, received: Int, has: (Int) -> Boolean, description: String) {
    if (total == 0) return
    val caught = MaterialTheme.colorScheme.primary
    val missing = MaterialTheme.colorScheme.outline
    val height = (total / 20 * 12 + 40).coerceAtMost(220)
    Canvas(Modifier.fillMaxWidth().height(height.dp).semantics { contentDescription = description }) {
        // Reading `received` here makes the sheet redraw when a piece lands.
        if (received < 0) return@Canvas
        var cell = floor(sqrt(size.width * size.height / total)).coerceAtMost(22.dp.toPx())
        while (cell > 1f && floor(size.width / cell) * floor(size.height / cell) < total) cell -= 1f
        val columns = floor(size.width / cell).toInt().coerceAtLeast(1)
        val side = cell - (cell * 0.18f).coerceAtLeast(1f)
        for (i in 0 until total) {
            val at = Offset((i % columns) * cell, (i / columns) * cell)
            if (has(i)) {
                drawRect(caught, at, Size(side, side))
            } else {
                drawCircle(missing, side / 5, at + Offset(side / 2, side / 2))
            }
        }
    }
}

@Composable
private fun Locked(vm: ReceiveViewModel) {
    var passphrase by remember { mutableStateOf("") }
    Text(stringResource(R.string.locked_title), style = MaterialTheme.typography.titleLarge)
    PassphraseField(passphrase, { passphrase = it }, stringResource(R.string.passphrase))
    if (vm.wrongPassphrase) Text(stringResource(R.string.wrong_passphrase), color = MaterialTheme.colorScheme.error)
    PrimaryButton(stringResource(R.string.unlock), { vm.unlock(passphrase) }, enabled = passphrase.isNotEmpty())
    SecondaryButton(stringResource(R.string.scan_again), vm::reset)
}

/** The signature moment: a postal cancellation mark stamped over the delivery. */
@Composable
private fun Postmark() {
    val scale = remember { Animatable(1.8f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f)) }
    val ink = MaterialTheme.colorScheme.tertiary
    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = 270.dp, height = 160.dp).scale(scale.value).rotate(-9f)) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.height / 2 - 4.dp.toPx()
                val centre = Offset(radius + 4.dp.toPx(), size.height / 2)
                drawCircle(ink, radius, centre, style = Stroke(4.dp.toPx()))
                drawCircle(ink, radius - 9.dp.toPx(), centre, style = Stroke(1.5.dp.toPx()))
                // Wavy cancellation lines trailing out of the ring.
                val start = centre.x + radius
                val wave = (size.width - start) / 4
                for (line in -2..2) {
                    val path = Path().apply {
                        moveTo(start, centre.y + line * 14.dp.toPx())
                        repeat(4) { relativeQuadraticTo(wave / 2, if (it % 2 == 0) -16f else 16f, wave, 0f) }
                    }
                    drawPath(path, ink, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.verified) + "\n✓",
                    style = MaterialTheme.typography.titleLarge,
                    color = ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Done(vm: ReceiveViewModel) {
    val file = vm.result ?: return
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val mime = file.mime.ifBlank { "application/octet-stream" }
    val contract = remember(mime) { ActivityResultContracts.CreateDocument(mime) }
    val saver = rememberLauncherForActivityResult(contract) { uri -> if (uri != null) vm.save(uri) }
    val copied = stringResource(R.string.copied)
    fun copy(text: String) {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Pixel Pigeon", text)))
            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
        }
    }

    Postmark()
    Text(stringResource(R.string.verified_body), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Panel {
        Text(file.name, style = MaterialTheme.typography.titleLarge)
        Text(formatBytes(file.bytes.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (mime.startsWith("text/")) {
        val text = remember(file) { file.bytes.decodeToString() }
        Panel { Text(text.take(4000)) }
        SecondaryButton(stringResource(R.string.copy_text), { copy(text) })
    }
    var confirmSave by remember(file) { mutableStateOf(false) }
    val risky = isRiskyFile(file.name, mime)
    if (risky) Text(stringResource(R.string.risky_warning), color = MaterialTheme.colorScheme.error)
    PrimaryButton(stringResource(R.string.save), { if (risky) confirmSave = true else saver.launch(file.name) })
    if (confirmSave) {
        AlertDialog(
            onDismissRequest = { confirmSave = false },
            title = { Text(stringResource(R.string.risky_title)) },
            text = { Text(stringResource(R.string.risky_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSave = false
                    saver.launch(file.name)
                }) { Text(stringResource(R.string.save_anyway)) }
            },
            dismissButton = { TextButton(onClick = { confirmSave = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    when (vm.saveState) {
        SaveState.SAVED -> Text(stringResource(R.string.saved) + " ✓", color = MaterialTheme.colorScheme.tertiary)
        SaveState.FAILED -> Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
        SaveState.NONE -> Unit
    }
    Panel {
        Text(stringResource(R.string.details), style = MaterialTheme.typography.titleMedium)
        Stat(R.string.stat_size, formatBytes(file.bytes.size))
        Stat(R.string.stat_time, formatDuration(vm.seconds()))
        Stat(R.string.stat_speed, vm.speed())
        TextButton(onClick = { copy(vm.report()) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.copy_results))
        }
    }
    SecondaryButton(stringResource(R.string.catch_another), vm::reset)
}

@Composable
private fun Stat(label: Int, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(stringResource(label), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
