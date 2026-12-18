package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import com.easyhome.launcher.policy.LauncherPolicy
import com.easyhome.launcher.policy.PinnedShortcutKeys
import java.io.File
import java.net.URISyntaxException

/**
 * Shortcuts accepted from another app, kept across launches.
 * Icons are files. The home page only shows a shortcut when its key is in the pin list.
 */
class PinnedShortcutStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun keys(): List<String> {
        return prefs.getString(INDEX, "").orEmpty().lines().filter { PinnedShortcutKeys.isShortcut(it) }
    }

    fun save(draft: ShortcutDraft): String {
        val key = draft.key()
        prefs.edit()
            .putString(itemName(key), pack(draft))
            .putString(INDEX, (keys().filterNot { it == key } + key).joinToString("\n"))
            .apply()
        draft.icon?.let { bitmap ->
            val file = iconFile(key)
            file.parentFile?.mkdirs()
            file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        }
        return key
    }

    fun delete(key: String) {
        prefs.edit()
            .remove(itemName(key))
            .putString(INDEX, keys().filterNot { it == key }.joinToString("\n"))
            .apply()
        iconFile(key).delete()
    }

    fun toHomeIcon(key: String, hidden: Set<String>): HomeIcon? {
        val draft = read(key) ?: return null
        val pkg = draft.packageName
        if (pkg != null && !LauncherPolicy.isListed(pkg, hidden)) return null
        val intent = draft.intent?.let { Intent(it) }
            ?: Intent(Intent.ACTION_MAIN).apply { setPackage(pkg) }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val icon = iconFile(key).takeIf { it.exists() }?.let { file ->
            BitmapFactory.decodeFile(file.absolutePath)?.let { BitmapDrawable(appContext.resources, it) }
        }
        return HomeIcon(key, draft.label, intent, pkg, icon)
    }

    /**
     * Opens a pinned ShortcutManager shortcut. Returns false when this record
     * only has a normal intent, so the caller can start that instead.
     */
    fun launchShortcut(key: String): Boolean {
        val draft = read(key) ?: return false
        val pkg = draft.packageName
        val shortcutId = draft.shortcutId
        if (pkg.isNullOrBlank() || shortcutId.isNullOrBlank()) return false
        if (android.os.Build.VERSION.SDK_INT < 25) return false
        return ShortcutStarter.start(appContext, pkg, shortcutId, draft.userSerial)
    }

    private fun read(key: String): ShortcutDraft? {
        val packed = prefs.getString(itemName(key), null) ?: return null
        return unpack(key, packed)
    }

    private fun iconFile(key: String): File {
        val safe = key.replace(Regex("[^A-Za-z0-9._%-]"), "_")
        return File(appContext.filesDir, "shortcut-icons/$safe.png")
    }

    private fun pack(draft: ShortcutDraft): String {
        return listOf(
            encode(draft.label),
            encode(draft.packageName.orEmpty()),
            encode(draft.shortcutId.orEmpty()),
            draft.userSerial.toString(),
            encode(draft.intent?.toUri(Intent.URI_INTENT_SCHEME).orEmpty()),
        ).joinToString("\n")
    }

    private fun unpack(key: String, packed: String): ShortcutDraft? {
        val lines = packed.split('\n')
        if (lines.size < 5) return null
        val intentUri = decode(lines[4])
        val intent = if (intentUri.isBlank()) {
            null
        } else {
            try {
                Intent.parseUri(intentUri, Intent.URI_INTENT_SCHEME)
            } catch (e: URISyntaxException) {
                null
            }
        }
        val label = decode(lines[0]).ifBlank { return null }
        return ShortcutDraft(
            label = label,
            packageName = decode(lines[1]).ifBlank { null },
            shortcutId = decode(lines[2]).ifBlank { null },
            userSerial = lines[3].toLongOrNull() ?: -1L,
            intent = intent,
            icon = null,
            fromSystem = false,
            storedKey = key,
        )
    }

    private fun itemName(key: String) = "item:$key"

    private companion object {
        const val PREFS = "pinned_shortcuts"
        const val INDEX = "index"

        fun encode(value: String): String = Uri.encode(value)
        fun decode(value: String): String = Uri.decode(value)
    }
}

data class ShortcutDraft(
    val label: String,
    val packageName: String?,
    val shortcutId: String?,
    val userSerial: Long,
    val intent: Intent?,
    val icon: Bitmap?,
    val fromSystem: Boolean,
    val storedKey: String? = null,
) {
    fun key(): String {
        storedKey?.let { return it }
        val pkg = packageName
        val id = shortcutId
        if (!pkg.isNullOrBlank() && !id.isNullOrBlank()) return PinnedShortcutKeys.key(pkg, id)
        val uri = intent?.toUri(Intent.URI_INTENT_SCHEME).orEmpty()
        return PinnedShortcutKeys.legacyKey(label, uri)
    }
}
