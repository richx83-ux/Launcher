package com.easyhome.launcher.apps

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import com.easyhome.launcher.R
import com.easyhome.launcher.policy.LauncherPolicy

data class HomeTile(
    val id: String,
    val labelRes: Int,
    val intent: Intent?,
    val packageName: String?,
)

/**
 * Home rows for Phone, Contacts, WhatsApp, Camera, and Photos, plus WhatsApp
 * shortcuts that are included only when PackageManager can resolve them.
 */
class HomeCatalog(private val pm: PackageManager) {

    fun tiles(hidden: Set<String>): List<HomeTile> {
        return listOfNotNull(
            tile("phone", R.string.tile_phone, phoneIntent(), hidden),
            tile("contacts", R.string.tile_contacts, contactsIntent(), hidden),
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
        val chat = chatCandidates(pkg).firstNotNullOfOrNull { pm.prepareLaunch(it) }
        val camera = cameraCandidates(pkg).firstNotNullOfOrNull { pm.prepareLaunch(it) }
        val status = statusCandidates(pkg)
            .firstNotNullOfOrNull { pm.prepareLaunch(it) }
            ?.takeUnless { candidate ->
                val cameraComponent = camera?.component
                cameraComponent != null && candidate.component == cameraComponent
            }
        return LauncherPolicy.whatsAppShortcutIds(
            chat = chat != null,
            camera = camera != null,
            status = status != null,
        ).mapNotNull { id ->
            val intent = when (id) {
                LauncherPolicy.SHORTCUT_CHAT -> chat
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

    private fun contactsIntent(): Intent {
        val category = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS)
        if (pm.resolve(category) != null) return category
        val view = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
        if (pm.resolve(view) != null) return view
        return knownLaunch(
            "com.google.android.contacts",
            "com.android.contacts",
            "com.samsung.android.contacts",
        ) ?: category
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

    private fun knownLaunch(vararg packages: String): Intent? {
        return packages.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) }
    }

    private fun chatCandidates(pkg: String): List<Intent> {
        return listOf(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send")).setPackage(pkg),
        )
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
            LauncherPolicy.SHORTCUT_CHAT -> R.string.shortcut_whatsapp_chat
            LauncherPolicy.SHORTCUT_CAMERA -> R.string.shortcut_whatsapp_camera
            LauncherPolicy.SHORTCUT_STATUS -> R.string.shortcut_whatsapp_status
            else -> R.string.tile_whatsapp
        }
    }

    private companion object {
        const val WHATSAPP = "com.whatsapp"
        const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    }
}
