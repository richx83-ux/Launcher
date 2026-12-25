package com.easyhome.launcher.apps

import android.content.Intent
import android.graphics.drawable.Drawable
import com.easyhome.launcher.policy.RemovalKind

data class AppEntry(
    val packageName: String,
    val label: String,
    val launchIntent: Intent?,
    val removal: RemovalKind,
    val enabled: Boolean,
    val system: Boolean,
    val installed: Boolean,
    val icon: Drawable?,
)

data class OtherPackages(
    val user: List<AppEntry>,
    val system: List<AppEntry>,
)
