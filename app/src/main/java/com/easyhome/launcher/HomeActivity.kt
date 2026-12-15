package com.easyhome.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.HomeTile
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.databinding.ActivityHomeBinding
import com.easyhome.launcher.databinding.ItemAppCardBinding
import com.easyhome.launcher.policy.LauncherPolicy
import com.easyhome.launcher.ui.CardBinder
import com.easyhome.launcher.ui.launchExternal
import java.text.DateFormat
import java.util.Date

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable {
        bindClock()
        scheduleTick()
    }
    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        bindHomeRole()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // A home screen stays open when Back is pressed.
                }
            },
        )
        if (Build.VERSION.SDK_INT >= 28) {
            binding.shortcutTitle.isAccessibilityHeading = true
        }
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        bindClock()
        handler.removeCallbacks(tick)
        scheduleTick()
        bindHomeRole()
        bindTiles()
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    private fun scheduleTick() {
        val delay = 60_000L - (System.currentTimeMillis() % 60_000L) + 250L
        handler.postDelayed(tick, delay)
    }

    private fun bindClock() {
        val now = Date()
        binding.clock.text = DateFormat.getTimeInstance(DateFormat.SHORT).format(now)
        binding.date.text = DateFormat.getDateInstance(DateFormat.FULL).format(now)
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

    private fun bindTiles() {
        val hidden = HiddenAppsStore(this).hidden()
        val catalog = HomeCatalog(packageManager)
        binding.homeActions.removeAllViews()
        for (tile in catalog.tiles(hidden)) {
            addCard(binding.homeActions, tile, showOptions = tile.intent != null)
        }

        val whatsApp = catalog.whatsAppPackage()
        val showShortcutSection = whatsApp != null && LauncherPolicy.isListed(whatsApp, hidden)
        val shortcuts = if (showShortcutSection) catalog.whatsAppShortcuts(hidden) else emptyList()
        binding.shortcutTitle.isVisible = showShortcutSection
        binding.shortcutNote.isVisible = showShortcutSection && shortcuts.isEmpty()
        binding.shortcuts.isVisible = shortcuts.isNotEmpty()
        binding.shortcuts.removeAllViews()
        for (tile in shortcuts) {
            addCard(binding.shortcuts, tile, showOptions = false)
        }
    }

    private fun addCard(parent: android.view.ViewGroup, tile: HomeTile, showOptions: Boolean) {
        val card = ItemAppCardBinding.inflate(layoutInflater, parent, true)
        val label = getString(tile.labelRes)
        val available = tile.intent != null
        CardBinder.bind(
            card = card,
            label = label,
            subtitle = if (available) null else getString(R.string.not_on_phone),
            icon = if (available) iconFor(tile.packageName) else null,
            openDescription = getString(R.string.open_app_cd, label),
            actionLabel = if (showOptions && tile.packageName != null) getString(R.string.options) else null,
            actionDescription = tile.packageName?.let { getString(R.string.options_for, label) },
            onOpen = tile.intent?.let { intent -> { launchExternal(intent) } },
            onAction = tile.packageName?.let { pkg ->
                { startActivity(AppOptionsActivity.intent(this, pkg)) }
            },
        )
    }

    private fun iconFor(packageName: String?): Drawable? {
        if (packageName.isNullOrBlank()) return null
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }
}
