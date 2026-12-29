package com.virtus.tombala

import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import com.virtus.tombala.poly.isTv
import com.virtus.tombala.ui.Root

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); Quality.start(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        val demo = if (BuildConfig.DEBUG) intent.getStringExtra("demo") else null
        if (savedInstanceState == null && demo == null) model.updater.check()
        if (savedInstanceState == null) called(intent)
        if (demo != null) setContent { com.virtus.tombala.ui.Demo(demo) } else open()
    }

    /** Davet: tvoyunlari://k/<6 rakam> */
    private fun called(i: android.content.Intent?) { i?.data?.takeIf { it.scheme == "tvoyunlari" }?.lastPathSegment?.takeIf(com.virtus.tombala.poly.Code::valid)?.let { model.call = it } }
    override fun onNewIntent(i: android.content.Intent) { super.onNewIntent(i); called(i) }

    /** 4K ekranda ek çizim katmanı, değilse ya da açılamazsa olağan pencere. */
    private var sharp: Sharp? = null
    private fun open() {
        sharp?.close(); sharp = null
        val s = if (isTv(this)) Quality.target(this) else null
        if (s == null || android.os.Build.VERSION.SDK_INT < 26) return setContent { Root(model) }
        sharp = Sharp(this, s, { c -> ComposeView(c).apply { id = R.id.icerik; setContent { CompositionLocalProvider(LocalContext provides this@MainActivity) { Root(model) } } } }) { Quality.lower(this, it); open() }
        setContentView(sharp)
    }
    override fun dispatchKeyEvent(e: KeyEvent) = sharp?.key(e) == true || super.dispatchKeyEvent(e)
    /** Ekran 4K'ya geçince sistem pencereyi büyüttüyse ek katmana gerek kalmaz. */
    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); if (sharp != null && resources.displayMetrics.widthPixels >= 3840) open() else if (sharp == null) Quality.note(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) }
    private fun tight() {
        com.virtus.tombala.scene.FlameHeat.trim()
        if (sharp != null && Quality.memory(this).lowMemory) { Quality.lower(this, "bellek azaldı"); open() }
    }
    override fun onStart() { super.onStart(); Quality.visible(this, true) }
    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) sharp?.focus() }
    override fun onDestroy() { sharp?.close(); sharp = null; super.onDestroy() }

    override fun onStop() { super.onStop(); model.onStop(); Quality.visible(this, false) }
    @Deprecated("Deprecated in Java") override fun onLowMemory() { super.onLowMemory(); tight() }
    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level == TRIM_MEMORY_RUNNING_CRITICAL) tight() else if (level >= TRIM_MEMORY_UI_HIDDEN) com.virtus.tombala.scene.FlameHeat.trim() }
}
