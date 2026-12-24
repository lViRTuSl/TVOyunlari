package com.virtus.tombala

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.virtus.tombala.ui.Root

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); Weak.check(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        val demo = if (BuildConfig.DEBUG) intent.getStringExtra("demo") else null
        if (savedInstanceState == null && demo == null) model.updater.check()
        setContent { if (demo != null) com.virtus.tombala.ui.Demo(demo) else Root(model) }
    }

    override fun onStop() { super.onStop(); model.onStop() }
    @Deprecated("Deprecated in Java") override fun onLowMemory() { super.onLowMemory(); com.virtus.tombala.scene.FlameHeat.trim() }
    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); if (level >= TRIM_MEMORY_UI_HIDDEN || level == TRIM_MEMORY_RUNNING_CRITICAL) com.virtus.tombala.scene.FlameHeat.trim() }
}
