package org.moontechlab.selenetv.ui

import android.view.View
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * 无线（Web）遥控按键的目标窗口登记表。
 *
 * 背景：MainActivity 的 dispatchKeyEvent 只会把按键交给 Activity 自己的 Window。
 * 但 Compose 的 Dialog / Popup 是独立 Android Window（播放页 Dialog、选集/简介/设置弹窗、
 * 筛选 Popup、筛选菜单、倍速/比例/弹幕弹窗…）。这些窗口打开时，Activity.dispatchKeyEvent
 * 注入的按键不会到达它们，表现为「首页能遥控，一进弹窗或播放页遥控就全失效」。
 *
 * 每个独立窗口在内容根部调用 [RemoteControlWindowTarget]，把该窗口的 rootView 压栈；
 * MainActivity 收到遥控按键后优先派发给栈顶已挂载窗口（与实体遥控器走同一个窗口分发）。
 * 只在主线程访问（Composition effect 与 MainActivity 的 mainHandler.post 都在主线程）。
 */
object RemoteControlWindowRegistry {
    private val targets = ArrayList<View>()

    fun push(view: View) {
        if (targets.none { it === view }) {
            targets.add(view)
            Log.d("RemoteCtrlWindow", "push ${view.javaClass.simpleName}@${System.identityHashCode(view)} size=${targets.size}")
        }
    }

    fun remove(view: View) {
        val removed = targets.removeAll { it === view }
        if (removed) {
            Log.d("RemoteCtrlWindow", "remove ${view.javaClass.simpleName}@${System.identityHashCode(view)} size=${targets.size}")
        }
    }

    /** 最上层、仍在窗口上的独立窗口；没有时返回 null，由调用方回落到 Activity 自己的窗口。 */
    fun top(): View? {
        for (i in targets.lastIndex downTo 0) {
            val view = targets[i]
            if (view.isAttachedToWindow) return view
        }
        return null
    }

    fun clear() {
        targets.clear()
    }
}

/**
 * 在 Compose Dialog / Popup 的内容根部调用一次，把自己所在窗口登记为遥控按键目标。
 * DisposableEffect 在窗口内容销毁/重组离开时反注册，不会把已关闭的窗口留在栈里。
 */
@Composable
fun RemoteControlWindowTarget() {
    val view = LocalView.current
    val root = view.rootView
    DisposableEffect(root) {
        RemoteControlWindowRegistry.push(root)
        onDispose { RemoteControlWindowRegistry.remove(root) }
    }
}
