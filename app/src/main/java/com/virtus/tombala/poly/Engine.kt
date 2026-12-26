package com.virtus.tombala.poly

import kotlin.random.Random

class Pl(val id: Int, var name: String, var color: Int, var piece: Int) {
    var cash = 0; var pos = 0
    /** 0: serbest. 1 ve üstü: zindanda, kaçıncı denemesi. */
    var jail = 0
    var free: List<Int> = emptyList()
    var out = false
    var lap = 0
}
class Debt(val who: Int, val amt: Int, val to: Int, val why: String)
/** [house]: bankadaki son ev ya da otel için artırma; [prop] ilk isteyenin dikeceği yer. */
class Auction(val prop: Int, var high: Int = 0, var by: Int = -1, var passed: Set<Int> = emptySet(), val house: Boolean = false)
class Offer(val id: Int, val from: Int, val to: Int, val gc: Int, val gp: List<Int>, val gj: Int, val wc: Int, val wp: List<Int>, val wj: Int)
class Ev(val n: Int, val type: String, val text: String, val data: Obj)

const val BANK = -1
/** Bankaya giden ama "Çay Bahçesi parası" açıksa ortada biriken ödeme. */
const val POT = -2

/**
 * Oyunun tamamı: durum ve kurallar. Ağdan ve ekrandan habersizdir. Her hamle [act] ile gelir; geçersizse kısa bir açıklama döner,
 * geçerliyse durum değişir. Öncelik sırası: borç, açık artırma, sırası gelenin hamlesi.
 */
class Engine(val rules: Rules, val players: List<Pl>, private val random: Random = Random(System.nanoTime()), market: Int = Market.VERSION) {
    /** Bu oyunun fiyatları ve tahta sırası. */
    val mk = Market(rules, market)
    enum class Phase { ROLL, BUY, CARD, END, WAIT }

    val owner = IntArray(40) { -1 }
    /** 0-4 ev, 5 otel */
    val level = IntArray(40)
    val mort = BooleanArray(40)
    var turn = 0; var phase = Phase.ROLL
    var dice = listOf(0, 0); var doubles = 0; var again = false
    var card = -1
    var pot = 0
    var pendingMove = 0
    val debts = ArrayList<Debt>()
    val auctionQueue = ArrayList<Int>()
    var auction: Auction? = null
    val offers = ArrayList<Offer>()
    private var offerId = 0
    private var decks = listOf((0 until 16).shuffled(random), (16 until 32).shuffled(random))
    /** Turdaki her hamlede artar: telefonda iki kez basılan düğme ikinci kez sayılmaz. */
    var step = 0; private set
    val log = ArrayList<Ev>()
    private var seq = 0
    var over = false; private set
    var ranking: List<Int> = emptyList(); private set
    private var fallen: List<Int> = emptyList()
    /** Süreli oyunda süre doldu; sıradaki tur başlamadan biter. */
    var timeUp = false
    /** Deneme için zarı belirler. */
    var fixedDice: (() -> Pair<Int, Int>)? = null

    fun p(id: Int) = players.first { it.id == id }
    val current get() = players[turn]
    private val alive get() = players.filter { !it.out }
    fun props(id: Int) = (0 until 40).filter { owner[it] == id }
    private fun sq(i: Int) = mk.squares[i]
    private fun name(id: Int) = p(id).name
    private fun money(n: Int) = mk.money(n)

    private fun ev(type: String, text: String, vararg d: Pair<String, Any?>) { log += Ev(++seq, type, text, mapOf(*d)); if (log.size > 80) log.removeAt(0) }

    fun begin() {
        for (q in players) q.cash = mk.start
        val first = random.nextInt(players.size); turn = first
        ev("start", "Oyun başladı. İlk sıra: ${current.name}", "p" to current.id)
        val n = rules["deal"]
        if (n > 0) {
            val pool = (0 until 40).filter { sq(it).ownable }.shuffled(random).toMutableList()
            for (q in players) { val got = List(n) { pool.removeAt(0) }; got.forEach { owner[it] = q.id }; ev("deal", "${q.name} başlangıç tapuları: ${got.joinToString { sq(it).name }}", "p" to q.id) }
        }
    }

    /** Oyunun şu an kimi beklediği. Açık artırmada herkes, oyun bitince kimse. */
    fun waiting(): Int? = when { over -> null; debts.isNotEmpty() -> debts[0].who; auction != null -> null; else -> current.id }

