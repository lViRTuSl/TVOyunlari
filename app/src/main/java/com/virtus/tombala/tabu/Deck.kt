package com.virtus.tombala.tabu

import java.io.File
import java.util.Locale

private val TR = Locale("tr")

/** Bir kelime kartı. [ban] önem sırasındadır: ayar kaç yasak kelime isterse baştan o kadarı kullanılır. */
class Card(val word: String, val topic: String, val level: Int, val ban: List<String>) { val key = word.lowercase(TR) }

/** Kart dosyası (kartlar/tabu.txt). Biçimi dosyanın başında yazar; konular dosyadan gelir, burada sabit liste yoktur. */
class Deck(val cards: List<Card>) {
    val topics = cards.map { it.topic }.distinct()

    companion object {
        /** Bozuk satır atlanır; dosyanın kendisi bozuksa (hiç yeterli kart yoksa ya da satırların çoğu okunmuyorsa) null. */
        fun parse(text: String, min: Int = 30): Deck? {
            val l = ArrayList<Card>(); val seen = HashSet<String>(); var topic = "Karışık"; var bad = 0
            for (raw in text.removePrefix("\uFEFF").lineSequence()) {
                val s = raw.trim(); if (s.isEmpty() || s[0] == '#') continue
                if (s[0] == '[' && s.last() == ']') { topic = clean(s.substring(1, s.length - 1), 24).ifEmpty { "Karışık" }; continue }
                val c = card(s, topic); if (c == null) bad++ else if (seen.add(c.key)) l += c
            }
            return if (l.size < min || bad > l.size) null else Deck(l)
        }

        fun card(s: String, topic: String): Card? {
            val k = s.indexOf(':'); if (k < 2) return null
            val head = s.substring(0, k).trim(); val level = if (head[0] in '1'..'3' && head.getOrNull(1) == ' ') head[0] - '0' else 2
            val word = title(clean(if (head.getOrNull(1) == ' ' && head[0].isDigit()) head.substring(2) else head, 40))
            val ban = s.substring(k + 1).split(',').map { title(clean(it, 26)) }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(TR) }.take(7)
            return if (word.length < 2 || ban.size < 4) null else Card(word, topic, level, ban)
        }

        fun clean(s: String, max: Int) = s.filter { it >= ' ' && it != '<' && it != '>' }.trim().replace(Regex("\\s+"), " ").take(max)
        private fun title(s: String) = if (s.isEmpty()) s else s.substring(0, 1).uppercase(TR) + s.substring(1)
    }
}

const val OWN = "Bizim kelimeler"

/**
 * Kartların kaynağı: önce cihaza son indirilen dosya, yoksa uygulamayla gelen. [refresh] GitHub'daki dosyaya bakar; yalnız okunabilen
 * ve değişmiş dosya eskisinin yerine geçer, böylece internet yokken ya da dosya bozuk kaydedilmişken oyun elindekiyle sürer.
 * Evde eklenen kelimeler ayrı dosyadadır, güncelleme onlara dokunmaz.
 */
class Cards(private val dir: File, private val built: () -> String, private val fetch: ((String?) -> Fetched?)? = null) {
    class Fetched(val text: String, val tag: String?)
    private val file = File(dir, "kartlar.txt"); private val tagFile = File(dir, "kartlar.etiket"); private val ownFile = File(dir, "bizim.txt")
    @Volatile var deck: Deck; private set
    @Volatile var own: List<Card> = emptyList(); private set
    init {
        dir.mkdirs()
        val base = Deck.parse(built())
        // Yeni sürümle gelen dosya, eskiden indirilenden sonra derlenmişse ilk bağlantıda zaten yenilenir
        deck = runCatching { Deck.parse(file.readText()) }.getOrNull() ?: base ?: Deck(emptyList())
        own = runCatching { ownFile.readLines().mapNotNull { Deck.card(it, OWN) } }.getOrDefault(emptyList())
    }
    val all: List<Card> get() = deck.cards + own
    val topics: List<String> get() = if (own.isEmpty()) deck.topics else deck.topics + OWN

    /** Kaç yeni kart geldiğini söyler; dosya aynıysa ya da alınamadıysa null. */
    fun refresh(): Int? {
        val f = fetch ?: return null
        val r = f(if (file.exists()) runCatching { tagFile.readText() }.getOrNull() else null) ?: return null
        val d = Deck.parse(r.text) ?: return null
        val old = deck.cards.mapTo(HashSet()) { it.key }
        val n = File(dir, "kartlar.yeni"); n.writeText(r.text); if (!n.renameTo(file)) { file.delete(); n.renameTo(file) }
        if (r.tag != null) tagFile.writeText(r.tag) else tagFile.delete()
        deck = d
        return d.cards.count { it.key !in old }
    }

    @Synchronized fun add(word: String, ban: String): String? {
        val c = Deck.card("2 ${word.replace(":", " ")}: $ban", OWN) ?: return if (Deck.clean(word, 40).length < 2) "Kelimeyi yaz" else "En az 4 yasak kelime yaz, virgülle ayır"
        if (all.any { it.key == c.key }) return "Bu kelime zaten var"
        if (own.size >= 500) return "En çok 500 kelime eklenebilir"
        own = own + c; write(); return null
    }
    @Synchronized fun remove(word: String) { own = own.filter { it.word != word }; write() }
    private fun write() { runCatching { ownFile.writeText(own.joinToString("") { "2 ${it.word}: ${it.ban.joinToString(", ")}\n" }) } }
}
