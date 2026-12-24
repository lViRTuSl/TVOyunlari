package com.virtus.tombala

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.virtus.tombala.engine.*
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
    val interval: Int = 4,
    val stopAtFirst: Boolean = false,
    val theme: String = "neon",
    val heat: String = "flame",
    val concept: String = "standard",
    val effects: Boolean = true,
    val voice: Boolean = true,
) {
    val auto get() = interval > 0
    companion object { val INTERVALS = listOf(2, 3, 4, 5, 6, 8, 0) }
}

/** Ekranda oynayan çekiliş. */
data class DrawAnim(val id: Int, val number: Int, val hits: List<Int>, val timing: Timing)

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

    /** Kazananların kartlarının ekrandaki yeri; oyun ekranı günceller. */
    var slotOf: (Int) -> com.virtus.tombala.ui.Area = { com.virtus.tombala.ui.Area(860f, 480f, 200f, 100f) }

    /** null: henüz belli değil; false: televizyonda Türkçe konuşma sesi yok. */
    var voiceReady by mutableStateOf<Boolean?>(null); private set
    private val sound: SoundBox? = runCatching { SoundBox(app) }.getOrNull()?.also { it.onVoiceKnown = { ok -> voiceReady = ok } }

    init { applySound() }

    private fun applySound() { sound?.effects = settings.effects; sound?.voice = settings.voice }

    private var loop: Job? = null
    private var skip = CompletableDeferred<Unit>()
    private var ids = 0

    val canResume get() = game?.let { !it.finished } == true

    // Kadro

    fun go(s: Screen) { onStop(); screen = s }

    /** Açılıştaki "eklemek istiyor musun?" döngüsü. */
    var asking by mutableStateOf(false); private set
    /** Kadro önceki oyundan geldi, henüz dokunulmadı. */
    var restored by mutableStateOf(false); private set
    fun ask(on: Boolean) { asking = on }

    // Yarım kalan oyun yoksa uygulama doğrudan oyuncu eklemeyle açılır
    init { if (!canResume) newGame() }

    /** Yeni oyun: kadro durur, sırayla yeni oyuncu sorulur. */
    fun newGame() { openRoster(); asking = true; restored = roster.players.isNotEmpty() }

    fun openRoster() {
        asking = false; restored = false
        // Her el yeni kartlarla. Süren oyun, yeni oyun başlatılana kadar kayıtta kalır.
        onStop(); roster = roster.redeal(random)
        screen = Screen.ROSTER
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
        loop?.cancel()
        game = g; anim = null; party = null; results = false; busy = false; screen = Screen.GAME
        store.save(g)
        running = false
        sound?.play(Fx.START)
        if (settings.auto) run(first = 1600)
    }

    private fun run(first: Long = 150) {
        if (game?.finished != false) return
        running = true
        loop?.cancel()
        loop = viewModelScope.launch {
            delay(first)
            while (running && game?.finished == false) {
                val t0 = System.currentTimeMillis()
                step()
                delay((settings.interval * 1000L - (System.currentTimeMillis() - t0)).coerceAtLeast(120))
            }
            running = false
        }
    }

    /** Ana tuş: otomatikte başlat/duraklat, elle çekilişte sıradaki sayı. */
    fun mainButton() {
        if (results || party != null) return
        if (settings.auto) { if (running) running = false else if (busy) running = true else run() }
        else if (!busy) loop = viewModelScope.launch { step() }
    }

    /** Süren top yarıda kalmaz; bir sonraki çekiliş başlamaz. */
    fun pause() {
        running = false
        if (!busy) loop?.cancel()
    }

    /** Uygulama arka plana geçti: işlenmemiş çekiliş geri alınır, sıra korunduğu için aynı sayı yeniden gelir. */
    fun onStop() {
        loop?.cancel(); running = false; sound?.hush()
        if (busy) { busy = false; anim = null }
        if (party != null) { party = null; if (game?.finished == true) results = true }
    }

    fun skipParty() { skip.complete(Unit) }

    fun setInterval(sec: Int) {
        settings = settings.copy(interval = sec); store.save(settings)
        if (sec == 0) running = false
    }

    fun change(s: Settings) {
        val voiceOn = s.voice && !settings.voice
        settings = s; store.save(s); applySound()
        if (voiceOn) sound?.number(41)
    }

    /** Konsept kendi renkleriyle gelir. */
    fun chooseConcept(id: String) = change(settings.copy(concept = id, theme = if (id == "standard" && settings.theme !in listOf("xmas", "birthday")) settings.theme else conceptById(id).themeId))

    fun preview(fx: Fx) { sound?.play(fx) }

    override fun onCleared() { sound?.release() }

    private suspend fun step() {
        val g = game ?: return
        if (g.finished) return
        val (next, res) = g.draw()
        val sec = if (settings.auto) settings.interval else 4
        val base = concept.scene.timing
        val timing = base.scaled(((sec * 1000f - 250) / base.total).coerceIn(0.5f, 1.2f))
        busy = true
        anim = DrawAnim(++ids, res.number, res.hits, timing)
        sound?.play(concept.spinFx, concept.scene.timing.spin / timing.spin.toFloat())
        delay(timing.spin.toLong())
        sound?.play(Fx.OUT)
        delay(timing.reveal * 6L / 10)
        sound?.number(res.number)
        delay(timing.total - timing.spin - timing.reveal * 6L / 10)
        val heating = next.cards.indices.any { next.distance(it) == 1 && g.distance(it) != 1 }
        game = next
        store.save(next)
        busy = false
        if (next.finished) { stats = Stats.add(stats, roster.players.indices.map { roster.label(it) }, next); store.save(stats) }
        if (res.hits.isNotEmpty()) sound?.play(Fx.LAND)
        if (heating && settings.heat != "off") sound?.play(Fx.HEAT)
        if (res.awards.isNotEmpty()) delay(500)
        for (a in res.awards) {
            skip = CompletableDeferred()
            party = PartyEvent(++ids, a.goal, a.place, a.winners.map { look(it, next) }, a.winners.map { slotOf(it) })
            sound?.play(if (a.goal != Goal.FULL) Fx.CINKO else if (a.place == 1) concept.fullFx else Fx.TOMBALA)
            sound?.award(a.goal, next.mode, concept.cheer, a.winners.joinToString(" ve ") { roster.label(it) })
            withTimeoutOrNull(concept.party.duration(a.goal).toLong()) { skip.await() }
            party = null
            delay(250)
        }
        if (next.finished) { running = false; results = true }
    }

    fun look(i: Int, g: Game? = game): CardLook = lookOf(roster, g, i)

    companion object {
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
        p.getInt("interval", 4), p.getBoolean("stopAtFirst", false), p.getString("theme", "neon")!!,
        p.getString("heat", "flame")!!, p.getString("concept", "standard")!!, p.getBoolean("effects", true), p.getBoolean("voice", true),
    )
    fun save(s: Settings) = p.edit().putInt("interval", s.interval).putBoolean("stopAtFirst", s.stopAtFirst).putString("theme", s.theme)
        .putString("heat", s.heat).putString("concept", s.concept).putBoolean("effects", s.effects).putBoolean("voice", s.voice).apply()

    fun stats(): List<Stat> = runCatching {
        val a = JSONArray(p.getString("stats", "[]"))
        List(a.length()) { i -> a.getJSONArray(i).let { Stat(it.getString(0), it.getInt(1), it.getInt(2), it.getInt(3), it.getInt(4), it.getInt(5), it.getInt(6)) } }
    }.getOrDefault(emptyList())
    @JvmName("saveStats") fun save(s: List<Stat>) = p.edit().putString("stats", JSONArray(s.map { JSONArray(listOf(it.name, it.games, it.first, it.second, it.third, it.cinko1, it.cinko2)) }).toString()).apply()

    fun save(r: Roster) = p.edit().putString("roster", encode(r)).apply()

    private fun encode(r: Roster) = JSONObject().put("mode", r.mode.name).put("players", JSONArray(r.players.map {
        JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("cells", JSONArray(it.card.cells))
    })).toString()

    private fun decode(s: String?): Roster? = runCatching {
        val o = JSONObject(s!!); val mode = Mode.valueOf(o.getString("mode")); val a = o.getJSONArray("players")
        Roster(mode, List(a.length()) { i ->
            val q = a.getJSONObject(i); val c = q.getJSONArray("cells")
            Player(q.getInt("id"), q.getString("name"), q.getInt("color"), Card(mode, List(c.length()) { c.getInt(it) }))
        })
    }.getOrNull()

    fun roster(): Roster? = decode(p.getString("roster", null))
    fun restoreRoster(): Roster? = decode(p.getString("gameRoster", null))

    fun save(g: Game?) {
        val e = p.edit()
        if (g == null || g.finished) e.remove("game").remove("gameRoster")
        else {
            e.putString("game", JSONObject().put("order", JSONArray(g.order)).put("drawn", g.drawnCount).put("first", g.rules.stopAtFirst).toString())
            if (g.drawnCount == 0) e.putString("gameRoster", p.getString("roster", null))
        }
        e.apply()
    }

    fun game(roster: Roster): Game? = runCatching {
        val o = JSONObject(p.getString("game", null)!!); val a = o.getJSONArray("order")
        val r = restoreRoster() ?: roster
        Game.restore(Rules(r.mode, o.getBoolean("first")), r.players.map { it.card }, List(a.length()) { a.getInt(it) }, o.getInt("drawn"))
    }.getOrNull()
}
