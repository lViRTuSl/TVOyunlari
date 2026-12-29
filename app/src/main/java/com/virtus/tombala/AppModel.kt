package com.virtus.tombala

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.virtus.tombala.engine.*
import com.virtus.tombala.poly.Code
import com.virtus.tombala.poly.Door
import com.virtus.tombala.poly.Json
import com.virtus.tombala.poly.Obj
import com.virtus.tombala.poly.OnlineSpec
import com.virtus.tombala.poly.Relay
import com.virtus.tombala.poly.Remote
import com.virtus.tombala.poly.Ws
import com.virtus.tombala.poly.s
import com.virtus.tombala.scene.*
import com.virtus.tombala.ui.CardLook
import com.virtus.tombala.ui.Medal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class Screen { HOME, ROSTER, GAME }

data class Settings(
    /** Otomatik çekiliş aralığı (sn). 0: elle, her sayı tuşla çekilir. */
    val interval: Int = 0,
    val stopAtFirst: Boolean = false,
    val theme: String = "neon",
    val heat: String = "flame",
    val concept: String = "standard",
    val effects: Boolean = true,
    val voice: Boolean = true,
    /** Şakacı mod: oyunun her anına kısa bir espri. */
    val jokes: Boolean = false,
    /** Çekiliş şakaları: ara sıra top yerine komik bir nesne çıkar. */
    val gags: Boolean = true,
) {
    val auto get() = interval > 0
    companion object { val INTERVALS = listOf(0, 5, 10, 20, 30) }
}

/** Ekranda oynayan çekiliş. */
data class DrawAnim(val id: Int, val number: Int, val hits: List<Int>, val timing: Timing, val gag: Gag? = null, val again: Boolean = false)

/** "Ayşe, Can ve Elif" */
fun namesText(n: List<String>) = if (n.size < 2) n.joinToString() else n.dropLast(1).joinToString() + " ve " + n.last()

class AppModel(app: Application) : AndroidViewModel(app) {
    private val random = Random(System.nanoTime())
    private val store = Store(app)

    var screen by mutableStateOf(Screen.HOME); private set
    var settings by mutableStateOf(store.settings()); private set
    var roster by mutableStateOf(store.roster() ?: Roster(Mode.TOMBALA)); private set
    /** Kartlara işlenmiş durum. Çekilen sayı, topu karta konunca buraya geçer. */
    var game by mutableStateOf(store.game(roster)); private set
    var anim by mutableStateOf<DrawAnim?>(null); private set
    var busy by mutableStateOf(false); private set
    var running by mutableStateOf(false); private set
    var party by mutableStateOf<PartyEvent?>(null); private set
    var results by mutableStateOf(false); private set
    var stats by mutableStateOf(store.stats()); private set
    val concept get() = conceptById(settings.concept)

    // Online: kuran evin televizyonu oyunu yürütür, öteki evde aynı masa canlı izlenir

    private var relay: Relay? = null
    private var castJob: Job? = null
    private val code by lazy { Code(java.io.File(app.filesDir, "tombala-kod.txt")) }
    /** İçeri girmek isteyenler; her zaman bu ekrandan onaylanır. Kilit olarak kendisi kullanılır. */
    private val door: Door = Door { viewModelScope.launch { tellDoor() } }
    private fun tellDoor() { knocks = synchronized(door) { door.names().map { it.first to it.second } }; invite() }
    /** Davet: kod, bağlantı (internet yoksa null) ve şifre. Oyun kapalıyken null. */
    class Invite(val code: String, val link: String?, val lock: String)
    var invite by mutableStateOf<Invite?>(null); private set
    /** Kapıda bekleyenler: numara ve ad. */
    var knocks by mutableStateOf<List<Pair<Int, String>>>(emptyList()); private set
    private fun invite() { invite = relay?.let { Invite(code.text, it.link, door.lock) } }
    fun answer(id: Int, yes: Boolean) = synchronized(door) { door.answer(id, yes) }
    fun lock(pin: String) { synchronized(door) { door.setLock(pin) } }

