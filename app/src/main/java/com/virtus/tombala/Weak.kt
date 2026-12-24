package com.virtus.tombala

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Zayıf cihaz: az bellekli televizyon ve kutularda ya da eski Android'de süslemeler hafifletilir, oyun aynı kalır. */
object Weak {
    @Volatile var on = false; private set

    fun check(c: Context) {
        val m = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val i = ActivityManager.MemoryInfo().also { m.getMemoryInfo(it) }
        // 2 GB olarak satılan cihaz çekirdek payı yüzünden 1,8 GB kadar gösterir
        on = m.isLowRamDevice || i.totalMem < 1_600_000_000L || m.memoryClass < 128 || Build.VERSION.SDK_INT < 24
    }
}
