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
    override fun screenTitle(): Int = R.string.all_apps_title

    override fun screenHeader(): String = getString(R.string.all_apps_add_hint)

    override fun showSearch(): Boolean = true

    override fun extraButtonLabel(): String = getString(R.string.other_items)

    override fun onExtra() {
        startActivity(Intent(this, OtherPackagesActivity::class.java))
    }

    override fun loadRows(): List<ListRow> {
        val home = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val hidden = hiddenStore.hidden()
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
        startActivity(AppOptionsActivity.intent(this, row.entry.packageName))
    }
}