    // Hamleler

    fun act(pid: Int, a: Obj): String? {
        if (over) return "Oyun bitti"
        val q = players.firstOrNull { it.id == pid } ?: return "Oyuncu yok"
        if (q.out) return "Oyundan çıktın"
        val kind = a.s("a")
        val err = when (kind) {
            "roll", "payjail", "cardjail", "buy", "decline", "ok", "end" -> turnAct(q, kind, a.i("step", -1))
            "bid" -> bid(q, a.i("v")); "pass" -> pass(q)
            "build" -> build(q, a.i("p", -1)); "sell" -> sell(q, a.i("p", -1)); "mort" -> mortgage(q, a.i("p", -1)); "unmort" -> unmortgage(q, a.i("p", -1))
            "broke" -> if (debts.firstOrNull()?.who != pid) "Borcun yok" else { bankrupt(q); null }
            "quit" -> { bankrupt(q); null }
            "offer" -> offer(q, a); "accept" -> accept(q, a.i("id")); "reject", "cancel" -> dropOffer(q, a.i("id"))
            else -> "Bilinmeyen hamle"
        }
        if (err == null) settle()
        return err
    }

    private fun turnAct(q: Pl, k: String, s: Int): String? {
        if (debts.isNotEmpty()) return if (debts[0].who == q.id) "Önce borcunu öde" else "${name(debts[0].who)} borcunu ödüyor"
        if (auction != null) return "Açık artırma sürüyor"
        if (q !== current) return "Sıra sende değil"
        if (s != step) return ""
        val need = when (k) { "roll", "payjail", "cardjail" -> Phase.ROLL; "buy", "decline" -> Phase.BUY; "ok" -> Phase.CARD; else -> Phase.END }
        if (phase != need) return ""
        when (k) {
            "roll" -> roll(q)
            "payjail" -> { if (q.jail == 0) return ""; val f = mk.amt(rules["jailFine"]); if (q.cash < f) return "Paran yetmiyor"; q.jail = 0; charge(q, f, POT, "Zindandan çıkış"); ev("free", "${q.name} parasını ödeyip zindandan çıktı", "p" to q.id) }
            "cardjail" -> { if (q.jail == 0 || q.free.isEmpty()) return ""; giveBackCard(q.free[0]); q.free = q.free.drop(1); q.jail = 0; ev("free", "${q.name} kartını kullanıp zindandan çıktı", "p" to q.id) }
            "buy" -> { val i = q.pos; if (q.cash < sq(i).price) return "Paran yetmiyor. İpotekle ya da teklifle para bulabilirsin"
                q.cash -= sq(i).price; owner[i] = q.id; ev("buy", "${q.name} satın aldı: ${sq(i).name}, ${money(sq(i).price)}", "p" to q.id, "sq" to i); endMove() }
            "decline" -> { ev("decline", "${q.name} almadı: ${sq(q.pos).name}", "p" to q.id); if (rules.on("auction")) auctionQueue += q.pos; endMove() }
            "ok" -> applyCard(q)
            "end" -> nextTurn()
        }
        step++
        return null
    }

    private fun roll(q: Pl) {
        val (x, y) = fixedDice?.invoke() ?: (random.nextInt(1, 7) to random.nextInt(1, 7))
        dice = listOf(x, y); val dbl = x == y
        ev("dice", "${q.name} attı: $x ve $y${if (dbl) ", çift!" else ""}", "p" to q.id, "d" to dice)
        if (q.jail > 0) {
            again = false
            if (dbl) { q.jail = 0; ev("free", "${q.name} çift atıp zindandan çıktı", "p" to q.id); moveBy(q, x + y) }
            else if (++q.jail > rules["jailTurns"]) { q.jail = 0; phase = Phase.WAIT; pendingMove = x + y; charge(q, mk.amt(rules["jailFine"]), POT, "Zindandan çıkış") }
            else { ev("stay", "${q.name} zindanda kaldı", "p" to q.id); phase = Phase.END }
            return
        }
        if (dbl && ++doubles == 3) { ev("three", "${q.name} üst üste üç kez çift attı", "p" to q.id); return jail(q) }
        again = dbl
        moveBy(q, x + y)
    }

