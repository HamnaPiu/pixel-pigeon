package app.pixelpigeon

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.util.Locale

fun formatBytes(bytes: Int): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
}

@Composable
fun formatDuration(seconds: Int): String =
    if (seconds < 60) stringResource(R.string.seconds, maxOf(1, seconds))
    else stringResource(R.string.minutes, seconds / 60, seconds % 60)