    /** Tombala açıkken başka evler kodla girip izleyebilir. */
    fun goOnline(s: OnlineSpec, name: String) {
        if (relay != null || watching != null) return
        val far = java.util.concurrent.ConcurrentHashMap<Int, Remote>(); val inside = java.util.concurrent.CopyOnWriteArraySet<Remote>(); val met = java.util.concurrent.CopyOnWriteArraySet<Int>(); var last = ""
        fun hello(x: Remote, m: Obj) = synchronized(door) {
            if (x in inside) return@synchronized; met += x.id; val dev = m.s("dev").ifEmpty { "eski${x.id}" }
            fun come() { inside += x; if (last.isNotEmpty()) x.send(last) }
            if (door.known(dev)) come() else if (door.open(m.s("pin"), x::send)) door.knock(x, dev, m.s("name").ifEmpty { "Bir televizyon" }, -1, false, true, x::send) { come() }
        }
        val r = Relay(s, code, { x -> far[x.id] = x; // 1.22 ve öncesi kendini tanıtmaz
            viewModelScope.launch { delay(2500); if (far[x.id] === x && x.id !in met) hello(x, emptyMap()) } },
            { i, t -> far[i]?.let { x -> runCatching { Json.obj(t).let { if (it.s("t") == "hello") hello(x, it) } } } }, { i -> far.remove(i)?.let { x -> inside -= x; synchronized(door) { door.gone(x) } } }) { viewModelScope.launch { invite() } }
        relay = r; invite()
        castJob = viewModelScope.launch {
            launch { while (true) { r.info(roster.players.size, if (screen != Screen.GAME) "LOBBY" else if (results) "OVER" else "PLAY", name, door.lock.isNotEmpty(), false); invite(); delay(3000) } }
            androidx.compose.runtime.snapshotFlow { cast() }.collect { last = it; inside.forEach { f -> f.send(it) } }
        }
    }
    fun offline() { castJob?.cancel(); relay?.close(); relay = null; invite = null; knocks = emptyList() }

    /** Davet bağlantısıyla gelen kod; ana ekran alınca boşalır. */
    var call by mutableStateOf<String?>(null)

    /** Uzak televizyonun masayı çizmesi için gereken her şey. Çekilmemiş sayıların sırası gönderilmez. */
    private fun cast(): String {
        val g = game.takeIf { screen == Screen.GAME }; val o = JSONObject().put("t", "tombala").put("theme", settings.theme).put("concept", settings.concept).put("heat", settings.heat)
        if (g == null) return o.toString()
        o.put("roster", Store.encode(roster)).put("drawn", JSONArray(g.order.take(g.drawnCount))).put("first", g.rules.stopAtFirst).put("results", results).put("busy", busy).put("joke", joke).put("end", endJoke)
        anim?.let { o.put("anim", JSONObject().put("id", it.id).put("n", it.number).put("hits", JSONArray(it.hits)).put("gag", it.gag?.name).put("again", it.again)) }
        party?.let { p -> o.put("party", JSONObject().put("id", p.id).put("goal", p.goal.name).put("place", p.place).put("who", JSONArray(p.winners.map { it.number - 1 })).put("joke", p.joke)) }
        return o.toString()
    }

    /** İzlenen online oyunun adı; doluyken ekran kuran evden gelir. */
    var watching by mutableStateOf<String?>(null); private set
    var watchNote by mutableStateOf<String?>(null); private set
    private var kept: (() -> Unit)? = null
    @Volatile private var line: Ws? = null

    /** Oyun şifreliyse sorulan söz; boş değilse ekranda rakamlar açılır. */
    var watchPin by mutableStateOf<String?>(null); private set
    private var hello: (String) -> String = { "" }
    fun sendPin(pin: String) { watchPin = null; watchNote = "Bekleniyor"; val l = line; val t = hello(pin); kotlin.concurrent.thread(isDaemon = true) { runCatching { l?.send(t) } } }