    private fun moveBy(q: Pl, n: Int, special: Int = 0) {
        val from = q.pos; q.pos = (from + n + 40) % 40
        ev("move", "${q.name}: ${sq(q.pos).name}", "p" to q.id, "from" to from, "k" to n)
        if (from + n >= 40) {
            q.lap++
            val s = mk.amt(rules["salary"]) * if (q.pos == START_POS && rules.on("doubleStart")) 2 else 1
            q.cash += s; ev("salary", "${q.name} Başlangıç'tan geçti: +${money(s)}", "p" to q.id, "amt" to s)
        }
        land(q, special)
    }

    /** [special] 1: gar kirası iki kat, 2: idareye zarın 10 katı. */
    private fun land(q: Pl, special: Int) {
        val i = q.pos; val s = sq(i)
        when (s.kind) {
            Kind.TAX -> charge(q, s.price, POT, s.name)
            Kind.GOJAIL -> return jail(q)
            Kind.LUCK, Kind.LOCAL -> {
                val k = if (s.kind == Kind.LUCK) 0 else 1; val d = decks[k]
                card = d[0]; val free = Board.card(card).act == Do.FREE
                decks = decks.mapIndexed { j, x -> if (j != k) x else if (free) x.drop(1) else x.drop(1) + x[0] }
                phase = Phase.CARD
                ev("card", "${q.name}, ${s.name}: ${mk.cardText(card)}", "p" to q.id, "card" to card, "deck" to k); return
            }
            Kind.PARK -> if (pot > 0) { q.cash += pot; ev("pot", "${q.name} Çay Bahçesi'nde birikeni aldı: +${money(pot)}", "p" to q.id, "amt" to pot); pot = 0 }
            Kind.LAND, Kind.STATION, Kind.UTILITY -> {
                val o = owner[i]
                if (o == -1) {
                    if (!rules.on("firstLap") && q.lap == 0) ev("wait", "${q.name} ilk turunda satın alamaz", "p" to q.id) else { phase = Phase.BUY; return }
                } else if (o == q.id) ev("own", "${q.name}: ${s.name} kendi yeri, kira yok", "p" to q.id, "sq" to i)
                else {
                    if (mort[i]) ev("free_rent", "${s.name} ipotekli, kira yok", "p" to q.id)
                    else if (p(o).jail > 0 && !rules.on("jailRent")) ev("free_rent", "${name(o)} zindanda, kira yok", "p" to q.id)
                    else if (special == 2) {
                        val a = random.nextInt(1, 7); val b = random.nextInt(1, 7); dice = listOf(a, b)
                        ev("dice", "${q.name} kira için yeniden attı: $a ve $b", "p" to q.id, "d" to dice); charge(q, rent(i, 2), o, "Kira, ${s.name}")
                    } else charge(q, rent(i, special), o, "Kira, ${s.name}")
                }
            }
            else -> {}
        }
        endMove()
    }

    fun rent(i: Int, special: Int = 0, sum: Int = dice.sum()): Int {
        val o = owner[i]; val s = sq(i)
        val same = Board.groupOf(i).count { owner[it] == o }
        return when (s.kind) {
            Kind.STATION -> mk.amt(25 shl (same - 1)) * if (special == 1) 2 else 1
            Kind.UTILITY -> sum * mk.amt(if (special == 2 || same == 2) 10 else 4)
            else -> if (level[i] > 0) s.rent[level[i]] else s.rent[0] * if (same == Board.groupOf(i).size) 2 else 1
        }
    }

    private fun endMove() { phase = if (again && current.jail == 0) Phase.ROLL else Phase.END }

    private fun jail(q: Pl) {
        val from = q.pos; q.pos = JAIL_POS; q.jail = 1; again = false
        ev("jail", "${q.name} zindana gitti", "p" to q.id, "from" to from); phase = Phase.END
    }

    private fun giveBackCard(id: Int) { decks = decks.mapIndexed { j, x -> if (j == id / 16) x + id else x } }

