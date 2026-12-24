package com.virtus.tombala.poly

typealias Obj = Map<String, Any?>

/** Küçük, bağımlılıksız JSON. Sayılar Int/Long/Double, nesneler Map, diziler List olur. */
object Json {
    fun write(v: Any?): String = StringBuilder().also { put(it, v) }.toString()

    private fun put(b: StringBuilder, v: Any?) {
        when (v) {
            null -> b.append("null")
            is String -> text(b, v)
            is Boolean, is Int, is Long, is Double, is Float -> b.append(v.toString())
            is Map<*, *> -> { b.append('{'); var f = true; for ((k, x) in v) { if (!f) b.append(','); f = false; text(b, k.toString()); b.append(':'); put(b, x) }; b.append('}') }
            is Iterable<*> -> { b.append('['); var f = true; for (x in v) { if (!f) b.append(','); f = false; put(b, x) }; b.append(']') }
            is IntArray -> put(b, v.asList())
            is BooleanArray -> put(b, v.asList())
            else -> text(b, v.toString())
        }
    }

    private fun text(b: StringBuilder, s: String) {
        b.append('"')
        for (c in s) when {
            c == '"' || c == '\\' -> b.append('\\').append(c)
            c == '\n' -> b.append("\\n")
            c < ' ' || c == '\u2028' || c == '\u2029' || c == '<' -> b.append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> b.append(c)
        }
        b.append('"')
    }

    fun parse(s: String): Any? { val p = Parser(s); val v = p.value(0); p.end(); return v }
    @Suppress("UNCHECKED_CAST") fun obj(s: String): Obj = parse(s) as Obj

    private class Parser(val s: String) {
        var i = 0
        fun bad(): Nothing = throw IllegalArgumentException("JSON $i")
        fun ws() { while (i < s.length && s[i] <= ' ') i++ }
        fun end() { ws(); if (i != s.length) bad() }
        fun value(depth: Int): Any? {
            if (depth > 40) bad()
            ws(); if (i >= s.length) bad()
            return when (val c = s[i]) {
                '{' -> { i++; val m = LinkedHashMap<String, Any?>(); ws()
                    if (s.getOrNull(i) == '}') { i++; return m }
                    while (true) { ws(); if (s.getOrNull(i) != '"') bad(); val k = str(); ws(); if (s.getOrNull(i) != ':') bad(); i++; m[k] = value(depth + 1); ws()
                        when (s.getOrNull(i)) { ',' -> i++; '}' -> { i++; return m }; else -> bad() } }
                    @Suppress("UNREACHABLE_CODE") m }
                '[' -> { i++; val l = ArrayList<Any?>(); ws()
                    if (s.getOrNull(i) == ']') { i++; return l }
                    while (true) { l += value(depth + 1); ws(); when (s.getOrNull(i)) { ',' -> i++; ']' -> { i++; return l }; else -> bad() } }
                    @Suppress("UNREACHABLE_CODE") l }
                '"' -> str()
                't' -> word("true", true); 'f' -> word("false", false); 'n' -> word("null", null)
                else -> if (c == '-' || c.isDigit()) num() else bad()
            }
        }
        fun word(w: String, v: Any?): Any? { if (!s.startsWith(w, i)) bad(); i += w.length; return v }
        fun num(): Any { val a = i; i++; while (i < s.length && (s[i].isDigit() || s[i] in ".eE+-")) i++
            val t = s.substring(a, i); return t.toIntOrNull() ?: t.toLongOrNull() ?: t.toDoubleOrNull() ?: bad() }
        fun str(): String { i++; val b = StringBuilder()
            while (true) { val c = s.getOrNull(i++) ?: bad()
                if (c == '"') return b.toString()
                if (c != '\\') { b.append(c); continue }
                when (val e = s.getOrNull(i++) ?: bad()) { 'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> b.append('\r'); 'b' -> b.append('\b'); 'f' -> b.append('\u000c')
                    'u' -> { if (i + 4 > s.length) bad(); b.append((s.substring(i, i + 4).toIntOrNull(16) ?: bad()).toChar()); i += 4 }
                    else -> b.append(e) } }
        }
    }
}

fun Obj.s(k: String): String = this[k] as? String ?: ""
fun Obj.i(k: String, d: Int = 0): Int = (this[k] as? Number)?.toInt() ?: d
fun Obj.n(k: String, d: Long = 0): Long = (this[k] as? Number)?.toLong() ?: d
fun Obj.b(k: String, d: Boolean = false): Boolean = this[k] as? Boolean ?: d
@Suppress("UNCHECKED_CAST") fun Obj.o(k: String): Obj? = this[k] as? Obj
fun Obj.l(k: String): List<Any?> = this[k] as? List<Any?> ?: emptyList()
fun Obj.ints(k: String): List<Int> = l(k).mapNotNull { (it as? Number)?.toInt() }
@Suppress("UNCHECKED_CAST") fun Obj.objs(k: String): List<Obj> = l(k).mapNotNull { it as? Obj }
