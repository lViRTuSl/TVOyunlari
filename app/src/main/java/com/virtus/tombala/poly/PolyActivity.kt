package com.virtus.tombala.poly

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.text.InputFilter
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.virtus.tombala.Quality
import com.virtus.tombala.Sharp

/** MultiPoly ekranı: oyunu yürüten cihazın sayfasını gösterir ve sayfaya uygulamanın yaptıklarını açar (kopya tutma, bildirim, QR okuma). */
open class PolyActivity : ComponentActivity() {
    private var web: WebView? = null
    private val tv by lazy { isTv(this) }
    /** Sayfanın adresi; aynı kabuğu kullanan öteki oyun kendi sunucusunu verir. */
    protected open val home get() = "http://127.0.0.1:${PolyHost.node(this).port}/"
    protected open fun begin() { PolyHost.visible = true; PolyHost.node(this); PolyService.start(this) }
    protected open fun front(on: Boolean) { PolyHost.visible = on }
    /** Online kurulacaksa oyunu yürüten sunucu listeye konur. */
    protected open fun online(s: OnlineSpec) { PolyHost.node(this).goOnline(s) }
    private var hosting = false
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
        // Telefonun döndürme kilidi açık olsa da oyun ekranı telefonla birlikte döner
        requestedOrientation = if (tv) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        begin(); Online.hostOf(this, intent)?.let { hosting = true; online(it) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() {
            val w = web ?: return finish()
            w.evaluateJavascript("window.appBack ? appBack() : false") { if (it != "true") finish() }
        } })
        Quality.start(this)
        show(b?.getString("adres")?.takeIf(::local) ?: target(intent) ?: home)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); target(i)?.let { web?.loadUrl(it) } }

    /** "Uygulamada aç" bağlantısı: multipoly://adres:kapı/?s=… */
    private fun target(i: Intent?): String? = i?.data?.takeIf { it.scheme == "multipoly" && Regex("""(\d{1,3}\.){3}\d{1,3}:\d{2,5}""").matches(it.authority.orEmpty()) }?.let { "http://${it.authority}/?${it.encodedQuery.orEmpty()}" }

    private fun hideBars() = WindowInsetsControllerCompat(window, window.decorView).apply { systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; hide(WindowInsetsCompat.Type.systemBars()) }
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); if (c.orientation == Configuration.ORIENTATION_LANDSCAPE) hideBars() else WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars()) }

    private fun show(url: String) {
        sharp?.close(); sharp = null
        val s = if (tv) Quality.target(this) else null
        if (s == null || Build.VERSION.SDK_INT < 26) return setContentView(page(this, url))
        sharp = Sharp(this, s, { c -> page(c, url) }) { why -> Quality.lower(this, why); web?.destroy(); web = null; show(url) }
        setContentView(sharp)
    }

    private var sharp: Sharp? = null
    override fun dispatchKeyEvent(e: KeyEvent) = sharp?.key(e) == true || super.dispatchKeyEvent(e)
    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) sharp?.focus() }
    /** Görüntü katmanı değişirken sayfa yeniden açılır, oyun sunucuda sürdüğü için aynı yerden devam eder. */
    private fun again() { web?.destroy(); web = null; show(at.takeIf(::local) ?: home) }
    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level == TRIM_MEMORY_RUNNING_CRITICAL && sharp != null && Quality.memory(this).lowMemory) { Quality.lower(this, "bellek azaldı"); again() } }

    @SuppressLint("SetJavaScriptEnabled")
    private fun page(c: Context, url: String): View {
        val w = runCatching { WebView(c) }.getOrNull() ?: return TextView(c).apply {
            text = "Bu cihazda Android System WebView bulunamadı.\nPlay Store'dan kurup yeniden dene."; textSize = 24f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        }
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
                web = null; (v.parent as? android.view.ViewGroup)?.removeView(v); v.destroy(); if (!isFinishing) { if (shown) Quality.lower(this@PolyActivity, "sayfa süreci kapandı"); show(at.takeIf(::local) ?: home) }; return true
            }
        }
        if (Build.VERSION.SDK_INT >= 26) w.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        if (com.virtus.tombala.BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(w) { v, i -> val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()); v.setPadding(0, 0, 0, 0)
            (v.layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.let { it.setMargins(s.left, s.top, s.right, s.bottom); v.layoutParams = it }; WindowInsetsCompat.CONSUMED }
        w.requestFocus(); w.loadUrl(url); return w
    }

    private fun ask(key: String, title: String, value: String, max: Int) {
        val e = EditText(this).apply { setText(value); setSelection(text.length); isSingleLine = true; filters = arrayOf(InputFilter.LengthFilter(max)); imeOptions = EditorInfo.IME_ACTION_DONE }
        val d = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(title).setView(e).setPositiveButton("Tamam") { _, _ -> web?.evaluateJavascript("typed(${Json.write(key)},${Json.write(e.text.toString())})", null) }.setNegativeButton("Vazgeç", null).create()
        e.setOnEditorActionListener { _, a, _ -> (a == EditorInfo.IME_ACTION_DONE).also { if (it) d.getButton(AlertDialog.BUTTON_POSITIVE).performClick() } }
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE); d.show(); e.requestFocus()
    }

    private fun local(u: String) = Online.page(u) || Regex("""http://(127\.|10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|169\.254\.)[\d.]+(:\d+)?/.*""").matches(u)

    private var shown = false
    override fun onStart() { super.onStart(); shown = true; Quality.visible(this, true); front(true); androidx.core.app.NotificationManagerCompat.from(this).let { m -> last?.let { m.cancel(it.hashCode()) } } }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onStop() { shown = false; Quality.visible(this, false); front(false); super.onStop() }
    override fun onDestroy() { runCatching { voice?.shutdown() }; voice = null; sharp?.close(); sharp = null; web?.destroy(); web = null; if (hosting && isFinishing) PolyHost.offline(); super.onDestroy() }
    private var last: String? = null

    private var voice: TextToSpeech? = null; private var ready = false
    private fun speak(text: String, lang: String) {
        fun now() { val v = voice ?: return; if (ready) runCatching { if (v.setLanguage(java.util.Locale(lang)) >= TextToSpeech.LANG_AVAILABLE) { v.setSpeechRate(0.85f); v.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kelime") } } }
        if (voice != null) return now()
        voice = runCatching { TextToSpeech(applicationContext) { r -> runOnUiThread { ready = r == TextToSpeech.SUCCESS; now() } } }.getOrNull()
    }

    /** Sayfanın kullandığı uygulama işlevleri. */
    private inner class Bridge {
        @JavascriptInterface fun kind() = if (tv) "tv" else "telefon"
        @JavascriptInterface fun weak() = Quality.lite
        /** 4K katmanında sistem klavyesi açılamaz; yazı ayrı bir pencerede alınır. */
        @JavascriptInterface fun type(key: String, title: String, value: String, max: Int): Boolean { if (sharp == null) return false; runOnUiThread { ask(key, title, value, max) }; return true }
        @JavascriptInterface fun dev() = PolyHost.dev(this@PolyActivity)
        @JavascriptInterface fun home() = this@PolyActivity.home
        @JavascriptInterface fun lan() = PolyHost.node(this@PolyActivity).url
        @JavascriptInterface fun joined(id: String, url: String, pin: String, seat: Int) {
            if (last != id) { last = id; if (Build.VERSION.SDK_INT >= 33 && !tv && !asked) { asked = true; runOnUiThread { if (ContextCompat.checkSelfPermission(this@PolyActivity, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) permission.launch("android.permission.POST_NOTIFICATIONS") } } }
            // Kendi yürüttüğümüz oyunun kopyasına gerek yok
            if (!url.startsWith("http://127.") && seat > 0) PolyHost.node(this@PolyActivity).follow(id, url, pin = pin)
        }
        @JavascriptInterface fun left(id: String) { last = null; PolyHost.node(this@PolyActivity).unfollow(id) }
        @JavascriptInterface fun canScan() = !tv && !hosting && packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        @JavascriptInterface fun scan() = runOnUiThread { scanner.launch(Intent(this@PolyActivity, ScanActivity::class.java)) }
        @JavascriptInterface fun exit() = runOnUiThread { finish() }
        /** Kelimeyi cihazın kendi okuyucusuyla söyler; okuyucu ya da dil yoksa sessiz geçer. */
        @JavascriptInterface fun say(text: String, lang: String) = runOnUiThread { speak(text.take(60), lang) }
        /** Sıra sende: iki vuruşlu titreşim. */
        @JavascriptInterface fun pulse() { val v = getSystemService(VIBRATOR_SERVICE) as Vibrator; val p = longArrayOf(0, 90, 70, 170); if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(p, -1)) else @Suppress("DEPRECATION") v.vibrate(p, -1) }
        @JavascriptInterface fun buzz() { val v = getSystemService(VIBRATOR_SERVICE) as Vibrator; if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)) else @Suppress("DEPRECATION") v.vibrate(120) }
    }
}
