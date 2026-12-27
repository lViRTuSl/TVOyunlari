package com.virtus.tombala.poly

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.LinkedBlockingQueue
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread
import kotlin.random.Random

private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
/** java.util.Base64 eski Android'de yok. */
fun base64(b: ByteArray): String = buildString {
    for (i in b.indices step 3) {
        val v = (b[i].toInt() and 255 shl 16) or ((b.getOrElse(i + 1) { 0 }.toInt() and 255) shl 8) or (b.getOrElse(i + 2) { 0 }.toInt() and 255)
        append(B64[v shr 18]); append(B64[v shr 12 and 63]); append(if (i + 1 < b.size) B64[v shr 6 and 63] else '='); append(if (i + 2 < b.size) B64[v and 63] else '=')
    }
}
private fun accept(key: String) = base64(MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray()))
fun urlEnc(s: String): String = URLEncoder.encode(s, "UTF-8")

class Request(val path: String, val query: Map<String, String>, val headers: Map<String, String>, val from: InetAddress) {
    fun cookie(k: String) = headers["cookie"]?.split(';')?.map { it.trim() }?.firstOrNull { it.startsWith("$k=") }?.substring(k.length + 1)
}
class Response(val code: Int, val type: String, val body: ByteArray, val headers: List<Pair<String, String>> = emptyList())

private fun line(i: InputStream): String {
    val b = StringBuilder()
    while (true) { val c = i.read(); if (c < 0) throw EOFException(); if (c == '\n'.code) return b.toString().trimEnd('\r'); b.append(c.toChar()); if (b.length > 8192) throw IOException("satır") }
}

/** Açık bir WebSocket. Yazma ayrı iş parçacığındadır: donmuş bir telefon oyunu bekletmez. */
class Ws(private val s: Socket, private val input: InputStream, private val out: OutputStream, private val mask: Boolean) {
    val remote: InetAddress = s.inetAddress
    @Volatile var lastHeard = System.nanoTime() / 1_000_000; private set
    @Volatile var closed = false; private set
    private val queue = LinkedBlockingQueue<Pair<Int, ByteArray>>()

    init { thread(isDaemon = true, name = "ws-yaz") { runCatching { while (!closed) { val (op, b) = queue.take(); if (op < 0) break; frame(op, b) } }; close() } }

    fun send(text: String) = put(1, text.toByteArray())
    fun ping() = put(9, ByteArray(0))
    private fun put(op: Int, b: ByteArray) { if (closed) return; if (queue.size > 300) close() else queue.put(op to b) }
    fun close() { if (closed) return; closed = true; queue.put(-1 to ByteArray(0)); runCatching { s.close() } }
    /** Kuyruktakiler gittikten sonra kapatır. */
    fun finish() { queue.put(-1 to ByteArray(0)) }

    private fun frame(op: Int, b: ByteArray) {
        val h = ByteArrayOutputStream(b.size + 14); h.write(0x80 or op); val m = if (mask) 0x80 else 0
        when { b.size < 126 -> h.write(m or b.size); b.size < 65536 -> { h.write(m or 126); h.write(b.size shr 8); h.write(b.size) }
            else -> { h.write(m or 127); for (k in 7 downTo 0) h.write((b.size.toLong() shr (8 * k)).toInt()) } }
        if (mask) { val k = Random.nextBytes(4); h.write(k); h.write(ByteArray(b.size) { (b[it].toInt() xor k[it and 3].toInt()).toByte() }) } else h.write(b)
        out.write(h.toByteArray()); out.flush()
    }

    private fun byte() = input.read().also { if (it < 0) throw EOFException() }

    /** Bağlantı kapanana kadar okur; metinler [onText]'e gider. */
    fun loop(onText: (String) -> Unit) {
        val msg = ByteArrayOutputStream()
        try {
            while (!closed) {
                val a = byte(); val b = byte(); lastHeard = System.nanoTime() / 1_000_000
                var n = (b and 127).toLong()
                if (n == 126L) n = (byte() shl 8 or byte()).toLong() else if (n == 127L) { n = 0; repeat(8) { n = n shl 8 or byte().toLong() } }
                if (n < 0 || n > 2_000_000 || msg.size() > 2_000_000) break
                val k = if (b and 128 != 0) ByteArray(4) { byte().toByte() } else null
                val d = ByteArray(n.toInt()); var o = 0
                while (o < d.size) { val r = input.read(d, o, d.size - o); if (r < 0) throw EOFException(); o += r }
                if (k != null) for (j in d.indices) d[j] = (d[j].toInt() xor k[j and 3].toInt()).toByte()
                when (a and 15) {
                    0, 1, 2 -> { msg.write(d); if (a and 128 != 0) { val t = msg.toString("UTF-8"); msg.reset(); onText(t) } }
                    8 -> break
                    9 -> put(10, d)
                }
            }
        } catch (_: IOException) { } finally { close() }
    }