    /** [hello]: verilen şifreyle kendini tanıtma mesajı; [connect] her denemede yeniden çağrılır. */
    fun watch(name: String, hello: (String) -> String, connect: () -> Ws) {
        if (watching != null) return
        val s = settings; val r = roster; val g = game; val v = screen; val e = results
        kept = { settings = s; roster = r; game = g; screen = v; results = e; anim = null; party = null; busy = false; joke = null; endJoke = null; applySound() }
        this.hello = hello; watchPin = null; watching = name; watchNote = "Bağlanılıyor"; game = null; rosterText = ""
        kotlin.concurrent.thread(isDaemon = true, name = "tombala-izle") {
            while (watching === name) {
                try {
                    val w = connect(); line = w; w.send(hello(""))
                    val beat = kotlin.concurrent.thread(isDaemon = true) { runCatching { while (!w.closed) { Thread.sleep(5000); w.send(Remote.BEAT); if (System.nanoTime() / 1_000_000 - w.lastHeard > 20_000) w.close() } } }
                    w.loop { t -> if (t != Remote.BEAT) viewModelScope.launch { if (watching === name) runCatching { mirror(JSONObject(t)) }.onFailure { it.printStackTrace() } } }
                    beat.interrupt()
                } catch (_: Exception) { }
                viewModelScope.launch { if (watching === name && watchNote != ENDED) watchNote = "Oyunu kuran evin bağlantısı bekleniyor" }
                Thread.sleep(2500)
            }
        }
    }
    fun unwatch() { watching = null; watchNote = null; watchPin = null; line?.close(); line = null; watchJob?.cancel(); sound?.hush(); kept?.invoke(); kept = null }

    private var watchJob: Job? = null
    private var rosterText = ""
    private fun mirror(o: JSONObject) {
        if (o.getString("t") == "closed") { watchNote = ENDED; game = null; anim = null; return }
        when (o.getString("t")) { "wait" -> { watchNote = "Kuranın onayı bekleniyor"; return }; "no" -> { watchNote = o.str("x") ?: "İçeri alınmadın"; return }; "pin" -> { watchPin = o.str("x") ?: if (o.optBoolean("bad")) "Şifre yanlış, yeniden dene" else "Şifreyi oyunu kurandan iste"; watchNote = "Bu oyun şifreli"; return }; "tombala" -> watchPin = null; else -> return }
        settings = settings.copy(theme = o.getString("theme"), concept = o.getString("concept"), heat = o.getString("heat")); applySound()
        // Kadro değişmedikçe aynı nesne kalır, kartlar boşuna yeniden çizilmez
        val r = o.optString("roster").takeIf { it.isNotEmpty() }?.let { x -> if (x == rosterText) roster else Store.decode(x)?.also { rosterText = x } }
        if (r == null) { watchNote = "Oyuncular ekleniyor, oyun birazdan başlayacak"; game = null; anim = null; party = null; results = false; return }
        watchNote = null; val d = o.getJSONArray("drawn").let { a -> List(a.length()) { a.getInt(it) } }
        if (r !== roster || game?.drawnCount != d.size || game?.order?.take(d.size) != d) { roster = r; game = Game.restore(Rules(r.mode, o.getBoolean("first")), r.players.map { it.card }, d + ((1..r.mode.max) - d.toSet()), d.size) }
        busy = o.getBoolean("busy"); joke = o.str("joke"); endJoke = o.str("end")
        val a = o.optJSONObject("anim")
        if (a == null) anim = null else if (anim?.id != a.getInt("id")) {
            val base = concept.scene.timing.scaled(1.2f); val gag = a.str("gag")?.let { x -> Gag.entries.firstOrNull { it.name == x } }; val again = a.getBoolean("again")
            val tm = if (gag != null) Gag.timing(base) else if (again) Gag.after(base) else base; val n = a.getInt("n")
            anim = DrawAnim(a.getInt("id"), n, a.getJSONArray("hits").let { h -> List(h.length()) { h.getInt(it) } }, tm, gag, again)
            watchJob?.cancel(); if (busy) watchJob = viewModelScope.launch {
                sound?.play(concept.spinFx, concept.scene.timing.spin / tm.spin.toFloat()); delay(tm.spin.toLong()); sound?.play(Fx.OUT)
                if (gag != null) { delay(tm.reveal * 7L / 10); sound?.play(Fx.GAG) } else { delay(tm.reveal * 6L / 10); sound?.number(n) }
            }
        }
        val p = o.optJSONObject("party"); val g = game
        if (p == null || g == null) party = null else if (party?.id != p.getInt("id")) {
            val who = p.getJSONArray("who").let { w -> List(w.length()) { w.getInt(it) } }; val goal = Goal.valueOf(p.getString("goal"))
            party = PartyEvent(p.getInt("id"), goal, p.getInt("place"), who.map { look(it, g) }, who.map { slotOf(it) }, p.str("joke"))
            sound?.play(if (goal != Goal.FULL) Fx.CINKO else if (p.getInt("place") == 1) concept.fullFx else Fx.TOMBALA)
        }
        results = o.getBoolean("results")
    }
    private fun JSONObject.str(k: String) = if (isNull(k)) null else optString(k).ifEmpty { null }

