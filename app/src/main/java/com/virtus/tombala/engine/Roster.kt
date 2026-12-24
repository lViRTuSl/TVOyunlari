package com.virtus.tombala.engine

import kotlin.random.Random

const val MAX_PLAYERS = 20
const val MAX_NAME = 14

/** [name] boşsa sıradaki adı ("Oyuncu 3") kullanılır. [color] kadroda tektir. */
data class Player(val id: Int, val name: String, val color: Int, val card: Card)

/** Oyun öncesi kadro. Oyun başlayınca [locked] olur ve hiçbir değişiklik kabul etmez. */
data class Roster(val mode: Mode, val players: List<Player> = emptyList(), val locked: Boolean = false) {
    val canAdd get() = !locked && players.size < MAX_PLAYERS
    val canStart get() = !locked && players.size >= 2

    fun label(index: Int): String = players[index].name.ifBlank { "Oyuncu ${index + 1}" }

    fun add(random: Random): Roster {
        if (!canAdd) return this
        val color = (0 until MAX_PLAYERS).first { c -> players.none { it.color == c } }
        val card = CardFactory.create(mode, 1, random, players.map { it.card }).single()
        return copy(players = players + Player((players.maxOfOrNull { it.id } ?: 0) + 1, "", color, card))
    }

    fun rename(id: Int, name: String): Roster =
        if (locked) this else copy(players = players.map { if (it.id == id) it.copy(name = name.trim().take(MAX_NAME)) else it })

    fun remove(id: Int): Roster = if (locked) this else copy(players = players.filter { it.id != id })

    fun clear(): Roster = if (locked) this else copy(players = emptyList())

    fun lock(): Roster = copy(locked = true)

    /** Yeni el: aynı kişiler ve renkler, yeni kartlar. */
    fun redeal(random: Random, mode: Mode = this.mode): Roster {
        val cards = CardFactory.create(mode, players.size, random)
        return copy(mode = mode, players = players.mapIndexed { i, p -> p.copy(card = cards[i]) }, locked = false)
    }
}
