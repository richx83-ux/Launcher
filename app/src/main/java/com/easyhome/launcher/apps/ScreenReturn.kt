package com.easyhome.launcher.apps

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.util.Log
import com.easyhome.launcher.HomeActivity
import com.easyhome.launcher.policy.ScreenWake

/**
 * Brings Easy Home to the front and closes other recent apps.
 * Call this only when [ScreenWake.returnHome] is true, so a lock screen is not covered.
 */
object ScreenReturn {
    private const val TAG = "EasyHome"

    fun comeForward(context: Context) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setClass(context, HomeActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION,
            )
        try {
            context.startActivity(intent)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Home did not come forward", e)
        }
        moveHomeToFront(context)
    }

    @Suppress("DEPRECATION")
    fun closeOthers(context: Context) {
        val am = context.getSystemService(ActivityManager::class.java) ?: return
        val home = context.packageName
        val removed = HashSet<Int>()
        val stillOpen = LinkedHashSet<String>()
        for (task in recentTasks(am)) {
            consider(
                am,
                home,
                removed,
                stillOpen,
                ScreenWake.taskId(task.taskId, task.persistentId),
                listOf(
                    task.baseActivity?.packageName,
                    task.topActivity?.packageName,
                    task.origActivity?.packageName,
                    task.baseIntent?.component?.packageName,
                    task.baseIntent?.`package`,
                ),
            )
        }
        for (task in runningTasks(am)) {
            consider(
                am,
                home,
                removed,
                stillOpen,
                ScreenWake.taskId(task.taskId, task.id),
                listOf(
                    task.baseActivity?.packageName,
                    task.topActivity?.packageName,
                    task.origActivity?.packageName,
                    task.baseIntent?.component?.packageName,
                    task.baseIntent?.`package`,
                ),
            )
        }
        for (pkg in stillOpen) {
            try {
                am.killBackgroundProcesses(pkg)
            } catch (e: SecurityException) {
                Log.w(TAG, "Could not stop $pkg", e)
            }
        }
    }

    private fun consider(
        am: ActivityManager,
        home: String,
        removed: MutableSet<Int>,
        stillOpen: MutableSet<String>,
        id: Int,
        packages: List<String?>,
    ) {
        if (!ScreenWake.shouldCloseTask(packages, home)) return
        if (id > 0 && (id in removed || removeTask(am, id))) {
            removed.add(id)
            return
        }
        for (pkg in packages) {
            if (pkg != null && ScreenWake.shouldClose(pkg, home)) stillOpen.add(pkg)
        }
    }

    @Suppress("DEPRECATION")
    private fun moveHomeToFront(context: Context) {
        val am = context.getSystemService(ActivityManager::class.java) ?: return
        val home = context.packageName
        for (task in recentTasks(am)) {
            val packages = listOf(
                task.baseActivity?.packageName,
                task.topActivity?.packageName,
                task.baseIntent?.component?.packageName,
            )
            if (packages.none { it == home }) continue
            val id = ScreenWake.taskId(task.taskId, task.persistentId)
            if (id < 0) continue
            try {
                am.moveTaskToFront(id, 0)
            } catch (_: RuntimeException) {
                // REORDER_TASKS is not granted. The home intent above is the path that works.
            }
            return
        }
    }

    @Suppress("DEPRECATION")
    private fun recentTasks(am: ActivityManager): List<ActivityManager.RecentTaskInfo> {
        return try {
            am.getRecentTasks(
                64,
                ActivityManager.RECENT_WITH_EXCLUDED or ActivityManager.RECENT_IGNORE_UNAVAILABLE,
            ) ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private fun runningTasks(am: ActivityManager): List<ActivityManager.RunningTaskInfo> {
        return try {
            am.getRunningTasks(32) ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    /**
     * removeTask is hidden and the system allows it only for privileged apps.
     * A refusal is caught so the home screen still comes forward.
     */
    private fun removeTask(am: ActivityManager, taskId: Int): Boolean {
        if (invokeRemove(am, "removeTask", taskId)) return true
        if (invokeRemove(am, "removeTask", taskId, REMOVE_TASK_KILL_PROCESS)) return true
        return removeThroughTaskManager(taskId)
    }

    private fun invokeRemove(target: Any, name: String, vararg args: Int): Boolean {
        return try {
            val types = Array<Class<*>>(args.size) { Int::class.javaPrimitiveType!! }
            val method = target.javaClass.getMethod(name, *types)
            method.invoke(target, *args.toTypedArray()) != false
        } catch (_: ReflectiveOperationException) {
            false
        }
    }

    private fun removeThroughTaskManager(taskId: Int): Boolean {
        return try {
            val clazz = Class.forName("android.app.ActivityTaskManager")
            val service = clazz.getMethod("getService").invoke(null) ?: return false
            invokeRemove(service, "removeTask", taskId)
        } catch (_: ReflectiveOperationException) {
            false
        }
    }

    private const val REMOVE_TASK_KILL_PROCESS = 1
}
