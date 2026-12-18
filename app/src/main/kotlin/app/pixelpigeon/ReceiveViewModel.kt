package app.pixelpigeon

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pixelpigeon.core.Assembler
import app.pixelpigeon.core.Manifest
import app.pixelpigeon.core.Offer
import app.pixelpigeon.core.Outcome
import app.pixelpigeon.core.Protocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class Phase { SCANNING, VERIFYING, LOCKED, DONE, CORRUPT }

enum class SaveState { NONE, SAVED, FAILED }

class ReceiveViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val assembler = Assembler()

    var phase by mutableStateOf(Phase.SCANNING)
        private set
    var manifest by mutableStateOf<Manifest?>(null)
        private set
    var received by mutableIntStateOf(0)
        private set
    var foreignSeen by mutableStateOf(false)
        private set
    var unreadable by mutableStateOf(false)
        private set
    var wrongPassphrase by mutableStateOf(false)
        private set
    var result by mutableStateOf<Outcome.Verified?>(null)
        private set
    var saveState by mutableStateOf(SaveState.NONE)
        private set
    var startedAt by mutableLongStateOf(0L)
        private set
    private var durationMs = 0L
    private var repeats = 0

    var vibrate by mutableStateOf(prefs.getBoolean("vibrate", true))
        private set

    fun updateVibrate(on: Boolean) {
        vibrate = on
        prefs.edit { putBoolean("vibrate", on) }
    }

    fun has(index: Int): Boolean = assembler.has(index)

    fun reset() {
        // The assembler belongs to the worker thread while a file is being checked.
        if (phase == Phase.VERIFYING) return
        assembler.reset()
        clearProgress()
        phase = Phase.SCANNING
        result = null
        saveState = SaveState.NONE
        wrongPassphrase = false
    }

    private fun clearProgress() {
        manifest = null
        received = 0
        startedAt = 0
        repeats = 0
        foreignSeen = false
        unreadable = false
    }

    /** Called on the main thread for every QR code the camera reads. */
    fun onCode(text: String) {
        if (phase != Phase.SCANNING) return
        when (assembler.offer(text)) {
            Offer.ACCEPTED -> {
                if (startedAt == 0L) startedAt = SystemClock.elapsedRealtime()
                manifest = assembler.manifest
                received = assembler.received
                unreadable = false
                if (assembler.isComplete) {
                    durationMs = SystemClock.elapsedRealtime() - startedAt
                    finish(null)
                }
            }
            Offer.DUPLICATE -> repeats++
            Offer.FOREIGN -> foreignSeen = true
            Offer.IGNORED -> if (startedAt == 0L && !text.startsWith("R1")) unreadable = true
        }
    }

    fun unlock(passphrase: String) = finish(passphrase.toCharArray())

    private fun finish(passphrase: CharArray?) {
        phase = Phase.VERIFYING
        wrongPassphrase = false
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) { assembler.finish(passphrase) }
            when (outcome) {
                is Outcome.Verified -> {
                    result = outcome
                    phase = Phase.DONE
                }
                Outcome.NeedsPassphrase -> phase = Phase.LOCKED
                Outcome.WrongPassphrase -> {
                    wrongPassphrase = true
                    phase = Phase.LOCKED
                }
                Outcome.Corrupt -> {
                    clearProgress()
                    phase = Phase.CORRUPT
                }
                Outcome.Incomplete -> phase = Phase.SCANNING
            }
        }
    }

    fun save(uri: Uri) {
        val bytes = result?.bytes ?: return
        viewModelScope.launch {
            saveState = withContext(Dispatchers.IO) {
                try {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                    out?.use { it.write(bytes) }
                    if (out == null) SaveState.FAILED else SaveState.SAVED
                } catch (_: java.io.IOException) {
                    SaveState.FAILED
                } catch (_: SecurityException) {
                    SaveState.FAILED
                }
            }
        }
    }

    fun seconds(): Int = (durationMs / 1000).toInt()

    private fun kilobytesPerSecond(size: Int): Double = size / 1024.0 / (maxOf(durationMs, 1) / 1000.0)

    fun speed(): String = String.format(Locale.US, "%.2f KB/s", kilobytesPerSecond(result?.bytes?.size ?: 0))

    /** Plain-text measurements for the field-test log. */
    fun report(): String {
        val m = manifest ?: return ""
        val file = result ?: return ""
        // A locked file keeps its name out of the report as well.
        val locked = m.enc != Protocol.ENC_NONE
        val name = if (locked) "(locked)" else file.name
        return listOf(
            "Pixel Pigeon ${appVersion(getApplication())}",
            "Receiver: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
            "File: $name (${file.bytes.size} bytes, sent ${m.csize} bytes, ${if (locked) m.enc else m.comp})",
            "Pieces: ${m.chunks} of ${m.chunkSize} bytes",
            String.format(Locale.US, "Time: %.1f s", durationMs / 1000.0),
            String.format(Locale.US, "Throughput: %.2f KB/s", kilobytesPerSecond(file.bytes.size)),
            "Repeated reads: $repeats",
            "Result: verified (SHA-256 match)",
        ).joinToString("\n")
    }
}

fun appVersion(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
