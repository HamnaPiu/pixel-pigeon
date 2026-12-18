package app.pixelpigeon

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import app.pixelpigeon.ui.PigeonTheme

class MainActivity : AppCompatActivity() {
    private val app: AppViewModel by viewModels()
    private val send: SendViewModel by viewModels()
    private val receive: ReceiveViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleShare(intent)
        setContent { PigeonTheme { PigeonApp(app, send, receive) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    /** "Share" from any other app lands straight on the compose screen. */
    private fun handleShare(intent: Intent) {
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }.filter { it.scheme == ContentResolver.SCHEME_CONTENT }
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        when {
            uris.isNotEmpty() -> {
                send.clear()
                send.load(uris)
            }
            !text.isNullOrBlank() -> send.useText(text)
            else -> return
        }
        app.reset(Screen.COMPOSE)
    }
}

@Composable
private fun PigeonApp(app: AppViewModel, send: SendViewModel, receive: ReceiveViewModel) {
    BackHandler(enabled = app.current != Screen.HOME) { app.back() }
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            when (app.current) {
                Screen.HOME -> HomeScreen(
                    app,
                    onSend = {
                        send.clear()
                        app.open(Screen.COMPOSE)
                    },
                    onCatch = {
                        receive.reset()
                        app.open(Screen.CATCH)
                    },
                )
                Screen.COMPOSE -> ComposeScreen(send, onBack = app::back, onStarted = { app.open(Screen.STREAM) })
                Screen.STREAM -> StreamScreen(send, onBack = app::back)
                Screen.CATCH -> CatchScreen(receive, onBack = app::back)
                Screen.HOW -> HowScreen(onBack = app::back)
                Screen.WHY -> WhyScreen(onBack = app::back)
                Screen.SELFTEST -> SelfTestScreen(onBack = app::back, onSend = {
                    send.useSelfTest(it)
                    app.open(Screen.COMPOSE)
                })
                Screen.EMERGENCY -> EmergencyScreen(onBack = app::back, onReady = {
                    send.useText(it, "emergency-note.txt")
                    app.open(Screen.COMPOSE)
                })
            }
        }
    }
}
