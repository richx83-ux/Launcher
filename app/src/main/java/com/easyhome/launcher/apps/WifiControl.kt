package com.easyhome.launcher.apps

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.easyhome.launcher.policy.WifiEnable
import com.easyhome.launcher.policy.WifiLink

/**
 * Turns Wi-Fi on with no screen when the phone allows it.
 * [WifiManager.setWifiEnabled] is tried first. On Android 10 and later that
 * call usually returns false unless the app is privileged. If
 * [Manifest.permission.WRITE_SECURE_SETTINGS] is granted, the global Wi-Fi
 * setting is written instead. The system panel is only for when both fail.
 */
class WifiControl(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val connectivity = app.getSystemService(ConnectivityManager::class.java)

    fun connected(): Boolean {
        return WifiLink.connected(radioOn = wifi?.isWifiEnabled == true, joined = joined())
    }

    fun enableSilently(): WifiEnable.Result {
        val radioAccepted = setRadio(true)
        val secureAllowed = canWriteSecureSettings()
        val secureAccepted = !radioAccepted && secureAllowed && writeWifiOn()
        return WifiEnable.result(radioAccepted, secureAllowed, secureAccepted)
    }

    @Suppress("DEPRECATION")
    fun setRadio(on: Boolean): Boolean {
        return wifi?.setWifiEnabled(on) == true
    }

    /** Used only when this app cannot turn Wi-Fi on itself. */
    fun settingsPanel(): Intent {
        return if (Build.VERSION.SDK_INT >= 29) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
    }

    private fun canWriteSecureSettings(): Boolean {
        return app.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun writeWifiOn(): Boolean {
        return try {
            Settings.Global.putInt(app.contentResolver, Settings.Global.WIFI_ON, 1)
        } catch (e: SecurityException) {
            false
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
