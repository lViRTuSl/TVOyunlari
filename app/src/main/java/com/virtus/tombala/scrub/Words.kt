package com.virtus.tombala.scrub

import java.nio.ByteBuffer
import java.util.Locale

/** Oyunun dili: harfler (sıra numarası [letters]'taki yeri), puanlar ve taş sayıları. Boş taş [BLANK]'tır. */
class Lang(val code: String, val letters: String, spec: String) {
    val value = IntArray(letters.length); val count = IntArray(letters.length)
    init { for (s in spec.split(' ')) { val i = letters.indexOf(s[0]); val (v, c) = s.substring(1).split('/'); value[i] = v.toInt(); count[i] = c.toInt() } }
    val locale: Locale = if (code == "tr") Locale("tr") else Locale.ENGLISH
    val tr get() = code == "tr"
    /** Taşların harfleri; sondaki ikisi boştur. Taş numarası bu dizideki yeridir. */
    val tiles: IntArray = (letters.indices.flatMap { i -> List(count[i]) { i } } + listOf(BLANK, BLANK)).toIntArray()
    private val index = IntArray(0x180) { -1 }.also { a -> letters.forEachIndexed { i, c -> a[c.code] = i } }
    fun at(c: Char) = if (c.code < index.size) index[c.code] else -1

    /** Yazıyı taş harflerine çevirir; şapkalı harf düz sayılır. Tahtaya dizilemeyecek yazıda null. */
    fun word(s: String): ByteArray? {
        val u = s.trim().uppercase(locale); if (u.length !in 2..15) return null; val b = ByteArray(u.length)
        for (i in u.indices) { val c = when (u[i]) { 'Â' -> 'A'; 'Î' -> if (tr) 'İ' else 'I'; 'Û' -> 'U'; else -> u[i] }; val k = at(c); if (k < 0) return null; b[i] = k.toByte() }
        return b
    }
    fun text(b: ByteArray) = String(CharArray(b.size) { letters[b[it].toInt()] })

    companion object {
        const val BLANK = 31
        val TR = Lang("tr", "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ", "A1/12 E1/8 İ1/7 K1/7 L1/7 R1/6 N1/5 T1/5 I2/4 M2/4 O2/3 S2/3 U2/3 B3/2 D3/2 Ü3/2 Y3/2 C4/2 Ç4/2 Ş4/2 Z4/2 G5/1 H5/1 P5/1 F7/1 Ö7/1 V7/1 Ğ8/1 J10/1")
        val EN = Lang("en", "ABCDEFGHIJKLMNOPQRSTUVWXYZ", "E1/12 A1/9 I1/9 O1/8 N1/6 R1/6 T1/6 L1/4 S1/4 U1/4 D2/4 G2/3 B3/2 C3/2 M3/2 P3/2 F4/2 H4/2 V4/2 W4/2 Y4/2 K5/1 J8/1 X8/1 Q10/1 Z10/1")
        fun of(code: String) = if (code == "en") EN else TR
    }
}

/** Sıkıştırılmış kelime ağı (tools/scrub/sozluk.py üretir). Kenar: 5 bit harf, 1 bit kelime sonu, 1 bit son kenar, kalanı alt düğümün yeri. */
class Dawg(private val e: IntArray) {
    constructor(b: ByteArray) : this(IntArray(b.size / 4).also { ByteBuffer.wrap(b).asIntBuffer().get(it) })
    val root get() = 1
    fun edge(node: Int, l: Int): Int { var i = node; if (i == 0) return 0; while (true) { val x = e[i]; if (x and 31 == l) return x; if (x and 64 != 0) return 0; i++ } }
    inline fun each(node: Int, f: (Int) -> Unit) { var i = node; if (i == 0) return; while (true) { val x = raw(i); f(x); if (x and 64 != 0) return; i++ } }
    fun raw(i: Int) = e[i]
    fun has(w: ByteArray): Boolean { var n = root; for (i in w.indices) { val x = edge(n, w[i].toInt()); if (x == 0) return false; if (i == w.size - 1) return end(x); n = child(x) }; return false }
    companion object { fun child(x: Int) = x ushr 7; fun end(x: Int) = x and 32 != 0; fun letter(x: Int) = x and 31 }
}