    /** Kazananların kartlarının ekrandaki yeri; oyun ekranı günceller. */
    var slotOf: (Int) -> com.virtus.tombala.ui.Area = { com.virtus.tombala.ui.Area(860f, 480f, 200f, 100f) }

    private val sound: SoundBox? = runCatching { SoundBox(app) }.getOrNull()

    init { applySound() }

    val updater = Updater(app, viewModelScope)

    private val jokes = Jokes(runCatching { app.assets.open("sakalar.tsv").bufferedReader().readText() }.getOrDefault(""), random)
    /** Oyun ekranında baloncuk içinde görünen espri. */
    var joke by mutableStateOf<String?>(null); private set
    /** Sonuç ekranındaki kapanış esprisi. */
    var endJoke by mutableStateOf<String?>(null); private set
    private var jokeJob: Job? = null
    private var waitJob: Job? = null
    private val santa get() = settings.concept == "xmas"

    private fun joke(m: Moment, who: Int? = null): Joke? =
        if (settings.jokes) jokes.pick(m, game?.mode ?: Mode.TOMBALA, santa, who?.let { roster.label(it) }) else null

    private fun clearJoke() { jokeJob?.cancel(); joke = null }

    /** Baloncukta gösterir ve seslendirir. Çekilişi bekletmez; yeni sayı okununca susar. */
    private fun tell(m: Moment, who: Int? = null) {
        val j = joke(m, who) ?: return
        joke = j.named(who?.let { roster.label(it) }); sound?.say(listOf(j.id), j.spoken)
        jokeJob?.cancel(); jokeJob = viewModelScope.launch { delay(7000); joke = null }
    }

    /** Elle çekilişte kimse düğmeye basmayınca takılır. */
    private fun watchIdle() {
        waitJob?.cancel()
        if (settings.jokes && !settings.auto) waitJob = viewModelScope.launch { delay(25_000); tell(Moment.WAIT); delay(60_000); tell(Moment.WAIT) }
    }

    /** Oyunda Geri tuşunun sorusuna eklenen espri. */
    fun exitJoke(): String? = joke(Moment.EXIT)?.let { clearJoke(); sound?.say(listOf(it.id), it.spoken); it.named(null) }

    private fun applySound() { sound?.effects = settings.effects; sound?.voice = settings.voice; sound?.santa = settings.concept == "xmas" }

    private var loop: Job? = null
    /** Bir çekiliş sürüyor: top, kartlara işleme ve kutlama birlikte. */
    private var stepping = false
    private var skip = CompletableDeferred<Unit>()
    private var ids = 0

    val canResume get() = game?.let { !it.finished } == true

    // Kadro

