package info.plateaukao.einkbro.view.compose

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shows the direct children of [content] as fixed pages instead of scrolling,
 * so an e-ink screen redraws once per page.
 */
@Composable
fun PagedColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(0) }
    // Written by layout, read only by the swipe handler.
    val lastPage = remember { intArrayOf(0) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    fun go(delta: Int) {
        page = (page.coerceAtMost(lastPage[0]) + delta).coerceIn(0, lastPage[0])
    }

    PageKeyEffect { delta ->
        if (lastPage[0] == 0) {
            false
        } else {
            if (delta != 0) go(delta)
            true
        }
    }

    SubcomposeLayout(
        modifier = modifier.pointerInput(Unit) {
            var total = 0f
            detectVerticalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    if (kotlin.math.abs(total) > 40.dp.toPx()) go(if (total < 0) 1 else -1)
                },
            ) { _, amount -> total += amount }
        }.pointerInput(isRtl) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = {
                    if (kotlin.math.abs(dragged) > 40.dp.toPx()) {
                        // Arabic pages turn the opposite way.
                        go(if ((dragged > 0) == isRtl) 1 else -1)
                    }
                },
            ) { _, amount -> dragged += amount }
        }
    ) { constraints ->
        val gap = spacing.roundToPx()
        val maxHeight =
            if (constraints.hasBoundedHeight) constraints.maxHeight else screenHeight.roundToPx()
        val itemConstraints = Constraints(
            minWidth = constraints.maxWidth,
            maxWidth = constraints.maxWidth,
        )
        val items = subcompose("items", content).map { it.measure(itemConstraints) }
        val total = items.sumOf { it.height } + gap * (items.size - 1).coerceAtLeast(0)

        val barHeight = if (total > maxHeight) 56.dp.roundToPx() else 0
        val pageHeight = maxHeight - barHeight

        val pages = mutableListOf(mutableListOf<Int>())
        var used = 0
        items.forEachIndexed { index, item ->
            val needed = if (pages.last().isEmpty()) item.height else used + gap + item.height
            if (needed > pageHeight && pages.last().isNotEmpty()) {
                pages.add(mutableListOf(index))
                used = item.height
            } else {
                pages.last().add(index)
                used = needed
            }
        }
        lastPage[0] = pages.lastIndex
        val current = page.coerceIn(0, pages.lastIndex)

        val bar = if (pages.size > 1) {
            subcompose("bar") {
                PageBar(current, pages.size, isRtl, onPrevious = { go(-1) }, onNext = { go(1) })
            }.map { it.measure(itemConstraints.copy(minHeight = barHeight, maxHeight = barHeight)) }
        } else {
            emptyList()
        }

        val height = if (pages.size > 1) maxHeight else total.coerceAtMost(maxHeight)
        layout(constraints.maxWidth, height) {
            var y = 0
            pages[current].forEach {
                items[it].placeRelative(0, y)
                y += items[it].height + gap
            }
            bar.forEach { it.placeRelative(0, height - barHeight) }
        }
    }
}

@Composable
private fun PageBar(
    current: Int,
    count: Int,
    isRtl: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageButton(if (isRtl) "▶" else "◀", current > 0, onPrevious)
        Text(
            text = "${current + 1} / $count",
            fontSize = 18.sp,
            color = MaterialTheme.colors.onBackground,
        )
        PageButton(if (isRtl) "◀" else "▶", current < count - 1, onNext)
    }
}

@Composable
private fun PageButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = glyph,
        fontSize = 24.sp,
        color = MaterialTheme.colors.onBackground.copy(alpha = if (enabled) 1f else 0.3f),
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 10.dp),
    )
}
