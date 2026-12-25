package com.easyhome.launcher.ui

import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.easyhome.launcher.R
import com.easyhome.launcher.databinding.ItemAppCardBinding
import com.easyhome.launcher.databinding.ItemHeaderBinding

class AppListAdapter(
    private val onOpen: (ListRow.App) -> Unit,
    private val onAction: (ListRow.App) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rows = mutableListOf<ListRow>()

    fun submit(next: List<ListRow>) {
        rows.clear()
        rows.addAll(next)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int {
        return when (rows[position]) {
            is ListRow.Header -> TYPE_HEADER
            is ListRow.App -> TYPE_APP
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemHeaderBinding.inflate(inflater, parent, false))
        } else {
            AppHolder(ItemAppCardBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is ListRow.Header -> (holder as HeaderHolder).bind(row)
            is ListRow.App -> (holder as AppHolder).bind(row)
        }
    }

    private class HeaderHolder(
        private val binding: ItemHeaderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: ListRow.Header) {
            binding.headerTitle.text = row.title
            if (Build.VERSION.SDK_INT >= 28) {
                binding.headerTitle.isAccessibilityHeading = true
            }
        }
    }

    private inner class AppHolder(
        private val binding: ItemAppCardBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: ListRow.App) {
            val context = binding.root.context
            CardBinder.bind(
                card = binding,
                label = row.entry.label,
                subtitle = row.subtitle,
                icon = row.entry.icon,
                openDescription = row.openLabel ?: context.getString(R.string.open_app_cd, row.entry.label),
                actionLabel = row.actionLabel,
                actionDescription = row.actionDescription,
                onOpen = if (row.openLabel != null || row.entry.launchIntent != null) {
                    { onOpen(row) }
                } else {
                    null
                },
                onAction = { onAction(row) },
                openLabel = row.openLabel,
            )
        }
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_APP = 1
    }
}
