package com.virtus.tombala

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Cihazın gücü: 1 GB ve altında ya da eski Android'de süslemeler kapanır, 1,5 GB'ta yalnız bellek tutan resimler küçülür. Oyun aynı kalır. */
object Weak {
    @Volatile var on = false; private set
    @Volatile var tight = false; private set

    fun check(c: Context) {
        val m = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val i = ActivityManager.MemoryInfo().also { m.getMemoryInfo(it) }
        // Sistem, çekirdek payını düştüğü için satılan değerden azını gösterir
        on = m.isLowRamDevice || i.totalMem < 1_150_000_000L || Build.VERSION.SDK_INT < 24
        tight = on || i.totalMem < 1_700_000_000L
    }
}
