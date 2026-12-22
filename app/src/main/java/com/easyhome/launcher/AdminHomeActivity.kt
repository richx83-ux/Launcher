package com.easyhome.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.apps.TileSizeStore
import com.easyhome.launcher.databinding.ActivityAdminHomeBinding
import com.easyhome.launcher.databinding.ItemAdminAppBinding
import com.easyhome.launcher.databinding.ItemAdminPinBinding
import com.easyhome.launcher.policy.HomePins
import com.easyhome.launcher.ui.CardBinder
import com.easyhome.launcher.ui.requireAdmin
import com.easyhome.launcher.ui.showNotice

/** Which home icons show, and half or full height for each. */
class AdminHomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        binding = ActivityAdminHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
            binding.pinsHeading.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
        binding.allApps.setOnClickListener {
            startActivity(Intent(this, AllAppsActivity::class.java))
        }
        binding.hiddenApps.setOnClickListener {
            startActivity(Intent(this, HiddenAppsActivity::class.java))
        }
        binding.otherItems.setOnClickListener {
            startActivity(Intent(this, OtherPackagesActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        bindPins()
    }

    private fun bindPins() {
        val hiddenStore = HiddenAppsStore(this)
        val hidden = hiddenStore.hidden()
        val hiddenCount = hidden.size
        binding.hiddenApps.text = if (hiddenCount == 0) {
            getString(R.string.hidden_apps)
        } else {
            getString(R.string.hidden_apps_count, hiddenCount)
        }
        val catalog = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val defaults = catalog.defaultKeys(hidden)
        val shortcuts = PinnedShortcutStore(this)
        val shown = pins.displayKeys(defaults)
        val sizes = TileSizeStore(this)
        binding.pinList.removeAllViews()
        for (key in shown) {
            if (key == HomePins.SOUND_OFF) continue
            val icon = shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
            val card = ItemAdminPinBinding.inflate(layoutInflater, binding.pinList, true)
            val label = icon?.label ?: key
            val half = sizes.isHalf(key, icon?.packageName)
            card.label.text = label
            val missing = if (icon == null) getString(R.string.not_on_phone) else null
            card.subtitle.isVisible = !missing.isNullOrBlank()
            card.subtitle.text = missing
            val picture = icon?.icon
                ?: icon?.packageName?.let { packageIcon(it) }
                ?: if (key == "contacts") ContextCompat.getDrawable(this, R.drawable.ic_contacts) else null
            card.icon.isVisible = picture != null
            card.icon.setImageDrawable(picture)
            val heightLabel = getString(if (half) R.string.tile_use_full else R.string.tile_use_half)
            card.height.text = heightLabel
            card.height.contentDescription = getString(
                if (half) R.string.tile_use_full_cd else R.string.tile_use_half_cd,
                label,
            )
            card.height.setOnClickListener {
                sizes.toggle(key, icon?.packageName)
                bindPins()
            }
            card.action.text = getString(R.string.remove_from_home)
            card.action.contentDescription = getString(R.string.remove_from_home)
            card.action.setOnClickListener {
                pins.unpin(key, defaults)
                bindPins()
            }
        }
        val waiting = shortcuts.keys().filter { it !in shown }
        binding.savedHeading.isVisible = waiting.isNotEmpty()
        binding.savedList.removeAllViews()
        for (key in waiting) {
            val icon = shortcuts.toHomeIcon(key, hidden) ?: continue
            val card = ItemAdminAppBinding.inflate(layoutInflater, binding.savedList, true)
            CardBinder.bind(
                card = card,
                label = icon.label,
                subtitle = getString(R.string.saved_shortcut_waiting),
                icon = icon.icon ?: icon.packageName?.let { packageIcon(it) },
                openDescription = getString(R.string.pin_to_home),
                actionLabel = getString(R.string.forget_shortcut),
                actionDescription = getString(R.string.forget_shortcut),
                onOpen = {
                    if (!pins.pin(key, defaults)) {
                        showNotice(getString(R.string.home_full))
                    }
                    bindPins()
                },
                onAction = {
                    shortcuts.delete(key)
                    bindPins()
                },
                openLabel = getString(R.string.pin_to_home),
            )
        }
    }

    private fun packageIcon(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
        null
    }
}
