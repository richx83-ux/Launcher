package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent

/** Same action as the phone Home button. */
object NavActions {
    fun goHome(context: Context) {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(home)
    }
}
