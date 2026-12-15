package com.easyhome.launcher

import android.content.Intent
import com.easyhome.launcher.ui.AppListActivity
import com.easyhome.launcher.ui.ListMode
import com.easyhome.launcher.ui.ListRow
import com.easyhome.launcher.ui.subtitleFor

class AllAppsActivity : AppListActivity() {
    override fun screenTitle(): Int = R.string.all_apps_title

    override fun screenHeader(): String? = null

    override fun showSearch(): Boolean = true

    override fun extraButtonLabel(): String = getString(R.string.other_items)

    override fun onExtra() {
        startActivity(Intent(this, OtherPackagesActivity::class.java))
    }

    override fun loadRows(): List<ListRow> {
        return catalog.launchableApps(hiddenStore.hidden()).map { entry ->
            ListRow.App(
                entry = entry,
                subtitle = subtitleFor(entry, ListMode.ALL),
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

    override fun onRowAction(row: ListRow.App) {
        startActivity(AppOptionsActivity.intent(this, row.entry.packageName))
    }
}
