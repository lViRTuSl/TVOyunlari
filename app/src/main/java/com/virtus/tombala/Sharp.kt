package com.virtus.tombala

import android.app.Presentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Point
import android.graphics.drawable.ColorDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * Televizyonlar uygulama pencerelerini çoğunlukla 1080p verir, yalnız [SurfaceView] ekranın gerçek çözünürlüğünde çizilebilir.
 * İçerik bu yüzden 4K bir sanal ekranda çizilir ve o ekranın görüntüsü doğrudan yüzeye gider. Kumanda ve fare içeriğe aktarılır.
 */
@RequiresApi(26)
class Sharp(private val host: ComponentActivity, private val size: Point, private val content: (Context) -> View, private val failed: (String) -> Unit) : SurfaceView(host), SurfaceHolder.Callback {
    private var screen: VirtualDisplay? = null
    private var page: Page? = null
    private var closed = false

    init {
        // Boyutlar sabit kalınca kart ölçüleri değişmez: iki kat piksel, iki kat yoğunluk
        holder.setFixedSize(size.x, size.y); holder.addCallback(this); keepScreenOn = true
    }

    private inner class Page(d: Display) : Presentation(host, d) {
        lateinit var view: View
        override fun onCreate(b: Bundle?) {
            super.onCreate(b)
            window?.apply {
                setType(WindowManager.LayoutParams.TYPE_PRIVATE_PRESENTATION); setBackgroundDrawable(ColorDrawable(Color.BLACK))
                addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
                decorView.setViewTreeLifecycleOwner(host); decorView.setViewTreeViewModelStoreOwner(host); decorView.setViewTreeSavedStateRegistryOwner(host); decorView.setViewTreeOnBackPressedDispatcherOwner(host)
            }
            view = content(context); setContentView(view)
        }
    }

    override fun surfaceCreated(h: SurfaceHolder) {}
    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {
        if (closed || w != size.x) return
        val s = screen; if (s != null) { s.surface = h.surface; return }
        runCatching {
            val m = host.resources.displayMetrics
            val d = (host.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).createVirtualDisplay("oyun", size.x, size.y, m.densityDpi * size.x / maxOf(1, m.widthPixels), h.surface, DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY)
            screen = d; page = Page(d.display).also { p -> p.show(); p.window!!.decorView.post { focus() } }
            Quality.note(size.x, size.y); postDelayed({ look(2) }, 6000)
        }.onFailure { Log.w("Goruntu", "4K katmanı açılmadı", it); post { if (!closed) failed(it.toString()) } }
    }
    override fun surfaceDestroyed(h: SurfaceHolder) { screen?.surface = null }

    /** Bazı televizyonlarda katman simsiyah kalabilir: resme bakılır, boşsa olağan pencereye dönülür. */
    private fun look(left: Int) {
        if (closed || !holder.surface.isValid) return
        val b = Bitmap.createBitmap(64, 36, Bitmap.Config.ARGB_8888)
        runCatching { PixelCopy.request(this, b, { r ->
            val full = r == PixelCopy.SUCCESS && IntArray(64 * 36).also { b.getPixels(it, 0, 64, 0, 0, 64, 36) }.any { it and 0xFFFFFF != 0 }
            Log.i("Goruntu", "4K katmanı ${if (full) "dolu" else "boş ($r)"}")
            if (!full && !closed) { if (left > 0) postDelayed({ look(left - 1) }, 6000) else failed("4K katmanı boş kaldı") }
        }, handler ?: return) }
    }

    private val decor get() = page?.window?.decorView
    /** Sanal ekranın penceresine sistem odak vermez; içerik kendini odakta bilmezse kumandayı dinlemez. */
    fun focus() { decor?.dispatchWindowFocusChanged(true); page?.view?.let { if (!it.hasFocus()) it.requestFocusFromTouch() } }

    /** Kumanda tuşu; geri tuşu etkinliğin kendi sırasından geçer. */
    fun key(e: KeyEvent): Boolean {
        val d = decor ?: return false
        if (e.keyCode == KeyEvent.KEYCODE_BACK || e.isSystem && e.keyCode !in MEDIA) return false
        if (page?.view?.hasFocus() != true) focus()
        return d.dispatchKeyEvent(e)
    }

    private val kx get() = size.x.toFloat() / maxOf(1, width)
    private val ky get() = size.y.toFloat() / maxOf(1, height)
    private fun scaled(e: MotionEvent): MotionEvent = MotionEvent.obtain(e).apply { transform(Matrix().apply { setScale(kx, ky) }) }
    override fun dispatchTouchEvent(e: MotionEvent): Boolean { val m = scaled(e); return (decor?.dispatchTouchEvent(m) ?: false).also { m.recycle() } }
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean { val m = scaled(e); return (decor?.dispatchGenericMotionEvent(m) ?: false).also { m.recycle() } }

    fun close() {
        if (closed) return; closed = true
        runCatching { page?.dismiss() }; page = null; runCatching { screen?.release() }; screen = null
    }

    private companion object { val MEDIA = listOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE) }
}
