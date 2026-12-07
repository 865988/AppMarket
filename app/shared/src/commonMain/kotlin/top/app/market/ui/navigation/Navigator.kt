package top.app.market.ui.navigation

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf

/** Back stack navigator backed by Compose SnapshotStateList. */
class Navigator(
    val backStack: SnapshotStateList<Route>,
) {
    var lastPopped: Boolean = false
        private set

    fun push(key: Route) {
        if (key !in backStack) {
            lastPopped = false
            backStack.add(key)
        }
    }

    fun replace(key: Route) {
        lastPopped = false
        if (backStack.isNotEmpty()) {
            backStack[backStack.lastIndex] = key
        } else {
            backStack.add(key)
        }
    }

    fun pop() {
        if (backStack.size > 1) {
            lastPopped = true
            backStack.removeLastOrNull()
        }
    }

    fun popUntil(predicate: (Route) -> Boolean) {
        var popped = false
        while (backStack.size > 1 && !predicate(backStack.last())) {
            backStack.removeAt(backStack.lastIndex)
            popped = true
        }
        if (popped) lastPopped = true
    }

    fun current(): Route? = backStack.lastOrNull()
    fun backStackSize(): Int = backStack.size
}

val LocalNavigator = staticCompositionLocalOf<Navigator> {
    error("LocalNavigator not provided")
}
