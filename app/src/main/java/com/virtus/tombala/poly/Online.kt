package com.virtus.tombala.poly

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.virtus.tombala.BuildConfig
import com.virtus.tombala.Roots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Girilebilecek bir oyun: ev ağında ([lan] adresi dolu) ya da internet listesinde. [old]: 1.22 ve öncesinin kurduğu, parolası sunucuda sorulan oyun. */
class OnlineRoom(val id: String, val game: String, val name: String, val people: Int, val step: String, val kod: String = "", val lock: Boolean = false, val old: Boolean = false, val lan: String? = null)

/** Oyuna girişin uygulama tarafı: açık oyunlar, kodla bulma ve oyun ekranlarına verilen bilgiler. Önce ev ağına, sonra internete bakılır. */
object Online {
    val base get() = BuildConfig.ONLINE_URL
    /** Sunucu adresi yoksa oyunlar yalnız ev ağında oynanır. */
    val ready get() = base.isNotEmpty()
    private fun tls(c: Context) = if (Build.VERSION.SDK_INT < 25) runCatching { Roots.factory(c.applicationContext) }.getOrNull() else null

    // Oyuncunun adı ve avatarı: bütün oyunlarda aynı, bir kez sorulur
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("oyuncu", 0)
    fun name(c: Context) = prefs(c).getString("ad", "").orEmpty()
    fun prof(c: Context): String = Json.write(mapOf("name" to name(c), "av" to prefs(c).getInt("avatar", -1)))
    fun setProf(c: Context, name: String, av: Int) { prefs(c).edit().putString("ad", Door.clean(name)).putInt("avatar", av).apply() }

    fun spec(c: Context, game: String) = OnlineSpec(base, game, BuildConfig.VERSION_NAME, tls = tls(c))

    suspend fun near(): List<OnlineRoom> = withContext(Dispatchers.IO) { Beacon.find(null, 1200).map(::room) }
    private fun room(g: LanGame) = OnlineRoom("", g.game, g.name, g.people, g.step, g.code, g.lock, lan = g.url)
    suspend fun rooms(c: Context): List<OnlineRoom> = withContext(Dispatchers.IO) { onlineCall(base, "/api/odalar", tls = tls(c)).objs("rooms").map { OnlineRoom(it.s("id"), it.s("game"), it.s("name"), it.i("n"), it.s("step"), it.s("kod"), it.b("lock"), it.b("old")) } }
    /** Evdeki oyunlar üstte; aynı oyun iki kez görünmez. */
    fun merge(near: List<OnlineRoom>, far: List<OnlineRoom>) = near + far.filter { f -> near.none { it.kod.isNotEmpty() && it.kod == f.kod } }

    /** Kodun oyunu ve internetteyse sayfasının adres eki. Bulunamazsa nedenini [OnlineError] ile söyler. */
    suspend fun byCode(c: Context, kod: String): Pair<OnlineRoom, String> = withContext(Dispatchers.IO) { look(c, kod) }
    private fun look(c: Context, kod: String): Pair<OnlineRoom, String> {
        Beacon.find(kod, 1500).firstOrNull()?.let { return room(it) to "" }
        if (!ready) throw OnlineError("Bu kodla açık oyun bulunamadı")
        val m = onlineCall(base, "/api/kod?k=$kod", tls = tls(c))
        return OnlineRoom(m.s("id"), m.s("game"), m.s("name"), 0, "", kod, m.b("lock"), m.b("old")) to if (m.b("old")) "" else query(m.s("id"), m.s("k"), kod, m.s("q"))
    }
    private fun query(id: String, k: String, kod: String, q: String) = "o=$id&k=$k" + (if (kod.isEmpty()) "" else "&c=$kod") + if (q.isEmpty()) "" else "&$q"
    /** İnternet listesinden seçilen oyunun adres eki; [pin] yalnız eski uygulamanın oyunlarında sorulur. */
    suspend fun enter(c: Context, r: OnlineRoom, pin: String = ""): String = withContext(Dispatchers.IO) { onlineCall(base, "/api/gir", mapOf("id" to r.id, "pin" to pin), tls(c)).let { query(r.id, it.s("k"), r.kod, it.s("q")) } }

    /** Bağlantısı kopan ekran için: oyunun şimdiki adresi, yoksa null. Ağ işi yapar. */
    fun again(c: Context, kod: String): String? = runCatching { look(c, kod).let { (r, q) -> page(c, r, q) } }.getOrNull()
    /** Televizyon ortak ekranı gösterir, telefon oyuncu olur. */
    fun page(c: Context, r: OnlineRoom, q: String): String = (r.lan ?: "$base/oyun/${r.game}/?$q").let { u -> if (isTv(c)) u + (if ('?' in u) "&" else "?") + "r=board" else u }

    /** Oyunun ekranı. Evdeki MultiPoly kendi ekranında açılır; telefon oyunun yedeğini de tutar. */
    fun open(c: Context, r: OnlineRoom, q: String): Intent = link(c, page(c, r, q), r.game)
    private fun link(c: Context, url: String, game: String) = if (game == "poly" && url.startsWith("http://")) Intent(c, PolyActivity::class.java).setData(Uri.parse("multipoly" + url.substring(4))) else Intent(c, GuestActivity::class.java).putExtra("adres", url)
    /** Okutulan karekoddaki 6 haneli kod. */
    fun codeIn(text: String) = Regex("""/k/(\d{6})/?$""").find(text)?.groupValues?.get(1)
    /** Kodu olmayan karekod: ev adresi ya da eski uygulamanın bağlantısı. */
    fun direct(c: Context, text: String): Intent? = if (Regex("""http://(\d{1,3}\.){3}\d{1,3}:\d{2,5}/(\?[\w=&]*)?""").matches(text)) link(c, text, if ("s=" in text) "poly" else "") else if (page(text)) link(c, text, "") else null

    fun page(url: String) = ready && url.startsWith("$base/oyun/")
    /** İzleme bağlantısı (tombala). */
    fun watch(c: Context, query: String): Ws = Ws.connect(base, timeout = 8000, path = "/ws?$query", tls = tls(c))
}

/** Başka cihazda kurulan oyunun sayfası. Bu cihaz oyunu yürütmez. */
class GuestActivity : PolyActivity() {
    override val game: String? = null
    override val home get() = intent.getStringExtra("adres") ?: "about:blank"
    override fun begin() = Unit
    override fun front(on: Boolean) = Unit
}
