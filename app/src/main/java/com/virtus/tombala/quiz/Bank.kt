package com.virtus.tombala.quiz

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.security.MessageDigest
import java.util.zip.InflaterInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.random.Random

val TOPICS = listOf("Genel Kültür", "Tarih ve Coğrafya", "Bilim ve Doğa", "Edebiyat ve Sanat", "Film ve Müzik", "Spor")

/** [id]: metinden hesaplanır, paket yenilense de aynı kalır. */
class Question(val id: Int, val topic: Int, val level: Int, val text: String, val choices: List<String>, val answer: Int)

/**
 * Şifreli soru paketi (tools/bilgi/paketle.py üretir). Metin tek bir bayt dizisinde durur, soru istenince okunur;
 * 14 bin soru belleğe ayrı ayrı nesneler olarak açılmaz.
 */
class Bank private constructor(private val raw: ByteArray, private val at: IntArray, private val topics: ByteArray, private val levels: ByteArray, private val ids: IntArray) {
    val size get() = topics.size
    val counts: List<Int> by lazy { IntArray(TOPICS.size).also { n -> topics.forEach { n[it.toInt()]++ } }.toList() }

    operator fun get(i: Int): Question {
        val f = String(raw, at[i], at[i + 1] - 1 - at[i], Charsets.UTF_8).split('\t')
        return Question(ids[i], topics[i].toInt(), levels[i].toInt(), f[3], f.subList(4, 8), f[2].toInt())
    }

    /** İstenen konudan, zorluğu [level]'e en yakın, hiç çıkmamış soru. Hepsi çıktıysa en eski çıkanlardan biri. */
    fun pick(topic: Int, level: Int, seen: Map<Int, Int>, bad: Set<Int>, rnd: Random): Question? {
        val fresh = ArrayList<Int>(); var best = 99; val old = ArrayList<Int>()
        for (i in 0 until size) {
            if (topics[i].toInt() != topic || ids[i] in bad) continue
            if (ids[i] in seen) { old += i; continue }
            val d = abs(levels[i] - level).let { if (it <= 1) 0 else it }
            if (d < best) { best = d; fresh.clear() }
            if (d == best) fresh += i
        }
        if (fresh.isNotEmpty()) return get(fresh[rnd.nextInt(fresh.size)])
        if (old.isEmpty()) return null
        old.sortBy { seen[ids[it]] }
        return get(old[rnd.nextInt((old.size / 4).coerceAtLeast(1))])
    }

    companion object {
        private const val PHRASE = "Çok Bilmiş / TV Oyunları"

        fun open(pack: ByteArray): Bank {
            val d = DataInputStream(ByteArrayInputStream(pack)); val n = d.readInt(); val len = d.readInt()
            val key = MessageDigest.getInstance("SHA-256").digest(PHRASE.toByteArray())
            val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, pack, 8, 12))
            val raw = ByteArray(len + 1); raw[len] = '\n'.code.toByte()
            DataInputStream(InflaterInputStream(ByteArrayInputStream(c.doFinal(pack, 20, pack.size - 20)))).use { it.readFully(raw, 0, len) }
            return index(raw, n)
        }

        /** Deneme için: her satır konu, zorluk, doğru şık, soru ve dört şık. */
        fun of(lines: List<String>) = index((lines.joinToString("\n") + "\n").toByteArray(), lines.size)

        private fun index(raw: ByteArray, n: Int): Bank {
            val at = IntArray(n + 1); val t = ByteArray(n); val l = ByteArray(n); val ids = IntArray(n); var p = 0
            for (i in 0 until n) {
                at[i] = p; t[i] = (raw[p] - '0'.code).toByte(); p += 2
                var v = 0; while (raw[p] != TAB) v = v * 10 + (raw[p++] - '0'.code); l[i] = v.toByte(); p += 3
                var h = 0; while (raw[++p] != TAB) h = h * 31 + raw[p]; ids[i] = h
                while (raw[p] != NL) p++; p++
            }
            at[n] = p; return Bank(raw, at, t, l, ids)
        }
        private const val TAB: Byte = 9; private const val NL: Byte = 10
    }
}
