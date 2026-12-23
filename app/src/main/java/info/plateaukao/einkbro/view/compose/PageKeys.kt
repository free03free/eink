package info.plateaukao.einkbro.view.compose

import android.view.KeyEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat

/** Routes the device's page buttons to the lists currently on screen. */
object PageKeys {
    private val handlers = mutableListOf<Pair<View, (Int) -> Boolean>>()

    /** For activities that use the page buttons themselves: lists get them first. */
    fun dispatch(root: View, event: KeyEvent): Boolean {
        val delta = deltaOf(event)
        if (delta == 0) return false
        return handlers.toList().asReversed().any { (view, onPage) ->
            view.rootView === root && view.isShown &&
                handle(event, delta, onPage)
        }
    }

    fun deltaOf(event: KeyEvent): Int = when (event.keyCode) {
        KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN -> 1
        KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_VOLUME_UP -> -1
        else -> 0
    }

    // onPage(0) only asks whether there is anything to turn.
    fun handle(event: KeyEvent, delta: Int, onPage: (Int) -> Boolean): Boolean {
        val first = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        return onPage(if (first) delta else 0)
    }

    fun add(view: View, onPage: (Int) -> Boolean): Pair<View, (Int) -> Boolean> =
        (view to onPage).also { handlers.add(it) }

    fun remove(entry: Pair<View, (Int) -> Boolean>) {
        handlers.remove(entry)
    }
}

@Composable
fun PageKeyEffect(onPage: (Int) -> Boolean) {
    val view = LocalView.current
    val current by rememberUpdatedState(onPage)
    DisposableEffect(view) {
        val entry = PageKeys.add(view) { current(it) }
        // Works without focus, both in activities and in dialogs.
        val listener = ViewCompat.OnUnhandledKeyEventListenerCompat { _, event ->
            val delta = PageKeys.deltaOf(event)
            delta != 0 && view.isShown && PageKeys.handle(event, delta) { current(it) }
        }
        ViewCompat.addOnUnhandledKeyEventListener(view, listener)
        onDispose {
            ViewCompat.removeOnUnhandledKeyEventListener(view, listener)
            PageKeys.remove(entry)
        }
    }
}
