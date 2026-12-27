package com.virtus.tombala

import android.content.Context
import android.os.Build
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL

/** Depodaki düz yazı dosyasını alır (TabuTV kartları, scrubTV ek kelimeleri). */
object Fetch {
    class Text(val text: String, val tag: String?)

    /** [tag] son indirilenin etiketi: dosya değişmediyse GitHub 304 döner, bir şey inmez. [urls] boşlukla ayrılır; ilki yanıt vermezse (engel, depo adı değişikliği) sıradaki denenir. */
    fun get(app: Context, urls: String, tag: String?): Text? {
        for ((i, u) in urls.split(' ').withIndex()) {
            val r = runCatching { ask(app, u, tag?.takeIf { it.startsWith("$i ") }?.substring(2)) }
            Log.i("TVOyunlari", "dosya $i ${u.substringAfterLast('/')}: ${r.getOrNull()?.first ?: r.exceptionOrNull()}")
            val (code, text, etag) = r.getOrNull() ?: continue
            if (code == 304) return null
            if (code == 200 && text != null) return Text(text, etag?.let { "$i $it" })
        }
        return null
    }

    private fun ask(app: Context, url: String, tag: String?): Triple<Int, String?, String?> {
        val c = URL(url).openConnection() as HttpURLConnection
        if (Build.VERSION.SDK_INT < 25 && c is javax.net.ssl.HttpsURLConnection) runCatching { Roots.factory(app) }.onSuccess { c.sslSocketFactory = it }
        c.connectTimeout = 10_000; c.readTimeout = 20_000; c.useCaches = false
        c.setRequestProperty("User-Agent", "TVOyunlari"); c.setRequestProperty("Accept", "application/vnd.github.raw, */*"); if (tag != null) c.setRequestProperty("If-None-Match", tag)
        try {
            if (c.responseCode != 200) return Triple(c.responseCode, null, null)
            val o = java.io.ByteArrayOutputStream(); val k = ByteArray(16_384)
            c.inputStream.use { i -> while (true) { val n = i.read(k); if (n < 0) break; o.write(k, 0, n); if (o.size() > 3_000_000) return Triple(413, null, null) } }
            return Triple(200, o.toByteArray().toString(Charsets.UTF_8), c.getHeaderField("ETag"))
        } finally { c.disconnect() }
    }
}
