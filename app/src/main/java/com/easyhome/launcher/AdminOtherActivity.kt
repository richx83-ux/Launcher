package com.easyhome.launcher

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.HomeBackgroundStore
import com.easyhome.launcher.apps.HomeWifiStore
import com.easyhome.launcher.policy.HomeBackground
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.ScreenOff
import com.easyhome.launcher.apps.WifiControl
import com.easyhome.launcher.databinding.ActivityAdminOtherBinding
import com.easyhome.launcher.databinding.ItemHomeWifiBinding
import com.easyhome.launcher.notices.NoticeAccess
import com.easyhome.launcher.notices.NoticeReminderController
import com.easyhome.launcher.ui.launchExternal
import com.easyhome.launcher.ui.requireAdmin
import com.easyhome.launcher.ui.showNotice

/** Setup that is not the home icon list. */
class AdminOtherActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminOtherBinding
    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        bindHomeRole()
    }
    private val pickBackground = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val saved = try {
            HomeBackgroundStore(this).saveFrom(uri)
        } catch (e: Exception) {
            false
        }
        if (saved) {
            bindHomeBackground()
        } else {
            showNotice(getString(R.string.home_background_failed))
        }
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
        binding = ActivityAdminOtherBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
            binding.homeWifiHeading.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
        binding.setHome.setOnClickListener { requestRole() }
        binding.openHomeSettings.setOnClickListener {
            launchExternal(PackageActions.homeSettings())
        }
        binding.noticeAccess.setOnClickListener {
            launchExternal(NoticeAccess.settings())
        }
        binding.noticeReminder.setOnClickListener { askNoticeReminder() }
        binding.screenOffAdmin.setOnClickListener {
            if (!ScreenOff.allowed(this)) launchExternal(ScreenOff.enableIntent(this))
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
        binding.chooseHomeBackground.setOnClickListener {
            pickBackground.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
        binding.clearHomeBackground.setOnClickListener {
            HomeBackgroundStore(this).clear()
            bindHomeBackground()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        bindHomeRole()
        bindNoticeAccess()
        bindNoticeReminder()
        bindScreenOffAdmin()
        bindHomeWifi()
        bindHomeBackground()
    }

    private fun bindHomeBackground() {
        val picture = HomeBackgroundStore(this).load(HomeBackground.PREVIEW_SIDE)
        val chosen = picture != null
        binding.homeBackgroundStatus.setText(
            if (chosen) R.string.home_background_picture else R.string.home_background_plain,
        )
        binding.homeBackgroundPreview.isVisible = chosen
        binding.homeBackgroundPreview.setImageBitmap(picture)
        binding.clearHomeBackground.isVisible = chosen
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

    private fun bindNoticeReminder() {
        val minutes = LauncherOptionsStore(this).noticeReminderMinutes()
        binding.noticeReminder.text = if (minutes == 1) {
            getString(R.string.notice_reminder_one)
        } else {
            getString(R.string.notice_reminder, minutes)
        }
    }

    private fun askNoticeReminder() {
        val view = layoutInflater.inflate(R.layout.dialog_notice_reminder, null)
        val dialog = AlertDialog.Builder(this).setView(view).create()
        fun choose(minutes: Int) {
            LauncherOptionsStore(this).setNoticeReminderMinutes(minutes)
            NoticeReminderController.restart(this)
            bindNoticeReminder()
            dialog.dismiss()
        }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_1).setOnClickListener { choose(1) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_2).setOnClickListener { choose(2) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_5).setOnClickListener { choose(5) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_10).setOnClickListener { choose(10) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_15).setOnClickListener { choose(15) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_30).setOnClickListener { choose(30) }
        view.findViewById<android.widget.Button>(R.id.notice_reminder_close).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun bindScreenOffAdmin() {
        val on = ScreenOff.allowed(this)
        binding.screenOffAdmin.text = getString(
            if (on) R.string.screen_off_admin_on else R.string.screen_off_admin,
        )
    }

    private fun bindHomeRole() {
        val isDefault = PackageActions.isDefaultHome(this)
        binding.homeStatus.isVisible = isDefault
        binding.homeBanner.isVisible = !isDefault
        if (!isDefault) {
            binding.setHome.isVisible = PackageActions.requestHomeRole(this) != null
        }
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
