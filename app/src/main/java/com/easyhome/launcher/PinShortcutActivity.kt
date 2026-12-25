package com.easyhome.launcher

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.PinRequestReader
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.apps.ShortcutDraft
import com.easyhome.launcher.databinding.ActivityPinShortcutBinding
import com.easyhome.launcher.policy.HomePins

/**
 * Confirmation for ShortcutManager.requestPinShortcut and the older
 * INSTALL_SHORTCUT broadcast. Nothing is added until the person taps Add.
 * This screen runs in its own task so it can sit above WhatsApp or Easy Home.
 * Closing it returns to the app that asked for the pin.
 */
class PinShortcutActivity : AppCompatActivity() {
    private var saved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finish()
                }
            },
        )
        val system = if (Build.VERSION.SDK_INT >= 26) PinRequestReader.capture(this) else null
        val legacy = if (system == null) legacyDraft(intent) else null
        val incoming = system ?: legacy
        if (incoming == null) {
            if (Build.VERSION.SDK_INT >= 26 && PinRequestReader.isUnsupported(this)) {
                noteThenFinish(getString(R.string.widget_unsupported))
                return
            }
            finish()
            return
        }
        val binding = ActivityPinShortcutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.label.text = incoming.label
        val hidden = HiddenAppsStore(this).hidden()
        val catalog = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val current = pins.displayKeys(catalog.defaultKeys(hidden))
        val room = HomePins.canAdd(current, incoming.key())
        binding.body.setText(
            if (room) R.string.pin_shortcut_body else R.string.pin_shortcut_full,
        )
        val bitmap = incoming.icon
        if (bitmap == null) {
            binding.icon.isVisible = false
        } else {
            binding.icon.setImageDrawable(BitmapDrawable(resources, bitmap))
        }
        binding.add.setOnClickListener { confirm(incoming) }
        binding.cancel.setOnClickListener { finish() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    private fun confirm(incoming: ShortcutDraft) {
        if (saved) return
        saved = true
        val store = PinnedShortcutStore(this)
        val key = store.save(incoming)
        val hidden = HiddenAppsStore(this).hidden()
        val catalog = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val defaults = catalog.defaultKeys(hidden)
        val current = pins.displayKeys(defaults)
        if (key !in current && HomePins.canAdd(current, key)) {
            pins.pin(key, defaults)
        }
        val accepted = !incoming.fromSystem || (Build.VERSION.SDK_INT >= 26 && PinRequestReader.accept(this))
        if (!accepted) {
            store.delete(key)
            if (key in pins.displayKeys(defaults)) {
                pins.unpin(key, defaults)
            }
            saved = false
            noteThenFinish(getString(R.string.launch_failed))
            return
        }
        finish()
    }

    private fun noteThenFinish(message: String) {
        if (isFinishing) return
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(R.string.close, null)
            .setOnDismissListener { finish() }
            .show()
    }

    @Suppress("DEPRECATION")
    private fun legacyDraft(intent: Intent): ShortcutDraft? {
        if (intent.action != InstallShortcutReceiver.ACTION && !intent.getBooleanExtra(EXTRA_LEGACY, false)) {
            return null
        }
        val launch = parcelIntent(intent, Intent.EXTRA_SHORTCUT_INTENT) ?: return null
        val label = intent.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)?.takeIf { it.isNotBlank() } ?: return null
        val bitmap = parcelBitmap(intent, Intent.EXTRA_SHORTCUT_ICON)
        return ShortcutDraft(
            label = label,
            packageName = launch.component?.packageName ?: launch.`package`,
            shortcutId = null,
            userSerial = -1L,
            intent = launch,
            icon = bitmap,
            fromSystem = false,
        )
    }

    companion object {
        const val EXTRA_LEGACY = "legacy"
    }
}

private fun parcelIntent(intent: Intent, name: String): Intent? {
    return if (Build.VERSION.SDK_INT >= 33) {
        intent.getParcelableExtra(name, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(name)
    }
}

private fun parcelBitmap(intent: Intent, name: String): Bitmap? {
    return if (Build.VERSION.SDK_INT >= 33) {
        intent.getParcelableExtra(name, Bitmap::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(name)
    }
}
