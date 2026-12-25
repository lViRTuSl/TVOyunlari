package com.virtus.tombala

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** GitHub'da yayınlanmış bir sürüm. [sha256] yayında yoksa null. */
data class Release(val version: String, val url: String, val size: Long, val sha256: String?) {
    companion object {
        /** "v1.10.0" ile "1.9.2" gibi adları sayı sayı karşılaştırır. */
        fun newer(a: String, b: String): Boolean {
            fun parts(s: String) = s.trim().removePrefix("v").split('.', '-').map { it.toIntOrNull() ?: 0 }
            val x = parts(a); val y = parts(b)
            for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
            return false
        }

        /** GitHub'ın "latest release" yanıtından APK'yı bulur; [current] zaten güncelse null. */
        fun parse(json: String, current: String): Release? {
            val o = JSONObject(json); val version = o.getString("tag_name").removePrefix("v")
            if (!newer(version, current)) return null
            val a = o.getJSONArray("assets")
            val apk = (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
            return Release(version, apk.getString("browser_download_url"), apk.optLong("size"), apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"))
        }
    }
}

sealed interface UpdateState {
    val release: Release
    data class Found(override val release: Release) : UpdateState
    data class Loading(override val release: Release, val percent: Int) : UpdateState
    /** İndi; Android'in kurulum onayı açıldı ya da açılmayı bekliyor. */
    data class Ready(override val release: Release, val file: File) : UpdateState
    data class Failed(override val release: Release) : UpdateState
}

/**
 * Uygulamanın kendini güncellemesi: yayındaki son sürüme bakar, istenince APK'yı indirir ve Android'in kurulum ekranını açar.
 * Kaynak adresi tek yerde, build.gradle.kts içindeki UPDATE_URL'dedir. İmza denetimini kurulumda Android yapar.
 */
class Updater(private val app: Context, private val scope: CoroutineScope) {
    var state by mutableStateOf<UpdateState?>(null); private set
    /** Ayarlar'daki satırın metni. */
    var note by mutableStateOf("Sürüm ${BuildConfig.VERSION_NAME}"); private set
    private var job: Job? = null
    private val dir get() = if (Build.VERSION.SDK_INT >= 24) File(app.cacheDir, "guncelleme") else File(app.externalCacheDir ?: app.cacheDir, "guncelleme")

    /** Açılışta sessizce bakar: internet yoksa ya da sürüm güncelse hiçbir şey göstermez. */
    fun check(byHand: Boolean = false) {
        if (job?.isActive == true || state != null) return
        if (byHand) note = "Denetleniyor…"
        job = scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { Release.parse(open(BuildConfig.UPDATE_URL).run { inputStream.use { it.bufferedReader().readText() } }, BuildConfig.VERSION_NAME) } }
            r.getOrNull()?.let { state = UpdateState.Found(it) } ?: withContext(Dispatchers.IO) { dir.deleteRecursively() }
            note = if (!byHand || state != null) "Sürüm ${BuildConfig.VERSION_NAME}" else if (r.isFailure) "Şu an bakılamadı" else "${BuildConfig.VERSION_NAME}, en yeni sürüm"
        }
    }

    /** Bu açılışta bir daha sorulmaz; Ayarlar'dan yine bakılabilir. */
    fun later() { job?.cancel(); state = null }

    fun start() {
        val s = state ?: return
        if (s is UpdateState.Loading) return
        if (s is UpdateState.Ready && s.file.exists()) return install(s.file)
        val r = s.release
        state = UpdateState.Loading(r, 0)
        job = scope.launch {
            val f = runCatching { withContext(Dispatchers.IO) { download(r) { p -> scope.launch { if (state is UpdateState.Loading) state = UpdateState.Loading(r, p) } } } }
            if (state !is UpdateState.Loading) return@launch
            val file = f.getOrNull()
            if (file == null) state = UpdateState.Failed(r) else { state = UpdateState.Ready(r, file); install(file) }
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        if (Build.VERSION.SDK_INT < 25 && this is javax.net.ssl.HttpsURLConnection) runCatching { Roots.factory(app) }.onSuccess { sslSocketFactory = it }
        connectTimeout = 10_000; readTimeout = 20_000
        setRequestProperty("User-Agent", "TVOyunlari")
        if (responseCode != 200) throw IOException("HTTP $responseCode")
    }

    private suspend fun download(r: Release, progress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        dir.deleteRecursively(); dir.mkdirs()
        val f = File(dir, "TVOyunlari-${r.version}.apk"); val sha = MessageDigest.getInstance("SHA-256")
        val c = open(r.url); val total = if (r.size > 0) r.size else c.contentLength.toLong()
        var done = 0L; var shown = 0
        c.inputStream.use { i -> f.outputStream().use { o ->
            val b = ByteArray(64 * 1024)
            while (true) {
                ensureActive()
                val n = i.read(b); if (n < 0) break
                o.write(b, 0, n); sha.update(b, 0, n); done += n
                val p = if (total > 0) (done * 100 / total).toInt().coerceAtMost(100) else 0
                if (p != shown) { shown = p; progress(p) }
            }
        } }
        val hex = sha.digest().joinToString("") { "%02x".format(it) }
        val info = app.packageManager.getPackageArchiveInfo(f.path, 0)
        if ((r.size > 0 && done != r.size) || (r.sha256 != null && !r.sha256.equals(hex, true)) || info?.packageName != app.packageName ||
            PackageInfoCompat.getLongVersionCode(info) <= BuildConfig.VERSION_CODE) { f.delete(); throw IOException("Dosya bozuk") }
        f
    }

    /** Android'in kendi kurulum ekranı. Eski TV'ler (Android 6) yalnız dosya adresini tanır. */
    private fun install(f: File) {
        val uri = if (Build.VERSION.SDK_INT >= 24) FileProvider.getUriForFile(app, "${app.packageName}.dosya", f) else Uri.fromFile(f)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (runCatching { app.startActivity(i) }.isFailure) state?.let { state = UpdateState.Failed(it.release) }
    }
}