    fun go(s: Screen) { onStop(); show(s) }

    /** Açık ekran da saklanır: uygulama kapatılsa bile bir sonraki açılış kaldığı yerden sürer. */
    private fun show(s: Screen) { screen = s; store.place(s, asking) }

    /** "Oyunu başlat"tan sonra gelen "eklemek istiyor musun?" döngüsü. */
    var asking by mutableStateOf(false); private set
    /** Kadro önceki oyundan geldi, henüz dokunulmadı. */
    var restored by mutableStateOf(false); private set
    fun ask(on: Boolean) { asking = on; store.place(screen, on) }

    /** Yeni oyun: kadro durur, sırayla yeni oyuncu sorulur. */
    fun newGame() { openRoster(); ask(true); restored = roster.players.isNotEmpty() }

    fun openRoster() {
        asking = false; restored = false
        // Her el yeni kartlarla. Süren oyun, yeni oyun başlatılana kadar kayıtta kalır.
        onStop(); roster = roster.redeal(random)
        store.save(roster); show(Screen.ROSTER)
    }

    /** Sıradaki oyuncuyu ekler ve kimliğini verir. */
    fun addPlayer(): Int? {
        if (!roster.canAdd) return null
        editRoster(roster.add(random)); return roster.players.last().id
    }

    fun rename(id: Int, name: String) = editRoster(roster.rename(id, name))
    fun removePlayer(id: Int) = editRoster(roster.remove(id))
    /** Tombala ve 75'lik bingo arasında geçer; kişiler kalır, kartlar yenilenir. */
    fun switchMode() = editRoster(roster.redeal(random, if (roster.mode == Mode.TOMBALA) Mode.BINGO else Mode.TOMBALA))
    fun resetStats() { stats = emptyList(); store.save(stats) }
    fun clearRoster() = editRoster(roster.clear())

    private fun editRoster(r: Roster) { roster = r; restored = false; store.save(r) }

    // Oyun

    fun startGame() {
        if (!roster.canStart) return
        roster = roster.lock()
        store.save(roster)
        begin(Game.start(Rules(roster.mode, settings.stopAtFirst), roster.players.map { it.card }, random))
    }

    /** Tek tuşla yeniden: aynı kadro, yeni kartlar, yeni çekiliş. */
    fun replay() { roster = roster.redeal(random); startGame() }

    fun resume() {
        val g = game ?: return
        store.restoreRoster()?.let { roster = it.lock() }
        begin(g)
    }

    private fun begin(g: Game) {
        halt()
        game = g; anim = null; party = null; results = false; busy = false; show(Screen.GAME)
        store.save(g)
        running = false
        sound?.play(Fx.START)
        jokes.newGame(g.drawnCount); clearJoke(); endJoke = null
        if (g.drawnCount == 0) jokeJob = viewModelScope.launch { delay(900); tell(Moment.START) }
        if (settings.auto) run(first = if (settings.jokes) 5000 else 1600) else watchIdle()
    }

    private fun halt() { loop?.cancel(); waitJob?.cancel(); stepping = false }

    /** Elle çekilişte tek sayı, otomatikte duraklatılana kadar [Settings.interval] saniyede bir sayı çeker. */
    private fun run(first: Long = 0) {
        if (game?.finished != false) return
        running = settings.auto
        halt()
        loop = viewModelScope.launch {
            delay(first)
            while (true) {
                val spent = step()
                if (!running || game?.finished != false) break
                // Noel Baba'nın çekilişi 4,6 saniye sürer; 5 saniyelik aralıkta araya bu yüzden az boşluk kalır
                delay((settings.interval * 1000L - spent).coerceAtLeast(300))
                // Süren cümle yeni sayı okununca yarıda kesilmesin
                val t = concept.scene.timing.scaled(1.2f)
                delay(((sound?.left() ?: 0) - t.spin - t.reveal / 2).coerceAtLeast(0))
            }
            running = false
        }
    }