    private fun applyCard(q: Pl) {
        val c = Board.card(card); val id = card; card = -1
        when (c.act) {
            Do.MONEY -> { val m = mk.amt(c.a); if (m >= 0) { q.cash += m; ev("gain", "${q.name}: +${money(m)}", "p" to q.id, "amt" to m) } else charge(q, -m, POT, "Kart") }
            Do.GOTO -> return moveBy(q, (mk.pic.indexOf(c.a) - q.pos + 40) % 40)
            Do.BACK -> return moveBy(q, -c.a)
            Do.STATION, Do.UTILITY -> { val k = if (c.act == Do.STATION) Kind.STATION else Kind.UTILITY
                return moveBy(q, (1..40).first { sq((q.pos + it) % 40).kind == k }, if (k == Kind.STATION) 1 else 2) }
            Do.JAIL -> return jail(q)
            Do.FREE -> { q.free = q.free + id; ev("keep", "${q.name} zindandan çıkış kartını sakladı", "p" to q.id) }
            Do.REPAIR -> { val mine = props(q.id); val sum = mine.sumOf { if (level[it] == 5) mk.amt(c.b) else level[it] * mk.amt(c.a) }; if (sum > 0) charge(q, sum, POT, "Bakım") else ev("none", "${q.name} için ödenecek bakım yok", "p" to q.id) }
            Do.EACH -> for (o in alive) if (o !== q) if (c.a > 0) charge(o, mk.amt(c.a), q.id, "Hediye") else charge(q, mk.amt(-c.a), o.id, "Tatlı parası")
        }
        endMove()
    }

    private fun nextTurn() {
        doubles = 0; again = false; pendingMove = 0; card = -1; phase = Phase.ROLL
        if (timeUp) return finish()
        do turn = (turn + 1) % players.size while (current.out)
        ev("turn", "Sıra: ${current.name}", "p" to current.id)
    }

    // Para

    private fun charge(q: Pl, amt: Int, to: Int, why: String) { if (amt > 0) { if (debts.isEmpty() && q.cash >= amt) pay(Debt(q.id, amt, to, why)) else debts += Debt(q.id, amt, to, why) } }

    private fun pay(d: Debt) {
        p(d.who).cash -= d.amt
        if (d.to >= 0) p(d.to).cash += d.amt else if (d.to == POT && rules.on("pool")) pot += d.amt
        ev("pay", "${name(d.who)} ödedi: ${money(d.amt)}${if (d.to >= 0) ", alan ${name(d.to)}" else ""} (${d.why})", "p" to d.who, "to" to d.to, "amt" to d.amt)
    }

    /** Hamleden sonra kendiliğinden olması gerekenleri sırayla yapar. */
    private fun settle() {
        while (!over) {
            debts.removeAll { p(it.who).out || (it.to >= 0 && p(it.to).out) }
            val d = debts.firstOrNull()
            if (d != null) { if (p(d.who).cash >= d.amt) { debts.removeAt(0); pay(d); continue }; return }
            val au = auction
            if (au != null) { if (!closeIfDone(au)) return; continue }
            if (auctionQueue.isNotEmpty()) { val i = auctionQueue.removeAt(0); auction = Auction(i); ev("auction", "Açık artırma: ${sq(i).name}", "sq" to i); continue }
            if (current.out) { nextTurn(); step++; continue }
            if (pendingMove > 0) { val m = pendingMove; pendingMove = 0; moveBy(current, m); continue }
            return
        }
    }

    // Açık artırma

    private fun bid(q: Pl, v: Int): String? {
        val au = auction ?: return ""
        if (debts.isNotEmpty()) return "Önce borç kapanacak"
        if (au.by == q.id) return "En yüksek teklif zaten senin"
        if (q.id in au.passed) return "Çekildin"
        if (au.house && spot(q, au) < 0) return "Şu an dikebileceğin bir yer yok"
        if (v <= au.high) return "Teklif ${money(au.high)} üstünde olmalı"
        if (v > q.cash) return "Paran yetmiyor"
        au.high = v; au.by = q.id; ev("bid", "${q.name}: ${money(v)}", "p" to q.id, "amt" to v, "sq" to au.prop)
        return null
    }

    private fun pass(q: Pl): String? {
        val au = auction ?: return ""
        if (au.by == q.id) return "En yüksek teklif senin, çekilemezsin"
        au.passed = au.passed + q.id
        return null
    }

