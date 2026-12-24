@file:Suppress("DEPRECATION")
package com.virtus.tombala.poly

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.Camera
import android.os.Bundle
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Kamera karesinin (NV21) parlaklık katmanından QR okur. */
object QrReader {
    private val hints = mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true)
    fun read(y: ByteArray, w: Int, h: Int): String? = runCatching { MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(PlanarYUVLuminanceSource(y, w, h, 0, 0, w, h, false))), hints).text }.getOrNull()
}

/** Uygulamanın QR okuyucusu. */
class ScanActivity : ComponentActivity(), SurfaceHolder.Callback {
    private var cam: Camera? = null
    private lateinit var view: SurfaceView
    private lateinit var note: TextView
    private var ready = false
    private val busy = AtomicBoolean(false)
    private val worker = Executors.newSingleThreadExecutor()
    private val ask = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) start() else note.text = "QR okutmak için kamera izni gerekiyor.\nTelefonun kendi kamerasıyla da okutabilirsin." }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val d = resources.displayMetrics.density
        view = SurfaceView(this); view.holder.addCallback(this)
        note = TextView(this).apply { text = "Televizyondaki QR kodu çerçeveye al"; textSize = 18f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding((24 * d).toInt(), (56 * d).toInt(), (24 * d).toInt(), (24 * d).toInt()); setBackgroundColor(0x99071827.toInt()) }
        val frame = View(this).apply { background = GradientDrawable().apply { cornerRadius = 28 * d; setStroke((4 * d).toInt(), Color.rgb(62, 208, 198)) } }
        val s = (240 * d).toInt()
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK); addView(view, FrameLayout.LayoutParams(-1, -1)); addView(frame, FrameLayout.LayoutParams(s, s, Gravity.CENTER)); addView(note, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        })
    }

    override fun surfaceCreated(h: SurfaceHolder) { ready = true; if (ContextCompat.checkSelfPermission(this, "android.permission.CAMERA") == PackageManager.PERMISSION_GRANTED) start() else ask.launch("android.permission.CAMERA") }
    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {}
    override fun surfaceDestroyed(h: SurfaceHolder) { ready = false; stop() }

    private fun start() {
        if (!ready || cam != null) return
        val c = runCatching { Camera.open() }.getOrNull() ?: run { note.text = "Kamera açılamadı"; return }
        cam = c
        runCatching {
            val info = Camera.CameraInfo(); Camera.getCameraInfo(0, info)
            @Suppress("DEPRECATION") val turn = windowManager.defaultDisplay.rotation * 90
            c.setDisplayOrientation((info.orientation - turn + 360) % 360)
            val p = c.parameters; val z = p.supportedPreviewSizes.filter { it.width <= 1920 }.maxByOrNull { it.width * it.height } ?: p.previewSize
            p.setPreviewSize(z.width, z.height)
            for (m in listOf(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE, Camera.Parameters.FOCUS_MODE_AUTO)) if (m in p.supportedFocusModes) { p.focusMode = m; break }
            c.parameters = p
            // Görüntü ekrana esnetilmeden sığsın
            val side = (info.orientation - turn + 360) % 180 == 0; val r = if (side) z.width / z.height.toFloat() else z.height / z.width.toFloat()
            val pw = (view.parent as View).width; val ph = (view.parent as View).height
            view.layoutParams = if (pw / ph.toFloat() > r) FrameLayout.LayoutParams(pw, (pw / r).toInt(), Gravity.CENTER) else FrameLayout.LayoutParams((ph * r).toInt(), ph, Gravity.CENTER)
            c.setPreviewDisplay(view.holder)
            c.setPreviewCallback { data, _ -> if (busy.compareAndSet(false, true)) worker.execute { val t = QrReader.read(data, z.width, z.height); if (t != null) runOnUiThread { done(t) } else busy.set(false) } }
            c.startPreview()
        }.onFailure { note.text = "Kamera açılamadı"; stop() }
    }

    private fun done(t: String) { if (isFinishing) return; setResult(RESULT_OK, Intent().putExtra("kod", t)); finish() }
    private fun stop() { cam?.let { runCatching { it.setPreviewCallback(null); it.stopPreview(); it.release() } }; cam = null }
    override fun onDestroy() { stop(); worker.shutdown(); super.onDestroy() }
}
