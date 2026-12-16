package com.easyhome.launcher.apps

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.SystemClock
import com.easyhome.launcher.policy.WifiEnable
import com.easyhome.launcher.policy.WifiLink

/**
 * Home Wi-Fi control. This never opens a settings screen or Wi-Fi panel,
 * and it does not run `cmd wifi` (that call only works as the shell user).
 *
 * While the radio is on, the home controls are status only. The only action
 * is turning Wi-Fi on with [WifiManager.setWifiEnabled] when it is off.
 * Settings.Global wifi_on is ignored because it can read 0 while the phone
 * is connected.
 *
 * [WifiManager.setWifiEnabled] is what an app process is allowed to call,
 * and only while this app targets [WifiEnable.MAX_TARGET_SDK] or lower.
 */
class WifiControl(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val connectivity = app.getSystemService(ConnectivityManager::class.java)

    fun radioOn(): Boolean = wifi?.isWifiEnabled == true

    /** Radio on and joined to a Wi-Fi network. */
    fun working(): Boolean = WifiLink.greenSymbol(radioOn(), joined())

    /**
     * Asks the radio to match [on]. [onFinished] receives [radioOn] after the
     * radio settles, and runs on the worker thread.
     */
    fun applySilently(on: Boolean, onFinished: (radioNow: Boolean) -> Unit) {
        if (!on) {
            onFinished(radioOn())
            return
        }
        Thread {
            var radioNow = radioOn()
            try {
                @Suppress("DEPRECATION")
                wifi?.setWifiEnabled(on)
                val deadline = SystemClock.elapsedRealtime() + WifiEnable.SETTLE_MS
                while (radioNow != on && SystemClock.elapsedRealtime() < deadline) {
                    Thread.sleep(WifiEnable.POLL_MS)
                    radioNow = radioOn()
                }
            } catch (e: SecurityException) {
                radioNow = radioOn()
            } finally {
                onFinished(radioNow)
            }
        }.start()
    }

    private fun joined(): Boolean {
        val cm = connectivity ?: return false
        return cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@any false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }
}