    private fun closeIfDone(au: Auction, now: Boolean = false): Boolean {
        if (!now && alive.any { it.id != au.by && it.id !in au.passed && it.cash > au.high && (!au.house || spot(it, au) >= 0) }) return false
        auction = null; step++
        if (au.house) { val w = au.by.takeIf { it >= 0 }?.let { p(it) }; val i = w?.let { spot(it, au) } ?: -1; if (w != null && i >= 0) { w.cash -= au.high; raiseLevel(w, i, ", artırmada ${money(au.high)}") } }
        else if (au.by < 0) ev("unsold", "Kimse almadı: ${sq(au.prop).name}", "sq" to au.prop)
        else { p(au.by).cash -= au.high; owner[au.prop] = au.by; ev("sold", "Satıldı! ${sq(au.prop).name}: ${name(au.by)}, ${money(au.high)}", "p" to au.by, "sq" to au.prop, "amt" to au.high) }
        return true
    }

    /** Süre doldu: en yüksek teklif kazanır. */
    fun closeAuction() { auction?.let { closeIfDone(it, true); settle() } }

    // Ev, otel, ipotek

    fun housesLeft() = if (rules.on("limited")) 32 - level.sumOf { if (it in 1..4) it else 0 } else 99
    fun hotelsLeft() = if (rules.on("limited")) 12 - level.count { it == 5 } else 99
    private fun units(l: Int) = if (l == 5) rules["hotelAt"] + 1 else l
    private fun cost(i: Int) = mk.houseCost[sq(i).group]

    fun buildProblem(q: Pl, i: Int, pay: Boolean = true): String? {
        if (i !in 0 until 40 || owner[i] != q.id || sq(i).kind != Kind.LAND) return "Buraya ev dikilmez"
        val g = Board.groupOf(i)
        return when {
            g.any { owner[it] != q.id } -> "Önce aynı renkteki bütün yerler senin olmalı"
            g.any { mort[it] } -> "Grupta ipotekli yer var"
            level[i] == 5 -> "Burada otel var"
            rules.on("even") && g.any { units(level[it]) < units(level[i]) } -> "Evler eşit dikilir, önce diğer yerlere dik"
            level[i] == rules["hotelAt"] && hotelsLeft() < 1 -> "Bankada otel kalmadı"
            level[i] < rules["hotelAt"] && housesLeft() < 1 -> "Bankada ev kalmadı"
            pay && q.cash < cost(i) -> "Paran yetmiyor"
            else -> null
        }
    }

    private fun hotelNext(i: Int) = level[i] == rules["hotelAt"]
    /** Son ev artırmasında [q] oyuncusunun dikeceği yer: isteyen için seçtiği, diğerleri için kurala uyan en değerli yer. */
    private fun spot(q: Pl, au: Auction): Int = if (owner[au.prop] == q.id) (if (buildProblem(q, au.prop, false) == null) au.prop else -1) else (39 downTo 0).firstOrNull { owner[it] == q.id && hotelNext(it) == hotelNext(au.prop) && buildProblem(q, it, false) == null } ?: -1

    private fun build(q: Pl, i: Int): String? {
        if (debts.isNotEmpty() || auction != null) return "Şu an ev dikilmez"
        buildProblem(q, i)?.let { return it }
        if (rules.on("limited") && (if (hotelNext(i)) hotelsLeft() else housesLeft()) == 1) {
            val au = Auction(i, cost(i), q.id, house = true)
            if (alive.any { it !== q && it.cash > au.high && spot(it, au) >= 0 }) { auction = au; ev("auction", "Bankada son ${if (hotelNext(i)) "otel" else "ev"} kaldı, isteyenler arasında artırma: ${q.name} ${money(au.high)} veriyor", "sq" to i, "p" to q.id); return null }
        }
        q.cash -= cost(i); raiseLevel(q, i); return null
    }

    private fun raiseLevel(q: Pl, i: Int, x: String = "") {
        level[i] = if (hotelNext(i)) 5 else level[i] + 1
        ev("build", "${q.name} ${if (level[i] == 5) "otel" else "ev"} dikti: ${sq(i).name}$x", "p" to q.id, "sq" to i)
    }

