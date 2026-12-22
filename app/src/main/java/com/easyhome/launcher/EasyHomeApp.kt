package com.easyhome.launcher

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.easyhome.launcher.apps.FlatScreenWatch
import com.easyhome.launcher.apps.ScreenReturn
import com.easyhome.launcher.policy.ScreenWake

/**
 * Brings Easy Home forward when the screen turns on with no lock showing.
 * A locked screen, including the Pixel lock, is left alone.
 */
class EasyHomeApp : Application() {
    private val handler = Handler(Looper.getMainLooper())
    private var watching = false
    private var followUps = 0
    private var startedScreens = 0
    private val flatWatch by lazy { FlatScreenWatch(this) }
    private val stopFlatWatch = Runnable {
        if (startedScreens == 0) flatWatch.stop()
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> handler.removeCallbacks(again)
                Intent.ACTION_SCREEN_ON -> onScreenOn()
            }
        }
    }

    private val again = Runnable { followUp() }

    private fun followUp() {
        if (locked()) {
            followUps = 0
            return
        }
        ScreenReturn.comeForward(this)
        ScreenReturn.closeOthers(this)
        followUps -= 1
        if (followUps > 0) handler.postDelayed(again, FOLLOW_UP_MS)
    }

    override fun onCreate() {
        super.onCreate()
        if (watching) return
        ContextCompat.registerReceiver(
            this,
            screen,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        watching = true
        registerActivityLifecycleCallbacks(screens)
    }

    private val screens = object : ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            startedScreens += 1
            handler.removeCallbacks(stopFlatWatch)
            flatWatch.start()
        }

        override fun onActivityStopped(activity: Activity) {
            startedScreens = (startedScreens - 1).coerceAtLeast(0)
            if (startedScreens == 0) handler.postDelayed(stopFlatWatch, LEAVE_GRACE_MS)
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private fun onScreenOn() {
        if (!ScreenWake.returnHome(locked())) return
        handler.removeCallbacks(again)
        ScreenReturn.comeForward(this)
        ScreenReturn.closeOthers(this)
        followUps = FOLLOW_UPS
        handler.postDelayed(again, FOLLOW_UP_MS)
    }

    private fun locked(): Boolean {
        val km = getSystemService(KeyguardManager::class.java) ?: return true
        return km.isKeyguardLocked
    }

    companion object {
        private const val FOLLOW_UP_MS = 400L
        private const val FOLLOW_UPS = 2
        private const val LEAVE_GRACE_MS = 400L
    }
}
