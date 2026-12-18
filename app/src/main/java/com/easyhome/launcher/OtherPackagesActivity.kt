package com.easyhome.launcher

import com.easyhome.launcher.ui.AppListActivity
import com.easyhome.launcher.ui.ListMode
import com.easyhome.launcher.ui.ListRow
import com.easyhome.launcher.ui.subtitleFor

class OtherPackagesActivity : AppListActivity() {
    private var showSystem = false

    override fun screenTitle(): Int = R.string.other_title

    override fun screenHeader(): String = getString(R.string.other_header)

    override fun showSearch(): Boolean = true

    override fun extraButtonLabel(): String {
        return getString(if (showSystem) R.string.hide_system_items else R.string.show_system_items)
    }

    override fun onExtra() {
        showSystem = !showSystem
        setExtraText(extraButtonLabel())
        reload()
    }

    override fun loadRows(): List<ListRow> {
        val other = catalog.otherPackages(hiddenStore.hidden())
        return buildList {
            if (other.user.isNotEmpty()) {
                add(ListRow.Header(getString(R.string.section_added), "user"))
                addAll(other.user.map { rowFor(it, "user") })
            }
            if (showSystem && other.system.isNotEmpty()) {
                add(ListRow.Header(getString(R.string.section_system), "system"))
                addAll(other.system.map { rowFor(it, "system") })
            }
        }
    }

    override fun emptyMessage(query: String): String {
        return if (query.isEmpty()) {
            getString(R.string.other_empty)
        } else {
            getString(R.string.other_no_match)
        }
    }

    override fun onRowAction(row: ListRow.App) {
        startActivity(AppOptionsActivity.intent(this, row.entry.packageName))
    }

    private fun rowFor(entry: com.easyhome.launcher.apps.AppEntry, section: String): ListRow.App {
        return ListRow.App(
            entry = entry,
            subtitle = subtitleFor(entry, ListMode.OTHER),
            actionLabel = getString(R.string.options),
            actionDescription = getString(R.string.options_for, entry.label),
            section = section,
        )
    }
}
