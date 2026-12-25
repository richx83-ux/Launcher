package com.easyhome.launcher.ui

import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.easyhome.launcher.apps.AppCatalog
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.databinding.ActivityListBinding
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

abstract class AppListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityListBinding
    private lateinit var adapter: AppListAdapter
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var generation = 0
    private var loadedOnce = false
    private var loaded: List<ListRow> = emptyList()

    protected val catalog by lazy { AppCatalog(this) }
    protected val hiddenStore by lazy { HiddenAppsStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.requestFocus()
        binding.back.setOnClickListener { finish() }
        binding.title.setText(screenTitle())
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
        }
        val header = screenHeader()
        binding.header.isVisible = !header.isNullOrBlank()
        binding.header.text = header
        binding.search.isVisible = showSearch()
        setExtraText(extraButtonLabel())
        binding.extra.setOnClickListener { onExtra() }
        adapter = AppListAdapter(
            onOpen = { row -> onRowOpen(row) },
            onAction = { row -> onRowAction(row) },
        )
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.list.itemAnimator = null
        binding.search.doAfterTextChanged { applyFilter() }
        binding.empty.setText(com.easyhome.launcher.R.string.loading)
        binding.empty.isVisible = true
        binding.list.isVisible = false
    }

    override fun onResume() {
        super.onResume()
        if (!requireAdmin()) return
        reload()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    protected fun setExtraText(text: String?) {
        binding.extra.isVisible = !text.isNullOrBlank()
        binding.extra.text = text
    }

    protected fun reload() {
        val ticket = ++generation
        try {
            executor.execute {
                val rows = try {
                    loadRows()
                } catch (e: RuntimeException) {
                    emptyList()
                }
                mainHandler.post {
                    if (isDestroyed || ticket != generation) return@post
                    loaded = rows
                    loadedOnce = true
                    applyFilter()
                }
            }
        } catch (e: RejectedExecutionException) {
            // The screen is already closing.
        }
    }

    private fun applyFilter() {
        if (!loadedOnce) return
        val query = binding.search.text?.toString().orEmpty()
        val filtered = if (!showSearch() || query.isBlank()) loaded else filterRows(loaded, query)
        adapter.submit(filtered)
        val empty = filtered.none { it is ListRow.App }
        binding.empty.isVisible = empty
        binding.list.isVisible = !empty
        if (empty) binding.empty.text = emptyMessage(query.trim())
    }

    protected abstract fun screenTitle(): Int

    protected abstract fun screenHeader(): String?

    protected abstract fun showSearch(): Boolean

    protected open fun extraButtonLabel(): String? = null

    protected open fun onExtra() {}

    protected abstract fun loadRows(): List<ListRow>

    protected abstract fun emptyMessage(query: String): String

    protected open fun onRowOpen(row: ListRow.App) {
        launchExternal(row.entry.launchIntent)
    }

    protected abstract fun onRowAction(row: ListRow.App)

    private fun filterRows(rows: List<ListRow>, query: String): List<ListRow> {
        val needle = query.trim()
        return buildList {
            var pending: ListRow.Header? = null
            for (row in rows) {
                when (row) {
                    is ListRow.Header -> pending = row
                    is ListRow.App -> {
                        val label = row.entry.label
                        val pkg = row.entry.packageName
                        val matches = label.contains(needle, ignoreCase = true) ||
                            pkg.contains(needle, ignoreCase = true)
                        if (matches) {
                            pending?.let { add(it) }
                            pending = null
                            add(row)
                        }
                    }
                }
            }
        }
    }
}
