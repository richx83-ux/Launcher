package com.easyhome.launcher.apps

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.AlarmClock
import android.provider.MediaStore
import com.easyhome.launcher.R
import com.easyhome.launcher.policy.HomePins
import com.easyhome.launcher.policy.LauncherPolicy

data class HomeTile(
    val id: String,
    val labelRes: Int,
    val intent: Intent?,
    val packageName: String?,
)

data class HomeIcon(
    val key: String,
    val label: String,
    val intent: Intent,
    val packageName: String?,
    val icon: Drawable? = null,
)

/**
 * Home rows for Phone, Contacts, WhatsApp, Camera, and Photos, plus WhatsApp
 * shortcuts that are included only when PackageManager can resolve them.
 */
class HomeCatalog(private val pm: PackageManager) {

    /**
     * Built-in home icons that actually open on this phone, in display order.
     * Hidden packages are left out. The list stops at [HomePins.MAX_HOME_ICONS].
     */
    fun defaultKeys(hidden: Set<String>): List<String> {
        val keys = mutableListOf<String>()
        fun add(id: String, source: Intent?) {
            if (availableId(id, source, hidden) != null) keys += id
        }
        add("phone", phoneIntent())
        add("contacts", easyHomeContactsIntent())
        add("whatsapp", whatsAppLaunch())
        whatsAppShortcuts(hidden).forEach { keys += it.id }
        add("camera", cameraIntent())
        add("gallery", galleryIntent())
        add("messages", messagesIntent())
        add("calendar", calendarIntent())
        add("clock", clockIntent())
        return keys.distinct().take(HomePins.MAX_HOME_ICONS)
    }

    fun resolve(key: String, hidden: Set<String>, labelOf: (Int) -> String): HomeIcon? {
        if (key.startsWith(PKG_PREFIX)) {
            val pkg = key.removePrefix(PKG_PREFIX)
            if (!LauncherPolicy.isListed(pkg, hidden)) return null
            val launch = pm.getLaunchIntentForPackage(pkg)?.let { pm.prepareLaunch(it) } ?: return null
            val info = pm.application(pkg) ?: return null
            val label = try {
                info.loadLabel(pm).toString().ifBlank { pkg }
            } catch (e: RuntimeException) {
                pkg
            }
            return HomeIcon(key, label, launch, pkg)
        }
        if (key == "contacts") return contactsIcon(hidden, labelOf)
        val source = sourceFor(key) ?: return null
        val raw = source.second ?: return null
        val launch = pm.prepareLaunch(raw) ?: return null
        val pkg = launch.component?.packageName ?: launch.`package`
        if (pkg != null && !LauncherPolicy.isListed(pkg, hidden)) return null
        return HomeIcon(key, labelOf(source.first), launch, pkg)
    }

    /** Core tiles share a key with the app that opens them, so they are not pinned twice. */
    fun pinKeyForPackage(pkg: String): String {
        for (id in CORE_IDS) {
            // Everyday Contacts is Easy Home's own screen, not the phone contacts app.
            if (id == "contacts") continue
            val source = sourceFor(id) ?: continue
            val launch = source.second?.let { pm.prepareLaunch(it) } ?: continue
            if (launch.component?.packageName == pkg) return id
        }
        return PKG_PREFIX + pkg
    }

    fun tiles(hidden: Set<String>): List<HomeTile> {
        return listOfNotNull(
            tile("phone", R.string.tile_phone, phoneIntent(), hidden),
            tile("contacts", R.string.tile_contacts, easyHomeContactsIntent(), hidden),
            tile("whatsapp", R.string.tile_whatsapp, whatsAppLaunch(), hidden),
            tile("camera", R.string.tile_camera, cameraIntent(), hidden),
            tile("gallery", R.string.tile_gallery, galleryIntent(), hidden),
        )
    }