    private fun sell(q: Pl, i: Int): String? {
        if (i !in 0 until 40 || owner[i] != q.id || level[i] == 0) return "Satılacak yapı yok"
        val g = Board.groupOf(i)
        if (rules.on("even") && g.any { units(level[it]) > units(level[i]) }) return "Evler eşit satılır, önce diğer yerlerden sat"
        val h = rules["hotelAt"]
        if (level[i] == 5 && housesLeft() < h) {
            // Oteli bozacak ev bankada yok: gruptaki bütün yapılar birlikte satılır
            val got = g.sumOf { units(level[it]) } * cost(i) / 2; g.forEach { level[it] = 0 }; q.cash += got
            ev("sell", "${q.name} gruptaki yapıları sattı: +${money(got)}", "p" to q.id, "sq" to i, "amt" to got)
        } else {
            level[i] = if (level[i] == 5) h else level[i] - 1; q.cash += cost(i) / 2
            ev("sell", "${q.name} yapı sattı: ${sq(i).name}, +${money(cost(i) / 2)}", "p" to q.id, "sq" to i, "amt" to cost(i) / 2)
        }
        return null
    }

    private fun mortgage(q: Pl, i: Int): String? {
        if (i !in 0 until 40 || owner[i] != q.id) return "Bu yer senin değil"
        if (mort[i]) return "Zaten ipotekli"
        if (sq(i).kind == Kind.LAND && Board.groupOf(i).any { level[it] > 0 }) return "Önce gruptaki yapıları sat"
        mort[i] = true; q.cash += sq(i).price / 2
        ev("mort", "${q.name} ipotek etti: ${sq(i).name}, +${money(sq(i).price / 2)}", "p" to q.id, "sq" to i, "amt" to sq(i).price / 2)
        return null
    }

    private fun interest(i: Int) = (sq(i).price / 2 + 9) / 10

    private fun unmortgage(q: Pl, i: Int): String? {
        if (i !in 0 until 40 || owner[i] != q.id || !mort[i]) return "İpotekli değil"
        if (debts.isNotEmpty() || auction != null) return "Şu an ipotek kaldırılamaz"
        val c = sq(i).price / 2 + interest(i)
        if (q.cash < c) return "Paran yetmiyor"
        mort[i] = false; q.cash -= c; ev("unmort", "${q.name} ipoteği kaldırdı: ${sq(i).name}", "p" to q.id, "sq" to i)
        return null
    }

    private fun bankrupt(q: Pl) {
        val d = debts.firstOrNull { it.who == q.id }; val to = d?.to?.takeIf { it >= 0 && !p(it).out }
        val mine = props(q.id)
        for (i in mine) if (level[i] > 0) { q.cash += units(level[i]) * cost(i) / 2; level[i] = 0 }
        q.out = true; fallen = fallen + q.id
        offers.removeAll { it.from == q.id || it.to == q.id }
        ev("broke", if (d == null) "${q.name} oyundan çekildi" else "${q.name} iflas etti", "p" to q.id, "to" to (to ?: BANK))
        auction?.let { if (it.by == q.id) { auction = if (it.house) null else Auction(it.prop, passed = it.passed) } }
        if (to != null) {
            val c = p(to); c.cash += q.cash; c.free = c.free + q.free
            for (i in mine) { owner[i] = to; if (mort[i]) charge(c, interest(i), BANK, "İpotek faizi, ${sq(i).name}") }
        } else {
            q.free.forEach { giveBackCard(it) }
            for (i in mine) { owner[i] = -1; mort[i] = false }
            if (alive.size > 1 && rules.on("auction")) auctionQueue += mine
        }
        q.cash = 0; q.free = emptyList(); q.jail = 0
        if (current === q) { pendingMove = 0; again = false; phase = Phase.END }
        if (alive.size <= 1) finish()
    }

    // Teklifler

    fun offerProblem(o: Offer): String? {
        val f = p(o.from); val t = p(o.to)
        if (f.out || t.out) return "Oyuncu oyunda değil"
        if (o.gp.any { owner[it] != o.from } || o.wp.any { owner[it] != o.to }) return "Tapular el değiştirmiş"
        if ((o.gp + o.wp).any { i -> sq(i).kind == Kind.LAND && Board.groupOf(i).any { level[it] > 0 } }) return "Üstünde ya da grubunda ev olan yer verilemez, önce evler satılmalı"
        if (f.free.size < o.gj || t.free.size < o.wj) return "Zindandan çıkış kartı yok"
        if (f.cash < o.gc) return "${f.name} için para yetmiyor"
        if (t.cash < o.wc) return "${t.name} için para yetmiyor"
        return null
    }

