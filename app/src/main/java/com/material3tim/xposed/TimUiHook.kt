package com.material3tim.xposed

import android.app.Activity
import android.util.Log

/**
 * TIM 侧 hook：在主框架 Activity 的生命周期节点上挂载自写 Compose 界面。
 *
 * - `Activity.onResume`：首帧进入主界面时挂载（TIM 在 `onCreate` 里完成 setContentView，
 *   `onResume` 时 decorView 已就绪）
 * - `Activity.onWindowFocusChanged(true)`：窗口获得焦点时补挂一次，防止 TIM 之后
 *   重建/替换界面导致覆盖层丢失
 *
 * 只处理 `SplashActivity`（TIM 的主框架页）。其它 Activity（聊天详情等）暂时保留
 * TIM 原样，后续步骤再逐步接管。
 */
internal object TimUiHook {

    private const val TAG = "Material3Tim"

    /** TIM 4.1.0 的主框架 Activity（Manifest 里的 launcher activity）。 */
    const val MAIN_ACTIVITY = "com.tencent.mobileqq.activity.SplashActivity"

    fun install(module: MainModule, classLoader: ClassLoader) {
        hookActivityResume(module)
        hookWindowFocus(module)
        hookLifecycle(module, "onPause") { activity -> UiHost.onActivityPause(activity) }
        hookLifecycle(module, "onStop") { activity ->
            UiHost.onActivityStop(activity)
            MsfWakeHook.onMainActivityStopped(activity)
        }
        hookLifecycle(module, "onDestroy") { activity ->
            UiHost.onActivityDestroyed(activity)
            MsfWakeHook.onMainActivityDestroyed(activity)
        }
        // TIM 的 AppActivity/SplashActivity 可能重写生命周期但不调用 super，
        // 单独补 hook 用于划掉任务后的阶梯唤醒触发。
        hookHostLifecycle(module, classLoader, "mqq.app.AppActivity")
        hookHostLifecycle(module, classLoader, "com.tencent.mobileqq.activity.SplashActivity")
        hookNewIntent(module)
        hookBackPressed(module, classLoader)
        hookKeyDown(module, classLoader)
        hookActivityResult(module, classLoader)
        hookExternalJump(module, classLoader)
        hookAnnouncementResponse(module, classLoader)
        MiPushHook.install(module, classLoader)
        StandbyNotifyHook.install(module, classLoader)
        NativeNotifyHook.install(module, classLoader)
        PushWarmupHook.install(module, classLoader)
        MsfWakeHook.install(module, classLoader)
        ReplyReceiver.install(module, classLoader)
        Log.i(TAG, "TIM lifecycle hooks installed")
    }

    /** 拦截 TIM 群公告 SSO 响应（0x8f9_14 与 0x852_48），解析全部公告。 */
    private fun hookAnnouncementResponse(module: MainModule, classLoader: ClassLoader) {
        val clazz = runCatching {
            Class.forName(
                "com.tencent.mobileqq.troop.announcement.api.impl.TroopAnnouncementHandler",
                false,
                classLoader,
            )
        }.getOrNull()
        if (clazz == null) {
            Log.w(TAG, "announcement handler class not found")
            return
        }
        val k1 = clazz.declaredMethods.firstOrNull { it.name == "K1" && it.parameterCount == 3 }
        val j1 = clazz.declaredMethods.firstOrNull { it.name == "J1" && it.parameterCount == 3 }
        Log.i(TAG, "announcement hooks: K1=${k1 != null} J1=${j1 != null}")
        if (k1 != null) {
            runCatching {
                module.hook(k1).intercept { chain ->
                    TimBridge.rememberAnnouncementTag(chain.args.getOrNull(0))
                    val result = chain.proceed()
                    Log.i(TAG, "K1 hit")
                    (chain.args.getOrNull(2) as? ByteArray)?.let { TimBridge.captureFeedsResponse(it) }
                    result
                }
            }.onFailure { Log.w(TAG, "hook K1 failed: ${it.message}") }
        }
        if (j1 != null) {
            runCatching {
                module.hook(j1).intercept { chain ->
                    TimBridge.rememberAnnouncementTag(chain.args.getOrNull(0))
                    Log.i(TAG, "J1 args=${chain.args.map { it?.javaClass?.simpleName }}")
                    val result = chain.proceed()
                    Log.i(TAG, "J1 hit")
                    (chain.args.getOrNull(2) as? ByteArray)?.let { TimBridge.capture48Response(it) }
                    result
                }
            }.onFailure { Log.w(TAG, "hook J1 failed: ${it.message}") }
        }
    }

