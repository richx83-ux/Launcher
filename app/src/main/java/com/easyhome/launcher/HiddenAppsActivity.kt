package com.easyhome.launcher

import com.easyhome.launcher.ui.AppListActivity
import com.easyhome.launcher.ui.ListMode
import com.easyhome.launcher.ui.ListRow
import com.easyhome.launcher.ui.subtitleFor

class HiddenAppsActivity : AppListActivity() {
    override fun screenTitle(): Int = R.string.hidden_title

    override fun screenHeader(): String = getString(R.string.hidden_header)

    override fun showSearch(): Boolean = true

    override fun loadRows(): List<ListRow> {
        return catalog.hiddenApps(hiddenStore.hidden()).map { entry ->
            val forget = !entry.installed
            ListRow.App(
                entry = entry,
                subtitle = subtitleFor(entry, ListMode.HIDDEN),
                actionLabel = getString(if (forget) R.string.forget_hidden else R.string.show_again),
                actionDescription = getString(
                    if (forget) R.string.forget_hidden_for else R.string.show_again_for,
                    entry.label,
                ),
                section = "hidden",
            )
        }
    }

    override fun emptyMessage(query: String): String {
        return if (query.isEmpty()) {
            getString(R.string.hidden_empty)
        } else {
            getString(R.string.all_apps_no_match)
        }
    }

    override fun onRowAction(row: ListRow.App) {
        hiddenStore.show(row.entry.packageName)
        reload()
    }
}
