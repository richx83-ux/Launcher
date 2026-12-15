package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.easyhome.launcher.policy.WifiLink

/**
 * Reads Wi-Fi and turns the radio off, then on.
 * Android 10 and later often refuse that change for a normal app.
 */
class WifiControl(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val connectivity = app.getSystemService(ConnectivityManager::class.java)

    fun connected(): Boolean {
        return WifiLink.connected(radioOn = wifi?.isWifiEnabled == true, joined = joined())
    }

    @Suppress("DEPRECATION")
    fun setRadio(on: Boolean): Boolean {
        return wifi?.setWifiEnabled(on) == true
    }

    /** Used when the phone will not let this app change Wi-Fi itself. */
    fun settingsPanel(): Intent {
        return if (Build.VERSION.SDK_INT >= 29) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
    }

    private fun joined(): Boolean {
        val cm = connectivity ?: return false
        return cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@any false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }
}