    private fun offer(q: Pl, a: Obj): String? {
        val t = players.firstOrNull { it.id == a.i("to", -1) } ?: return "Kime?"
        if (t === q || t.out) return "Bu oyuncuya teklif verilemez"
        fun props(k: String) = a.ints(k).filter { it in 0 until 40 }.distinct()
        val o = Offer(++offerId, q.id, t.id, a.i("gc").coerceIn(0, 999999), props("gp"), a.i("gj").coerceIn(0, 2), a.i("wc").coerceIn(0, 999999), props("wp"), a.i("wj").coerceIn(0, 2))
        if (o.gc + o.gj + o.wc + o.wj == 0 && o.gp.isEmpty() && o.wp.isEmpty()) return "Teklif boş"
        // Karşı tarafın parasını açık etmeden yalnız kendi eksiğini söyler
        offerProblem(o)?.let { if (!it.startsWith(t.name)) return it }
        val counter = offers.firstOrNull { it.id == a.i("re", -1) && it.to == q.id }
        offers.removeAll { it === counter || (it.from == q.id && it.to == t.id) }
        offers += o
        ev("offer", "${q.name}, ${t.name} için ${if (counter != null) "karşı teklif" else "teklif"} verdi", "p" to q.id, "to" to t.id, "id" to o.id)
        return null
    }

    private fun accept(q: Pl, id: Int): String? {
        val o = offers.firstOrNull { it.id == id && it.to == q.id } ?: return "Teklif artık yok"
        if (auction != null) return "Açık artırma bitince kabul edebilirsin"
        offerProblem(o)?.let { return it }
        val f = p(o.from); offers.remove(o)
        f.cash += o.wc - o.gc; q.cash += o.gc - o.wc
        for (i in o.gp) owner[i] = q.id
        for (i in o.wp) owner[i] = f.id
        val g = f.free.take(o.gj); val w = q.free.take(o.wj)
        f.free = f.free.drop(o.gj) + w; q.free = q.free.drop(o.wj) + g
        ev("trade", "Anlaşma: ${f.name} verdi ${side(o.gc, o.gp, o.gj)}; ${q.name} verdi ${side(o.wc, o.wp, o.wj)}", "p" to f.id, "to" to q.id)
        for (i in o.gp + o.wp) if (mort[i]) charge(p(owner[i]), interest(i), BANK, "İpotek faizi, ${sq(i).name}")
        offers.removeAll { x -> x.gp.any { owner[it] != x.from } || x.wp.any { owner[it] != x.to } }
        return null
    }

    private fun side(c: Int, l: List<Int>, j: Int) = (l.map { sq(it).name } + listOfNotNull(if (c > 0) money(c) else null, if (j > 0) "çıkış kartı" else null)).joinToString().ifEmpty { "hiçbir şey" }

    private fun dropOffer(q: Pl, id: Int): String? {
        val o = offers.firstOrNull { it.id == id && (it.to == q.id || it.from == q.id) } ?: return "Teklif artık yok"
        offers.remove(o)
        if (o.to == q.id) ev("reject", "${q.name} teklifi reddetti", "p" to q.id, "to" to o.from) else ev("cancel", "${q.name} teklifini geri çekti", "p" to q.id, "to" to o.to)
        return null
    }

    // Oyuncu yokken ve oyun sonunda

    /** Oyuncunun yerine yalnız zorunlu hamleyi yapar: zar atar, kart açar, borç öder. Satın almaz, teklif kabul etmez. */
    fun auto(pid: Int) {
        if (waiting() != pid) return
        val q = p(pid)
        val d = debts.firstOrNull()
        if (d != null) { raise(q, d.amt); if (q.cash < d.amt) bankrupt(q); settle(); return }
        act(pid, mapOf("a" to when (phase) { Phase.ROLL -> "roll"; Phase.BUY -> "decline"; Phase.CARD -> "ok"; else -> "end" }, "step" to step))
    }

    /** Oynayan kişi kalmadı: oyun en zengin bilgisayarla kapanır. */
    fun stop() { if (!over) finish() }

    private fun raise(q: Pl, need: Int) {
        for (i in props(q.id).sortedBy { sq(it).price }) { if (q.cash >= need) return; mortgage(q, i) }
        while (q.cash < need) { val i = props(q.id).filter { level[it] > 0 }.maxByOrNull { units(level[it]) } ?: break; if (sell(q, i) != null) break }
        for (i in props(q.id).sortedBy { sq(it).price }) { if (q.cash >= need) return; mortgage(q, i) }
    }

