package com.easyhome.launcher.apps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.easyhome.launcher.policy.HomeWifi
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

    fun joined(): Boolean = joinedNetwork()

    /** SSID the phone is joined to, or null when the name is hidden or there is none. */
    fun connectedSsid(): String? {
        connectedFromCapabilities()?.let { return it }
        @Suppress("DEPRECATION")
        return HomeWifi.normalize(wifi?.connectionInfo?.ssid)
    }

    /**
     * Names from the last scan the system already has.
     * Null when that list cannot be read, so the caller does not treat a blank
     * result as "home is out of range". This does not start a scan.
     */
    fun scanSsids(): Set<String>? {
        if (!scanReadable()) return null
        val manager = wifi ?: return null
        return try {
            @Suppress("DEPRECATION")
            manager.scanResults.orEmpty().mapNotNull { HomeWifi.normalize(it.SSID) }.toSet()
        } catch (_: SecurityException) {
            null
        }
    }

    /** True when this phone can use a mobile network. A Wi-Fi-only device is false. */
    fun hasMobileRadio(): Boolean =
        app.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    /**
     * The mobile-data switch. [TelephonyManager.isDataEnabled] is used when the
     * system allows it. Otherwise the global mobile_data setting is read.
     * This never writes the setting and never opens a panel.
     */
    fun mobileDataOn(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val telephony = app.getSystemService(TelephonyManager::class.java)
            if (telephony != null) {
                try {
                    return telephony.isDataEnabled
                } catch (_: SecurityException) {
                    // READ_PHONE_STATE is not required for the settings fallback.
                }
            }
        }
        return Settings.Global.getInt(app.contentResolver, MOBILE_DATA_SETTING, 1) == 1
    }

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

    private fun joinedNetwork(): Boolean {
        val cm = connectivity ?: return false
        return cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@any false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }

    private fun connectedFromCapabilities(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val cm = connectivity ?: return null
        for (network in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue
            val info = caps.transportInfo as? WifiInfo ?: continue
            HomeWifi.normalize(info.ssid)?.let { return it }
        }
        return null
    }

    companion object {
        /** Settings.Global key. The SDK hides the named constant. */
        const val MOBILE_DATA_SETTING = "mobile_data"
    }

    private fun scanReadable(): Boolean {
        val fine = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED) return false
        val location = app.getSystemService(LocationManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            location.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            location.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                location.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }
}
