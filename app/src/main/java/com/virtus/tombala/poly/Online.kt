package com.virtus.tombala.poly

import android.content.Context
import android.content.Intent
import android.os.Build
import com.virtus.tombala.BuildConfig
import com.virtus.tombala.Roots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Online listedeki bir oyun. */
class OnlineRoom(val id: String, val game: String, val name: String, val people: Int, val step: String)

/** Uygulamanın online sunucuyla işi: liste, parolayla giriş ve oyun ekranlarına verilen bilgiler. */
object Online {
    val base get() = BuildConfig.ONLINE_URL
    /** Sunucu adresi yoksa Online düğmesi hiç çıkmaz, ev oyunları aynen çalışır. */
    val ready get() = base.isNotEmpty()
    private fun tls(c: Context) = if (Build.VERSION.SDK_INT < 25) runCatching { Roots.factory(c.applicationContext) }.getOrNull() else null

    suspend fun rooms(c: Context): List<OnlineRoom> = withContext(Dispatchers.IO) { onlineCall(base, "/api/odalar", tls = tls(c)).objs("rooms").map { OnlineRoom(it.s("id"), it.s("game"), it.s("name"), it.i("n"), it.s("step")) } }
    /** Doğru parolada sayfanın adres eki, yanlışta [OnlineError]. */
    suspend fun enter(c: Context, r: OnlineRoom, pin: String): String = withContext(Dispatchers.IO) { onlineCall(base, "/api/gir", mapOf("id" to r.id, "pin" to pin), tls(c)).let { "o=${r.id}&k=${it.s("k")}" + it.s("q").let { q -> if (q.isEmpty()) "" else "&$q" } } }

    fun spec(c: Context, game: String, name: String, pin: String) = OnlineSpec(base, game, name, pin, BuildConfig.VERSION_NAME, tls = tls(c))
    fun host(i: Intent, game: String, name: String, pin: String): Intent = i.putExtra("online", game).putExtra("ad", name).putExtra("parola", pin)
    fun hostOf(c: Context, i: Intent?): OnlineSpec? = i?.getStringExtra("online")?.takeIf { ready }?.let { spec(c, it, i.getStringExtra("ad").orEmpty(), i.getStringExtra("parola").orEmpty()) }

    /** Başka evin oyunu: televizyon ortak ekranı gösterir, telefon oyuncu olur. */
    fun guest(c: Context, r: OnlineRoom, query: String): Intent = Intent(c, GuestActivity::class.java).putExtra("adres", "$base/oyun/${r.game}/?$query" + if (isTv(c)) "&r=board" else "")
    fun page(url: String) = ready && url.startsWith("$base/oyun/")
    /** İzleme bağlantısı (tombala). */
    fun watch(c: Context, query: String): Ws = Ws.connect(base, timeout = 8000, path = "/ws?$query", tls = tls(c))
}

/** Başka evde kurulan oyunun sayfası. Bu cihaz oyunu yürütmez, aktarma sunucusundaki aynı sayfayı açar. */
class GuestActivity : PolyActivity() {
    override val home get() = intent.getStringExtra("adres") ?: "about:blank"
    override fun begin() = Unit
    override fun front(on: Boolean) = Unit
}
