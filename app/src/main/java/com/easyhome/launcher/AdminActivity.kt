package com.easyhome.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.HomeWifiStore
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.apps.TileSizeStore
import com.easyhome.launcher.apps.WifiControl
import com.easyhome.launcher.databinding.ActivityAdminBinding
import com.easyhome.launcher.databinding.ItemHomeWifiBinding
import com.easyhome.launcher.notices.NoticeAccess
import com.easyhome.launcher.databinding.ItemAdminAppBinding
import com.easyhome.launcher.policy.HomePins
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
    private val locationForHomeWifi = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            markCurrentHomeWifi()
        } else {
            showNotice(getString(R.string.home_wifi_need_location))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
            binding.homePageHeading.isAccessibilityHeading = true
            binding.otherSettingsHeading.isAccessibilityHeading = true
            binding.pinsHeading.isAccessibilityHeading = true
            binding.homeWifiHeading.isAccessibilityHeading = true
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
        binding.noticeAccess.setOnClickListener {
            launchExternal(NoticeAccess.settings())
        }
        val options = LauncherOptionsStore(this)
        binding.showSwitchLauncher.isChecked = options.showSwitchLauncher()
        binding.showSwitchLauncher.setOnCheckedChangeListener { _, checked ->
            options.setShowSwitchLauncher(checked)
        }
        binding.resetVolumeToMax.isChecked = options.resetVolumeToMax()
        binding.resetVolumeToMax.setOnCheckedChangeListener { _, checked ->
            options.setResetVolumeToMax(checked)
        }
        binding.markHomeWifi.setOnClickListener { onMarkHomeWifi() }
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        bindHomeRole()
        bindPins()
        bindNoticeAccess()
        bindHomeWifi()
    }

    private fun onMarkHomeWifi() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED) {
            locationForHomeWifi.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
            return
        }
        markCurrentHomeWifi()
    }

    private fun markCurrentHomeWifi() {
        val name = WifiControl(this).connectedSsid()
        if (name == null) {
            showNotice(getString(R.string.home_wifi_need_join))
            return
        }
        HomeWifiStore(this).add(name)
        showNotice(getString(R.string.home_wifi_saved, name))
        bindHomeWifi()
    }

    private fun bindHomeWifi() {
        val names = HomeWifiStore(this).names().sorted()
        binding.homeWifiEmpty.isVisible = names.isEmpty()
        binding.homeWifiList.removeAllViews()
        for (name in names) {
            val row = ItemHomeWifiBinding.inflate(layoutInflater, binding.homeWifiList, true)
            row.name.text = name
            row.remove.contentDescription = getString(R.string.remove_home_wifi_cd, name)
            row.remove.setOnClickListener {
                HomeWifiStore(this).remove(name)
                bindHomeWifi()
            }
        }
    }

    private fun bindNoticeAccess() {
        val on = NoticeAccess.allowed(this)
        binding.noticeAccess.text = getString(
            if (on) R.string.notice_access_on else R.string.notice_access,
        )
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
        val shortcuts = PinnedShortcutStore(this)
        val shown = pins.displayKeys(defaults)
        val sizes = TileSizeStore(this)
        binding.pinList.removeAllViews()
        for (key in shown) {
            if (key == HomePins.SOUND_OFF) continue
            val icon = shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
            val card = ItemAdminAppBinding.inflate(layoutInflater, binding.pinList, true)
            val label = icon?.label ?: key
            val half = sizes.isHalf(key, icon?.packageName)
            CardBinder.bind(
                card = card,
                label = label,
                subtitle = if (icon == null) getString(R.string.not_on_phone) else null,
                icon = icon?.icon ?: icon?.packageName?.let { packageIcon(it) },
                openDescription = icon?.let { getString(R.string.open_app_cd, it.label) },
                actionLabel = getString(R.string.remove_from_home),
                actionDescription = getString(R.string.remove_from_home),
                onOpen = icon?.let { homeIcon ->
                    {
                        if (!shortcuts.launchShortcut(homeIcon.key)) launchExternal(homeIcon.intent)
                    }
                },
                onAction = {
                    pins.unpin(key, defaults)
                    bindPins()
                },
                heightLabel = getString(if (half) R.string.tile_use_full else R.string.tile_use_half),
                heightDescription = getString(
                    if (half) R.string.tile_use_full_cd else R.string.tile_use_half_cd,
                    label,
                ),
                onHeight = {
                    sizes.toggle(key, icon?.packageName)
                    bindPins()
                },
            )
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
