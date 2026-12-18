package app.pixelpigeon

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel

enum class Screen { HOME, COMPOSE, STREAM, CATCH, HOW, WHY, SELFTEST, EMERGENCY }

/** A tiny back stack; the app is small enough not to need a navigation library. */
class AppViewModel : ViewModel() {
    private val stack = mutableStateListOf(Screen.HOME)
    val current: Screen get() = stack.last()

    fun open(screen: Screen) {
        if (current != screen) stack.add(screen)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun reset(screen: Screen) {
        stack.clear()
        stack.add(Screen.HOME)
        stack.add(screen)
    }
}
