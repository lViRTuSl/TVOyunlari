package com.virtus.tombala.scrub

/**
 * Ekli Türkçe kelime denetimi: kelimeyi kök ve eklere ayırır, ünlü uyumuna ve ek sırasına bakar. Kök dosyasındaki işaretler: i isim soylu, p iyelik ekli birleşik (ayakkabı),
 * f fiil; v ismin, w fiilin son ünsüzü yumuşar; d ismin, e fiilin ünlüsü düşer; k ünsüz ikizleşir, t ters uyum (saat, saati), z zaman adı (akşamki).
 * Eklerde A = a/e, I = ı/i/u/ü, D = d/t, C = c/ç, K = k/ğ, ayraç içi yalnız gerektiğinde gelen ses.
 */
class Suffix(private val roots: Lines) {
    private class Ek(val s: String, val to: Int)
    private class Way(val w: String, val at: Int, val back: Boolean, val round: Boolean)

    fun accepts(w: String): Boolean {
        if (w.length < 3) return false
        for (i in 2..w.length) {
            val s = w.substring(0, i); val next = w.getOrNull(i)
            root(s)?.let { if (from(w, i, s, it, false)) return true }
            if (next == null) continue
            if (next in VOWELS) {
                val hard = when (s.last()) { 'b' -> 'p'; 'c' -> 'ç'; 'd' -> 't'; 'ğ' -> 'k'; 'g' -> 'k'; else -> null }
                if (hard != null) root(s.dropLast(1) + hard)?.let { if (from(w, i, s, (if ('v' in it) "i" else "") + (if ('w' in it) "f" else "") + (if ('t' in it) "t" else ""), true)) return true }
                if (s.length > 2 && s.last() !in VOWELS && s[i - 2] !in VOWELS) {
                    val v = s.lastOrNull { it in VOWELS }; if (v != null) for (x in "ıiuü") root(s.dropLast(1) + x + s.last())?.let { if (from(w, i, s, (if ('d' in it) "i" else "") + (if ('e' in it) "f" else "") + (if ('t' in it) "t" else ""), true, x)) return true }
                    if (s.last() == s[i - 2]) root(s.dropLast(1))?.let { if ('k' in it && from(w, i, s, "i" + if ('t' in it) "t" else "", true)) return true }
                }
            }
            // başla-ıyor: sondaki a/e düşer
            if (next in "ıiuü" && w.startsWith("yor", i + 1)) for (x in "ae") root(s + x)?.let { if ('f' in it && harmony(vowel(s) ?: x, next) && walk(w, i + 4, PERSON2, 'o', 0)) return true }
        }
        return false
    }
    private fun root(s: String) = roots[s]
    private fun vowel(s: String) = s.lastOrNull { it in VOWELS }

    private fun from(w: String, i: Int, s: String, f: String, soft: Boolean, lost: Char? = null): Boolean {
        var v = lost ?: vowel(s) ?: return false; if ('t' in f) v = when (v) { 'a', 'â' -> 'e'; 'ı' -> 'i'; 'o' -> 'ö'; 'u' -> 'ü'; else -> v }
        // Yumuşayan ya da ünlüsü düşen kök, ünlüyle başlayan ekten önce değişmiş olmalı (sondaki t iki türlü de geçer)
        val open = !soft && w.getOrNull(i)?.let { it in VOWELS } == true
        if (i < w.length && ('i' in f || 'p' in f) && !(open && ('v' in f && s.last() != 't' || 'd' in f || 'k' in f)) && walk(w, i, if ('p' in f && 'i' !in f) POSS3 else NOUN, v, 0)) return true
        if ('z' in f && (w.startsWith("ki", i) || w.startsWith("kü", i)) && (i + 2 == w.length || walk(w, i + 2, KI, w[i + 1], 0))) return true
        return 'f' in f && !(open && ('w' in f || 'e' in f)) && (i == w.length || walk(w, i, VERB, v, 0))
    }

    /** [i] konumundan sonrası [st] durumundan başlayan eklerle bitiyor mu? [v] son ünlü. */
    private fun walk(w: String, i: Int, st: Int, v: Char, depth: Int): Boolean {
        if (i == w.length) return st in ENDS; if (depth > 9) return false
        for (e in TABLE[st]) { var l = v; val n = match(w, i, e.s, v) { l = it }; if (n >= 0 && walk(w, n, e.to, l, depth + 1)) return true }
        return false
    }

    /** Eki [i] konumunda dener, bittiği yeri ya da -1 döndürür. */
    private inline fun match(w: String, i0: Int, s: String, v0: Char, last: (Char) -> Unit): Int {
        var i = i0; var k = 0; var v = v0; val prev = w[i0 - 1]; val pv = prev in VOWELS
        if (s[0] == '(') { val c = s[1]; k = 3; if (pv && s == "(I)yor" && prev in "aeâ") return -1; if (c == 'I' || c == 'A') { if (!pv) { val x = w.getOrNull(i) ?: return -1; if (!fits(c, x, v)) return -1; v = x; i++ } } else if (pv) { if (w.getOrNull(i) != c) return -1; i++ } }
        else if (pv && s[0] in "AI") return -1
        while (k < s.length) {
            val x = w.getOrNull(i) ?: return -1; val c = s[k]; val p = w[i - 1]
            when (c) {
                'A', 'I' -> { if (!fits(c, x, v)) return -1; v = x }
                'D' -> if (x != if (p in HARD) 't' else 'd') return -1
                'C' -> if (x != if (p in HARD) 'ç' else 'c') return -1
                'K' -> { val n = w.getOrNull(i + 1); if (x != if (n != null && n in VOWELS) 'ğ' else 'k') return -1 }
                else -> { if (x != c) return -1; if (c in VOWELS) v = c }
            }
            i++; k++
        }
        last(v); return i
    }
    private fun fits(c: Char, x: Char, v: Char) = if (c == 'A') x == if (v in BACK) 'a' else 'e' else harmony(v, x)
    private fun harmony(v: Char, x: Char) = x == when (v) { 'a', 'ı', 'â' -> 'ı'; 'e', 'i', 'î' -> 'i'; 'o', 'u', 'û' -> 'u'; else -> 'ü' }