    private fun hookLifecycle(module: MainModule, name: String, callback: (Activity) -> Unit) {
        val method = Activity::class.java.getDeclaredMethod(name)
        module.hook(method).intercept { chain ->
            val result = chain.proceed()
            (chain.thisObject as? Activity)?.let(callback)
            result
        }
    }

    /** hook 宿主类自己声明的生命周期（AppActivity 等可能不调用 Activity.super）。 */
    private fun hookHostLifecycle(
        module: MainModule,
        classLoader: ClassLoader,
        className: String,
    ) {
        val clazz = runCatching { Class.forName(className, false, classLoader) }.getOrNull()
            ?: return
        val stop = clazz.declaredMethods.firstOrNull {
            it.name == "onStop" && it.parameterCount == 0
        }
        val destroy = clazz.declaredMethods.firstOrNull {
            it.name == "onDestroy" && it.parameterCount == 0
        }
        if (stop != null) {
            runCatching {
                module.hook(stop).intercept { chain ->
                    val result = chain.proceed()
                    (chain.thisObject as? Activity)?.let { MsfWakeHook.onMainActivityStopped(it) }
                    result
                }
            }.onFailure { Log.w(TAG, "hook $className.onStop failed: ${it.message}") }
        }
        if (destroy != null) {
            runCatching {
                module.hook(destroy).intercept { chain ->
                    val result = chain.proceed()
                    (chain.thisObject as? Activity)?.let { MsfWakeHook.onMainActivityDestroyed(it) }
                    result
                }
            }.onFailure { Log.w(TAG, "hook $className.onDestroy failed: ${it.message}") }
        }
    }

    /**
     * 主界面里按返回键时先交给 Compose 的返回处理（NavigationBackHandler），处理不了才走 TIM 原逻辑。
     *
     * TIM 的 `AppActivity.onBackPressed()` 重写后**不会调用 super**，所以 hook `Activity.onBackPressed`
     * 抓不到；必须直接 hook `mqq.app.AppActivity.onBackPressed`。
     */
    private fun hookBackPressed(module: MainModule, classLoader: ClassLoader) {
        val hookTarget = runCatching {
            classLoader.loadClass("mqq.app.AppActivity").getDeclaredMethod("onBackPressed")
        }.getOrNull()
        if (hookTarget == null) {
            Log.w(TAG, "AppActivity.onBackPressed not found; back key passthrough")
            return
        }
        module.hook(hookTarget).intercept { chain ->
            val activity = chain.thisObject as? Activity
            if (activity != null && activity.javaClass.name == MAIN_ACTIVITY && UiHost.consumeBack(activity)) {
                null
            } else {
                chain.proceed()
            }
        }
    }

    /**
     * 通知点击：TIM 主 Activity 是 singleTask，onNewIntent 才是热启动入口。
     * 取出通知带的会话 id 交给 [com.material3tim.data.source.NavigationRequests]。
     */
    private fun hookNewIntent(module: MainModule) {
        val method = runCatching {
            Activity::class.java.getDeclaredMethod("onNewIntent", android.content.Intent::class.java)
        }.getOrNull() ?: return
        module.hook(method).intercept { chain ->
            val result = chain.proceed()
            val activity = chain.thisObject as? Activity
            val intent = chain.args.firstOrNull() as? android.content.Intent
            if (activity?.javaClass?.name == MAIN_ACTIVITY) {
                handleNavigationIntent(intent)
            }
            result
        }
    }

    private fun hookActivityResume(module: MainModule) {
        val method = Activity::class.java.getDeclaredMethod("onResume")
        module.hook(method).intercept { chain ->
            val result = chain.proceed()
            (chain.thisObject as? Activity)?.let { activity -> onActivityEvent(module, activity) }
            result
        }
    }

    private fun hookWindowFocus(module: MainModule) {
        val method = Activity::class.java.getDeclaredMethod(
            "onWindowFocusChanged",
            Boolean::class.javaPrimitiveType,
        )
        module.hook(method).intercept { chain ->
            val result = chain.proceed()
            val hasFocus = chain.args.firstOrNull() as? Boolean == true
            if (hasFocus) {
                (chain.thisObject as? Activity)?.let { activity -> onActivityEvent(module, activity) }
            }
            result
        }
    }