    fun whatsAppPackage(): String? {
        return listOf(WHATSAPP, WHATSAPP_BUSINESS).firstOrNull { pkg ->
            pm.application(pkg) != null || pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    fun whatsAppShortcuts(hidden: Set<String>): List<HomeTile> {
        val pkg = whatsAppPackage() ?: return emptyList()
        if (!LauncherPolicy.isListed(pkg, hidden)) return emptyList()
        val camera = cameraCandidates(pkg).firstNotNullOfOrNull { pm.prepareLaunch(it) }
        val status = statusCandidates(pkg)
            .firstNotNullOfOrNull { pm.prepareLaunch(it) }
            ?.takeUnless { candidate ->
                val cameraComponent = camera?.component
                cameraComponent != null && candidate.component == cameraComponent
            }
        return LauncherPolicy.whatsAppShortcutIds(
            camera = camera != null,
            status = status != null,
        ).mapNotNull { id ->
            val intent = when (id) {
                LauncherPolicy.SHORTCUT_CAMERA -> camera
                LauncherPolicy.SHORTCUT_STATUS -> status
                else -> null
            } ?: return@mapNotNull null
            HomeTile(
                id = id,
                labelRes = shortcutLabel(id),
                intent = intent,
                packageName = intent.component?.packageName ?: pkg,
            )
        }
    }

    private fun tile(id: String, labelRes: Int, source: Intent?, hidden: Set<String>): HomeTile? {
        val launch = source?.let { pm.prepareLaunch(it) }
        val pkg = launch?.component?.packageName
        if (pkg != null && !LauncherPolicy.isListed(pkg, hidden)) return null
        return HomeTile(id = id, labelRes = labelRes, intent = launch, packageName = pkg)
    }

    private fun phoneIntent(): Intent {
        val dial = Intent(Intent.ACTION_DIAL)
        if (pm.resolve(dial) != null) return dial
        return knownLaunch(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
        ) ?: dial
    }

    /** Everyday Contacts opens Easy Home, not the phone contacts app. */
    private fun easyHomeContactsIntent(): Intent {
        return Intent().setClassName(EASY_HOME, CONTACTS_ACTIVITY)
    }

    private fun contactsIcon(hidden: Set<String>, labelOf: (Int) -> String): HomeIcon? {
        val launch = pm.prepareLaunch(easyHomeContactsIntent()) ?: return null
        val pkg = launch.component?.packageName
        if (pkg != null && !LauncherPolicy.isListed(pkg, hidden)) return null
        return HomeIcon(
            key = "contacts",
            label = labelOf(R.string.tile_contacts),
            intent = launch,
            packageName = null,
            icon = systemContactsIcon(),
        )
    }

    private fun systemContactsIcon(): Drawable? {
        val packages = listOf(
            "com.samsung.android.contacts",
            "com.google.android.contacts",
            "com.android.contacts",
        )
        for (pkg in packages) {
            val info = pm.application(pkg) ?: continue
            try {
                return info.loadIcon(pm)
            } catch (_: RuntimeException) {
                // Try the next contacts app.
            }
        }
        return null
    }

    private fun cameraIntent(): Intent {
        val still = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        if (pm.resolve(still) != null) return still
        return knownLaunch(
            "com.google.android.GoogleCamera",
            "com.android.camera2",
            "com.sec.android.app.camera",
            "com.android.camera",
        ) ?: Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    }

    private fun galleryIntent(): Intent {
        val category = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)
        if (pm.resolve(category) != null) return category
        return knownLaunch(
            "com.google.android.apps.photos",
            "com.sec.android.gallery3d",
            "com.android.gallery3d",
        ) ?: Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
    }

    private fun whatsAppLaunch(): Intent? {
        val pkg = whatsAppPackage() ?: return null
        return pm.getLaunchIntentForPackage(pkg)
    }

    private fun messagesIntent(): Intent {
        val category = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
        if (pm.resolve(category) != null) return category
        return knownLaunch(
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.samsung.android.messaging",
        ) ?: category
    }

    private fun calendarIntent(): Intent {
        val category = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
        if (pm.resolve(category) != null) return category
        return knownLaunch(
            "com.google.android.calendar",
            "com.android.calendar",
            "com.samsung.android.calendar",
        ) ?: category
    }

    private fun clockIntent(): Intent {
        val alarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        if (pm.resolve(alarms) != null) return alarms
        return knownLaunch(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage",
        ) ?: alarms
    }

    private fun availableId(id: String, source: Intent?, hidden: Set<String>): String? {
        val launch = source?.let { pm.prepareLaunch(it) } ?: return null
        val pkg = launch.component?.packageName
        if (pkg != null && !LauncherPolicy.isListed(pkg, hidden)) return null
        return id
    }

    private fun sourceFor(key: String): Pair<Int, Intent?>? {
        return when (key) {
            "phone" -> R.string.tile_phone to phoneIntent()
            "contacts" -> R.string.tile_contacts to easyHomeContactsIntent()
            "whatsapp" -> R.string.tile_whatsapp to whatsAppLaunch()
            "camera" -> R.string.tile_camera to cameraIntent()
            "gallery" -> R.string.tile_gallery to galleryIntent()
            "messages" -> R.string.tile_messages to messagesIntent()
            "calendar" -> R.string.tile_calendar to calendarIntent()
            "clock" -> R.string.tile_clock to clockIntent()
            LauncherPolicy.SHORTCUT_CAMERA,
            LauncherPolicy.SHORTCUT_STATUS,
            -> {
                val shortcut = whatsAppShortcuts(emptySet()).firstOrNull { it.id == key } ?: return null
                shortcut.labelRes to shortcut.intent
            }
            else -> null
        }
    }

    private fun knownLaunch(vararg packages: String): Intent? {
        return packages.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) }
    }

    /**
     * Camera and status use public or exported entry points only.
     * If none resolve, the shortcut is omitted rather than shown as broken.
     */
    private fun cameraCandidates(pkg: String): List<Intent> {
        return listOf(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).setPackage(pkg),
            Intent().setComponent(ComponentName(pkg, "com.whatsapp.camera.CameraActivity")),
        )
    }

    private fun statusCandidates(pkg: String): List<Intent> {
        return listOf(
            Intent().setComponent(
                ComponentName(pkg, "com.whatsapp.status.composer.textcomposer.TextStatusComposerActivity"),
            ),
            Intent().setComponent(
                ComponentName(pkg, "com.whatsapp.status.composer.TextStatusComposerActivity"),
            ),
            Intent().setComponent(
                ComponentName(pkg, "com.whatsapp.status.StatusComposerActivity"),
            ),
        )
    }

    private fun shortcutLabel(id: String): Int {
        return when (id) {
            LauncherPolicy.SHORTCUT_CAMERA -> R.string.shortcut_whatsapp_camera
            LauncherPolicy.SHORTCUT_STATUS -> R.string.shortcut_whatsapp_status
            else -> R.string.tile_whatsapp
        }
    }

    private companion object {
        const val WHATSAPP = "com.whatsapp"
        const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"
        const val PKG_PREFIX = "pkg:"
        const val EASY_HOME = "com.easyhome.launcher"
        const val CONTACTS_ACTIVITY = "com.easyhome.launcher.ContactsActivity"
        val CORE_IDS = listOf(
            "phone",
            "contacts",
            "whatsapp",
            "camera",
            "gallery",
            "messages",
            "calendar",
            "clock",
        )
    }
}