    private companion object {
        const val VOWELS = "aeıioöuüâîû"; const val BACK = "aıouâû"; const val HARD = "çfhkpsşt"
        const val NOUN = 0; const val PLUR = 1; const val POSS = 2; const val POSS3 = 3; const val CASE = 4; const val LOC = 5; const val END = 6; const val VERB = 7; const val NEG = 8; const val PERSON1 = 9; const val PERSON2 = 10; const val KI = 11; const val COP = 12; const val ABLE = 13; const val NEGNOUN = 14; const val VERB2 = 15
        val ENDS = setOf(NOUN, PLUR, POSS, POSS3, CASE, LOC, END, VERB, NEG, PERSON1, PERSON2, KI, COP, ABLE, NEGNOUN, VERB2)
        fun l(vararg p: Pair<String, Int>) = p.map { Ek(it.first, it.second) }
        val COPULA = l("(y)DI" to PERSON1, "(y)mIş" to PERSON2, "(y)sA" to PERSON1, "DIr" to COP, "(y)Im" to END, "sIn" to END, "(y)Iz" to END, "sInIz" to END, "(y)ken" to END)
        val CASES = l("(y)I" to CASE, "(y)A" to CASE, "DA" to LOC, "DAn" to CASE, "(n)In" to LOC, "(y)lA" to CASE, "CA" to END) + COPULA
        val POSSES = l("(I)m" to POSS, "(I)n" to POSS, "(s)I" to POSS3, "(I)mIz" to POSS, "(I)nIz" to POSS)
        val DERIVE = l("lI" to NOUN, "sIz" to NOUN, "lIK" to NOUN, "CI" to NOUN)
        val PEOPLE2 = l("(y)Im" to END, "sIn" to END, "(y)Iz" to END, "sInIz" to END, "lAr" to COP, "(y)DI" to PERSON1, "(y)mIş" to PERSON2, "(y)sA" to PERSON1, "DIr" to END, "ken" to END)
        val TENSE = l("DI" to PERSON1, "mIş" to PERSON2, "sA" to PERSON1, "mAlI" to PERSON2, "(y)AcAK" to PERSON2, "mAktA" to PERSON2, "(y)AyIm" to END, "(y)AlIm" to END, "(y)A" to END, "(y)AsIn" to END, "sIn" to END, "(y)In" to END, "(y)InIz" to END, "sInlAr" to END, "(y)An" to NOUN, "DIK" to NEGNOUN, "(y)AcAK" to NEGNOUN, "mA" to NEGNOUN, "mAk" to LOC, "mAktAn" to CASE, "mAklA" to END, "(y)Iş" to NOUN, "(y)Ip" to END, "(y)ArAk" to END, "(y)IncA" to END, "mAdAn" to END, "DIkçA" to END, "(y)AlI" to END, "mAksIzIn" to END, "mAyA" to END, "(y)Abil" to VERB2)
        val TABLE: List<List<Ek>> = listOf(
            /* NOUN */ l("lAr" to PLUR) + POSSES + l("lArI" to POSS3) + CASES + DERIVE,
            /* PLUR */ POSSES.map { Ek(it.s.replace("(s)", ""), it.to) } + CASES,
            /* POSS */ CASES + l("lAr" to END),
            /* POSS3 */ l("nI" to CASE, "nA" to CASE, "nDA" to LOC, "nDAn" to CASE, "nIn" to LOC, "(y)lA" to CASE, "ncA" to END) + COPULA,
            /* CASE */ COPULA,
            /* LOC */ l("ki" to KI) + COPULA,
            /* END */ emptyList(),
            /* VERB */ l("mA" to NEG, "mI" to ABLE, "(I)yor" to PERSON2, "(A)r" to PERSON2, "(I)r" to PERSON2, "(y)AmA" to NEG, "(y)AmI" to ABLE, "(y)IcI" to NOUN, "DIr" to VERB2, "t" to VERB2, "Il" to VERB2, "n" to VERB2, "In" to VERB2, "Iş" to VERB2, "ArAK" to END) + TENSE,
            /* NEG */ l("z" to PERSON2, "m" to END, "yIz" to END) + TENSE,
            /* PERSON1 */ l("m" to END, "n" to END, "k" to END, "nIz" to END, "lAr" to END, "ysA" to PERSON1),
            /* PERSON2 */ PEOPLE2,
            /* KI */ l("ler" to PLUR, "ni" to CASE, "ne" to CASE, "nde" to CASE, "nden" to CASE, "nin" to CASE, "yle" to CASE) + COPULA,
            /* COP */ l("DI" to PERSON1, "mIş" to END, "sA" to END, "DIr" to END, "lAr" to END),
            /* ABLE */ l("yor" to PERSON2),
            /* NEGNOUN */ l("lAr" to PLUR) + POSSES + l("lArI" to POSS3) + CASES,
            /* VERB2 */ l("mA" to NEG, "mI" to ABLE, "(I)yor" to PERSON2, "(I)r" to PERSON2, "(A)r" to PERSON2, "(y)AmA" to NEG, "(y)AmI" to ABLE, "t" to 15, "DIr" to 15, "Il" to 15) + TENSE,
        )
    }
}
