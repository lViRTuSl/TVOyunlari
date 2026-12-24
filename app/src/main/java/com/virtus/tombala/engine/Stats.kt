package com.virtus.tombala.engine

import java.util.Locale

/** Bir kişinin bütün oyunlardaki toplamı. Kişi ismine göre tanınır (büyük/küçük harf fark etmez). */
data class Stat(
    val name: String, val games: Int = 0,
    val first: Int = 0, val second: Int = 0, val third: Int = 0,
    val cinko1: Int = 0, val cinko2: Int = 0,
)

object Stats {
    private val tr = Locale("tr", "TR")
    private fun key(s: String) = s.trim().lowercase(tr)

    /** Biten oyunu ekler. Yarım kalan oyun sayılmaz. */
    fun add(old: List<Stat>, names: List<String>, g: Game): List<Stat> {
        if (!g.finished) return old
        val m = LinkedHashMap<String, Stat>(); for (s in old) m[key(s.name)] = s
        for (n in names.distinctBy { key(it) }) { val s = m[key(n)] ?: Stat(n); m[key(n)] = s.copy(name = n, games = s.games + 1) }
        for (a in g.awards) for (w in a.winners) {
            val k = key(names[w]); val s = m.getValue(k)
            m[k] = when (a.goal) {
                Goal.CINKO1 -> s.copy(cinko1 = s.cinko1 + 1)
                Goal.CINKO2 -> s.copy(cinko2 = s.cinko2 + 1)
                Goal.FULL -> when (a.place) { 1 -> s.copy(first = s.first + 1); 2 -> s.copy(second = s.second + 1); else -> s.copy(third = s.third + 1) }
            }
        }
        return m.values.toList()
    }

    /** En çok kazanan en üstte: önce birincilik, sonra ikincilik, üçüncülük, çinko; eşitse az oynayan önde. */
    fun ranked(list: List<Stat>): List<Stat> = list.sortedWith(
        compareByDescending<Stat> { it.first }.thenByDescending { it.second }.thenByDescending { it.third }
            .thenByDescending { it.cinko1 + it.cinko2 }.thenBy { it.games }.thenBy { it.name },
    )
}
