package com.easyhome.launcher.apps

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserManager

/**
 * Loaded only on API 26+, where the launcher pin-request APIs exist.
 * WhatsApp calls ShortcutManager.requestPinShortcut, and the system starts
 * our confirm activity with this request.
 */
internal object PinRequestReader {
    fun capture(activity: Activity): ShortcutDraft? {
        if (Build.VERSION.SDK_INT < 26) return null
        val apps = activity.getSystemService(LauncherApps::class.java) ?: return null
        val request = apps.getPinItemRequest(activity.intent) ?: return null
        if (!request.isValid || request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
            return null
        }
        val info = request.shortcutInfo ?: return null
        val label = info.longLabel?.toString()?.takeIf { it.isNotBlank() }
            ?: info.shortLabel?.toString()?.takeIf { it.isNotBlank() }
            ?: info.`package`
        val serial = activity.getSystemService(UserManager::class.java)
            ?.getSerialNumberForUser(info.userHandle)
            ?: -1L
        val icon = apps.getShortcutIconDrawable(info, activity.resources.displayMetrics.densityDpi)
            ?.let { drawableToBitmap(it) }
        return ShortcutDraft(
            label = label,
            packageName = info.`package`,
            shortcutId = info.id,
            userSerial = serial,
            intent = info.intent?.let { Intent(it) },
            icon = icon,
            fromSystem = true,
        )
    }

    fun isUnsupported(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val request = activity.getSystemService(LauncherApps::class.java)
            ?.getPinItemRequest(activity.intent)
            ?: return false
        return request.isValid && request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT
    }

    fun accept(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val apps = activity.getSystemService(LauncherApps::class.java) ?: return false
        val request = apps.getPinItemRequest(activity.intent) ?: return false
        if (!request.isValid) return false
        return try {
            request.accept()
        } catch (e: IllegalStateException) {
            false
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
