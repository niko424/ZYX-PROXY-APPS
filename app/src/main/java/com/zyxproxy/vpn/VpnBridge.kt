package com.zyxproxy.vpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.webkit.JavascriptInterface
import androidx.appcompat.app.AppCompatActivity

class VpnBridge(private val activity: AppCompatActivity) {
    private var pendingProxy: String? = null

    @JavascriptInterface
    fun startVpn(proxyUrl: String) {
        val intent = VpnService.prepare(activity)
        if (intent != null) {
            pendingProxy = proxyUrl
            activity.startActivityForResult(intent, REQUEST_VPN)
        } else {
            startService(proxyUrl)
        }
    }

    @JavascriptInterface
    fun stopVpn() {
        val i = Intent(activity, VpnService::class.java)
        activity.stopService(i)
    }

    fun onActivityResult(requestCode: Int, resultCode: Int): Boolean {
        if (requestCode == REQUEST_VPN && resultCode == Activity.RESULT_OK) {
            pendingProxy?.let { startService(it) }
            pendingProxy = null
            return true
        }
        return false
    }

    fun startService(proxyUrl: String) {
        val i = Intent(activity, VpnService::class.java).apply {
            putExtra("PROXY", proxyUrl)
        }
        activity.startService(i)
    }

    companion object { const val REQUEST_VPN = 1001 }
}
