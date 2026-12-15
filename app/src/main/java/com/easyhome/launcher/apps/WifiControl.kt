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
import java.util.concurrent.TimeUnit

/**
 * Turns Wi-Fi on with no screen when the phone allows it.
 *
 * When [Manifest.permission.WRITE_SECURE_SETTINGS] is granted, this does not
 * call [WifiManager.setWifiEnabled]. On a Pixel that call opens the Wi-Fi
 * panel by itself. The press writes [Settings.Global.WIFI_ON] and runs
 * `cmd wifi set-wifi-enabled enabled`. The system panel is not used.
 *
 * Without that grant, [WifiManager.setWifiEnabled] is tried, and the panel
 * is only a last resort.
 */
class WifiControl(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val connectivity = app.getSystemService(ConnectivityManager::class.java)

    fun connected(): Boolean {
        return WifiLink.connected(radioOn = wifi?.isWifiEnabled == true, joined = joined())
    }

    fun enableSilently(): WifiEnable.Result {
        val wrote = writeWifiOn()
        val secureAllowed = wrote || canWriteSecureSettings()
        if (secureAllowed) {
            // setWifiEnabled opens the Pixel Wi-Fi panel, so it is not called.
            Thread { runWifiCommand() }.start()
            return WifiEnable.result(secureAllowed = true, radioAccepted = false)
        }
        return WifiEnable.result(secureAllowed = false, radioAccepted = setRadio(true))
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

    /** Shell helper. It does not open a settings panel. */
    private fun runWifiCommand(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(
                arrayOf("cmd", "wifi", "set-wifi-enabled", "enabled"),
            )
            val finished = process.waitFor(2, TimeUnit.SECONDS)
            if (!finished) process.destroy()
            finished && process.exitValue() == 0
        } catch (e: Exception) {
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
