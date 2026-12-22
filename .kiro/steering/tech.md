# Tech Stack & Development Rules
This project is an **Android TV Application**.

## Core Technologies
- **Language:** Kotlin
- **UI Framework:** Jetpack Compose for TV (`androidx.tv.material3`)
- **Image Loading:** Coil
- **Video Player:** Media3 (ExoPlayer)
- **Navigation:** Jetpack Navigation Compose

## 🚨 Critical Constraints (MUST FOLLOW)

### 1. TV-Specific Libraries & Components
- **✅ ALLOWED:** `androidx.tv.material3.*` (e.g., `Surface`, `Carousel`, `Text`).
- **❌ BANNED (Deprecated):** `androidx.tv.foundation.lazy.*`
    - **DO NOT USE:** `TvLazyRow`, `TvLazyColumn`, `TvLazyGrid`.
    - **DO NOT USE:** `pivotOffsets` parameter.
    - **DO NOT USE:** `rememberTvLazyListState`.

### 2. Lists & Focus Alignment (UPDATED)
- **Use Standard Lazy Lists:** ALWAYS use standard `LazyRow`, `LazyColumn`, `LazyVerticalGrid` from `androidx.compose.foundation`.
- **Focus Alignment (Pivot):** - The `pivotOffsets` parameter no longer exists.
    - To control scroll position of focused items (e.g., keep focused item in center or at 30% offset), use `BringIntoViewSpec`.
    - **Code Pattern:**
      ```kotlin
      CompositionLocalProvider(
          LocalBringIntoViewSpec provides object : BringIntoViewSpec {
              // Custom logic to align item to specific screen percentage
              override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                  // Example: Center the item
                  return offset + (size / 2f) - (containerSize / 2f)
              }
          }
      ) {
          LazyRow(...)
      }
      ```

### 3. Focus Management
- **Input Method:** D-Pad Remote **+ 灵犀指向遥控（华为智慧屏）**. 灵犀指向 = 光标悬浮 + 按 OK 点击（pointer hover + primary click）。
- **Visuals:** 用项目包装 `org.moontechlab.selenetv.ui.Surface`（`ui/Surface.kt`；NOT `Box` + `clickable`）处理 focus 高亮与指针点击。**不要直接 import `androidx.tv.material3.Surface`**：该库的 `Surface(onClick=…)` 只有 `handleDPadEnter + focusable + 无障碍语义`，**不响应鼠标/触摸/灵犀点击**。项目包装内部委托 tv-material3 原实现（DPAD/外观/无障碍不变），另加 `detectTapGestures` 处理 pointer 点击和长按。
- **灵犀适配（强制，两件缺一不可）:**
  - 悬浮高亮：高亮判断写成 `isActive = isFocused || isHovered`，`isHovered` 由 modifier 链上的 `.lingxiHover { isHovered = it }` 提供（见 `ui/LingxiSupport.kt`）。**不要**在 hover 时调用 `requestFocus()`——会触发 TabSwitcher 的 600ms 自动切页、LazyList 焦点滚动等副作用。hover 只并入视觉，不碰焦点与业务回调。
  - 点击：必须给控件用项目 `ui.Surface`；直接 tv-material3 Surface 会出现「悬浮会亮、按 OK 没反应」。
  - 进度条 `PlayerScrubber` 另用 `pointerInput` 让灵犀/鼠标/触摸可直接点按/拖动 seek（`PlayerScreen.kt`）。
  - 文本输入框的 `isFocused` 是输入焦点语义，不接 hover（旧例外）。
- **例外（勿接入）:** 文本输入框的 `isFocused` 是输入焦点（LoginScreen 的 LoginTextField、SearchTab 的 SearchTextField、LoginScreen 长按暗门按钮），语义不同，不接 hover。
- **Imports:** Always import `androidx.compose.foundation.lazy.LazyRow` (NOT `androidx.tv...`).

### 4. 无线遥控（同局域网 Web 遥控）
- 服务端 `server/RemoteControlServer.kt`（Ktor，默认 28256，可换端口）。`server`/`currentPort`/回调均为 `@Volatile`；UI 生成二维码前 `awaitRunning()`，不要直接假定端口或服务已就绪。
- **按键注入必须找到正确的窗口**：Activity.dispatchKeyEvent 只到 Activity 自己的 Window；Compose Dialog/Popup 是独立 Window。凡是在 Dialog/Popup 内容根部放一个 `RemoteControlWindowTarget()`（`ui/RemoteControlWindowTarget.kt`）登记 rootView。MainActivity 的遥控回调优先取 `RemoteControlWindowRegistry.top()`：BACK 走该窗口的 `OnBackPressedDispatcher`（或 Popup 自己的 dispatchKeyEvent），其余键 `dispatchKeyEvent` 到该窗口 DecorView。**新加 Dialog/Popup 若没登记，遥控在弹窗内会全部失效。**
- 远程文本输入同理：优先 `RemoteTextSink`（设置页输入弹框），否则取 `top()?.findFocus()` / Activity currentFocus。
