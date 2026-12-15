package com.easyhome.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.AppCatalog
import com.easyhome.launcher.apps.AppEntry
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.databinding.ActivityOptionsBinding
import com.easyhome.launcher.policy.LauncherPolicy
import com.easyhome.launcher.policy.RemovalKind
import com.easyhome.launcher.ui.launchExternal
import com.easyhome.launcher.ui.requireAdmin
import com.easyhome.launcher.ui.showNotice

class AppOptionsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOptionsBinding
    private lateinit var catalog: AppCatalog
    private lateinit var hiddenStore: HiddenAppsStore
    private var targetPackage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        val target = intent.getStringExtra(EXTRA_PACKAGE)
        if (target.isNullOrBlank()) {
            finish()
            return
        }
        targetPackage = target
        binding = ActivityOptionsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        catalog = AppCatalog(this)
        hiddenStore = HiddenAppsStore(this)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.name.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        if (targetPackage.isBlank()) return
        bind(catalog.find(targetPackage))
    }

    private fun bind(entry: AppEntry?) {
        binding.packageLine.text = targetPackage
        if (entry == null || !entry.installed) {
            binding.icon.isVisible = false
            binding.name.setText(R.string.missing_title)
            binding.explanation.isVisible = false
            binding.hideNote.isVisible = false
            binding.open.isVisible = false
            binding.pin.isVisible = false
            binding.hide.isVisible = false
            binding.settings.isVisible = false
            binding.uninstall.isVisible = false
            return
        }

        binding.name.text = entry.label
        if (entry.icon != null) {
            binding.icon.isVisible = true
            binding.icon.setImageDrawable(entry.icon)
        } else {
            binding.icon.isVisible = false
        }
        binding.explanation.isVisible = true
        binding.explanation.setText(explanation(entry))
        val hidden = hiddenStore.isHidden(entry.packageName)
        binding.hideNote.isVisible = true
        binding.hideNote.setText(if (hidden) R.string.hidden_note else R.string.explain_hide_result)

        val launch = entry.launchIntent
        binding.open.isVisible = launch != null
        binding.open.contentDescription = getString(R.string.open_app_cd, entry.label)
        binding.open.setOnClickListener { launchExternal(launch) }

        bindPin(entry, launch != null)

        binding.hide.isVisible = true
        binding.hide.setText(if (hidden) R.string.show_on_home else R.string.hide)
        binding.hide.setOnClickListener {
            if (hiddenStore.isHidden(entry.packageName)) {
                hiddenStore.show(entry.packageName)
            } else {
                hiddenStore.hide(entry.packageName)
            }
            finish()
        }

        binding.settings.isVisible = true
        binding.settings.setOnClickListener {
            launchExternal(PackageActions.appInfo(entry.packageName))
        }

        val canUninstall = LauncherPolicy.offersUninstall(entry.removal)
        binding.uninstall.isVisible = canUninstall
        if (canUninstall) {
            binding.uninstall.setText(
                if (entry.removal == RemovalKind.UNINSTALL_UPDATE) {
                    R.string.uninstall_update
                } else {
                    R.string.uninstall
                },
            )
            binding.uninstall.setOnClickListener {
                launchExternal(PackageActions.uninstall(entry.packageName))
            }
        }
    }

    private fun bindPin(entry: AppEntry, canLaunch: Boolean) {
        binding.pin.isVisible = canLaunch
        if (!canLaunch) return
        val home = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val hidden = hiddenStore.hidden()
        val defaults = home.defaultKeys(hidden)
        val includeChat = home.showWhatsAppChat(hidden)
        val key = home.pinKeyForPackage(entry.packageName)
        val onHome = key in pins.displayKeys(defaults, includeChat)
        binding.pin.setText(if (onHome) R.string.remove_from_home else R.string.pin_to_home)
        binding.pin.setOnClickListener {
            if (onHome) {
                pins.unpin(key, defaults, includeChat)
            } else if (!pins.pin(key, defaults, includeChat)) {
                showNotice(getString(R.string.home_full))
                return@setOnClickListener
            }
            bind(entry)
        }
    }

    private fun explanation(entry: AppEntry): Int {
        if (entry.packageName == packageName && entry.removal == RemovalKind.UNINSTALL) {
            return R.string.explain_self
        }
        return when (entry.removal) {
            RemovalKind.UNINSTALL -> R.string.explain_uninstall
            RemovalKind.UNINSTALL_UPDATE -> R.string.explain_uninstall_update
            RemovalKind.SYSTEM_ONLY -> R.string.explain_system
        }
    }

    companion object {
        private const val EXTRA_PACKAGE = "package_name"

        fun intent(context: Context, packageName: String): Intent {
            return Intent(context, AppOptionsActivity::class.java)
                .putExtra(EXTRA_PACKAGE, packageName)
        }
    }
}
