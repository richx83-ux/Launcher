package com.easyhome.launcher.policy

/** A call starts only after the same call action is tapped twice. */
object CallConfirm {
    fun confirmed(pendingContactId: Long?, pendingAction: String?, contactId: Long, action: String): Boolean {
        return pendingContactId == contactId && pendingAction == action
    }
}
