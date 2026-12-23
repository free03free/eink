package info.plateaukao.einkbro.view.compose

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Turns a scrolling list into page turns: a vertical swipe or a page button
 * jumps one screenful with no animation. With [swipe] off (drag-to-reorder
 * lists) only the buttons page.
 */
@Composable
fun Modifier.eInkPaging(
    state: ScrollableState,
    reverse: Boolean = false,
    swipe: Boolean = true,
): Modifier {
    val scope = rememberCoroutineScope()
    val height = remember { intArrayOf(0) }

    fun turn(delta: Int): Boolean {
        if (!state.canScrollForward && !state.canScrollBackward) return false
        if (delta != 0) {
            val direction = if (reverse) -delta else delta
            // Keep a little overlap so no line is lost between pages.
            scope.launch { state.scrollBy(direction * height[0] * 0.9f) }
        }
        return true
    }

    PageKeyEffect(::turn)

    val sized = this.onSizeChanged { height[0] = it.height }
    if (!swipe) return sized

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Main pass: sliders and other sideways controls inside the list keep their drags.
    val sideways = sized.pointerInput(state, reverse, isRtl) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (abs(total) > 40.dp.toPx()) turn(if ((total > 0) == isRtl) 1 else -1)
            },
        ) { _, amount -> total += amount }
    }

    return sideways.pointerInput(state, reverse) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var dragging = false
            var total = 0f
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val moved = change.position - down.position
                if (!dragging) {
                    val held = change.uptimeMillis - down.uptimeMillis
                    // Long presses and horizontal swipes belong to the items.
                    if (held > viewConfiguration.longPressTimeoutMillis) break
                    if (abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) > abs(moved.y)) break
                    dragging = abs(moved.y) > viewConfiguration.touchSlop &&
                        (state.canScrollForward || state.canScrollBackward)
                }
                if (dragging) {
                    total = moved.y
                    change.consume()
                }
                if (!change.pressed) break
            }
            if (dragging && abs(total) > 40.dp.toPx()) turn(if (total < 0) 1 else -1)
        }
    }
}

@Composable
fun Modifier.pagedScroll(state: ScrollState = rememberScrollState()): Modifier =
    eInkPaging(state).verticalScroll(state)

@Composable
fun PagedLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical =
        if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    swipe: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.eInkPaging(state, reverseLayout, swipe),
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Composable
fun PagedLazyVerticalGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical =
        if (!reverseLayout) Arrangement.Top else Arrangement.Bottom,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    swipe: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = columns,
        modifier = modifier.eInkPaging(state, reverseLayout, swipe),
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        verticalArrangement = verticalArrangement,
        horizontalArrangement = horizontalArrangement,
        content = content,
    )
}