    /** Ana tuş: otomatikte başlat/duraklat, elle çekilişte sıradaki sayı. */
    fun mainButton() {
        if (results || party != null) return
        if (settings.auto && running) pause()
        else if (!stepping) run(if (settings.auto) 1000 else 0)
        else if (settings.auto) running = true
    }

    /** Süren top yarıda kalmaz; bir sonraki çekiliş başlamaz. */
    fun pause() {
        running = false; waitJob?.cancel()
        if (!stepping) loop?.cancel()
    }

    /** Uygulama arka plana geçti: işlenmemiş çekiliş geri alınır, sıra korunduğu için aynı sayı yeniden gelir. */
    fun onStop() {
        if (watching != null) { sound?.hush(); return }
        halt(); running = false; sound?.hush(); clearJoke()
        if (busy) { busy = false; anim = null }
        if (party != null) { party = null; if (game?.finished == true) results = true }
    }

    fun skipParty() { skip.complete(Unit) }

    fun setInterval(sec: Int) {
        settings = settings.copy(interval = sec); store.save(settings)
        if (screen != Screen.GAME || results || game?.finished != false) return
        if (sec == 0) pause() else if (stepping) running = true else run(first = 1000)
    }

    fun change(s: Settings) {
        val voiceOn = s.voice && !settings.voice
        settings = s; store.save(s); applySound()
        if (voiceOn) sound?.number(41)
    }

    /** Konsept kendi renkleriyle gelir. */
    fun chooseConcept(id: String) = change(settings.copy(concept = id, theme = if (id == "standard" && settings.theme !in listOf("xmas", "birthday")) settings.theme else conceptById(id).themeId))

    fun startSound() { sound?.play(Fx.SPIN) }
    fun preview(fx: Fx) { sound?.play(fx) }

    init {
        val g = game
        if (store.place() == Screen.GAME && g != null) {
            store.restoreRoster()?.let { roster = it.lock() }
            results = g.finished; screen = Screen.GAME
        } else if (store.place() == Screen.ROSTER) { asking = store.asking(); screen = Screen.ROSTER }
    }

    override fun onCleared() { offline(); line?.close(); sound?.release() }

    private fun congratulate(g: Game) {
        sound?.play(concept.fullFx)
        val j = joke(Moment.END); endJoke = j?.named(null)
        sound?.say(listOfNotNull("tebrik", j?.id), "Tebrikler ${namesText(g.standings().filter { it.rank == 1 }.map { roster.label(it.card) })}! ${j?.spoken.orEmpty()}")
    }

    private var lastGag: Gag? = null
    private var gagAt = -9
    /** Şaka olasılığı: olağan ve gergin anda. */
    internal var odds = 0.06f to 0.4f
    /** Çekiliş şakası: seyrek; birden çok kişi tek sayı beklerken sık. Arka arkaya gelmez, aynı nesne yinelenmez. */
    private fun prank(g: Game): Gag? {
        val n = g.drawnCount; if (n < gagAt) gagAt = -9
        if (n < 2 || n - gagAt < 4) return null
        val tense = g.cards.indices.count { g.distance(it) == 1 } >= 2
        if (random.nextFloat() >= if (tense) odds.second else odds.first) return null
        return Gag.entries.filter { it != lastGag }.random(random).also { lastGag = it; gagAt = n }
    }