    companion object {
        /** [url]: http://adres:port biçiminde; https ise [tls] ile şifreli bağlanır. Bağlanamazsa hata atar. */
        fun connect(url: String, from: InetAddress? = null, timeout: Int = 3000, path: String = "/ws", tls: SSLSocketFactory? = null): Ws {
            val safe = url.startsWith("https:"); val (h, p) = hostPort(url); var s = Socket()
            try {
                if (from != null) s.bind(InetSocketAddress(from, 0))
                s.connect(InetSocketAddress(h, p), timeout); s.tcpNoDelay = true; s.soTimeout = timeout
                if (safe) {
                    val x = (tls ?: SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(s, h, p, true) as SSLSocket; s = x; x.startHandshake()
                    if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(h, x.session)) throw IOException("sertifika")
                }
                val key = base64(Random.nextBytes(16))
                s.getOutputStream().write("GET $path HTTP/1.1\r\nHost: ${if (safe) h else "$h:$p"}\r\nUser-Agent: TVOyunlari\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: $key\r\nSec-WebSocket-Version: 13\r\n\r\n".toByteArray())
                val i = BufferedInputStream(s.getInputStream())
                val a = line(i); if (" 101" !in a) throw IOException("ws ${a.substringAfter(' ', "").substringBefore(' ')}"); while (line(i).isNotEmpty()) Unit
                s.soTimeout = 0
                return Ws(s, i, s.getOutputStream(), true)
            } catch (e: Exception) { runCatching { s.close() }; throw e }
        }
    }
}

fun hostPort(url: String): Pair<String, Int> = (if (url.startsWith("https:")) 443 else 80).let { d -> url.substringAfter("://").substringBefore('/').let { it.substringBefore(':') to (it.substringAfter(':', "").toIntOrNull() ?: d) } }

fun httpGet(url: String, from: InetAddress? = null, timeout: Int = 3000): String {
    val (h, p) = hostPort(url)
    Socket().use { s ->
        if (from != null) s.bind(InetSocketAddress(from, 0))
        s.connect(InetSocketAddress(h, p), timeout); s.soTimeout = timeout
        s.getOutputStream().write("GET /${url.removePrefix("http://").substringAfter('/', "")} HTTP/1.1\r\nHost: $h:$p\r\nConnection: close\r\n\r\n".toByteArray())
        val i = BufferedInputStream(s.getInputStream())
        if (" 200 " !in line(i)) throw IOException("http"); while (line(i).isNotEmpty()) Unit
        return i.readBytes().toString(Charsets.UTF_8)
    }
}

/** Yerel ağdaki telefonlara sayfayı ve WebSocket'i veren küçük sunucu. */
class HttpServer(bind: InetAddress?, first: Int, private val get: (Request) -> Response, private val ws: (Ws, Request) -> Unit) {
    private val server: ServerSocket = open(bind, first)
    val port get() = server.localPort
    @Volatile private var stop = false

    private fun open(bind: InetAddress?, first: Int): ServerSocket {
        // Uygulama yeniden açılınca aynı kapı kullanılsın ki eski adresler çalışsın
        for (p in listOf(first, first, first + 10, first + 20, 0)) {
            val s = ServerSocket(); s.reuseAddress = true
            try { s.bind(InetSocketAddress(bind, p), 50); return s } catch (e: IOException) { s.close(); if (p == 0) throw e; Thread.sleep(150) }
        }
        throw IOException("kapı yok")
    }

    init { thread(isDaemon = true, name = "http") { while (!stop) { val s = try { server.accept() } catch (e: IOException) { if (stop) break; Thread.sleep(200); continue }; thread(isDaemon = true, name = "http-istek") { serve(s) } } } }
    fun close() { stop = true; runCatching { server.close() } }

    private fun serve(s: Socket) {
        try {
            s.tcpNoDelay = true; s.soTimeout = 15_000
            val i = BufferedInputStream(s.getInputStream()); val o = s.getOutputStream()
            while (true) {
                val r = line(i).split(' '); if (r.size < 3) return
                val h = HashMap<String, String>(); while (true) { val l = line(i); if (l.isEmpty()) break; if (h.size > 60) return; h[l.substringBefore(':').trim().lowercase()] = l.substringAfter(':', "").trim() }
                val q = r[1].substringAfter('?', "").split('&').filter { it.isNotEmpty() }.associate { URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('=', ""), "UTF-8") }
                val req = Request(r[1].substringBefore('?'), q, h, s.inetAddress)
                val key = h["sec-websocket-key"]
                if (key != null && h["upgrade"]?.lowercase() == "websocket") {
                    o.write("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ${accept(key)}\r\n\r\n".toByteArray()); o.flush()
                    s.soTimeout = 0; ws(Ws(s, i, o, false), req); return
                }
                val a = if (r[0] == "GET" || r[0] == "HEAD") get(req) else Response(405, "text/plain", ByteArray(0))
                val keep = h["connection"]?.lowercase() != "close"
                val head = StringBuilder("HTTP/1.1 ${a.code} ${if (a.code == 200) "OK" else "Hata"}\r\nContent-Type: ${a.type}\r\nContent-Length: ${a.body.size}\r\nConnection: ${if (keep) "keep-alive" else "close"}\r\n")
                for ((k, v) in a.headers) head.append("$k: $v\r\n")
                o.write(head.append("\r\n").toString().toByteArray()); if (r[0] != "HEAD") o.write(a.body); o.flush()
                if (!keep) return
            }
        } catch (_: Exception) { } finally { runCatching { s.close() } }
    }
}
