package com.easyhome.launcher.policy

/**
 * What a third-party home app is allowed to offer.
 *
 * Hiding a package removes it from this launcher only. Android does not let
 * this app silently uninstall or disable packages, including system ones.
 */
enum class RemovalKind {
    /** A normal app. Uninstall opens the system confirmation screen. */
    UNINSTALL,

    /** A system app that was updated. Uninstall removes the update only. */
    UNINSTALL_UPDATE,

    /** A protected system package. No uninstall action is offered. */
    SYSTEM_ONLY,
}

object LauncherPolicy {
    /** Same bit as [android.content.pm.ApplicationInfo.FLAG_SYSTEM]. */
    const val FLAG_SYSTEM = 1

    /** Same bit as [android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP]. */
    const val FLAG_UPDATED_SYSTEM_APP = 128

    const val SHORTCUT_CHAT = "whatsapp_chat"
    const val SHORTCUT_CAMERA = "whatsapp_camera"
    const val SHORTCUT_STATUS = "whatsapp_status"

    fun removalKind(applicationFlags: Int): RemovalKind {
        val system = applicationFlags and FLAG_SYSTEM != 0
        val updated = applicationFlags and FLAG_UPDATED_SYSTEM_APP != 0
        return when {
            system && updated -> RemovalKind.UNINSTALL_UPDATE
            system -> RemovalKind.SYSTEM_ONLY
            else -> RemovalKind.UNINSTALL
        }
    }

    fun offersUninstall(kind: RemovalKind): Boolean = kind != RemovalKind.SYSTEM_ONLY

    /**
     * WhatsApp extras are shown only for intents that resolve.
     * Order stays chat, then camera, then status.
     */
    fun whatsAppShortcutIds(chat: Boolean, camera: Boolean, status: Boolean): List<String> {
        return buildList {
            if (chat) add(SHORTCUT_CHAT)
            if (camera) add(SHORTCUT_CAMERA)
            if (status) add(SHORTCUT_STATUS)
        }
    }

    /** False means hidden in this launcher. The package is not deleted. */
    fun isListed(packageName: String, hidden: Set<String>): Boolean = packageName !in hidden
}