    /** Bir sayı çeker; kutlama hariç geçen süreyi (ms) verir. */
    private suspend fun step(): Long {
        val g = game ?: return 0
        if (g.finished) return 0
        stepping = true; waitJob?.cancel()
        val t0 = SystemClock.uptimeMillis()
        val (next, res) = g.draw()
        var timing = concept.scene.timing.scaled(1.2f)
        busy = true
        val prank = if (settings.gags) prank(g) else null
        if (prank != null) {
            // Sıradaki sayı değişmez; yarıda çıkılırsa çekiliş hiç başlamamış sayılır
            val tm = Gag.timing(timing)
            clearJoke(); anim = DrawAnim(++ids, res.number, emptyList(), tm, gag = prank)
            sound?.play(concept.spinFx, concept.scene.timing.spin / tm.spin.toFloat())
            delay(tm.spin.toLong()); sound?.play(Fx.OUT)
            delay(tm.reveal * 7L / 10); sound?.play(Fx.GAG)
            delay(tm.total - tm.spin - tm.reveal * 7L / 10)
            timing = Gag.after(timing)
        }
        anim = DrawAnim(++ids, res.number, res.hits, timing, again = prank != null)
        sound?.play(concept.spinFx, concept.scene.timing.spin / timing.spin.toFloat())
        delay(timing.spin.toLong())
        sound?.play(Fx.OUT)
        delay(timing.reveal * 6L / 10)
        clearJoke()
        sound?.number(res.number)
        delay(timing.total - timing.spin - timing.reveal * 6L / 10)
        val heating = next.cards.indices.any { next.distance(it) == 1 && g.distance(it) != 1 }
        game = next
        store.save(next)
        busy = false
        if (next.finished) { stats = Stats.add(stats, roster.players.indices.map { roster.label(it) }, next); store.save(stats) }
        if (res.hits.isNotEmpty()) sound?.play(Fx.LAND)
        if (heating && settings.heat != "off") sound?.play(Fx.HEAT)
        val spent = SystemClock.uptimeMillis() - t0
        val after = if (settings.jokes && !next.finished) jokes.after(g, next, res.hits) else null
        if (res.awards.isNotEmpty()) delay(500) else if (after != null) tell(after.first, after.second)
        for (a in res.awards) {
            skip = CompletableDeferred()
            val full = a.goal == Goal.FULL
            val m = when { a.winners.size > 1 -> Moment.SHARED; a.goal == Goal.CINKO1 -> Moment.CINKO1; a.goal == Goal.CINKO2 -> Moment.CINKO2
                a.place > 1 -> Moment.RUNNER; next.mode == Mode.BINGO -> Moment.BINGO; else -> Moment.FULL }
            val said = joke(m, a.winners[0])
            party = PartyEvent(++ids, a.goal, a.place, a.winners.map { look(it, next) }, a.winners.map { slotOf(it) }, said?.named(roster.label(a.winners[0])))
            sound?.play(if (a.goal != Goal.FULL) Fx.CINKO else if (a.place == 1) concept.fullFx else Fx.TOMBALA)
            // Şakanın kendisi ödülü söylüyorsa anons yinelenmez
            val stage = if (!full) (if (a.goal == Goal.CINKO1) "cinko1" else "cinko2") else (if (next.mode == Mode.BINGO) "yap" else "tam") + a.place
            sound?.say(if (said == null) listOf(stage) else if (m == Moment.SHARED || m == Moment.RUNNER) listOf(stage, said.id) else listOf(said.id),
                "${concept.cheer} ${stageText(a.goal, a.place, next.mode)} ${said?.spoken ?: namesText(a.winners.map { roster.label(it) })}")
            withTimeoutOrNull(concept.party.duration(a.goal).toLong()) { skip.await() }
            party = null
            delay(250)
        }
        if (next.finished) { android.util.Log.i("Tombala", "Oyun bitti, ${next.drawnCount} çekiliş"); running = false; results = true; congratulate(next) }
        stepping = false
        if (!next.finished) watchIdle()
        return spent
    }

    fun look(i: Int, g: Game? = game): CardLook = lookOf(roster, g, i)

    companion object {
        const val ENDED = "Oyunu kuran kişi oyunu kapattı"
        fun lookOf(roster: Roster, g: Game?, i: Int): CardLook {
            val p = roster.players[i]
            val medals = g?.awards.orEmpty().filter { i in it.winners }.map {
                when (it.goal) {
                    Goal.CINKO1 -> Medal("1.Ç", false)
                    Goal.CINKO2 -> Medal("2.Ç", false)
                    Goal.FULL -> Medal("${it.place}.", true)
                }
            }
            return CardLook(i + 1, roster.label(i), p.color, p.card, g?.drawn.orEmpty(), medals, g?.let { p.card.missingTotal(it.drawn) })
        }
    }
}

