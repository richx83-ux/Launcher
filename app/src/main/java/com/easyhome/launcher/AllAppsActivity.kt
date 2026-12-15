package com.easyhome.launcher

import android.content.Intent
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.ui.AppListActivity
import com.easyhome.launcher.ui.ListMode
import com.easyhome.launcher.ui.ListRow
import com.easyhome.launcher.ui.showNotice
import com.easyhome.launcher.ui.subtitleFor

class AllAppsActivity : AppListActivity() {
    private val openOnly by lazy { intent.getBooleanExtra(EXTRA_OPEN_ONLY, false) }

    override fun screenTitle(): Int = if (openOnly) R.string.all_apps_tile else R.string.all_apps_title

    override fun screenHeader(): String = getString(
        if (openOnly) R.string.all_apps_open_hint else R.string.all_apps_add_hint,
    )

    override fun showSearch(): Boolean = true

    override fun extraButtonLabel(): String? = if (openOnly) null else getString(R.string.other_items)

    override fun onExtra() {
        startActivity(Intent(this, OtherPackagesActivity::class.java))
    }

    override fun loadRows(): List<ListRow> {
        val hidden = hiddenStore.hidden()
        if (openOnly) {
            return catalog.launchableApps(hidden).map { entry ->
                ListRow.App(
                    entry = entry,
                    subtitle = subtitleFor(entry, ListMode.ALL),
                    openLabel = null,
                    actionLabel = "",
                    actionDescription = "",
                    section = "all",
                )
            }
        }
        val home = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val onHome = pins.displayKeys(home.defaultKeys(hidden)).toSet()
        return catalog.launchableApps(hidden).map { entry ->
            val pinned = home.pinKeyForPackage(entry.packageName) in onHome
            ListRow.App(
                entry = entry,
                subtitle = if (pinned) {
                    getString(R.string.on_home_screen)
                } else {
                    subtitleFor(entry, ListMode.ALL)
                },
                openLabel = getString(if (pinned) R.string.remove_from_home else R.string.add_to_home),
                actionLabel = getString(R.string.options),
                actionDescription = getString(R.string.options_for, entry.label),
                section = "all",
            )
        }
    }

    override fun emptyMessage(query: String): String {
        return if (query.isEmpty()) {
            getString(R.string.all_apps_empty)
        } else {
            getString(R.string.all_apps_no_match)
        }
    }

    override fun onRowOpen(row: ListRow.App) {
        if (openOnly) {
            super.onRowOpen(row)
            return
        }
        val home = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val hidden = hiddenStore.hidden()
        val defaults = home.defaultKeys(hidden)
        val key = home.pinKeyForPackage(row.entry.packageName)
        val onHome = key in pins.displayKeys(defaults)
        if (onHome) {
            pins.unpin(key, defaults)
            showNotice(getString(R.string.removed_from_home_done))
        } else if (!pins.pin(key, defaults)) {
            showNotice(getString(R.string.home_full))
            return
        } else {
            showNotice(getString(R.string.added_to_home))
        }
        reload()
    }

    override fun onRowAction(row: ListRow.App) {
        if (openOnly) return
        startActivity(AppOptionsActivity.intent(this, row.entry.packageName))
    }

    companion object {
        private const val EXTRA_OPEN_ONLY = "open_only"

        fun openList(context: android.content.Context): Intent {
            return Intent(context, AllAppsActivity::class.java).putExtra(EXTRA_OPEN_ONLY, true)
        }
    }
}
