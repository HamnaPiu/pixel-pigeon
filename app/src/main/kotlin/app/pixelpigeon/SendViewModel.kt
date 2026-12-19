package app.pixelpigeon

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pixelpigeon.core.Protocol
import app.pixelpigeon.core.Sender
import app.pixelpigeon.core.Transfer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** How fast codes change and how much each carries. Normal and Fast share a piece size, so switching keeps progress. */
enum class Pace(val label: Int, val fps: Int, val chunkSize: Int) {
    RELIABLE(R.string.pace_reliable, 4, 350),
    NORMAL(R.string.pace_normal, 6, Protocol.DEFAULT_CHUNK_SIZE),
    FAST(R.string.pace_fast, 10, Protocol.DEFAULT_CHUNK_SIZE),
}

const val SOFT_LIMIT_BYTES = 300 * 1024
const val SELF_TEST_PREFIX = "pigeon-selftest-"

class SendViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var draft by mutableStateOf<Loaded?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    /** The untouched file, kept while a smaller copy of a photo is selected. */
    var original by mutableStateOf<Loaded?>(null)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    var transfer by mutableStateOf<Transfer?>(null)
        private set
    var position by mutableIntStateOf(0)
        private set
    var paused by mutableStateOf(false)
    var fullscreen by mutableStateOf(false)
    var passphrase by mutableStateOf("")
    val passphraseTooShort: Boolean
        get() = passphrase.isNotEmpty() && passphrase.length < Protocol.MIN_PASSPHRASE_LENGTH

    var pace by mutableStateOf(Pace.entries.find { it.name == prefs.getString("pace", null) } ?: Pace.NORMAL)
        private set
    val fps get() = pace.fps
    val chunkSize get() = pace.chunkSize

    private var job: Job? = null

    fun clear() {
        job?.cancel()
        draft = null
        original = null
        transfer = null
        error = null
        busy = false
        passphrase = ""
    }

    fun load(uris: List<Uri>) {
        if (uris.isEmpty()) return
        clear()
        busy = true
        job = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.load(uris) }
                ensureActive()
                draft = loaded
            } catch (_: FileTooLargeException) {
                error = R.string.too_large
            } catch (_: java.io.IOException) {
                error = R.string.read_failed
            } catch (_: SecurityException) {
                error = R.string.read_failed
            }
            busy = false
        }
    }

    fun useText(text: String, name: String = "note.txt") {
        clear()
        val bytes = text.toByteArray()
        if (bytes.size > Protocol.MAX_FILE_BYTES) error = R.string.too_large
        else draft = Loaded(name, "text/plain", bytes)
    }

    fun useSelfTest(kilobytes: Int) {
        clear()
        // Random bytes do not compress, so the measured speed is the honest worst case.
        draft = Loaded("$SELF_TEST_PREFIX${kilobytes}KB.bin", "application/octet-stream", Random.nextBytes(kilobytes * 1024))
    }

    fun shrink() {
        val file = draft ?: return
        busy = true
        error = null
        job = viewModelScope.launch {
            val small = withContext(Dispatchers.Default) { file.shrunk() }
            ensureActive()
            if (small == null) {
                error = R.string.shrink_failed
            } else {
                original = file
                draft = small
                transfer = null
            }
            busy = false
        }
    }

    fun useOriginal() {
        draft = original ?: return
        original = null
        transfer = null
    }

    fun start(onReady: () -> Unit) {
        val file = draft ?: return
        if (passphraseTooShort) return
        job?.cancel()
        busy = true
        val size = chunkSize
        val secret = passphrase.toCharArray().takeIf { it.isNotEmpty() }
        job = viewModelScope.launch {
            val prepared = withContext(Dispatchers.Default) {
                Sender.prepare(file.name, file.mime, file.bytes, size, secret)
            }
            transfer = prepared
            position = 0
            paused = false
            busy = false
            onReady()
        }
    }

    fun advance() {
        if (!paused && !busy) position++
    }

    fun restart() {
        position = 0
        paused = false
    }

    /** A new piece size means new pieces, so an ongoing stream starts again under a new session. */
    fun updatePace(value: Pace) {
        if (value == pace) return
        val newPieces = value.chunkSize != pace.chunkSize
        pace = value
        prefs.edit { putString("pace", value.name) }
        if (newPieces && transfer != null) start {}
    }
}
