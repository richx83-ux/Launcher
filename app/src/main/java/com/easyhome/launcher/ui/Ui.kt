package com.easyhome.launcher.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.easyhome.launcher.R
import com.easyhome.launcher.apps.AdminSession

fun Activity.launchExternal(intent: Intent?) {
    if (intent == null) return
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        showNotice(getString(R.string.launch_failed))
    } catch (e: SecurityException) {
        showNotice(getString(R.string.launch_failed))
    }
}

fun Activity.requireAdmin(): Boolean {
    if (AdminSession.unlocked) return true
    finish()
    return false
}

fun Activity.showNotice(message: String) {
    if (isFinishing) return
    AlertDialog.Builder(this)
        .setMessage(message)
        .setPositiveButton(R.string.close, null)
        .show()
}
