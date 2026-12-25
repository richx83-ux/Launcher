package com.easyhome.launcher.apps

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.easyhome.launcher.policy.FlatScreen

/** Watches the accelerometer while Easy Home is the active screen. */
class FlatScreenWatch(context: Context) : SensorEventListener {
    private val app = context.applicationContext
    private val sensors = app.getSystemService(SensorManager::class.java)
    private val accelerometer = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val handler = Handler(Looper.getMainLooper())
    private var watching = false
    private var flatSince: Long? = null
    private var lastFlat = false

    private val turnOff = Runnable {
        if (!watching || !lastFlat || !FlatScreen.due(flatSince, SystemClock.elapsedRealtime())) return@Runnable
        ScreenOff.turnOff(app)
        flatSince = null
    }

    fun start() {
        if (watching || accelerometer == null || sensors == null) return
        watching = true
        sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        if (!watching) return
        watching = false
        sensors?.unregisterListener(this)
        cancel()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!watching || event == null || event.values.size < 3) return
        val flat = FlatScreen.isFlat(event.values[0], event.values[1], event.values[2])
        lastFlat = flat
        if (!flat) {
            cancel()
            return
        }
        if (flatSince == null) {
            flatSince = SystemClock.elapsedRealtime()
            handler.postDelayed(turnOff, FlatScreen.HOLD_MS)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun cancel() {
        flatSince = null
        lastFlat = false
        handler.removeCallbacks(turnOff)
    }
}
