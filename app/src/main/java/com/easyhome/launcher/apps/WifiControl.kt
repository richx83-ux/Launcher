package com.easyhome.launcher.apps

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.easyhome.launcher.policy.WifiEnable
import java.util.concurrent.TimeUnit

/**
 * Home Wi-Fi toggle.
 *
 * When [Manifest.permission.WRITE_SECURE_SETTINGS] is granted, a press writes
 * [Settings.Global.WIFI_ON] and runs `cmd wifi set-wifi-enabled` for the
 * wanted state. [WifiManager.setWifiEnabled] is not used on that path,
 * because on a Pixel that call opens the Wi-Fi panel by itself. If the radio
 * does not match after the wait, the caller opens [settingsPanel].
 *
 * Without the grant, the caller opens the system Wi-Fi panel so the person
 * can flip the radio there.
 */
class WifiControl(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)

    fun radioOn(): Boolean = wifi?.isWifiEnabled == true

    fun hasSecureGrant(): Boolean = canWriteSecureSettings()

    /**
     * Sets the radio to [on] with no screen. [onFinished] receives the radio
     * state after [WifiEnable.SETTLE_MS] and runs on the worker thread.
     */
    fun applySilently(on: Boolean, onFinished: (radioNow: Boolean) -> Unit) {
        Thread {
            var radioNow = radioOn()
            try {
                writeWifi(WifiEnable.setting(on))
                runWifiCommand(WifiEnable.command(on))
                Thread.sleep(WifiEnable.SETTLE_MS)
                radioNow = radioOn()
            } finally {
                onFinished(radioNow)
            }
        }.start()
    }

    /** System Wi-Fi panel, or the Wi-Fi settings screen on older phones. */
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

    private fun writeWifi(value: Int): Boolean {
        return try {
            Settings.Global.putInt(app.contentResolver, Settings.Global.WIFI_ON, value)
        } catch (e: SecurityException) {
            false
        }
    }

    /** Shell helper. It does not open a settings panel. */
    private fun runWifiCommand(state: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(
                arrayOf("cmd", "wifi", "set-wifi-enabled", state),
            )
            val finished = process.waitFor(2, TimeUnit.SECONDS)
            if (!finished) process.destroy()
            finished && process.exitValue() == 0
        } catch (e: Exception) {
            false
        }
    }

}
