package com.easyhome.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.databinding.ActivityAdminBinding
import com.easyhome.launcher.policy.LauncherPolicy
import com.easyhome.launcher.databinding.ItemAppCardBinding
import com.easyhome.launcher.ui.CardBinder
import com.easyhome.launcher.ui.launchExternal
import com.easyhome.launcher.ui.requireAdmin
import com.easyhome.launcher.ui.showNotice

class AdminActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminBinding
    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        bindHomeRole()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
            binding.pinsHeading.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
        binding.setHome.setOnClickListener { requestRole() }
        binding.openHomeSettings.setOnClickListener {
            launchExternal(PackageActions.homeSettings())
        }
        binding.allApps.setOnClickListener {
            startActivity(Intent(this, AllAppsActivity::class.java))
        }
        binding.hiddenApps.setOnClickListener {
            startActivity(Intent(this, HiddenAppsActivity::class.java))
        }
        binding.otherItems.setOnClickListener {
            startActivity(Intent(this, OtherPackagesActivity::class.java))
        }
        binding.leaveAdmin.setOnClickListener {
            AdminSession.leave()
            finish()
        }
        val options = LauncherOptionsStore(this)
        binding.showSwitchLauncher.isChecked = options.showSwitchLauncher()
        binding.showSwitchLauncher.setOnCheckedChangeListener { _, checked ->
            options.setShowSwitchLauncher(checked)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        bindHomeRole()
        bindPins()
    }

    private fun bindHomeRole() {
        val isDefault = PackageActions.isDefaultHome(this)
        binding.homeStatus.isVisible = isDefault
        binding.homeBanner.isVisible = !isDefault
        if (!isDefault) {
            binding.setHome.isVisible = PackageActions.requestHomeRole(this) != null
        }
        val hiddenCount = HiddenAppsStore(this).hidden().size
        binding.hiddenApps.text = if (hiddenCount == 0) {
            getString(R.string.hidden_apps)
        } else {
            getString(R.string.hidden_apps_count, hiddenCount)
        }
    }

    private fun bindPins() {
        val hidden = HiddenAppsStore(this).hidden()
        val catalog = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val defaults = catalog.defaultKeys(hidden)
        val includeChat = catalog.showWhatsAppChat(hidden)
        val shortcuts = PinnedShortcutStore(this)
        val shown = pins.displayKeys(defaults, includeChat)
        binding.pinList.removeAllViews()
        for (key in shown) {
            val icon = shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
            val card = ItemAppCardBinding.inflate(layoutInflater, binding.pinList, true)
            val label = icon?.label ?: key
            val chatStays = key == LauncherPolicy.SHORTCUT_CHAT
            CardBinder.bind(
                card = card,
                label = label,
                subtitle = when {
                    icon == null -> getString(R.string.not_on_phone)
                    chatStays -> getString(R.string.chat_stays)
                    else -> null
                },
                icon = icon?.icon ?: icon?.packageName?.let { packageIcon(it) },
                openDescription = icon?.let { getString(R.string.open_app_cd, it.label) },
                actionLabel = if (chatStays) null else getString(R.string.remove_from_home),
                actionDescription = if (chatStays) null else getString(R.string.remove_from_home),
                onOpen = icon?.let { homeIcon ->
                    {
                        if (!shortcuts.launchShortcut(homeIcon.key)) launchExternal(homeIcon.intent)
                    }
                },
                onAction = if (chatStays) {
                    null
                } else {
                    {
                        pins.unpin(key, defaults, includeChat)
                        bindPins()
                    }
                },
            )
        }
        val waiting = shortcuts.keys().filter { it !in shown }
        binding.savedHeading.isVisible = waiting.isNotEmpty()
        binding.savedList.removeAllViews()
        for (key in waiting) {
            val icon = shortcuts.toHomeIcon(key, hidden) ?: continue
            val card = ItemAppCardBinding.inflate(layoutInflater, binding.savedList, true)
            CardBinder.bind(
                card = card,
                label = icon.label,
                subtitle = getString(R.string.saved_shortcut_waiting),
                icon = icon.icon ?: icon.packageName?.let { packageIcon(it) },
                openDescription = getString(R.string.pin_to_home),
                actionLabel = getString(R.string.forget_shortcut),
                actionDescription = getString(R.string.forget_shortcut),
                onOpen = {
                    if (!pins.pin(key, defaults, includeChat)) {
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

    private fun requestRole() {
        val intent = PackageActions.requestHomeRole(this)
        if (intent == null) {
            launchExternal(PackageActions.homeSettings())
            return
        }
        try {
            roleRequest.launch(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            launchExternal(PackageActions.homeSettings())
        }
    }
}
