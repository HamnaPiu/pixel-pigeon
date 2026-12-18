package app.pixelpigeon

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.pixelpigeon.core.Protocol
import app.pixelpigeon.core.loopLengthFor
import app.pixelpigeon.ui.IconAction
import app.pixelpigeon.ui.Page
import app.pixelpigeon.ui.Panel
import app.pixelpigeon.ui.PassphraseField
import app.pixelpigeon.ui.PrimaryButton
import app.pixelpigeon.ui.SecondaryButton
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun ComposeScreen(vm: SendViewModel, onBack: () -> Unit, onStarted: () -> Unit) {
    var writing by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.load(it) }
    val draft = vm.draft

    Page(stringResource(R.string.send_title), onBack) {
        vm.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        when {
            vm.busy -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator()
                Spacer(Modifier.width(16.dp))
                Text(stringResource(R.string.preparing))
            }
            draft == null && writing -> {
                OutlinedTextField(
                    note, { note = it },
                    label = { Text(stringResource(R.string.note_label)) },
                    minLines = 6, modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    stringResource(R.string.use_note),
                    {
                        vm.useText(note)
                        writing = false
                    },
                    enabled = note.isNotBlank(),
                )
            }
            draft == null -> {
                PrimaryButton(stringResource(R.string.pick_files), { picker.launch(arrayOf("*/*")) }, icon = R.drawable.ic_file)
                Text(
                    stringResource(R.string.pick_files_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SecondaryButton(stringResource(R.string.type_note), { writing = true }, icon = R.drawable.ic_note)
            }
            else -> {
                Panel {
                    Text(draft.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(formatBytes(draft.bytes.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val seconds = loopLengthFor(draft.bytes.size, vm.chunkSize) / vm.fps
                    Text(stringResource(R.string.estimate, formatDuration(seconds)))
                    if (draft.bytes.size > SOFT_LIMIT_BYTES) {
                        Text(stringResource(R.string.large_warning), color = MaterialTheme.colorScheme.error)
                    }
                }
                if (draft.isShrinkable() && vm.original == null) {
                    PrimaryButton(stringResource(R.string.send_smaller), vm::shrink)
                }
                vm.original?.let { original ->
                    Text(
                        stringResource(R.string.smaller_note, formatBytes(original.bytes.size)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SecondaryButton(stringResource(R.string.send_original), vm::useOriginal)
                }
                SecondaryButton(stringResource(R.string.change), vm::clear)
                SpeedControls(vm)
                PassphraseField(
                    vm.passphrase, { vm.passphrase = it },
                    stringResource(R.string.passphrase_optional),
                    error = if (vm.passphraseTooShort) {
                        stringResource(R.string.passphrase_short, Protocol.MIN_PASSPHRASE_LENGTH)
                    } else {
                        null
                    },
                )
                Text(
                    stringResource(R.string.passphrase_warning),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PrimaryButton(stringResource(R.string.release), { vm.start(onStarted) }, enabled = !vm.passphraseTooShort)
            }
        }
    }
}

@Composable
private fun SpeedControls(vm: SendViewModel) {
    Column {
        val speed = stringResource(R.string.speed, vm.fps)
        Text(speed, style = MaterialTheme.typography.titleMedium)
        Slider(
            value = vm.fps.toFloat(),
            onValueChange = { vm.updateFps(it.roundToInt()) },
            valueRange = MIN_FPS.toFloat()..MAX_FPS.toFloat(),
            modifier = Modifier.semantics { contentDescription = speed },
        )
        val density = stringResource(R.string.density, vm.chunkSize)
        Text(density, style = MaterialTheme.typography.titleMedium)
        var index by remember(vm.chunkSize) {
            mutableStateOf(CHUNK_SIZES.indexOf(vm.chunkSize).coerceAtLeast(0).toFloat())
        }
        Slider(
            value = index,
            onValueChange = { index = it },
            onValueChangeFinished = { vm.updateChunkSize(CHUNK_SIZES[index.roundToInt()]) },
            valueRange = 0f..(CHUNK_SIZES.size - 1).toFloat(),
            steps = CHUNK_SIZES.size - 2,
            modifier = Modifier.semantics { contentDescription = density },
        )
        Text(
            stringResource(R.string.reliability_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Keeps the screen awake and as bright as possible while codes are showing. */
@Composable
private fun BrightScreen(fullscreen: Boolean) {
    val view = LocalView.current
    val window = (LocalContext.current as Activity).window
    DisposableEffect(Unit) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = 1f }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }
    DisposableEffect(fullscreen) {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { bars.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

@Composable
fun StreamScreen(vm: SendViewModel, onBack: () -> Unit) {
    val transfer = vm.transfer ?: return
    val owner = LocalLifecycleOwner.current
    BrightScreen(vm.fullscreen)
    BackHandler(enabled = vm.fullscreen) { vm.fullscreen = false }
    LaunchedEffect(transfer, vm.fps, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1000L / vm.fps)
                vm.advance()
            }
        }
    }

    val matrix = remember(transfer, vm.position) {
        Encoder.encode(transfer.frameAt(vm.position), ErrorCorrectionLevel.L).matrix
    }
    val description = stringResource(R.string.qr_description)

    if (vm.fullscreen) {
        val leave = stringResource(R.string.exit_fullscreen)
        Box(
            Modifier.fillMaxSize().background(Color.White).clickable(onClickLabel = leave) { vm.fullscreen = false },
            contentAlignment = Alignment.Center,
        ) {
            QrCode(matrix, Modifier.fillMaxSize().semantics { contentDescription = description })
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_close, stringResource(R.string.close), onBack)
            Text(
                // A locked manifest carries no name, so show the sender's own copy of it.
                vm.draft?.name.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconAction(R.drawable.ic_expand, stringResource(R.string.fullscreen), { vm.fullscreen = true })
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val side = min(maxWidth, maxHeight * 0.75f)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                QrCode(matrix, Modifier.width(side).aspectRatio(1f).semantics { contentDescription = description })
                Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.frame_counter, vm.position % transfer.loopLength + 1, transfer.loopLength) +
                            "  ·  " + stringResource(R.string.loop_counter, vm.position / transfer.loopLength + 1),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryButton(
                            stringResource(if (vm.paused) R.string.resume else R.string.pause),
                            { vm.paused = !vm.paused },
                            Modifier.weight(1f),
                            icon = if (vm.paused) R.drawable.ic_play else R.drawable.ic_pause,
                        )
                        SecondaryButton(
                            stringResource(R.string.restart), vm::restart, Modifier.weight(1f), icon = R.drawable.ic_restart,
                        )
                    }
                    SpeedControls(vm)
                    if (vm.position / vm.fps > 180) {
                        Text(stringResource(R.string.heat_note), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/** Black on white whatever the theme, with whole-pixel modules so edges stay crisp. */
@Composable
private fun QrCode(matrix: ByteMatrix, modifier: Modifier) {
    Canvas(modifier.background(Color.White)) {
        val quiet = 4
        val modules = matrix.width
        val cell = floor(size.minDimension / (modules + quiet * 2))
        val left = floor((size.width - cell * modules) / 2)
        val top = floor((size.height - cell * modules) / 2)
        for (y in 0 until modules) {
            var x = 0
            while (x < modules) {
                if (matrix.get(x, y).toInt() == 1) {
                    var end = x + 1
                    while (end < modules && matrix.get(end, y).toInt() == 1) end++
                    drawRect(Color.Black, Offset(left + x * cell, top + y * cell), Size((end - x) * cell, cell))
                    x = end
                } else {
                    x++
                }
            }
        }
    }
}