/** Kalıcı kayıt. Oyun; kadro, torba sırası ve çekilen sayı adedinden aynen geri kurulur. */
class Store(context: Context) {
    private val p = context.getSharedPreferences("tombala", Context.MODE_PRIVATE)

    fun settings() = Settings(
        p.getInt("cekilis", 0).takeIf { it in Settings.INTERVALS } ?: 0, p.getBoolean("stopAtFirst", false), p.getString("theme", "neon")!!,
        p.getString("heat", "flame")!!, p.getString("concept", "standard")!!, p.getBoolean("effects", true), p.getBoolean("voice", true), p.getBoolean("jokes", false), p.getBoolean("gags", true),
    )
    fun save(s: Settings) = p.edit().remove("interval").putInt("cekilis", s.interval).putBoolean("stopAtFirst", s.stopAtFirst).putString("theme", s.theme)
        .putString("heat", s.heat).putString("concept", s.concept).putBoolean("effects", s.effects).putBoolean("voice", s.voice).putBoolean("jokes", s.jokes).putBoolean("gags", s.gags).apply()

    fun stats(): List<Stat> = runCatching {
        val a = JSONArray(p.getString("stats", "[]"))
        List(a.length()) { i -> a.getJSONArray(i).let { Stat(it.getString(0), it.getInt(1), it.getInt(2), it.getInt(3), it.getInt(4), it.getInt(5), it.getInt(6)) } }
    }.getOrDefault(emptyList())
    @JvmName("saveStats") fun save(s: List<Stat>) = p.edit().putString("stats", JSONArray(s.map { JSONArray(listOf(it.name, it.games, it.first, it.second, it.third, it.cinko1, it.cinko2)) }).toString()).apply()

    fun save(r: Roster) = p.edit().putString("roster", encode(r)).apply()

    companion object {
    fun encode(r: Roster) = JSONObject().put("mode", r.mode.name).put("players", JSONArray(r.players.map {
        JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("cells", JSONArray(it.card.cells))
    })).toString()

    fun decode(s: String?): Roster? = runCatching {
        val o = JSONObject(s!!); val mode = Mode.valueOf(o.getString("mode")); val a = o.getJSONArray("players")
        Roster(mode, List(a.length()) { i ->
            val q = a.getJSONObject(i); val c = q.getJSONArray("cells")
            Player(q.getInt("id"), q.getString("name"), q.getInt("color"), Card(mode, List(c.length()) { c.getInt(it) }))
        })
    }.getOrNull()
    }

    fun roster(): Roster? = decode(p.getString("roster", null))
    fun restoreRoster(): Roster? = decode(p.getString("gameRoster", null))

    fun save(g: Game?) {
        val e = p.edit()
        if (g == null) e.remove("game").remove("gameRoster")
        else {
            e.putString("game", JSONObject().put("order", JSONArray(g.order)).put("drawn", g.drawnCount).put("first", g.rules.stopAtFirst).toString())
            if (g.drawnCount == 0) e.putString("gameRoster", p.getString("roster", null))
        }
        e.apply()
    }

    fun place(s: Screen, asking: Boolean) = p.edit().putString("screen", s.name).putBoolean("asking", asking).apply()
    fun place(): Screen = Screen.entries.firstOrNull { it.name == p.getString("screen", null) } ?: Screen.HOME
    fun asking() = p.getBoolean("asking", false)

    fun game(roster: Roster): Game? = runCatching {
        val o = JSONObject(p.getString("game", null)!!); val a = o.getJSONArray("order")
        val r = restoreRoster() ?: roster
        Game.restore(Rules(r.mode, o.getBoolean("first")), r.players.map { it.card }, List(a.length()) { a.getInt(it) }, o.getInt("drawn"))
    }.getOrNull()
}