/** Kelimeye göre sıralı satırlar: "KELİME<sekme>bilgi…". Bellekte tek dizi olarak durur, ikiye bölerek aranır. */
class Lines(private val b: ByteArray) {
    private val at: IntArray
    init { var n = 0; for (x in b) if (x == NL) n++; at = IntArray(n + 1); var k = 1; for (i in b.indices) if (b[i] == NL) at[k++] = i + 1 }
    val size get() = at.size - 1
    operator fun get(w: String): String? {
        val k = w.toByteArray(); var lo = 0; var hi = size - 1
        while (lo <= hi) {
            val m = (lo + hi) ushr 1; val s = at[m]; var c = 0; var i = 0
            while (true) { val x = b[s + i]; val end = x == TAB || x == NL; if (i == k.size) { c = if (end) 0 else 1; break }; if (end) { c = -1; break }; c = (x.toInt() and 255) - (k[i].toInt() and 255); if (c != 0) break; i++ }
            if (c == 0) { val e = at[m + 1] - 1; val f = s + k.size; return if (f >= e) "" else String(b, f + 1, e - f - 1) }
            if (c < 0) lo = m + 1 else hi = m - 1
        }
        return null
    }
    fun line(i: Int) = String(b, at[i], at[i + 1] - 1 - at[i])
    private companion object { const val NL: Byte = 10; const val TAB: Byte = 9 }
}

/** Bir kelimenin kartı. İngilizcede [level] 1..6 (A1..C2), listede yoksa 0; [ipa] okunuş, [say] Türkçe harflerle okunuş, [mean] Türkçe anlam, [ex] örnek ve [exTr] çevirisi; [base] çekimli kelimenin kökü. Türkçede yalnız anlam vardır. */
class Card(val word: String, val base: String, val level: Int, val ipa: String, val say: String, val mean: String, val ex: String, val exTr: String) {
    fun toMap() = linkedMapOf<String, Any?>("w" to word, "b" to base, "l" to level, "i" to ipa, "s" to say, "m" to mean, "x" to ex, "y" to exTr)
}

val LEVELS = listOf("A1", "A2", "B1", "B2", "C1", "C2")

/**
 * Sözlük. [full]: kabul edilen her kelime; [easy]: bilinen kelimeler (ipuçları ve kolay/orta rakip bunlardan seçer); [forms]: sık ekli biçimler.
 * [extra] depodaki dosyadan gelen eklemeler, [banned] çıkarmalar, [own] masanın kabul ettikleri.
 */
class Dict(val lang: Lang, read: (String) -> ByteArray, private val own: Own) {
    val full = Dawg(read("tam")); val easy = Dawg(read("bilinen")); val forms: Dawg? = if (lang.tr) Dawg(read("ekli")) else null
    private val cards = Lines(read("kart")); private val suffix = if (lang.tr) Suffix(Lines(read("kok"))) else null
    @Volatile var extra: Set<String> = emptySet(); @Volatile var banned: Set<String> = emptySet()

    fun has(w: ByteArray, inflected: Boolean): Boolean {
        val t = lang.text(w); if (t in banned) return false
        return full.has(w) || t in extra || t in own.all || inflected && suffix != null && (forms!!.has(w) || suffix.accepts(t.lowercase(lang.locale)))
    }
    fun card(t: String): Card? {
        val a = cards[t]?.split('\t') ?: return null; fun f(i: Int) = a.getOrElse(i) { "" }
        if (lang.tr) return Card(t, "", 0, "", "", a[0], "", "")
        if (a[0].startsWith(">")) { val c = card(a[0].substring(1)) ?: return null; return Card(t, c.word, c.level, f(1), f(2), c.mean, c.ex, c.exTr) }
        return Card(t, "", a[0].toIntOrNull() ?: 0, f(1), f(2), f(3), f(4), f(5))
    }
    /** Mini testin yanlış şıkları için rastgele kart. */
    fun some(rnd: kotlin.random.Random): Card? { val s = cards.line(rnd.nextInt(cards.size)); return if ("\t>" in s) null else card(s.substringBefore('\t')) }
}

/** Masanın oylayıp kabul ettiği kelimeler; cihazda kalır. */
class Own(private val f: java.io.File) {
    @Volatile var all: Set<String> = runCatching { f.readLines().filter { it.isNotBlank() }.toHashSet() }.getOrDefault(HashSet()); private set
    @Synchronized fun add(w: String) { if (w !in all) { all = all + w; write() } }
    @Synchronized fun remove(w: String) { all = all - w; write() }
    private fun write() { runCatching { f.writeText(all.joinToString("") { "$it\n" }) } }
}

/** Depodaki ek dosya: satır başına bir kelime, başında "-" olan çıkarılır, "#" açıklamadır. */
fun patch(lang: Lang, text: String): Pair<Set<String>, Set<String>> {
    val a = HashSet<String>(); val b = HashSet<String>()
    for (l in text.lineSequence()) { val s = l.trim(); if (s.isEmpty() || s[0] == '#') continue; val w = lang.word(s.removePrefix("-")) ?: continue; (if (s[0] == '-') b else a) += lang.text(w) }
    return a to b
}
