package com.zyxproxy.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.File

class VpnService : VpnService() {
    private var tunInterface: ParcelFileDescriptor? = null
    private var tun2socksProcess: Process? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val proxyUrl = intent?.getStringExtra("PROXY") ?: return START_NOT_STICKY
        startForeground(1, buildNotification())
        startTunnel(proxyUrl)
        return START_STICKY
    }

    private fun startTunnel(proxyUrl: String) {
        val clean = proxyUrl.removePrefix("http://").removePrefix("https://")
        val at = clean.indexOf('@')
        if (at < 0) { stopSelf(); return }
        val creds = clean.substring(0, at)
        val hostPort = clean.substring(at + 1)
        val credParts = creds.split(":", limit = 2)
        val hostParts = hostPort.split(":", limit = 2)
        if (credParts.size < 2 || hostParts.size < 2) { stopSelf(); return }
        val user = credParts[0]; val pass = credParts[1]
        val host = hostParts[0]; val port = hostParts[1]

        val builder = Builder()
            .setSession("ZYX PROXY")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .setBlocking(true)
        if (Build.VERSION.SDK_INT >= 29) builder.setMetered(false)
        tunInterface = builder.establish()
        if (tunInterface == null) { stopSelf(); return }

        val binary = File(applicationInfo.nativeLibraryDir, "libtun2socks.so")
        if (!binary.exists()) { stopSelf(); return }

        val cmd = listOf(
            binary.absolutePath,
            "-device", "fd://${tunInterface!!.fd}",
            "-proxy", "http://$user:$pass@$host:$port",
            "-loglevel", "info"
        )
        tun2socksProcess = ProcessBuilder(cmd).redirectErrorStream(true).start()
    }

    override fun onDestroy() {
        tun2socksProcess?.destroy()
        tunInterface?.close()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val chId = "vpn_ch"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(chId, "VPN", NotificationManager.IMPORTANCE_LOW))
        }
        return Notification.Builder(this, chId)
            .setContentTitle("ZYX PROXY Aktif")
            .setContentText("VPN terhubung")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .build()
    }
}
