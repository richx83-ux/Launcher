package com.easyhome.launcher.apps

import android.content.Context
import android.net.wifi.WifiManager
import android.os.SystemClock
import com.easyhome.launcher.policy.WifiEnable

/**
 * Home Wi-Fi toggle. This never opens a settings screen or Wi-Fi panel,
 * and it does not run `cmd wifi` (that call only works as the shell user).
 *
 * The row follows [WifiManager.isWifiEnabled]. Settings.Global wifi_on is
 * ignored because it can read 0 while the phone is already connected.
 *
 * [WifiManager.setWifiEnabled] is what an app process is allowed to call,
 * and only while this app targets [WifiEnable.MAX_TARGET_SDK] or lower.
 */
class WifiControl(context: Context) {
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)

    fun radioOn(): Boolean = wifi?.isWifiEnabled == true

    /**
     * Asks the radio to match [on]. [onFinished] receives [radioOn] after the
     * radio settles, and runs on the worker thread.
     */
    fun applySilently(on: Boolean, onFinished: (radioNow: Boolean) -> Unit) {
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
}
