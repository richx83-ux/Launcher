package com.easyhome.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The pin confirm screen must not share the home task. A home task can be
 * cropped away while WhatsApp stays the visible fullscreen window.
 */
class PinShortcutManifestTest {
    @Test
    fun pinConfirmRunsInItsOwnTaskAboveTheCaller() {
        val manifest = manifestText()
        val pin = activityBlock(manifest, ".PinShortcutActivity")
        assertTrue(pin.contains("""android:taskAffinity="""""))
        assertTrue(pin.contains("""android:launchMode="singleInstance""""))
        assertTrue(pin.contains("""android:excludeFromRecents="true""""))
        assertTrue(pin.contains("android.content.pm.action.CONFIRM_PIN_SHORTCUT"))
        assertFalse(pin.contains("""android:launchMode="singleTask""""))
    }

    @Test
    fun homeScreenStaysTheSingleTaskLauncher() {
        val home = activityBlock(manifestText(), ".HomeActivity")
        assertTrue(home.contains("""android:launchMode="singleTask""""))
        assertFalse(home.contains("""android:taskAffinity="""""))
    }

    private fun manifestText(): String {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("AndroidManifest.xml was not found from ${File(".").absolutePath}")
        return file.readText()
    }

    private fun activityBlock(manifest: String, name: String): String {
        val start = manifest.indexOf("""android:name="$name"""")
        check(start >= 0) { "$name is missing from the manifest" }
        val open = manifest.lastIndexOf("<activity", start)
        val close = manifest.indexOf("</activity>", start)
        check(open >= 0 && close > open) { "$name activity block is incomplete" }
        return manifest.substring(open, close)
    }
}
