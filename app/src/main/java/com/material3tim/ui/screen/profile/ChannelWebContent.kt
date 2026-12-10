package com.material3tim.ui.screen.profile

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** 内置频道页地址（TIM 未内置 GPS 频道页，使用官方 H5 页面并在我们自己的页面内嵌 WebView）。 */
internal const val CHANNELS_URL = "https://pd.qq.com/"

internal class ChannelWebController {
    internal var webView by mutableStateOf<WebView?>(null)
    var canGoBack by mutableStateOf(false)
        internal set

    fun goBack() {
        webView?.goBack()
    }

    internal fun syncHistory(web: WebView) {
        canGoBack = web.canGoBack()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 频道 WebView 内容：复用 TIM 进程内 WebView Cookie（与宿主内置浏览器共用登录态）。
 * 顶部进度条只在本页内展示；返回键优先回退 H5 历史，再退回上一页。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ChannelWebContent(
    modifier: Modifier = Modifier,
    controller: ChannelWebController = remember { ChannelWebController() },
) {
    val view = LocalView.current
    val appContext = LocalContext.current.applicationContext
    var progress by remember { mutableFloatStateOf(0f) }
    var webViewReady by remember { mutableStateOf(false) }
    LaunchedEffect(webViewReady) {
        if (!webViewReady) return@LaunchedEffect
        // 系统 WebView 与 TIM 内置浏览器（TBS/X5）Cookie 存储隔离：先注入 TIM 登录 Cookie 再加载。
        val cookie = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.material3tim.data.source.AppDataSources.messageSource?.channelWebCookie(CHANNELS_URL) }
                .getOrNull()
        }
        android.util.Log.i("Material3Tim", "channelWeb: inject cookie len=${cookie?.length ?: 0}")
        CookieManager.getInstance().setAcceptCookie(true)
        if (!cookie.isNullOrBlank()) {
            cookie.split(";").forEach { part ->
                val trimmed = part.trim()
                if (trimmed.contains("=") && trimmed.isNotEmpty()) {
                    CookieManager.getInstance().setCookie(CHANNELS_URL, trimmed)
                }
            }
            CookieManager.getInstance().flush()
        }
        controller.webView?.loadUrl(CHANNELS_URL)
    }
    DisposableEffect(controller) {
        onDispose {
            controller.webView?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            controller.webView = null
        }
    }
    BackHandler(enabled = controller.canGoBack) {
        controller.goBack()
    }
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                val activity = view.context.findActivity() ?: view.context
                WebView(activity).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    // 频道 H5 会按 UA 判断是否位于 QQ 客户端内；系统 WebView 默认 UA 不含 QQ/，
                    // 服务端会直接返回「去QQ看腾讯频道」介绍页。补上 QQ 客户端标记后才会渲染频道应用页。
                    if (!settings.userAgentString.contains("QQ/")) {
                        settings.userAgentString = settings.userAgentString + " QQ/8.9.85"
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = (newProgress / 100f).coerceIn(0f, 1f)
                            controller.syncHistory(this@apply)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            controller.webView = this@apply
                            controller.syncHistory(this@apply)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            controller.syncHistory(this@apply)
                        }
                    }
                    loadUrl("about:blank")
                    controller.webView = this
                }
            },
            update = {
                controller.webView = it
                webViewReady = true
            },
        )
        if (progress < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
