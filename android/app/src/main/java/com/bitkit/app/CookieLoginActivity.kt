package com.bitkit.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bitkit.app.data.CookiePlatform
import com.bitkit.app.ui.theme.BitKitColors
import com.bitkit.app.ui.theme.BitKitTheme

/**
 * Isolated on-demand login activity strictly for harvesting session cookies into Netscape cookies.txt.
 * Destroyed immediately on exit so MainActivity stays 100% pure Jetpack Compose with zero WebView overhead.
 */
class CookieLoginActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PLATFORM = "platform_id"
        const val EXTRA_SAVED_COUNT = "saved_count"

        fun createIntent(context: Context, platform: CookiePlatform): Intent =
            Intent(context, CookieLoginActivity::class.java).apply {
                putExtra(EXTRA_PLATFORM, platform.id)
            }
    }

    private var webViewRef: WebView? = null
    private var loadProgress by mutableIntStateOf(0)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#101018")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#101018"))
        )

        val app = application as BitKitApplication
        val platform = CookiePlatform.fromId(intent.getStringExtra(EXTRA_PLATFORM))
        val titleText = app.i18n.t("mobile.cookieLoginTitle", mapOf("site" to platform.displayName))
        val hintText = app.i18n.t("mobile.cookieLoginHint")
        val saveLabel = app.i18n.t("mobile.cookieSaveBtn")

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)

        setContent {
            BitKitTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BitKitColors.BgPrimary)
                        .navigationBarsPadding()
                ) {
                    // BitKit Dark Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BitKitColors.BgSecondary)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { finish() }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = BitKitColors.TextPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = titleText,
                                    color = BitKitColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = hintText,
                                    color = BitKitColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { harvestAndFinish(platform) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BitKitColors.AccentTealHover,
                                    contentColor = androidx.compose.ui.graphics.Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(saveLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = BitKitColors.AccentTealBright,
                                trackColor = BitKitColors.BgElevated
                            )
                        }
                        HorizontalDivider(color = BitKitColors.GlassBorder)
                    }

                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewRef = this
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                // Remove "; wv" marker so Google/YouTube OAuth allows sign-in smoothly
                                settings.userAgentString = settings.userAgentString
                                    .replace("; wv)", ")")
                                    .replace("Version/4.0 ", "")
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                        // Keep http/https inside login WebView; block intent:// or native app hijacks
                                        return scheme != "http" && scheme != "https"
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                    }
                                }
                                loadUrl(platform.loginUrl)
                            }
                        }
                    )
                }
            }
        }
    }

    private fun harvestAndFinish(platform: CookiePlatform) {
        val app = application as BitKitApplication
        val cm = CookieManager.getInstance()
        cm.flush()

        val collected = mutableListOf<Pair<String, String>>()
        for ((url, domain) in platform.cookieUrls) {
            val raw = cm.getCookie(url)
            if (!raw.isNullOrBlank()) {
                collected += (domain to raw)
            }
        }
        webViewRef?.url?.let { currentUrl ->
            val rawCurrent = cm.getCookie(currentUrl)
            val host = runCatching { android.net.Uri.parse(currentUrl).host }.getOrNull()
            if (!rawCurrent.isNullOrBlank() && !host.isNullOrBlank()) {
                collected += (host to rawCurrent)
            }
        }

        val status = app.cookieStore.mergeHeaderCookies(collected)
        setResult(RESULT_OK, Intent().putExtra(EXTRA_SAVED_COUNT, status.count))
        finish()
    }

    override fun onDestroy() {
        webViewRef?.apply {
            stopLoading()
            clearHistory()
            destroy()
        }
        webViewRef = null
        super.onDestroy()
    }
}
