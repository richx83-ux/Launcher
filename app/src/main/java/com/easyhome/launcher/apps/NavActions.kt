package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.easyhome.launcher.notices.RecentsAccess
import com.easyhome.launcher.notices.RecentsAccessibilityService

/** Same actions as the phone navigation buttons. */
object NavActions {
    fun goHome(context: Context) {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(home)
    }

    /**
     * Opens the phone overview.
     * Android 14 no longer has StatusBarManager.toggleRecentApps, so this
     * asks the status bar service, then the Recents accessibility action.
     */
    fun openRecents(context: Context): Boolean {
        if (toggleStatusBarRecents()) return true
        return RecentsAccessibilityService.openRecents()
    }

    fun recentsReady(context: Context): Boolean {
        return statusBarCanToggleRecents() || RecentsAccess.allowed(context)
    }

    private fun toggleStatusBarRecents(): Boolean {
        val service = statusBarService() ?: return false
        if (invokeNoArg(service, "toggleRecentApps")) return true
        return invokeShowRecentApps(service)
    }

    private fun statusBarCanToggleRecents(): Boolean {
        val service = statusBarService() ?: return false
        return service.javaClass.methods.any {
            it.name == "toggleRecentApps" || it.name == "showRecentApps"
        }
    }

    private fun statusBarService(): Any? {
        return try {
            exemptHiddenApis()
            val manager = Class.forName("android.os.ServiceManager")
            val binder = manager.getMethod("getService", String::class.java)
                .invoke(null, "statusbar") as? IBinder ?: return null
            val stub = Class.forName("com.android.internal.statusbar.IStatusBarService\$Stub")
            stub.getMethod("asInterface", IBinder::class.java).invoke(null, binder)
        } catch (e: Exception) {
            null
        }
    }

    private fun invokeNoArg(target: Any, name: String): Boolean {
        return try {
            val method = target.javaClass.methods.firstOrNull {
                it.name == name && it.parameterTypes.isEmpty()
            } ?: return false
            method.invoke(target)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun invokeShowRecentApps(target: Any): Boolean {
        return try {
            val method = target.javaClass.methods.firstOrNull {
                it.name == "showRecentApps" && it.parameterTypes.size == 1
            } ?: return false
            method.invoke(target, false)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Lets this targetSdk 28 app call the hidden status-bar methods. */
    private fun exemptHiddenApis() {
        try {
            val forName = Class::class.java.getDeclaredMethod("forName", String::class.java)
            val getDeclaredMethod = Class::class.java.getDeclaredMethod(
                "getDeclaredMethod",
                String::class.java,
                arrayOf<Class<*>>()::class.java,
            )
            val runtimeClass = forName.invoke(null, "dalvik.system.VMRuntime") as Class<*>
            val getRuntime = getDeclaredMethod.invoke(runtimeClass, "getRuntime", null) as java.lang.reflect.Method
            val setExemptions = getDeclaredMethod.invoke(
                runtimeClass,
                "setHiddenApiExemptions",
                arrayOf(Array<String>::class.java),
            ) as java.lang.reflect.Method
            setExemptions.invoke(getRuntime.invoke(null), arrayOf(arrayOf("L")))
        } catch (e: Exception) {
            // The accessibility action is the fallback if the phone blocks this.
        }
    }
}
