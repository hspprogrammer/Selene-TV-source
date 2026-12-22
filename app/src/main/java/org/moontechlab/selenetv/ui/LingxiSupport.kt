package org.moontechlab.selenetv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 灵犀指向遥控（华为智慧屏）指针悬浮适配层。
 *
 * 背景：
 * 灵犀遥控的「指向功能」本质是「触摸点击 + 鼠标悬浮(hover)」（华为官方文档定义）。
 * 本项目的输入模型是 D-pad 焦点导航——所有卡片/按钮的高亮都由 isFocused 驱动。
 * 指针悬浮不会改变 Compose 焦点，导致光标移到卡片上时无高亮反馈，用户看不出会点到什么。
 *
 * 设计原则（改动最小、不破坏原 D-pad 逻辑）：
 * 1. 只把「指针是否悬浮」作为一个额外的视觉状态报告给组件，由组件自行并入高亮判断；
 * 2. 不调用 requestFocus、不消费事件——因此不会触发 TabSwitcher 的 600ms 自动切页、
 *    LazyList 的焦点滚动等焦点副作用；
 * 3. 本修饰符只负责「悬浮高亮」。注意：tv-material3 的 Surface(onClick=...) 只处理 DPAD Enter
 *    和无障碍 click，**并不处理 pointer 点击**；灵犀 OK/鼠标/触摸的点击由项目自己的
 *    `org.moontechlab.selenetv.ui.Surface`（见 ui/Surface.kt）补上。两者缺一不可：
 *    只挂 lingxiHover 会出现「悬浮会亮、按 OK 没反应」。
 *
 * 事件检测（PointerEventType.Enter/Exit/Move 自 Compose 1.1.0 起提供，项目 1.7 完全支持）：
 * - Enter / Move（无按键按下）：指针进入或在组件内悬浮 → hover = true
 * - Exit：指针离开组件边界 → hover = false
 * 采用 Initial pass 观察事件，先于子组件且不拦截，点击/滚动手势不受影响。
 * 不用 Modifier.hoverable 是为了避免在已 clickable 的 tv-material Surface 上叠加第二个
 * 悬浮交互源；直接观察原始指针事件更可控，且与官方 hoverable 内部实现同源。
 *
 * 用法：在组件的 Surface modifier 链上追加 `.lingxiHover { isHovered = it }`，
 * 并把视觉高亮条件从 `isFocused` 改为 `isFocused || isHovered`。
 *
 * @param onHoverChanged 悬浮状态变化回调：true=指针进入/在组件内移动，false=指针离开
 */
@Composable
fun Modifier.lingxiHover(
    onHoverChanged: (Boolean) -> Unit
): Modifier {
    // 用 rememberUpdatedState 保证 pointerInput 协程内始终调用最新的 lambda，
    // 避免重组后捕获到旧闭包（旧闭包可能引用已失效的 State）。
    val latestCallback = rememberUpdatedState(onHoverChanged)
    return this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                when (event.type) {
                    PointerEventType.Enter -> latestCallback.value(true)
                    PointerEventType.Exit -> latestCallback.value(false)
                    PointerEventType.Move -> {
                        // 无按键按下的移动 = 悬浮（灵犀遥控指向 / 鼠标）；
                        // 有按键按下时是拖拽/点击，交给 Surface 的 clickable 处理，不重复上报。
                        if (event.changes.none { it.pressed }) {
                            latestCallback.value(true)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}