    fun worth(id: Int): Int = p(id).cash + props(id).sumOf { sq(it).price / (if (mort[it]) 2 else 1) + if (level[it] > 0) units(level[it]) * cost(it) else 0 }

    private fun finish() {
        over = true; debts.clear(); auction = null; auctionQueue.clear(); offers.clear()
        ranking = alive.sortedByDescending { worth(it.id) }.map { it.id } + fallen.reversed()
        ev("over", "Oyun bitti! Kazanan: ${name(ranking[0])}", "p" to ranking[0])
    }

    // Kayıt

    fun save(): Obj = mapOf(
        "rules" to rules.toMap(), "mkt" to mk.version, "players" to players.map { mapOf("id" to it.id, "name" to it.name, "color" to it.color, "piece" to it.piece, "cash" to it.cash, "pos" to it.pos, "jail" to it.jail, "free" to it.free, "out" to it.out, "lap" to it.lap) },
        "owner" to owner, "level" to level, "mort" to mort, "turn" to turn, "phase" to phase.name, "dice" to dice, "doubles" to doubles, "again" to again, "card" to card, "pot" to pot, "pm" to pendingMove,
        "debts" to debts.map { mapOf("who" to it.who, "amt" to it.amt, "to" to it.to, "why" to it.why) }, "aq" to auctionQueue,
        "au" to auction?.let { mapOf("prop" to it.prop, "high" to it.high, "by" to it.by, "passed" to it.passed, "house" to it.house) },
        "offers" to offers.map { offerMap(it) }, "oid" to offerId, "decks" to decks, "step" to step, "seq" to seq,
        "log" to log.map { evMap(it) }, "over" to over, "ranking" to ranking, "fallen" to fallen, "up" to timeUp,
    )

    fun offerMap(o: Offer): Obj = mapOf("id" to o.id, "from" to o.from, "to" to o.to, "gc" to o.gc, "gp" to o.gp, "gj" to o.gj, "wc" to o.wc, "wp" to o.wp, "wj" to o.wj)
    fun evMap(e: Ev): Obj = mapOf("n" to e.n, "t" to e.type, "x" to e.text) + e.data

    companion object {
        fun load(m: Obj): Engine {
            val g = Engine(Rules(m.o("rules") ?: emptyMap()), market = m.i("mkt", 1), players = m.objs("players").map { q -> Pl(q.i("id"), q.s("name"), q.i("color"), q.i("piece")).apply { cash = q.i("cash"); pos = q.i("pos"); jail = q.i("jail"); free = q.ints("free"); out = q.b("out"); lap = q.i("lap") } })
            m.ints("owner").forEachIndexed { i, v -> g.owner[i] = v }; m.ints("level").forEachIndexed { i, v -> g.level[i] = v }; m.l("mort").forEachIndexed { i, v -> g.mort[i] = v == true }
            g.turn = m.i("turn"); g.phase = Phase.valueOf(m.s("phase")); g.dice = m.ints("dice"); g.doubles = m.i("doubles"); g.again = m.b("again"); g.card = m.i("card", -1); g.pot = m.i("pot"); g.pendingMove = m.i("pm")
            m.objs("debts").forEach { g.debts += Debt(it.i("who"), it.i("amt"), it.i("to"), it.s("why")) }; g.auctionQueue += m.ints("aq")
            g.auction = m.o("au")?.let { Auction(it.i("prop"), it.i("high"), it.i("by"), it.ints("passed").toSet(), it.b("house")) }
            m.objs("offers").forEach { g.offers += Offer(it.i("id"), it.i("from"), it.i("to"), it.i("gc"), it.ints("gp"), it.i("gj"), it.i("wc"), it.ints("wp"), it.i("wj")) }
            g.offerId = m.i("oid"); g.decks = m.l("decks").map { d -> (d as List<*>).map { (it as Number).toInt() } }; g.step = m.i("step"); g.seq = m.i("seq")
            m.objs("log").forEach { e -> g.log += Ev(e.i("n"), e.s("t"), e.s("x"), e - listOf("n", "t", "x")) }
            g.over = m.b("over"); g.ranking = m.ints("ranking"); g.fallen = m.ints("fallen"); g.timeUp = m.b("up")
            return g
        }
    }
}
