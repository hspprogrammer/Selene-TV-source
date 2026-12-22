package org.moontechlab.selenetv.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceGlow
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.Surface as TvMaterialSurface

/**
 * 项目统一的「可点击 Surface」。
 *
 * 为什么需要这层包装：
 * tv-material3 1.1.0-alpha01 的 Surface(onClick=...) 并没有使用 foundation 的 clickable，
 * 而是 `handleDPadEnter + focusable + semantics.onClick`（见库源码 SurfaceClickableUtils.kt）。
 * 它只响应遥控器 DPAD Enter / 无障碍 click，**不处理任何 pointer 点击**。
 * 华为智慧屏的灵犀指向遥控是「光标悬浮 + 按 OK 点击」——在 Android 侧表现为带主按键的
 * 鼠标/触控指针事件，因此只加悬浮高亮仍然点不动任何卡片，普通触摸屏点击同样无效。
 *
 * 本包装在保留 tv-material3 原有外观/按键/语义行为的基础上，叠加 detectTapGestures
 * （鼠标左键、触控、灵犀 OK 都走这一条 pointer 路径），并把按压状态发到同一个
 * interactionSource，让 tv Surface 的 pressed 缩放/配色照常生效。
 *
 * 约定：**所有可点击的 tv Surface 必须使用本包的 Surface，不要直接 import
 * androidx.tv.material3.Surface**（返回/无障碍/DPAD 行为由内部原实现负责，指针点击由这里补上）。
 * 非交互的普通 Surface 不在此包装范围内（项目目前没有使用）。
 */
@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    tonalElevation: Dp = 0.dp,
    shape: ClickableSurfaceShape = ClickableSurfaceDefaults.shape(),
    colors: ClickableSurfaceColors = ClickableSurfaceDefaults.colors(),
    scale: ClickableSurfaceScale = ClickableSurfaceDefaults.scale(),
    border: ClickableSurfaceBorder = ClickableSurfaceDefaults.border(),
    glow: ClickableSurfaceGlow = ClickableSurfaceDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    @Suppress("NAME_SHADOWING")
    val interactionSource = interactionSource ?: remember { MutableInteractionSource() }
    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val hasLongClick = onLongClick != null

    // pointer 点击（鼠标左键 / 触摸 / 灵犀 OK）。只有 enabled 时才挂上，保持与 tv Surface 的
    // enabled 语义一致；交互状态复用同一个 interactionSource，pressed 视觉才会跟手。
    // 键盘 DPAD Enter 仍由内部 TvMaterialSurface 的 handleDPadEnter 处理，互不重复。
    val pointerClick = if (enabled) {
        Modifier.pointerInput(hasLongClick) {
            detectTapGestures(
                onPress = { offset ->
                    val press = PressInteraction.Press(offset)
                    interactionSource.emit(press)
                    val released = tryAwaitRelease()
                    interactionSource.emit(
                        if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press)
                    )
                },
                onLongPress = if (hasLongClick) {
                    { latestOnLongClick?.invoke() }
                } else {
                    null
                },
                onTap = { latestOnClick() },
            )
        }
    } else {
        Modifier
    }

    TvMaterialSurface(
        onClick = onClick,
        modifier = modifier.then(pointerClick),
        onLongClick = onLongClick,
        enabled = enabled,
        tonalElevation = tonalElevation,
        shape = shape,
        colors = colors,
        scale = scale,
        border = border,
        glow = glow,
        interactionSource = interactionSource,
        content = content,
    )
}