    /**
     * TIM 的 QBaseActivity 把 startActivityForResult 交给
     * `JefsClass.checkAndDoSync(activity, intent, TeleScreenRunnable)` 做「离开 TIM」安全确认，
     * 会弹确认框且让结果拿不到。我们自己发起的照片/拍照/文件选择：
     * 直接把 TeleScreenRunnable 跑掉（它内部调用 startActivityForResultOriginal，
     * requestCode 保留），跳过确认框。
     */
    private fun hookExternalJump(module: MainModule, classLoader: ClassLoader) {
        val method = runCatching {
            Class.forName("com.tencent.mobileqq.haoliyou.JefsClass", false, classLoader)
                .methods
                .firstOrNull { it.name == "checkAndDoSync" && it.parameterCount == 3 }
        }.getOrNull()
        if (method == null) {
            Log.w(TAG, "JefsClass.checkAndDoSync not found, external jump confirm stays")
            return
        }
        runCatching {
            module.hook(method).intercept { chain ->
                if (UiHost.consumeExternalLaunchExpectation()) {
                    val todo = chain.args[2] as? Runnable
                    if (todo != null) {
                        runCatching { todo.run() }
                            .onFailure { Log.w(TAG, "direct launch failed: ${it.message}") }
                        return@intercept null
                    }
                }
                chain.proceed()
            }
        }.onFailure { Log.w(TAG, "hook JefsClass failed: ${it.message}") }
    }

    /**
     * 照片选择 / 拍照 / 文件选择需要 Activity 结果：TIM 的返回结果最终会走到
     * `mqq.app.AppActivity.doOnActivityResult`（SplashActivity 重写后也调 super），
     * 这里把结果转发给 [UiHost.dispatchActivityResult]。
     */
    private fun hookActivityResult(module: MainModule, classLoader: ClassLoader) {
        val intentClass = android.content.Intent::class.java
        val appActivityResult = runCatching {
            Class.forName("mqq.app.AppActivity", false, classLoader)
                .getDeclaredMethod(
                    "doOnActivityResult",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    intentClass,
                )
        }.getOrNull()
        appActivityResult?.let { method ->
            runCatching {
                module.hook(method).intercept { chain ->
                    val activity = chain.thisObject as? Activity
                    val args = chain.args
                    if (activity != null && args.size >= 3) {
                        UiHost.dispatchActivityResult(
                            activity,
                            (args[0] as? Number)?.toInt() ?: 0,
                            (args[1] as? Number)?.toInt() ?: 0,
                            args[2] as? android.content.Intent,
                        )
                    }
                    chain.proceed()
                }
            }
        }
        // 兜底：Activity.onActivityResult（部分路径可能不经过 doOnActivityResult）
        runCatching {
            val baseMethod = Activity::class.java.getDeclaredMethod(
                "onActivityResult",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                intentClass,
            )
            module.hook(baseMethod).intercept { chain ->
                val activity = chain.thisObject as? Activity
                val args = chain.args
                if (activity != null && args.size >= 3) {
                    UiHost.dispatchActivityResult(
                        activity,
                        (args[0] as? Number)?.toInt() ?: 0,
                        (args[1] as? Number)?.toInt() ?: 0,
                        args[2] as? android.content.Intent,
                    )
                }
                chain.proceed()
            }
        }
    }

