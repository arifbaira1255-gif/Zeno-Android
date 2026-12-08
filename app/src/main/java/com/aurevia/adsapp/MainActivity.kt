package com.aurevia.adsapp

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import com.aurevia.adsapp.databinding.ActivityMainBinding
import org.json.JSONObject

/**
 * Main screen: hosts the ad units inside a WebView.
 *
 * The ad markup is served from a local asset over an https:// origin
 * (appassets.androidplatform.net) so that third-party ad scripts and their
 * cookies behave exactly as they would on a real https page.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var webView: WebView
    private var assetLoader: WebViewAssetLoader? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        webView = b.webView

        // ---- WebView configuration: JS + third-party cookies + DOM storage ----
        val s: WebSettings = webView.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.loadsImagesAutomatically = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.mediaPlaybackRequiresUserGesture = false
        s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.setSupportZoom(false)
        s.builtInZoomControls = false
        s.userAgentString = s.userAgentString + " ZenoAds/1.0"

        // Third-party cookies (required by most ad networks)
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(webView, true)
        }

        // Serve /assets over https://appassets.androidplatform.net/
        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader?.shouldInterceptRequest(request.url)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                b.loadingOverlay.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                b.loadingOverlay.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                // Only surface main-frame failures; ad iframe failures are normal.
                if (request?.isForMainFrame == true) {
                    b.loadingOverlay.visibility = View.GONE
                    Log.w(TAG, "main frame error: ${error?.description}")
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(msg: android.webkit.ConsoleMessage?): Boolean {
                Log.d(TAG, "console: ${msg?.message()}")
                return true
            }
        }

        webView.addJavascriptInterface(AdBridge(), "ZenoBridge")

        b.reloadButton.setOnClickListener {
            b.statusText.text = getString(R.string.status_loading)
            webView.reload()
        }

        webView.loadUrl("https://appassets.androidplatform.net/assets/ads.html")
    }

    /** Receives per-unit load reports from the page. */
    inner class AdBridge {
        @android.webkit.JavascriptInterface
        fun onUnitStatus(payload: String) {
            runOnUiThread {
                try {
                    val o = JSONObject(payload)
                    val name = o.optString("name", "unit")
                    val ok = o.optBoolean("ok", false)
                    val detail = o.optString("detail", "")
                    Log.i(TAG, "unit $name ok=$ok $detail")
                    b.statusText.text = if (ok) {
                        getString(R.string.status_ok, name)
                    } else {
                        getString(R.string.status_fail, name)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "bad payload", e)
                }
            }
        }

        @android.webkit.JavascriptInterface
        fun onAllDone(summary: String) {
            runOnUiThread {
                b.statusText.text = summary
                Toast.makeText(this@MainActivity, summary, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        try {
            webView.loadUrl("about:blank")
            webView.removeJavascriptInterface("ZenoBridge")
            webView.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "webview teardown", e)
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ZenoAds"
    }
}
