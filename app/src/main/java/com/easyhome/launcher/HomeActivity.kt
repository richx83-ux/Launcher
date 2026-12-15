package com.easyhome.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Outline
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.HomeIcon
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.policy.HomePins
import com.easyhome.launcher.policy.PinnedShortcutKeys
import com.easyhome.launcher.databinding.ActivityHomeBinding
import com.easyhome.launcher.databinding.ItemHomeIconBinding
import com.easyhome.launcher.policy.HomeDateLine
import com.easyhome.launcher.policy.HomeDensity
import com.easyhome.launcher.ui.launchExternal
import java.util.Calendar

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val homeAdapter = HomeIconAdapter()
    private var dragChanged = false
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
        binding.adminOpen.setOnClickListener { openAdmin() }
        binding.adminLeave.setOnClickListener {
            AdminSession.leave()
            bindAdminBar()
            bindIcons()
        }
        binding.homeIcons.layoutManager = GridLayoutManager(this, HomeDensity.LARGE_COLUMNS)
        binding.homeIcons.adapter = homeAdapter
        binding.homeIcons.isNestedScrollingEnabled = false
        ItemTouchHelper(iconDrag).attachToRecyclerView(binding.homeIcons)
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
        bindAdminBar()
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
        val icons = keys.mapNotNull { key ->
            shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
        }
        homeAdapter.submit(icons, LauncherOptionsStore(this).smallContactIcons())
    }

    private fun bindAdminBar() {
        binding.adminBar.isVisible = AdminSession.unlocked
    }

    private fun bindIcon(item: ItemHomeIconBinding, icon: HomeIcon, small: Boolean) {
        item.label.text = icon.label
        item.root.contentDescription = getString(R.string.open_app_cd, icon.label)
        if (small) {
            val iconPx = resources.getDimensionPixelSize(R.dimen.icon_home_small)
            item.icon.layoutParams = item.icon.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
            item.icon.scaleType = ImageView.ScaleType.CENTER_CROP
            item.icon.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            item.icon.clipToOutline = true
            item.label.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(R.dimen.text_home_small),
            )
            item.label.maxLines = 2
            val pad = resources.getDimensionPixelSize(R.dimen.home_small_pad)
            item.root.setPadding(pad, pad, pad, pad)
            item.root.minimumHeight = 0
            (item.label.layoutParams as ViewGroup.MarginLayoutParams).topMargin = pad / 2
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
                    bindAdminBar()
                    bindIcons()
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

    private val iconDrag = object : ItemTouchHelper.SimpleCallback(
        ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
        0,
    ) {
        override fun isLongPressDragEnabled(): Boolean = AdminSession.unlocked

        override fun getMovementFlags(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
        ): Int {
            if (!AdminSession.unlocked) return 0
            return makeMovementFlags(
                ItemTouchHelper.UP or ItemTouchHelper.DOWN or
                    ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
                0,
            )
        }

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder,
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
            val before = homeAdapter.keys()
            homeAdapter.move(from, to)
            if (homeAdapter.keys() != before) dragChanged = true
            return homeAdapter.keys() != before
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)
            if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                viewHolder.itemView.translationZ = 12f
                viewHolder.itemView.alpha = 0.92f
            }
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            viewHolder.itemView.translationZ = 0f
            viewHolder.itemView.alpha = 1f
            if (!dragChanged) return
            dragChanged = false
            PinnedHomeStore(this@HomeActivity).saveOrder(homeAdapter.keys())
        }
    }

    private inner class HomeIconAdapter : RecyclerView.Adapter<HomeIconAdapter.Holder>() {
        private val items = mutableListOf<HomeIcon>()
        private var smallContacts = false

        fun submit(icons: List<HomeIcon>, small: Boolean) {
            items.clear()
            items.addAll(icons)
            smallContacts = small
            notifyDataSetChanged()
        }

        fun keys(): List<String> = items.map { it.key }

        fun move(from: Int, to: Int) {
            val order = HomePins.reorder(keys(), from, to)
            if (order == keys()) return
            val byKey = items.associateBy { it.key }
            items.clear()
            items.addAll(order.mapNotNull { byKey[it] })
            notifyItemMoved(from, to)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val item = ItemHomeIconBinding.inflate(layoutInflater, parent, false)
            val margin = (6 * resources.displayMetrics.density).toInt()
            item.root.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { setMargins(margin, margin, margin, margin) }
            return Holder(item)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val icon = items[position]
            bindIcon(holder.item, icon, smallContacts && PinnedShortcutKeys.isShortcut(icon.key))
        }

        override fun getItemCount(): Int = items.size

        inner class Holder(val item: ItemHomeIconBinding) : RecyclerView.ViewHolder(item.root)
    }
}
