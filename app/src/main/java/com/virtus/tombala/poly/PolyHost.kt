package com.virtus.tombala.poly

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.virtus.tombala.R
import java.io.File
import java.util.concurrent.Executors

fun isTv(c: Context): Boolean = (c.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
    c.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

/** Uygulamanın tek [Node]'u: ekran kapansa da oyun bitene kadar yaşar. */
object PolyHost {
    private var node: Node? = null
    /** MultiPoly ekranı önde: bildirim göstermeye gerek yok. */
    @Volatile var visible = false
    private val told = HashMap<String, String>()
    private val worker = Executors.newSingleThreadExecutor()

    fun dev(c: Context): String = c.getSharedPreferences("multipoly", 0).let { p -> p.getString("dev", null) ?: Node.newDev().also { p.edit().putString("dev", it).apply() } }

    @Synchronized fun node(c: Context): Node = node ?: run {
        val app = c.applicationContext; val dev = dev(app)
        Node(File(app.filesDir, "multipoly"), dev, Settings.Global.getString(app.contentResolver, "device_name") ?: Build.MODEL, isTv(app),
            { f -> runCatching { app.assets.open(if (f.startsWith("sohbet.") || f.startsWith("davet.")) "bilgi/$f" else "poly/$f").use { it.readBytes() } }.getOrNull() },
            netOk = { netOk(app) }, onSnap = { t -> if (!visible) worker.execute { runCatching { tell(app, dev, Json.obj(t)) } } }, onGone = { id -> NotificationManagerCompat.from(app).cancel(id.hashCode()) }).also { node = it }
    }

    /** Kuran ekrandan çıktı: online oyun kapanır, evdeki oturum durur. */
    @Synchronized fun offline() { node?.goOnline(null) }
    val busy get() = node?.busy == true
    @Synchronized fun stop() { node?.close(); node = null; told.clear() }

    private fun netOk(c: Context): Boolean {
        val m = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val lan = m.allNetworks.any { n -> m.getNetworkCapabilities(n)?.let { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) } == true }
        if (!lan) return false
        // Yönlendirici cevap vermiyorsa sorun bu telefonun bağlantısındadır, oyunu devralma
        val gw = m.allNetworks.firstNotNullOfOrNull { n -> m.getLinkProperties(n)?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is java.net.Inet4Address && Node.lanAddress() != null }?.gateway } ?: return true
        return runCatching { gw.isReachable(1500) }.getOrDefault(true) || runCatching { java.net.Socket().use { it.connect(java.net.InetSocketAddress(gw, 53), 1000) }; true }.getOrDefault(false)
    }

    /** Ekran arkadayken sırası gelen ya da teklif alan oyuncuya telefon bildirimi. */
    private fun tell(c: Context, dev: String, room: Obj) {
        val me = room.objs("seats").firstOrNull { it.s("dev") == dev } ?: return
        val g = Engine.load(room.o("game") ?: return); val id = me.i("id"); val key = room.s("id"); if (g.over) return
        val offer = g.offers.lastOrNull { it.to == id }
        val (what, text) = when {
            offer != null && told["$key/o"] != "${offer.id}" -> { told["$key/o"] = "${offer.id}"; "o" to "${g.p(offer.from).name} sana teklif verdi" }
            g.auction != null && g.auction!!.by != id && id !in g.auction!!.passed -> "a${g.auction!!.prop}" to "Açık artırma: ${Board.squares[g.auction!!.prop].name}"
            g.waiting() == id -> "t${g.current.id}/${g.log.lastOrNull { it.type == "turn" || it.type == "start" }?.n}/${g.debts.size}" to if (g.debts.isNotEmpty()) "${money(g.debts[0].amt)} ödemen gerekiyor" else "Sıra sende"
            else -> { if (told["$key/k"]?.startsWith("t") == true) { told["$key/k"] = ""; NotificationManagerCompat.from(c).cancel(key.hashCode()) }; return }
        }
        if (what != "o") { if (told["$key/k"] == what) return; told["$key/k"] = what }
        val n = NotificationCompat.Builder(c, channel(c, "hamle", "Sıra ve teklifler", NotificationManager.IMPORTANCE_HIGH)).setSmallIcon(R.drawable.ic_bildirim).setContentTitle(text).setContentText("MultiPoly, ${room.s("name")}")
            .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_ALL).setContentIntent(open(c)).build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED) NotificationManagerCompat.from(c).notify(key.hashCode(), n)
    }

    fun open(c: Context): PendingIntent = PendingIntent.getActivity(c, 1, Intent(c, PolyActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun channel(c: Context, id: String, name: String, level: Int): String {
        if (Build.VERSION.SDK_INT >= 26) (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(NotificationChannel(id, name, level))
        return id
    }
}

/** Oyun sürerken uygulama arkada da çalışır: televizyonda ya da telefonda Ana ekran tuşu oyunu durdurmaz. */
class PolyService : Service() {
    private var multicast: WifiManager.MulticastLock? = null
    private var wifi: WifiManager.WifiLock? = null
    private val main = Handler(Looper.getMainLooper())
    private var idle = 0

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val stop = PendingIntent.getService(this, 2, Intent(this, PolyService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val n: Notification = NotificationCompat.Builder(this, PolyHost.channel(this, "oyun", "Açık oyun", NotificationManager.IMPORTANCE_LOW)).setSmallIcon(R.drawable.ic_bildirim).setContentTitle("MultiPoly açık")
            .setContentText("Oyun arka planda sürüyor").setOngoing(true).setContentIntent(PolyHost.open(this)).addAction(0, "Kapat", stop).build()
        runCatching { ServiceCompat.startForeground(this, 1, n, if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0) }
        val w = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        multicast = runCatching { w.createMulticastLock("multipoly").apply { setReferenceCounted(false); acquire() } }.getOrNull()
        @Suppress("DEPRECATION") val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF
        wifi = runCatching { w.createWifiLock(mode, "multipoly").apply { setReferenceCounted(false); acquire() } }.getOrNull()
        PolyHost.node(this)
        main.post(object : Runnable { override fun run() {
            // Kimse oynamıyor ve ekran kapalıysa on dakika sonra kendiliğinden durur; oturumlar kayıtlı kalır
            idle = if (PolyHost.visible || PolyHost.busy) 0 else idle + 1
            if (idle >= 20) quit() else main.postDelayed(this, 30_000)
        } })
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int { if (i?.action == STOP) quit(); return START_NOT_STICKY }
    override fun onTaskRemoved(i: Intent?) { if (!PolyHost.busy) quit() }
    private fun quit() { main.removeCallbacksAndMessages(null); PolyHost.stop(); ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE); stopSelf() }
    override fun onDestroy() { main.removeCallbacksAndMessages(null); runCatching { multicast?.release() }; runCatching { wifi?.release() }; super.onDestroy() }

    companion object {
        private const val STOP = "dur"
        fun start(c: Context) { runCatching { ContextCompat.startForegroundService(c, Intent(c, PolyService::class.java)) } }
    }
}
