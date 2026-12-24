package com.virtus.tombala.poly

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** MultiPoly ekranı: oyunu yürüten cihazın sayfasını gösterir ve sayfaya uygulamanın yaptıklarını açar (kopya tutma, bildirim, QR okuma). */
class PolyActivity : ComponentActivity() {
    private var web: WebView? = null
    private val tv by lazy { isTv(this) }
    private val home get() = "http://127.0.0.1:${PolyHost.node(this).port}/"
    private var asked = false
    /** Açık olan sayfa: sistem bellek için sayfayı ya da uygulamayı kapatırsa aynı oyuna dönülür. */
    private var at = ""
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("adres", at) }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private val scanner = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringExtra("kod")?.let { web?.evaluateJavascript("scanned(${Json.write(it)})", null) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.rgb(7, 24, 39)))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (tv || resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) hideBars()
        if (tv) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        PolyHost.visible = true; PolyHost.node(this); PolyService.start(this)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() {
            val w = web ?: return finish()
            w.evaluateJavascript("window.appBack ? appBack() : false") { if (it != "true") finish() }
        } })
        com.virtus.tombala.Weak.check(this)
        show(b?.getString("adres")?.takeIf(::local) ?: target(intent) ?: home)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); target(i)?.let { web?.loadUrl(it) } }

    /** "Uygulamada aç" bağlantısı: multipoly://adres:kapı/?s=… */
    private fun target(i: Intent?): String? = i?.data?.takeIf { it.scheme == "multipoly" && Regex("""(\d{1,3}\.){3}\d{1,3}:\d{2,5}""").matches(it.authority.orEmpty()) }?.let { "http://${it.authority}/?${it.encodedQuery.orEmpty()}" }

    private fun hideBars() = WindowInsetsControllerCompat(window, window.decorView).apply { systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; hide(WindowInsetsCompat.Type.systemBars()) }
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); if (c.orientation == Configuration.ORIENTATION_LANDSCAPE) hideBars() else WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars()) }

    @SuppressLint("SetJavaScriptEnabled")
    private fun show(url: String) {
        val w = runCatching { WebView(this) }.getOrNull() ?: return setContentView(TextView(this).apply {
            text = "Bu cihazda Android System WebView bulunamadı.\nPlay Store'dan kurup yeniden dene."; textSize = 24f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        })
        web = w
        w.setBackgroundColor(Color.rgb(7, 24, 39)); w.overScrollMode = View.OVER_SCROLL_NEVER; w.isFocusable = true; w.isFocusableInTouchMode = true
        w.settings.apply { javaScriptEnabled = true; domStorageEnabled = true; mediaPlaybackRequiresUserGesture = false; cacheMode = WebSettings.LOAD_NO_CACHE; textZoom = 100; useWideViewPort = true; loadWithOverviewMode = false; allowFileAccess = false; allowContentAccess = false }
        w.addJavascriptInterface(Bridge(), "Native")
        w.webViewClient = object : WebViewClient() {
            // Yalnız yerel ağdaki oyun sayfaları açılır
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !local(r.url.toString())
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) { if (r.isForMainFrame) v.postDelayed({ if (r.url.toString() != home) v.loadUrl(home) else v.reload() }, 800) }
            override fun doUpdateVisitedHistory(v: WebView, u: String, r: Boolean) { at = u }
            override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean {
                android.util.Log.w("MultiPoly", "Sayfa süreci gitti, çökme: ${Build.VERSION.SDK_INT >= 26 && d.didCrash()}")
                web = null; (v.parent as? android.view.ViewGroup)?.removeView(v); v.destroy(); if (!isFinishing) show(at.takeIf(::local) ?: home); return true
            }
        }
        if (Build.VERSION.SDK_INT >= 26) w.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        if (com.virtus.tombala.BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
        setContentView(w)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(w) { v, i -> val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()); v.setPadding(0, 0, 0, 0)
            (v.layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.let { it.setMargins(s.left, s.top, s.right, s.bottom); v.layoutParams = it }; WindowInsetsCompat.CONSUMED }
        w.requestFocus(); w.loadUrl(url)
    }

    private fun local(u: String) = Regex("""http://(127\.|10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|169\.254\.)[\d.]+(:\d+)?/.*""").matches(u)

    override fun onStart() { super.onStart(); PolyHost.visible = true; androidx.core.app.NotificationManagerCompat.from(this).let { m -> last?.let { m.cancel(it.hashCode()) } } }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onStop() { PolyHost.visible = false; super.onStop() }
    override fun onDestroy() { web?.destroy(); web = null; super.onDestroy() }
    private var last: String? = null

    /** Sayfanın kullandığı uygulama işlevleri. */
    private inner class Bridge {
        @JavascriptInterface fun kind() = if (tv) "tv" else "telefon"
        @JavascriptInterface fun weak() = com.virtus.tombala.Weak.on
        @JavascriptInterface fun dev() = PolyHost.dev(this@PolyActivity)
        @JavascriptInterface fun home() = this@PolyActivity.home
        @JavascriptInterface fun lan() = PolyHost.node(this@PolyActivity).url
        @JavascriptInterface fun joined(id: String, url: String, pin: String, seat: Int) {
            if (last != id) { last = id; if (Build.VERSION.SDK_INT >= 33 && !tv && !asked) { asked = true; runOnUiThread { if (ContextCompat.checkSelfPermission(this@PolyActivity, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) permission.launch("android.permission.POST_NOTIFICATIONS") } } }
            // Kendi yürüttüğümüz oyunun kopyasına gerek yok
            if (!url.startsWith("http://127.") && seat > 0) PolyHost.node(this@PolyActivity).follow(id, url, pin = pin)
        }
        @JavascriptInterface fun left(id: String) { last = null; PolyHost.node(this@PolyActivity).unfollow(id) }
        @JavascriptInterface fun canScan() = !tv && packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        @JavascriptInterface fun scan() = runOnUiThread { scanner.launch(Intent(this@PolyActivity, ScanActivity::class.java)) }
        @JavascriptInterface fun exit() = runOnUiThread { finish() }
        @JavascriptInterface fun buzz() { val v = getSystemService(VIBRATOR_SERVICE) as Vibrator; if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)) else @Suppress("DEPRECATION") v.vibrate(120) }
    }
}
