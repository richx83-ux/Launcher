package com.easyhome.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.HomeIcon
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.databinding.ActivityHomeBinding
import com.easyhome.launcher.databinding.ItemHomeIconBinding
import com.easyhome.launcher.policy.HomeDateLine
import com.easyhome.launcher.policy.HomeDensity
import com.easyhome.launcher.ui.launchExternal
import java.util.Calendar

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private var holdArmed = false
    private val tick = Runnable {
        bindClock()
        scheduleTick()
    }
    private val holdUnlock = Runnable {
        holdArmed = false
        showHoldHint(false)
        promptForAdmin()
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
        val hold = View.OnTouchListener { _, event -> onClockTouch(event) }
        binding.clock.setOnTouchListener(hold)
        binding.dayDate.setOnTouchListener(hold)
        binding.switchLauncher.setOnClickListener {
            launchExternal(PackageActions.homeSettings())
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
        bindIcons()
        binding.switchLauncher.isVisible = LauncherOptionsStore(this).showSwitchLauncher()
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        cancelHold()
        super.onPause()
    }

    private fun scheduleTick() {
        val delay = 60_000L - (System.currentTimeMillis() % 60_000L) + 250L
        handler.postDelayed(tick, delay)
    }

    private fun bindClock() {
        val now = Calendar.getInstance()
        binding.clock.text = DateFormat.getTimeFormat(this).format(now.time)
        binding.dayDate.text = HomeDateLine.format(now)
    }

    private fun bindIcons() {
        val hidden = HiddenAppsStore(this).hidden()
        val catalog = HomeCatalog(packageManager)
        val pins = PinnedHomeStore(this)
        val keys = pins.displayKeys(catalog.defaultKeys(hidden))
        val shortcuts = PinnedShortcutStore(this)
        binding.homeIcons.removeAllViews()
        val icons = keys.mapNotNull { key ->
            shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
        }
        val smallContacts = LauncherOptionsStore(this).smallContactIcons()
        val (largeKeys, smallKeys) = HomeDensity.partition(icons.map { it.key }, smallContacts)
        val byKey = icons.associateBy { it.key }
        addLargeRows(largeKeys.mapNotNull { byKey[it] })
        addSmallRows(smallKeys.mapNotNull { byKey[it] })
    }

    private fun addLargeRows(icons: List<HomeIcon>) {
        icons.chunked(HomeDensity.LARGE_COLUMNS).forEach { rowIcons ->
            val row = iconRow()
            rowIcons.forEach { icon ->
                val item = ItemHomeIconBinding.inflate(layoutInflater, row, false)
                bindIcon(item, icon, small = false)
                item.root.layoutParams = weightedSlot(marginDp(6))
                row.addView(item.root)
            }
            if (rowIcons.size == 1) row.addView(spacer())
            binding.homeIcons.addView(row)
        }
    }

    /** Each cell is a 2 by 2 block, the same slot as one large icon. */
    private fun addSmallRows(icons: List<HomeIcon>) {
        if (icons.isEmpty()) return
        val cells = icons.chunked(HomeDensity.CONTACTS_PER_LARGE_ICON)
        cells.chunked(HomeDensity.LARGE_COLUMNS).forEach { rowCells ->
            val row = iconRow()
            rowCells.forEach { cellIcons -> row.addView(smallCell(cellIcons)) }
            if (rowCells.size == 1) row.addView(spacer())
            binding.homeIcons.addView(row)
        }
    }

    private fun smallCell(icons: List<HomeIcon>): LinearLayout {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = weightedSlot(marginDp(6))
        }
        icons.chunked(HomeDensity.SMALL_EDGE).forEach { pair ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }
            pair.forEach { icon ->
                val item = ItemHomeIconBinding.inflate(layoutInflater, line, false)
                bindIcon(item, icon, small = true)
                item.root.layoutParams = weightedSlot(marginDp(2))
                line.addView(item.root)
            }
            if (pair.size == 1) line.addView(spacer())
            cell.addView(line)
        }
        return cell
    }

    private fun iconRow(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    private fun weightedSlot(margin: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply { setMargins(margin, margin, margin, margin) }
    }

    private fun spacer(): View {
        return android.widget.Space(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }
    }

    private fun marginDp(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    private fun bindIcon(item: ItemHomeIconBinding, icon: HomeIcon, small: Boolean) {
        item.label.text = icon.label
        item.root.contentDescription = getString(R.string.open_app_cd, icon.label)
        if (small) {
            val iconPx = resources.getDimensionPixelSize(R.dimen.icon_home_small)
            item.icon.layoutParams = item.icon.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
            item.label.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(R.dimen.text_home_small),
            )
            item.label.maxLines = 1
            item.label.ellipsize = TextUtils.TruncateAt.END
            val pad = resources.getDimensionPixelSize(R.dimen.home_small_pad)
            item.root.setPadding(pad, pad, pad, pad)
            item.root.minimumHeight = 0
            (item.label.layoutParams as ViewGroup.MarginLayoutParams).topMargin = pad
        }
        val drawable = icon.icon ?: icon.packageName?.let { iconFor(it) }
        if (drawable == null) {
            item.icon.isVisible = false
        } else {
            item.icon.isVisible = true
            item.icon.setImageDrawable(drawable)
        }
        item.root.setOnClickListener {
            val shortcuts = PinnedShortcutStore(this)
            if (!shortcuts.launchShortcut(icon.key)) launchExternal(icon.intent)
        }
    }

    private fun iconFor(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    private fun onClockTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                holdArmed = true
                showHoldHint(true)
                handler.postDelayed(holdUnlock, AdminSession.HOLD_MS)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val releasedEarly = holdArmed && event.actionMasked == MotionEvent.ACTION_UP
                val wasUnlocked = AdminSession.unlocked
                cancelHold()
                if (releasedEarly && wasUnlocked) openAdmin()
            }
        }
        return true
    }

    private fun showHoldHint(show: Boolean) {
        if (!::binding.isInitialized) return
        binding.holdHint.isVisible = show
    }

    private fun cancelHold() {
        handler.removeCallbacks(holdUnlock)
        val wasArmed = holdArmed
        holdArmed = false
        if (wasArmed) showHoldHint(false)
    }

    private fun promptForAdmin() {
        if (AdminSession.unlocked) {
            openAdmin()
            return
        }
        val view = layoutInflater.inflate(R.layout.dialog_pin, null)
        val input = view.findViewById<EditText>(R.id.pin_input)
        val error = view.findViewById<TextView>(R.id.pin_error)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(R.string.pin_continue, null)
            .setNegativeButton(R.string.close, null)
            .create()
        dialog.setOnShowListener {
            val continueButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val submit = {
                if (AdminSession.check(input.text?.toString().orEmpty())) {
                    AdminSession.unlock()
                    dialog.dismiss()
                    openAdmin()
                } else {
                    error.isVisible = true
                    input.text?.clear()
                }
            }
            continueButton.setOnClickListener { submit() }
            input.setOnEditorActionListener { _, _, _ ->
                submit()
                true
            }
        }
        dialog.show()
        input.requestFocus()
    }

    private fun openAdmin() {
        startActivity(Intent(this, AdminActivity::class.java))
    }
}
