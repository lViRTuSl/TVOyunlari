package com.virtus.tombala

import android.app.Activity
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.graphics.Point
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Görüntü kalitesi. Her cihaz en yüksekten başlar; uygulama ekrandayken kapanırsa sonraki açılışta bir basamak iner,
 * bellek biterse açıkken iner. 2: 4K ve bütün efektler, 1: sistemin verdiği çözünürlük ve bütün efektler, 0: süslemeler kapalı.
 */
object Quality {
    @Volatile var level = 2; private set
    val lite get() = level == 0
    /** Ayarlar'da görünen gerçek çizim boyutu. */
    var drawn by mutableStateOf("")
    private var ready = false
    private const val STORE = "goruntu"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(STORE, Context.MODE_PRIVATE)
    fun memory(c: Context) = ActivityManager.MemoryInfo().also { (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }

    fun start(c: Context) {
        if (ready) return; ready = true
        val p = prefs(c); val now = System.currentTimeMillis()
        if (p.getInt("surum", 0) != BuildConfig.VERSION_CODE) { p.edit().clear().putInt("surum", BuildConfig.VERSION_CODE).putLong("bakildi", now).apply(); return }
        level = p.getInt("basamak", 2)
        val e = p.edit().putLong("bakildi", now).putBoolean("ekranda", false)
        val died = if (Build.VERSION.SDK_INT >= 30) runCatching { ended(c, p.getLong("bakildi", now)) }.getOrDefault(false) else p.getBoolean("ekranda", false).let { open ->
            // Eski Android neden kapandığını söylemez; fiş çekilmesiyle karışmasın diye art arda ikincisi sayılır
            val n = if (open) p.getInt("kapanma", 0) + 1 else 0
            e.putInt("kapanma", if (n >= 2) 0 else n); n >= 2
        }
        e.apply()
        if (died) lower(c, "önceki açılış ekrandayken kapandı")
    }

    @androidx.annotation.RequiresApi(30)
    private fun ended(c: Context, since: Long): Boolean = (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getHistoricalProcessExitReasons(null, 0, 8).any {
        it.timestamp > since && it.processName == c.packageName && it.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE &&
            it.reason in listOf(ApplicationExitInfo.REASON_LOW_MEMORY, ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR)
    }

    fun lower(c: Context, why: String) {
        if (level == 0) return
        level--; prefs(c).edit().putInt("basamak", level).apply(); Log.w("Goruntu", "Basamak $level: $why")
    }

    fun visible(c: Context, on: Boolean) { if (Build.VERSION.SDK_INT < 30) prefs(c).edit().putBoolean("ekranda", on).apply() }

    private fun window(a: Activity) = Point().also { @Suppress("DEPRECATION") a.windowManager.defaultDisplay.getRealSize(it) }
    fun note(w: Int, h: Int) { drawn = "$w x $h"; Log.i("Goruntu", "Çizim $drawn, basamak $level") }

    /**
     * Ekran 4K, sistemin uygulamalara verdiği pencere daha küçükse ek çizim katmanının boyutu; gerek yoksa null.
     * Ekran 4K'ya geçebiliyor ama geçmemişse önce onu ister; geçiş olursa sistem yeni boyutu kendisi bildirir.
     */
    fun target(a: Activity): Point? {
        val s = window(a); note(s.x, s.y)
        if (Build.VERSION.SDK_INT < 26 || level < 2 || s.x < s.y || s.x >= 3840) return null
        val m = memory(a)
        if ((a.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice || m.totalMem < 1_250_000_000L || m.availMem < m.threshold + 200_000_000L) return null
        @Suppress("DEPRECATION") val d = a.windowManager.defaultDisplay; val now = d.mode
        Log.i("Goruntu", "Pencere ${s.x}x${s.y}, ekran kipi ${now.physicalWidth}x${now.physicalHeight}, seçenekler ${d.supportedModes.joinToString { "${it.physicalWidth}x${it.physicalHeight}@${it.refreshRate.toInt()}" }}")
        if (now.physicalWidth < 3840) {
            val up = d.supportedModes.filter { it.physicalWidth == 3840 && it.physicalHeight == 2160 }.minByOrNull { kotlin.math.abs(it.refreshRate - now.refreshRate) } ?: return null
            a.window.attributes = a.window.attributes.apply { preferredDisplayModeId = up.modeId }
        }
        return Point(3840, 3840 * s.y / s.x)
    }
}
