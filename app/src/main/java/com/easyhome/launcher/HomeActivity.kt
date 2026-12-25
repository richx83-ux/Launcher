package com.easyhome.launcher

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.database.ContentObserver
import android.content.Intent
import android.content.IntentFilter
import android.app.KeyguardManager
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.os.BatteryManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.provider.Settings
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Layout
import android.text.format.DateFormat
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.apps.HiddenAppsStore
import com.easyhome.launcher.apps.HomeCatalog
import com.easyhome.launcher.apps.HomeIcon
import com.easyhome.launcher.apps.HomeBackgroundStore
import com.easyhome.launcher.apps.HomeWifiStore
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.PackageActions
import com.easyhome.launcher.apps.PinnedHomeStore
import com.easyhome.launcher.apps.PinnedShortcutStore
import com.easyhome.launcher.apps.RingerControl
import com.easyhome.launcher.apps.SoundOffAlarm
import com.easyhome.launcher.apps.SoundOffSchedule
import com.easyhome.launcher.apps.TileSizeStore
import com.easyhome.launcher.apps.VolumeKeeper
import com.easyhome.launcher.apps.WifiControl
import com.easyhome.launcher.databinding.ActivityHomeBinding
import com.easyhome.launcher.databinding.ItemHomeIconBinding
import com.easyhome.launcher.notices.NoticeBoard
import com.easyhome.launcher.notices.NoticeReminderController
import com.easyhome.launcher.policy.NoticeReminder
import com.easyhome.launcher.policy.BatteryLevel
import com.easyhome.launcher.policy.ClockAdminGesture
import com.easyhome.launcher.policy.FullVolume
import com.easyhome.launcher.policy.HomeBackground
import com.easyhome.launcher.policy.HomeDateLine
import com.easyhome.launcher.policy.HomeGrid
import com.easyhome.launcher.policy.IconPressMenu
import com.easyhome.launcher.policy.LabelFit
import com.easyhome.launcher.policy.NoticeLines
import com.easyhome.launcher.policy.RingerSwitch
import com.easyhome.launcher.policy.SoundOffDuration
import com.easyhome.launcher.policy.SwipeLock
import com.easyhome.launcher.policy.HomeWifi
import com.easyhome.launcher.policy.WifiEnable
import com.easyhome.launcher.policy.WifiLink
import com.easyhome.launcher.policy.HomeLaunch
import com.easyhome.launcher.policy.HomePins
import com.easyhome.launcher.policy.PinnedShortcutKeys
import com.easyhome.launcher.ui.HomeBackgroundDrawable
import com.easyhome.launcher.ui.HomeRowView
import com.easyhome.launcher.ui.StatusBarChrome
import com.easyhome.launcher.ui.showNotice
import com.easyhome.launcher.ui.launchExternal
import java.util.Calendar

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private var orderedKeys: List<String> = emptyList()
    private val handler = Handler(Looper.getMainLooper())
    private val wifiControl by lazy { WifiControl(this) }
    private val homeWifi by lazy { HomeWifiStore(this) }
    private val volumeKeeper by lazy { VolumeKeeper(this) }
    private val ringerControl by lazy { RingerControl(this) }
    private val soundOffSchedule by lazy { SoundOffSchedule(this) }
    private val soundOffAlarm by lazy { SoundOffAlarm(this) }
    private var soundOffDialog: AlertDialog? = null
    private var volumeReceiverOn = false
    private var ringerReceiverOn = false
    private var screenReceiverOn = false
    private var soundButton: TextView? = null
    private var iconMenu: PopupMenu? = null
    private var heldView: View? = null
    private var heldKey: String? = null
    private var heldPackage: String? = null
    private var heldX = 0f
    private var heldY = 0f
    private var dragKey: String? = null
    private var dragFollowsFinger = false
    private var dragRawX = 0f
    private var dragRawY = 0f
    private var dragSource: View? = null
    private var dragGhost: ImageView? = null
    private var dragHighlight: View? = null
    private val tileSizes by lazy { TileSizeStore(this) }
    private var stopNotices: (() -> Unit)? = null
    private var batteryReceiverOn = false
    private var holdArmed = false
    private var tapCount = 0
    private var lastTapUptime = 0L
    private var wifiRestarting = false
    private var wifiReceiverOn = false
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private var cellularCallback: ConnectivityManager.NetworkCallback? = null
    private var mobileDataWatch: ContentObserver? = null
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
        binding.homeScroll.fitsSystemWindows = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.homeScroll) { view, insets ->
            val status = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val top = if (AdminSession.unlocked) status.top else 0
            view.setPadding(0, top, 0, 0)
            insets
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // A home screen stays open when Back is pressed.
                }
            },
        )
        binding.clock.setOnTouchListener { _, event -> onClockTouch(event, countTaps = true) }
        binding.dayDate.setOnTouchListener { _, event -> onClockTouch(event, countTaps = false) }
        binding.wifiStatus.setOnClickListener { onWifiBannerTap() }
        binding.wifiSymbol.setOnTouchListener { _, _ -> true }
        watchVolume()
        watchRinger()
        watchScreen()
        watchBattery()
        applySwipeLock()
        stopNotices = NoticeBoard.watch { feed ->
            runOnUiThread {
                if (!isDestroyed && ::binding.isInitialized) bindNotices(feed)
            }
        }
        applyChrome()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyChrome()
            applySwipeLock()
        }
    }

    override fun onDestroy() {
        stopNotices?.invoke()
        stopNotices = null
        stopWatchingVolume()
        stopWatchingRinger()
        stopWatchingScreen()
        soundOffDialog?.dismiss()
        soundOffDialog = null
        stopWatchingBattery()
        super.onDestroy()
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
        applySwipeLock()
        watchWifi()
        volumeKeeper.raiseIfLow()
        restoreSoundIfTimerEnded()
        bindSound()
        scheduleCountdown()
        bindNotices(NoticeBoard.feed)
        scheduleNoticeCountdown()
        applyChrome()
        applyHomeBackground()
    }

    private fun applyHomeBackground() {
        if (!::binding.isInitialized) return
        val picture = HomeBackgroundStore(this).load(HomeBackground.MAX_SIDE)
        if (picture == null) {
            binding.homeScroll.setBackgroundResource(R.color.background)
        } else {
            binding.homeScroll.background = HomeBackgroundDrawable(picture)
        }
        applyPictureChrome(picture != null)
    }

    /** Light halo only while a picture is the background. Plain home stays unchanged. */
    private fun applyPictureChrome(on: Boolean) {
        val halo = if (on) Color.WHITE else Color.TRANSPARENT
        val radius = if (on) 10f else 0f
        binding.clock.setShadowLayer(radius, 0f, 0f, halo)
        binding.dayDate.setShadowLayer(radius, 0f, 0f, halo)
        binding.batteryPercent.setShadowLayer(radius, 0f, 0f, halo)
        binding.batteryCharge.setShadowLayer(radius, 0f, 0f, halo)
        binding.holdHint.setShadowLayer(radius, 0f, 0f, halo)
        binding.wifiSymbol.background = if (on) {
            ContextCompat.getDrawable(this, R.drawable.bg_chrome_halo_round)
        } else {
            null
        }
        binding.batteryRow.background = if (on) {
            ContextCompat.getDrawable(this, R.drawable.bg_chrome_halo)
        } else {
            null
        }
        val pad = if (on) (4 * resources.displayMetrics.density).toInt() else 0
        binding.batteryRow.setPadding(pad, pad, pad, pad)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        handler.removeCallbacks(countdownTick)
        handler.removeCallbacks(noticeCountdownTick)
        cancelHold()
        clearHold()
        endDrag()
        iconMenu?.dismiss()
        stopWatchingWifi()
        super.onPause()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (dragKey != null) return trackDrag(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                heldX = ev.rawX
                heldY = ev.rawY
            }
            MotionEvent.ACTION_MOVE -> {
                val view = heldView
                val key = heldKey
                if (view != null && key != null && pastSlop(ev.rawX, ev.rawY)) {
                    clearHold()
                    iconMenu?.dismiss()
                    beginDrag(view, key, fingerDown = true)
                    return trackDrag(ev)
                }
            }
            MotionEvent.ACTION_UP -> {
                val view = heldView
                val key = heldKey
                val pkg = heldPackage
                if (view != null && key != null) {
                    clearHold()
                    view.isPressed = false
                    showIconMenu(view, key, pkg)
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> clearHold()
        }
        return super.dispatchTouchEvent(ev)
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
        val resolved = LinkedHashMap<String, HomeIcon>()
        for (key in keys) {
            if (key == HomePins.SOUND_OFF) continue
            val icon = shortcuts.toHomeIcon(key, hidden) ?: catalog.resolve(key, hidden) { getString(it) }
            if (icon != null) resolved[key] = icon
        }
        val shown = keys.filter { it == HomePins.SOUND_OFF || it in resolved }
        orderedKeys = shown
        val cells = ArrayList<HomeCell>(shown.size + 5)
        for (key in shown) {
            if (key == HomePins.SOUND_OFF) cells += HomeCell.Sound
            else cells += HomeCell.Launch(resolved.getValue(key))
        }
        if (AdminSession.unlocked) {
            cells += HomeCell.Settings
            cells += HomeCell.AllApps
            cells += HomeCell.Admin
            cells += HomeCell.Exit
            if (LauncherOptionsStore(this).showSwitchLauncher()) cells += HomeCell.Switch
        }
        renderCells(cells)
        binding.homeIcons.doOnLayout { fitIconLabels() }
    }

    private fun renderCells(cells: List<HomeCell>) {
        iconMenu?.dismiss()
        soundButton = null
        binding.homeIcons.removeAllViews()
        val margin = (6 * resources.displayMetrics.density).toInt()
        val gap = cellGapPx()
        for (columns in HomeGrid.pack(cells, ::isHalfCell)) {
            val row = HomeRowView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }
            for (stack in columns) {
                val column = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1f,
                    ).apply { setMargins(margin, margin, margin, margin) }
                }
                stack.forEachIndexed { index, cell ->
                    val view = placeCell(cell)
                    view.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        if (isHalfCell(cell)) gravity = Gravity.TOP
                        if (index < stack.lastIndex) bottomMargin = gap
                    }
                    column.addView(view)
                }
                row.addView(column)
            }
            if (columns.size == 1) {
                // Height must be MATCH_PARENT. A wrap-content row ignores a
                // MATCH_PARENT column when any sibling is not MATCH_PARENT, and
                // the row then collapses to the column margins. That hid Photos
                // on the everyday home, where it is the only icon on the last row.
                row.addView(android.widget.Space(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1f,
                    )
                })
            }
            binding.homeIcons.addView(row)
        }
    }

    private fun cellGapPx(): Int = (4 * resources.displayMetrics.density).toInt()

    /**
     * Shrinks a home icon name until it fits. Sound off and the clock are not
     * icon labels, so they are left alone.
     */
    private fun fitIconLabels() {
        if (!::binding.isInitialized) return
        val max = resources.getDimension(R.dimen.text_home_small)
        val min = resources.getDimension(R.dimen.text_home_min)
        val floor = resources.getDimension(R.dimen.text_home_floor)
        for (rowIndex in 0 until binding.homeIcons.childCount) {
            val row = binding.homeIcons.getChildAt(rowIndex) as? LinearLayout ?: continue
            for (columnIndex in 0 until row.childCount) {
                val column = row.getChildAt(columnIndex) as? LinearLayout ?: continue
                for (tileIndex in 0 until column.childCount) {
                    val tile = column.getChildAt(tileIndex)
                    if (tile === soundButton) continue
                    val label = tile.findViewById<TextView>(R.id.label) ?: continue
                    val heightCap = if (HomeRowView.isHalf(tile)) halfLabelHeight(tile) else 0
                    applyLabelFit(label, heightCap, max, min, floor)
                }
            }
        }
    }

    private fun halfLabelHeight(tile: View): Int {
        val params = tile.layoutParams?.height ?: 0
        val tileHeight = if (params > 0) params else tile.height
        return (tileHeight - tile.paddingTop - tile.paddingBottom).coerceAtLeast(0)
    }

    private fun applyLabelFit(
        label: TextView,
        heightCapPx: Int,
        maxPx: Float,
        minPx: Float,
        floorPx: Float,
    ) {
        val width = label.width - label.compoundPaddingLeft - label.compoundPaddingRight
        if (width <= 0) return
        val paint = label.paint
        val choice = LabelFit.choose(
            text = label.text?.toString().orEmpty(),
            widthPx = width.toFloat(),
            heightPx = heightCapPx.toFloat(),
            maxSizePx = maxPx,
            minSizePx = minPx,
            floorSizePx = floorPx,
            measureWidth = { sample, size ->
                val previous = paint.textSize
                paint.textSize = size
                val measured = paint.measureText(sample)
                paint.textSize = previous
                measured
            },
            lineHeight = { size ->
                val previous = paint.textSize
                paint.textSize = size
                val metrics = paint.fontMetrics
                val height = (metrics.bottom - metrics.top) * label.lineSpacingMultiplier + label.lineSpacingExtra
                paint.textSize = previous
                height
            },
        )
        val sameSize = kotlin.math.abs(label.textSize - choice.textSizePx) < 0.5f
        val sameLines = label.maxLines == choice.lines && label.minLines == 1 && label.ellipsize == null
        val wrapsOnSpaces = label.breakStrategy == Layout.BREAK_STRATEGY_SIMPLE &&
            label.hyphenationFrequency == Layout.HYPHENATION_FREQUENCY_NONE
        if (sameSize && sameLines && wrapsOnSpaces) return
        label.ellipsize = null
        label.breakStrategy = Layout.BREAK_STRATEGY_SIMPLE
        label.hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        label.minLines = 1
        label.maxLines = choice.lines
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, choice.textSizePx)
    }

    private fun isHalfCell(cell: HomeCell): Boolean {
        return when (cell) {
            is HomeCell.Launch -> tileSizes.isHalf(cell.icon.key, cell.icon.packageName)
            HomeCell.Sound -> true
            else -> false
        }
    }

    private fun placeCell(cell: HomeCell): View {
        if (cell is HomeCell.Sound) return createSoundButton()
        val item = ItemHomeIconBinding.inflate(layoutInflater)
        when (cell) {
            is HomeCell.Launch -> bindLaunch(item, cell.icon)
            HomeCell.Settings -> bindAction(item, R.string.settings_app, R.drawable.ic_settings) {
                launchExternal(PackageActions.deviceSettings())
            }
            HomeCell.AllApps -> bindAction(item, R.string.all_apps_tile, R.drawable.ic_apps) {
                startActivity(AllAppsActivity.openList(this))
            }
            HomeCell.Admin -> bindAction(item, R.string.admin_settings, R.drawable.ic_admin) {
                openAdmin()
            }
            HomeCell.Exit -> bindAction(item, R.string.exit_admin, R.drawable.ic_exit) {
                AdminSession.leave()
                bindIcons()
                applyChrome()
            }
            HomeCell.Switch -> bindAction(item, R.string.switch_launcher, R.drawable.ic_switch) {
                launchExternal(PackageActions.homeSettings())
            }
            HomeCell.Sound -> Unit
        }
        return item.root
    }

    private val roundIconOutline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setOval(0, 0, view.width, view.height)
        }
    }

    private fun bindLaunch(item: ItemHomeIconBinding, icon: HomeIcon) {
        item.label.text = icon.label
        item.root.contentDescription = getString(R.string.open_app_cd, icon.label)
        item.root.tag = icon.key
        val roundPhoto = PinnedShortcutKeys.isShortcut(icon.key)
        item.icon.scaleType = if (roundPhoto) {
            ImageView.ScaleType.CENTER_CROP
        } else {
            ImageView.ScaleType.FIT_CENTER
        }
        item.icon.outlineProvider = if (roundPhoto) roundIconOutline else ViewOutlineProvider.BACKGROUND
        item.icon.clipToOutline = roundPhoto
        item.icon.isVisible = true
        item.icon.setImageDrawable(
            icon.icon
                ?: icon.packageName?.let { iconFor(it) }
                ?: if (icon.key == "contacts") ContextCompat.getDrawable(this, R.drawable.ic_contacts) else null,
        )
        if (tileSizes.isHalf(icon.key, icon.packageName)) applyHalfTile(item)
        item.root.setOnClickListener {
            val shortcuts = PinnedShortcutStore(this)
            if (shortcuts.launchShortcut(icon.key)) return@setOnClickListener
            openHomeIcon(icon)
        }
        if (!AdminSession.unlocked) {
            item.root.setOnLongClickListener(null)
            item.root.setOnTouchListener(null)
            return
        }
        watchAdminPress(item.root, icon.key, icon.packageName)
    }

    /** Picture and name on one row. The picture stays at the half-icon size. */
    private fun applyHalfTile(item: ItemHomeIconBinding) {
        val row = item.root
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val padH = resources.getDimensionPixelSize(R.dimen.home_small_pad)
        val padV = resources.getDimensionPixelSize(R.dimen.home_half_pad)
        row.setPadding(padH, padV, padH, padV)
        val iconPx = resources.getDimensionPixelSize(R.dimen.icon_home_half)
        item.icon.layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
        val gap = (8 * resources.displayMetrics.density).toInt()
        item.label.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f,
        ).apply { marginStart = gap }
        item.label.minLines = 1
        item.label.maxLines = 2
        item.label.ellipsize = null
        item.label.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        item.label.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        HomeRowView.mark(row)
    }

    private fun bindAction(
        item: ItemHomeIconBinding,
        labelRes: Int,
        iconRes: Int,
        onClick: () -> Unit,
    ) {
        item.label.text = getString(labelRes)
        item.root.contentDescription = getString(labelRes)
        item.icon.scaleType = ImageView.ScaleType.FIT_CENTER
        item.icon.outlineProvider = ViewOutlineProvider.BACKGROUND
        item.icon.clipToOutline = false
        item.icon.isVisible = true
        item.icon.setImageResource(iconRes)
        item.root.setOnClickListener { onClick() }
        item.root.setOnLongClickListener(null)
        item.root.setOnTouchListener(null)
    }

    private fun watchAdminPress(view: View, key: String, packageName: String?) {
        view.setOnTouchListener(null)
        view.setOnLongClickListener {
            if (!AdminSession.unlocked || key !in orderedKeys || dragKey != null) return@setOnLongClickListener false
            heldView = view
            heldKey = key
            heldPackage = packageName
            true
        }
    }

    private fun clearHold() {
        heldView = null
        heldKey = null
        heldPackage = null
    }

    private fun pastSlop(rawX: Float, rawY: Float): Boolean {
        val slop = ViewConfiguration.get(this).scaledTouchSlop.toFloat()
        val dx = rawX - heldX
        val dy = rawY - heldY
        return dx * dx + dy * dy > slop * slop
    }

    private fun showIconMenu(anchor: View, key: String, packageName: String?): Boolean {
        if (!AdminSession.unlocked || key !in orderedKeys || dragKey != null) return false
        iconMenu?.dismiss()
        val half = key != HomePins.SOUND_OFF && tileSizes.isHalf(key, packageName)
        val actions = IconPressMenu.actions(admin = true, key = key, half = half)
        if (actions.isEmpty()) return false
        val popup = PopupMenu(this, anchor)
        iconMenu = popup
        popup.setOnDismissListener { if (iconMenu === popup) iconMenu = null }
        actions.forEachIndexed { index, action ->
            popup.menu.add(0, action.ordinal, index, menuLabel(action))
        }
        popup.setOnMenuItemClickListener { item ->
            if (!AdminSession.unlocked) return@setOnMenuItemClickListener true
            when (IconPressMenu.Action.entries.getOrNull(item.itemId)) {
                IconPressMenu.Action.MOVE -> beginDrag(anchor, key, fingerDown = false)
                IconPressMenu.Action.MAKE_HALF, IconPressMenu.Action.MAKE_FULL -> {
                    if (key != HomePins.SOUND_OFF) {
                        tileSizes.toggle(key, packageName)
                        bindIcons()
                    }
                }
                IconPressMenu.Action.HIDE -> hideFromHome(key)
                null -> return@setOnMenuItemClickListener false
            }
            true
        }
        popup.show()
        return true
    }

    private fun menuLabel(action: IconPressMenu.Action): String {
        val label = when (action) {
            IconPressMenu.Action.MOVE -> R.string.icon_menu_move
            IconPressMenu.Action.MAKE_HALF -> R.string.icon_menu_make_half
            IconPressMenu.Action.MAKE_FULL -> R.string.icon_menu_make_full
            IconPressMenu.Action.HIDE -> R.string.icon_menu_hide
        }
        return getString(label)
    }

    /** Lifts the icon immediately. The finger then drags it, including the press already down. */
    private fun beginDrag(source: View, key: String, fingerDown: Boolean) {
        if (!AdminSession.unlocked || key !in orderedKeys || dragKey != null) return
        if (source.width <= 0 || source.height <= 0) return
        dragFollowsFinger = fingerDown
        val bitmap = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        source.draw(Canvas(bitmap))
        val content = findViewById<FrameLayout>(android.R.id.content)
        val ghost = ImageView(this).apply {
            setImageBitmap(bitmap)
            layoutParams = FrameLayout.LayoutParams(bitmap.width, bitmap.height)
            elevation = 24f
        }
        content.addView(ghost)
        dragKey = key
        dragSource = source
        dragGhost = ghost
        source.alpha = 0.4f
        val loc = IntArray(2)
        source.getLocationOnScreen(loc)
        moveGhost(loc[0] + source.width / 2f, loc[1] + source.height / 2f)
        ghost.post { moveGhost(dragRawX, dragRawY) }
    }

    private fun trackDrag(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragFollowsFinger = true
                moveGhost(ev.rawX, ev.rawY)
                highlightDrop(ev.rawX, ev.rawY)
                scrollWhileDragging(ev.rawY)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragFollowsFinger) return true
                moveGhost(ev.rawX, ev.rawY)
                highlightDrop(ev.rawX, ev.rawY)
                scrollWhileDragging(ev.rawY)
            }
            MotionEvent.ACTION_UP -> if (dragFollowsFinger) dropAt(ev.rawX, ev.rawY)
            MotionEvent.ACTION_CANCEL -> endDrag()
        }
        return true
    }

    private fun moveGhost(rawX: Float, rawY: Float) {
        dragRawX = rawX
        dragRawY = rawY
        val ghost = dragGhost ?: return
        val content = ghost.parent as? View ?: return
        val loc = IntArray(2)
        content.getLocationOnScreen(loc)
        val width = ghost.layoutParams.width
        val height = ghost.layoutParams.height
        ghost.x = rawX - loc[0] - width / 2f
        ghost.y = rawY - loc[1] - height / 2f
    }

    private fun highlightDrop(rawX: Float, rawY: Float) {
        val spot = dropSpot(rawX, rawY)
        val target = spot?.let { findHomeTile(it.key) }
        if (dragHighlight === target) return
        dragHighlight?.alpha = 1f
        dragHighlight = if (target != null && target !== dragSource) target else null
        dragHighlight?.alpha = 0.75f
    }

    private fun dropAt(rawX: Float, rawY: Float) {
        val key = dragKey
        val spot = if (key == null) null else dropSpot(rawX, rawY)
        endDrag()
        if (key == null || spot == null || spot.key == key) return
        val next = HomePins.place(orderedKeys, key, spot.key, after = spot.after)
        if (next != orderedKeys) {
            PinnedHomeStore(this).saveOrder(next)
            orderedKeys = next
            bindIcons()
        }
    }

    private data class DropSpot(val key: String, val after: Boolean)

    private fun dropSpot(rawX: Float, rawY: Float): DropSpot? {
        val tile = findTileAt(binding.homeIcons, rawX, rawY)
        if (tile != null) {
            val loc = IntArray(2)
            tile.getLocationOnScreen(loc)
            val after = HomePins.dropUnder(rawY - loc[1], tile.height)
            return DropSpot(tile.tag as String, after)
        }
        val column = findColumnAt(binding.homeIcons, rawX, rawY) ?: return null
        return spotInColumn(column, rawY)
    }

    private fun findTileAt(view: View, rawX: Float, rawY: Float): View? {
        if (view is ViewGroup) {
            for (index in view.childCount - 1 downTo 0) {
                val found = findTileAt(view.getChildAt(index), rawX, rawY)
                if (found != null) return found
            }
        }
        val key = view.tag as? String ?: return null
        if (key !in orderedKeys || !containsPoint(view, rawX, rawY)) return null
        return view
    }

    private fun findColumnAt(view: View, rawX: Float, rawY: Float): LinearLayout? {
        if (!containsPoint(view, rawX, rawY)) return null
        if (view is ViewGroup) {
            for (index in view.childCount - 1 downTo 0) {
                val found = findColumnAt(view.getChildAt(index), rawX, rawY)
                if (found != null) return found
            }
        }
        val column = view as? LinearLayout ?: return null
        if (column.orientation != LinearLayout.VERTICAL || column.parent !is HomeRowView) return null
        return column
    }

    /** Empty space under a half tile still counts as a drop under the icon above it. */
    private fun spotInColumn(column: LinearLayout, rawY: Float): DropSpot? {
        var above: View? = null
        for (index in 0 until column.childCount) {
            val child = column.getChildAt(index)
            val key = child.tag as? String ?: continue
            if (key !in orderedKeys) continue
            val loc = IntArray(2)
            child.getLocationOnScreen(loc)
            if (rawY < loc[1] + child.height / 2f) return DropSpot(key, after = false)
            above = child
        }
        val last = above ?: return null
        return DropSpot(last.tag as String, after = true)
    }

    private fun findHomeTile(key: String): View? = findTagged(binding.homeIcons, key)

    private fun findTagged(view: View, key: String): View? {
        if (view.tag == key) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                val found = findTagged(view.getChildAt(index), key)
                if (found != null) return found
            }
        }
        return null
    }

    private fun containsPoint(view: View, rawX: Float, rawY: Float): Boolean {
        if (view.width <= 0 || view.height <= 0) return false
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return rawX >= loc[0] && rawX < loc[0] + view.width &&
            rawY >= loc[1] && rawY < loc[1] + view.height
    }

    private fun scrollWhileDragging(rawY: Float) {
        val scroll = binding.homeScroll
        val loc = IntArray(2)
        scroll.getLocationOnScreen(loc)
        val localY = rawY - loc[1]
        val edge = scroll.height / 5
        when {
            localY < edge -> scroll.scrollBy(0, -36)
            localY > scroll.height - edge -> scroll.scrollBy(0, 36)
        }
    }

    private fun endDrag() {
        dragSource?.alpha = 1f
        dragSource = null
        dragHighlight?.alpha = 1f
        dragHighlight = null
        dragGhost?.let { ghost -> (ghost.parent as? ViewGroup)?.removeView(ghost) }
        dragGhost = null
        dragKey = null
        dragFollowsFinger = false
    }

    private fun hideFromHome(key: String) {
        if (key == HomePins.SOUND_OFF) return
        val hidden = HiddenAppsStore(this).hidden()
        val defaults = HomeCatalog(packageManager).defaultKeys(hidden)
        PinnedHomeStore(this).unpin(key, defaults)
        bindIcons()
    }

    private fun openHomeIcon(icon: HomeIcon) {
        val target = icon.intent.component?.packageName ?: icon.packageName
        if (HomeLaunch.opensInsideHome(target, packageName)) {
            try {
                startActivity(Intent(icon.intent).setFlags(0))
            } catch (e: RuntimeException) {
                showNotice(getString(R.string.launch_failed))
            }
            return
        }
        launchExternal(icon.intent)
    }

    private fun iconFor(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    private fun onClockTouch(event: MotionEvent, countTaps: Boolean): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                holdArmed = true
                handler.postDelayed(revealHoldHint, 400)
                handler.postDelayed(holdUnlock, AdminSession.HOLD_MS)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val quick = holdArmed && event.actionMasked == MotionEvent.ACTION_UP
                val unlocked = AdminSession.unlocked
                cancelHold()
                if (!quick) return true
                if (unlocked) {
                    openAdmin()
                    return true
                }
                if (!countTaps) return true
                val now = SystemClock.uptimeMillis()
                tapCount = ClockAdminGesture.nextCount(tapCount, now - lastTapUptime)
                lastTapUptime = now
                if (ClockAdminGesture.ready(tapCount)) {
                    tapCount = 0
                    promptForAdmin()
                }
            }
        }
        return true
    }

    private val revealHoldHint = Runnable { showHoldHint(true) }

    private fun showHoldHint(show: Boolean) {
        if (!::binding.isInitialized) return
        binding.holdHint.isVisible = show
    }

    private fun cancelHold() {
        handler.removeCallbacks(holdUnlock)
        handler.removeCallbacks(revealHoldHint)
        val wasArmed = holdArmed
        holdArmed = false
        if (wasArmed) showHoldHint(false)
    }

    private val wifiReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            bindWifi()
        }
    }

    private fun watchWifi() {
        bindWifi()
        if (!wifiReceiverOn) {
            val filter = IntentFilter().apply {
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            }
            ContextCompat.registerReceiver(
                this,
                wifiReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            wifiReceiverOn = true
        }
        if (wifiCallback == null) {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = postWifi()
                override fun onLost(network: Network) = postWifi()
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = postWifi()
            }
            try {
                cm.registerDefaultNetworkCallback(callback)
                wifiCallback = callback
            } catch (e: RuntimeException) {
                // This phone has no network callback.
            }
            if (cellularCallback == null) {
                val cellular = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) = postWifi()
                    override fun onLost(network: Network) = postWifi()
                    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = postWifi()
                }
                val request = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                    .build()
                try {
                    cm.registerNetworkCallback(request, cellular)
                    cellularCallback = cellular
                } catch (e: RuntimeException) {
                    // This phone has no cellular callback.
                }
            }
        }
        if (mobileDataWatch == null) {
            val observer = object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) = postWifi()
            }
            contentResolver.registerContentObserver(
                Settings.Global.getUriFor(WifiControl.MOBILE_DATA_SETTING),
                false,
                observer,
            )
            mobileDataWatch = observer
        }
    }

    private fun stopWatchingWifi() {
        if (wifiReceiverOn) {
            try {
                unregisterReceiver(wifiReceiver)
            } catch (e: IllegalArgumentException) {
                // Already removed.
            }
            wifiReceiverOn = false
        }
        mobileDataWatch?.let { observer ->
            contentResolver.unregisterContentObserver(observer)
        }
        mobileDataWatch = null
        val cm = getSystemService(ConnectivityManager::class.java)
        val callback = wifiCallback
        wifiCallback = null
        val cellular = cellularCallback
        cellularCallback = null
        if (cm != null && callback != null) {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (e: RuntimeException) {
                // Already removed.
            }
        }
        if (cm != null && cellular != null) {
            try {
                cm.unregisterNetworkCallback(cellular)
            } catch (e: RuntimeException) {
                // Already removed.
            }
        }
    }

    private fun postWifi() {
        handler.post {
            if (!isDestroyed) {
                bindWifi()
                bindNotices(NoticeBoard.feed)
            }
        }
    }

    private fun bindWifi() {
        if (!::binding.isInitialized || wifiRestarting) return
        val radio = wifiControl.radioOn()
        val joined = wifiControl.joined()
        val working = WifiLink.greenSymbol(radio, joined)
        binding.wifiSymbol.isVisible = working
        binding.wifiSymbol.isClickable = false
        binding.wifiSymbol.isFocusable = false
        binding.wifiSymbol.imageTintList = android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.wifi_on),
        )
        val banner = HomeWifi.banner(
            radioOn = radio,
            joined = joined,
            reach = HomeWifi.reach(homeWifi.names(), wifiControl.scanSsids(), wifiControl.connectedSsid()),
            mobileDataOn = wifiControl.mobileDataOn(),
            hasMobile = wifiControl.hasMobileRadio(),
        )
        val turnOn = banner == HomeWifi.Banner.WIFI_OFF
        binding.wifiStatus.isVisible = banner != HomeWifi.Banner.HIDDEN
        binding.wifiStatus.isClickable = turnOn
        binding.wifiStatus.isFocusable = turnOn
        if (banner == HomeWifi.Banner.HIDDEN) return
        val mobile = banner == HomeWifi.Banner.MOBILE_DATA_OFF
        binding.wifiIcon.setImageResource(if (mobile) R.drawable.ic_mobile else R.drawable.ic_wifi)
        binding.wifiIcon.imageTintList = android.content.res.ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.danger),
        )
        binding.wifiMessage.isVisible = true
        binding.wifiMessage.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        val message = when (banner) {
            HomeWifi.Banner.WIFI_OFF -> R.string.wifi_off
            HomeWifi.Banner.WIFI_NOT_CONNECTED -> R.string.wifi_not_connected
            HomeWifi.Banner.MOBILE_DATA_OFF -> R.string.mobile_data_off
            HomeWifi.Banner.HIDDEN -> return
        }
        binding.wifiMessage.setText(message)
        binding.wifiStatus.contentDescription = getString(
            if (banner == HomeWifi.Banner.WIFI_OFF) R.string.wifi_off_cd else message,
        )
        binding.wifiStatus.setBackgroundResource(R.drawable.bg_banner)
    }

    private fun bindNotices(feed: NoticeLines.Feed) {
        if (!::binding.isInitialized) return
        val spot = NoticeBoard.spotlight
        val icon = binding.noticeIcon
        if (spot == null) {
            icon.isVisible = false
            icon.setOnClickListener(null)
            binding.noticeGlyph.setImageDrawable(null)
            binding.noticeLabel.text = ""
            binding.noticeCountdown.isVisible = false
            binding.noticeCountdown.text = ""
            handler.removeCallbacks(noticeCountdownTick)
            return
        }
        val call = spot.kind == NoticeLines.Kind.CALL || spot.kind == NoticeLines.Kind.MISSED
        val label = noticeLabel(spot)
        val countdown = NoticeReminder.countdown(
            NoticeReminderController.nextAt(),
            System.currentTimeMillis(),
        )
        icon.isVisible = true
        icon.setBackgroundResource(if (call) R.drawable.bg_button_danger else R.drawable.bg_card)
        icon.contentDescription = if (countdown == null) {
            label
        } else {
            getString(R.string.notice_reminder_countdown_cd, label, countdown)
        }
        binding.noticeLabel.text = label
        binding.noticeCountdown.isVisible = countdown != null
        binding.noticeCountdown.text = if (countdown == null) {
            ""
        } else {
            getString(R.string.notice_reminder_countdown, countdown)
        }
        binding.noticeCountdown.setTextColor(
            ContextCompat.getColor(this, if (call) R.color.on_danger else R.color.text_primary),
        )
        scheduleNoticeCountdown()
        binding.noticeLabel.setTextColor(
            ContextCompat.getColor(this, if (call) R.color.on_danger else R.color.text_primary),
        )
        binding.noticeGlyph.imageTintList = if (call) {
            android.content.res.ColorStateList.valueOf(ContextCompat.getColor(this, R.color.on_danger))
        } else {
            null
        }
        binding.noticeGlyph.setImageDrawable(
            if (call) {
                ContextCompat.getDrawable(this, R.drawable.ic_phone)
            } else {
                iconFor(spot.packageName) ?: ContextCompat.getDrawable(this, R.drawable.ic_chat)
            },
        )
        icon.setOnClickListener { openNotice() }
    }

    private val noticeCountdownTick = Runnable {
        if (isDestroyed) return@Runnable
        bindNotices(NoticeBoard.feed)
    }

    private fun scheduleNoticeCountdown() {
        handler.removeCallbacks(noticeCountdownTick)
        if (isDestroyed || !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            return
        }
        if (NoticeBoard.spotlight == null) return
        val delay = 1000L - (System.currentTimeMillis() % 1000L)
        handler.postDelayed(noticeCountdownTick, delay.coerceIn(200L, 1000L))
    }

    private fun noticeLabel(spot: NoticeBoard.Spotlight): String {
        return when (spot.kind) {
            NoticeLines.Kind.CALL -> if (spot.name.isNullOrBlank()) {
                getString(R.string.notice_ringing_unknown)
            } else {
                getString(R.string.notice_ringing, spot.name)
            }
            NoticeLines.Kind.MISSED -> getString(R.string.notice_missed_call)
            NoticeLines.Kind.WHATSAPP -> getString(R.string.notice_new_messages)
            NoticeLines.Kind.SMS -> getString(R.string.notice_new_sms)
        }
    }

    private fun openNotice() {
        val spot = NoticeBoard.spotlight ?: return
        val pending = spot.content ?: spot.fullScreen
        if (pending != null && sendPending(pending)) return
        val launch = when (spot.kind) {
            NoticeLines.Kind.WHATSAPP, NoticeLines.Kind.SMS ->
                packageManager.getLaunchIntentForPackage(spot.packageName)
            NoticeLines.Kind.CALL, NoticeLines.Kind.MISSED -> Intent(Intent.ACTION_DIAL)
        }
        launchExternal(launch)
    }

    private fun sendPending(pending: PendingIntent): Boolean {
        return try {
            pending.send()
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) bindBattery(intent)
        }
    }

    private fun watchBattery() {
        if (batteryReceiverOn) return
        val sticky = ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        batteryReceiverOn = true
        if (sticky != null) bindBattery(sticky)
    }

    private fun stopWatchingBattery() {
        if (!batteryReceiverOn) return
        try {
            unregisterReceiver(batteryReceiver)
        } catch (e: IllegalArgumentException) {
            // Already removed.
        }
        batteryReceiverOn = false
    }

    private fun bindBattery(intent: Intent) {
        if (!::binding.isInitialized) return
        val percent = BatteryLevel.percent(
            level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
        )
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val low = BatteryLevel.askToPlugIn(percent, pluggedIn = plugged)
        val color = ContextCompat.getColor(this, if (low) R.color.danger else R.color.text_primary)
        binding.batteryPercent.text = getString(R.string.battery_percent, percent)
        binding.batteryPercent.setTextColor(color)
        binding.batteryIcon.imageTintList = android.content.res.ColorStateList.valueOf(color)
        binding.batteryRow.contentDescription = getString(R.string.battery_cd, percent)
        binding.batteryCharge.isVisible = low
    }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            volumeKeeper.raiseIfLow()
        }
    }

    private fun watchVolume() {
        volumeKeeper.raiseIfLow()
        if (volumeReceiverOn) return
        ContextCompat.registerReceiver(
            this,
            volumeReceiver,
            IntentFilter(FullVolume.CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        volumeReceiverOn = true
    }

    private fun stopWatchingVolume() {
        if (!volumeReceiverOn) return
        try {
            unregisterReceiver(volumeReceiver)
        } catch (e: IllegalArgumentException) {
            // Already removed.
        }
        volumeReceiverOn = false
    }

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            bindSound()
        }
    }

    private fun watchRinger() {
        if (ringerReceiverOn) return
        ContextCompat.registerReceiver(
            this,
            ringerReceiver,
            IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ringerReceiverOn = true
        bindSound()
    }

    private fun stopWatchingRinger() {
        if (!ringerReceiverOn) return
        try {
            unregisterReceiver(ringerReceiver)
        } catch (e: IllegalArgumentException) {
            // Already removed.
        }
        ringerReceiverOn = false
    }

    private fun createSoundButton(): TextView {
        val button = TextView(this)
        button.gravity = Gravity.CENTER
        button.textAlignment = View.TEXT_ALIGNMENT_CENTER
        button.setText(R.string.sound_off)
        button.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            resources.getDimension(R.dimen.text_home_small),
        )
        button.setTypeface(button.typeface, Typeface.BOLD)
        button.setBackgroundResource(R.drawable.bg_card)
        button.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        button.isClickable = true
        button.isFocusable = true
        val styled = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
        button.foreground = styled.getDrawable(0)
        styled.recycle()
        button.tag = HomePins.SOUND_OFF
        HomeRowView.mark(button)
        button.setOnClickListener { onSoundOffTap() }
        if (AdminSession.unlocked) watchAdminPress(button, HomePins.SOUND_OFF, null)
        soundButton = button
        bindSound()
        return button
    }

    private fun onSoundOffTap() {
        if (RingerSwitch.silentOn(ringerControl.mode())) {
            soundOffAlarm.cancel()
            soundOffSchedule.clear()
            ringerControl.setMode(RingerSwitch.NORMAL)
            bindSound()
            scheduleCountdown()
            return
        }
        askSoundOffDuration()
    }

    private fun askSoundOffDuration() {
        if (isFinishing || soundOffDialog?.isShowing == true) return
        val view = layoutInflater.inflate(R.layout.dialog_sound_off, null)
        val dialog = AlertDialog.Builder(this).setView(view).create()
        view.findViewById<View>(R.id.sound_off_hour).setOnClickListener {
            dialog.dismiss()
            startSoundOff(SoundOffDuration.Choice.HOUR)
        }
        view.findViewById<View>(R.id.sound_off_3_hours).setOnClickListener {
            dialog.dismiss()
            startSoundOff(SoundOffDuration.Choice.HOURS_3)
        }
        view.findViewById<View>(R.id.sound_off_8_hours).setOnClickListener {
            dialog.dismiss()
            startSoundOff(SoundOffDuration.Choice.HOURS_8)
        }
        view.findViewById<View>(R.id.sound_off_until).setOnClickListener {
            dialog.dismiss()
            startSoundOff(SoundOffDuration.Choice.UNTIL_OFF)
        }
        view.findViewById<View>(R.id.sound_off_close).setOnClickListener { dialog.dismiss() }
        soundOffDialog = dialog
        dialog.setOnDismissListener { if (soundOffDialog === dialog) soundOffDialog = null }
        dialog.show()
    }

    private fun startSoundOff(choice: SoundOffDuration.Choice) {
        ringerControl.setMode(RingerSwitch.SILENT)
        val ends = SoundOffDuration.endsAt(choice, System.currentTimeMillis())
        if (ends == null) {
            soundOffAlarm.cancel()
            soundOffSchedule.clear()
        } else {
            soundOffSchedule.save(ends)
            soundOffAlarm.schedule(ends)
        }
        bindSound()
        scheduleCountdown()
    }

    private fun restoreSoundIfTimerEnded() {
        val ends = soundOffSchedule.endsAt() ?: return
        if (!SoundOffDuration.due(ends, System.currentTimeMillis())) return
        soundOffAlarm.cancel()
        soundOffSchedule.clear()
        if (RingerSwitch.silentOn(ringerControl.mode())) {
            ringerControl.setMode(RingerSwitch.NORMAL)
        }
    }

    private fun bindSound() {
        val button = soundButton ?: return
        val silent = RingerSwitch.silentOn(ringerControl.mode())
        button.setBackgroundResource(
            if (silent) R.drawable.bg_button_danger else R.drawable.bg_button_sound_on,
        )
        button.setTextColor(
            ContextCompat.getColor(this, if (silent) R.color.on_danger else R.color.on_primary),
        )
        val countdown = if (silent) {
            SoundOffDuration.countdown(soundOffSchedule.endsAt(), System.currentTimeMillis())
        } else {
            null
        }
        if (countdown == null) {
            button.setText(if (silent) R.string.sound_off else R.string.sounds_on)
            button.maxLines = 1
            button.contentDescription = getString(
                if (silent) R.string.sound_off_silent_cd else R.string.sound_off_normal_cd,
            )
        } else {
            button.text = getString(R.string.sound_off_countdown, countdown)
            button.maxLines = 2
            button.contentDescription = getString(R.string.sound_off_countdown_cd, countdown)
        }
    }

    private val countdownTick = Runnable {
        if (isDestroyed) return@Runnable
        restoreSoundIfTimerEnded()
        bindSound()
        scheduleCountdown()
    }

    private fun scheduleCountdown() {
        handler.removeCallbacks(countdownTick)
        if (isDestroyed || !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            return
        }
        val ends = soundOffSchedule.endsAt() ?: return
        if (!RingerSwitch.silentOn(ringerControl.mode())) return
        if (SoundOffDuration.due(ends, System.currentTimeMillis())) return
        val delay = 1000L - (System.currentTimeMillis() % 1000L)
        handler.postDelayed(countdownTick, delay.coerceIn(200L, 1000L))
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON) applySwipeLock()
        }
    }

    private fun watchScreen() {
        if (screenReceiverOn) return
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        screenReceiverOn = true
    }

    private fun stopWatchingScreen() {
        if (!screenReceiverOn) return
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: IllegalArgumentException) {
            // Already removed.
        }
        screenReceiverOn = false
    }

    /** Drops a swipe lock. A PIN, pattern, or password is not changed. */
    private fun applySwipeLock() {
        val km = getSystemService(KeyguardManager::class.java) ?: return
        val dismiss = SwipeLock.dismissSwipe(km.isKeyguardSecure)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(dismiss)
            if (dismiss && km.isKeyguardLocked) {
                km.requestDismissKeyguard(this, null)
            }
            return
        }
        val flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        @Suppress("DEPRECATION")
        if (dismiss) window.addFlags(flags) else window.clearFlags(flags)
    }

    private fun onWifiBannerTap() {
        if (wifiRestarting) return
        if (WifiLink.tap(wifiControl.radioOn()) != WifiLink.Tap.TURN_ON) return
        wifiRestarting = true
        binding.wifiStatus.isClickable = false
        wifiControl.applySilently(true) { radioNow ->
            handler.post {
                wifiRestarting = false
                if (isDestroyed) return@post
                bindWifi()
                val message = when (WifiEnable.result(wantedOn = true, radioNow = radioNow)) {
                    WifiEnable.Result.ON -> R.string.wifi_turned_on
                    WifiEnable.Result.FAILED -> R.string.wifi_failed
                    WifiEnable.Result.OFF -> return@post
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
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
                    bindIcons()
                    applyChrome()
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

    private fun applyChrome() {
        val admin = AdminSession.unlocked
        StatusBarChrome.apply(window, admin)
        ViewCompat.requestApplyInsets(binding.homeScroll)
    }
}

private sealed interface HomeCell {
    data class Launch(val icon: HomeIcon) : HomeCell
    data object Settings : HomeCell
    data object AllApps : HomeCell
    data object Admin : HomeCell
    data object Exit : HomeCell
    data object Switch : HomeCell
    data object Sound : HomeCell
}