    /**
     * TIM 的返回键实际走 `SplashActivity.doOnKeyDown(KEYCODE_BACK)` → `MainFragment.doOnKeyDown`，
     * 根本不会到 `onBackPressed`。这里在 SplashActivity 这一层截住，先交给我们的 Compose 返回处理。
     */
    private fun hookKeyDown(module: MainModule, classLoader: ClassLoader) {
        val method = runCatching {
            classLoader.loadClass(MAIN_ACTIVITY).getDeclaredMethod(
                "doOnKeyDown",
                Int::class.javaPrimitiveType,
                android.view.KeyEvent::class.java,
            )
        }.getOrNull()
        if (method == null) {
            Log.w(TAG, "SplashActivity.doOnKeyDown not found")
            return
        }
        module.hook(method).intercept { chain ->
            val keyCode = chain.getArg(0) as? Int ?: -1
            val activity = chain.thisObject as? Activity
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK && activity != null &&
                UiHost.consumeBack(activity)
            ) {
                true
            } else {
                chain.proceed()
            }
        }
    }

    private fun onActivityEvent(module: MainModule, activity: Activity) {
        if (activity.javaClass.name != MAIN_ACTIVITY) return
        if (activity.isFinishing) return
        // 先挂 UI（TimBridge.install 在其中），再处理跳转：MiPush 的 uin→chatId
        // 解析依赖 TimBridge 已初始化。
        UiHost.ensureHosted(module, activity)
        // 息屏/后台期间暂缓的会话列表刷新，回前台补一次。
        runCatching { TimBridge.onAppForeground() }
        runCatching { TimBridge.repostActiveNotifications() }
        // 清掉可能晚到的 TIM 原生聊天通知；模块自己的通知会保留。
        runCatching { TimBridge.cleanupNativeChatNotifications() }
        // 用户回到 TIM：阶梯唤醒链停止，后续交给正常前后台生命周期。
        runCatching { MsfWakeHook.onAppForeground(activity) }
        // 冷启动：从通知点进来时 launcher intent 带会话 id（热启动走 hookNewIntent）。
        handleNavigationIntent(activity.intent)
    }

    /**
     * 统一处理外部跳转 intent：
     * 1) 模块自己发的通知带 `m3tim_chat_id`，直接打开；
     * 2) MiPush 离线推送只带 `chatType + uin`（见 [MiPushHook]）；
     * 3) TIM 原生通知/离线推送点击会带 `uin + uintype + open_chatfragment`，也映射到模块聊天页。
     * 后两种在后台解析 uid→chatId，避免阻塞 Activity 生命周期。
     */
    private fun handleNavigationIntent(intent: android.content.Intent?) {
        intent ?: return
        if (com.material3tim.data.source.NavigationRequests.requestFromIntent(intent)) return
        if (intent.getBooleanExtra(EXTRA_NATIVE_CONSUMED, false)) return

        var chatType = intent.getIntExtra(
            com.material3tim.data.source.NavigationRequests.EXTRA_PUSH_CHAT_TYPE,
            0,
        )
        var peerUin = intent.getLongExtra(
            com.material3tim.data.source.NavigationRequests.EXTRA_PUSH_UIN,
            0L,
        )
        var source = "mipush"
        if (chatType <= 0 || peerUin <= 0L) {
            val native = nativeChatPeer(intent)
            if (native != null) {
                chatType = native.first
                peerUin = native.second
                source = "tim-notify"
                intent.putExtra(EXTRA_NATIVE_CONSUMED, true)
            }
        }
        if (chatType <= 0 || peerUin <= 0L) return
        intent.removeExtra(com.material3tim.data.source.NavigationRequests.EXTRA_PUSH_CHAT_TYPE)
        intent.removeExtra(com.material3tim.data.source.NavigationRequests.EXTRA_PUSH_UIN)
        Log.i(TAG, "mipush: resolve $source chat type=$chatType uin=$peerUin")
        Thread({
            // 首次允许阻塞加载最近会话；之后只轮询缓存，等首页刷新把会话补进来。
            val deadline = android.os.SystemClock.uptimeMillis() + 10_000L
            var chatId = TimBridge.chatIdForPushPeer(chatType, peerUin, allowLoad = true)
            while (chatId == null && android.os.SystemClock.uptimeMillis() < deadline) {
                runCatching { Thread.sleep(500L) }
                chatId = TimBridge.chatIdForPushPeer(chatType, peerUin, allowLoad = false)
            }
            if (chatId != null) {
                Log.i(TAG, "mipush: resolved $source type=$chatType uin=$peerUin -> $chatId")
                com.material3tim.data.source.NavigationRequests.request(chatId)
            } else {
                Log.w(TAG, "mipush: resolve failed $source type=$chatType uin=$peerUin")
            }
        }, "m3tim-push-route").apply { isDaemon = true }.start()
    }

    /**
     * TIM 原生通知/AIO 跳转用 legacy `uin + uintype`：
     * 0/1 分别对应单聊/群聊；其它（讨论组、订阅号、设备会话）交回 TIM 原生。
     */
    private fun nativeChatPeer(intent: android.content.Intent): Pair<Int, Long>? {
        val wantsChat = intent.getBooleanExtra("open_chatfragment", false) ||
            intent.getBooleanExtra("fromThirdPush", false)
        if (!wantsChat) return null
        val uin = intent.getStringExtra("uin")?.trim().orEmpty()
        if (uin.isBlank() || uin.startsWith("u_")) return null
        val peerUin = uin.toLongOrNull() ?: return null
        return when (intent.getIntExtra("uintype", -1)) {
            0 -> 1 to peerUin
            1 -> 2 to peerUin
            else -> null
        }
    }

    private const val EXTRA_NATIVE_CONSUMED = "m3tim_native_consumed"
}
