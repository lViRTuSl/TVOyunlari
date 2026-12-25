package com.virtus.tombala

import android.content.Context
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory

/**
 * Android 7.1 öncesi, güncelleme dosyasının durduğu adresin bugün kullandığı kök sertifikayı (ISRG Root X1) tanımaz ve indirme başlamaz.
 * Cihazın kendi listesine bu herkese açık kökler eklenir; denetim aynen yapılır.
 */
object Roots {
    private var made: SSLSocketFactory? = null

    fun factory(c: Context): SSLSocketFactory = made ?: run {
        val all = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
        val own = KeyStore.getInstance("AndroidCAStore").apply { load(null, null) }
        for (a in own.aliases()) all.setCertificateEntry(a, own.getCertificate(a))
        c.resources.openRawResource(R.raw.kokler).use { CertificateFactory.getInstance("X.509").generateCertificates(it) }.forEachIndexed { i, x -> all.setCertificateEntry("ek$i", x) }
        val t = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(all) }
        SSLContext.getInstance("TLS").apply { init(null, t.trustManagers, null) }.socketFactory
    }.also { made = it }
}
