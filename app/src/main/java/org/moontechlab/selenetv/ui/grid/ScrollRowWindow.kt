package org.moontechlab.selenetv.ui.grid

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember

/**
 * 根据 ScrollState 当前滚动位置，算出视口内（含 buffer 行）的行号范围。
 *
 * 网格的窗口化渲染原先只跟 focusedRowIndex 走（聚焦行 ± buffer）。
 * 灵犀指向 / 鼠标 / 触摸的滚轮、滑动不会改变焦点，如果只用 focusedRowIndex，
 * 滚过聚焦窗口后余下的行全是占位 Spacer —— 表现为「无法翻页 / 越滚越空」。
 * 这里补充一个由真实滚动位置驱动的可见行窗口，供各个手写网格与焦点窗口取并集。
 *
 * @param contentTopPx 第 0 行顶部在滚动内容坐标系中的 y（含滚动偏移的累计值）
 * @param viewportHeightPx 滚动视口高度
 * @param rowCount 实际数据行数（不含骨架行）
 */
@Composable
fun rememberScrollVisibleRowRange(
    scrollState: ScrollState,
    contentTopPx: Int,
    rowHeightPx: Float,
    rowGapPx: Float,
    viewportHeightPx: Float,
    rowCount: Int,
    buffer: Int = 1,
): IntRange {
    val state = remember(
        scrollState, contentTopPx, rowHeightPx, rowGapPx, viewportHeightPx, rowCount, buffer,
    ) {
        derivedStateOf {
            val pitch = rowHeightPx + rowGapPx
            if (rowCount == 0 || pitch <= 0f) {
                IntRange.EMPTY
            } else {
                val scroll = scrollState.value.toFloat()
                val first = ((scroll - contentTopPx) / pitch).toInt()
                val last = ((scroll + viewportHeightPx - contentTopPx) / pitch).toInt()
                (first - buffer).coerceAtLeast(0)..(last + buffer).coerceAtMost(rowCount - 1)
            }
        }
    }
    return state.value
}
