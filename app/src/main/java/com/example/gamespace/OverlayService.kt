package com.example.gamespace

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ServiceCompat
import com.example.adb.ShellStreamEvent
import com.example.data.GamePerformanceProfile
import com.example.license.LicenseManager
import com.example.license.LicenseResult
import com.example.license.LicenseTier
import com.example.overlay.FpsMetrics
import com.example.overlay.FpsMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Overlay GAME PRIME (Sidebar Edge ala ROG / Black Shark):
 * - Bilah tipis transparan di tepi kiri/kanan layar (auto-snap ke tepi saat digeser)
 * - Ketuk atau geser ke arah dalam layar untuk membuka Sidebar Gaming vertikal
 * - Memuat telemetri lengkap (FPS, CPU, GPU, RAM, Suhu, Baterai, Ping) serta kontrol
 *   RAM, Aim, DND, Hemat, Shot, DPI, Terminal mini, dan Keluar game.
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "STOP"
        const val ACTION_RUN_SCRIPT = "com.example.gamespace.ACTION_RUN_SCRIPT"
        const val ACTION_REFRESH_CROSSHAIR = "com.example.gamespace.ACTION_REFRESH_CROSSHAIR"
        @Volatile var isRunning: Boolean = false
        const val EXTRA_SCRIPT_PATHS = "script_paths"
        const val EXTRA_SESSION_TS = "session_ts"
        const val EXTRA_GAME_PKG = "game_pkg"
        const val EXTRA_KEEP_SCREEN_ON = "keep_screen_on"
        private const val WARN_TEMP_C = 40f
        private const val HOT_TEMP_C = 42f
        private const val LOW_BATTERY = 15

        private const val MAX_OUTPUT_CHARS = 12_000
        private val RED = Color.parseColor("#FF6B7A")
        private val GOLD = Color.parseColor("#F4B860")
        private val CYAN = Color.parseColor("#38BDF8")
        private val GREEN = Color.parseColor("#1EE6A3")
        private val SIDEBAR_BG = Color.argb(236, 8, 14, 20)
        private val HANDLE_BG = Color.argb(198, 8, 14, 20)
        private val CARD_BG = Color.argb(208, 15, 25, 35)
        private val FIELD_BG = Color.argb(204, 10, 17, 24)
        private val CHIP_BG = Color.argb(214, 22, 36, 50)
        private val MUTED = Color.parseColor("#8FA7B8")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var edgeHandleView: LinearLayout? = null
    private var edgeAccentBar: View? = null
    private var edgeMiniFpsText: TextView? = null
    private var crosshairView: View? = null

    @Volatile private var pingMs: Int? = null
    private var params: WindowManager.LayoutParams? = null
    private var keepScreenOn: Boolean = false
    @Volatile private var dpiChangedInOverlay: Boolean = false
    private var isDockedRight: Boolean = false

    private var dpiBarView: LinearLayout? = null
    private var crosshairBarView: LinearLayout? = null
    private var sideFlyout: LinearLayout? = null
    private var sideTitleText: TextView? = null
    private val sideMenuViews = LinkedHashMap<String, Pair<String, LinearLayout>>()
    private val sideMenuButtons = LinkedHashMap<String, TextView>()
    private var activeSideMenu: String? = null
    private var termBoxView: LinearLayout? = null

    private var statsText: TextView? = null
    private var subStatsText: TextView? = null
    private var statusLine: TextView? = null
    private var panel: LinearLayout? = null
    private var outputText: TextView? = null
    private var outputScroll: ScrollView? = null
    private var input: EditText? = null
    private var toggleBtn: TextView? = null
    private var aimChip: TextView? = null
    private var dndChip: TextView? = null
    private var saverChip: TextView? = null
    private var coolDownChip: TextView? = null
    private var focusChip: TextView? = null
    private var coolDownActive = false
    private var focusAntiNotifActive = false
    private var saverActive: Boolean = false

    private var shell: OverlayShell? = null
    private var fpsMonitor: FpsMonitor? = null
    private var statsJob: Job? = null
    private var fpsJob: Job? = null
    private var runJob: Job? = null

    private val statsReader = OverlayStatsReader()
    private var alertText: TextView? = null
    private var config = OverlayConfig()
    private var fps = 0
    private var fpsSource = "UI"
    private var tempC = 0f
    private var batteryPct = 0
    private var charging = false
    private var lowFpsStreak = 0
    private var lastHotToast = 0L
    private var sessionTs = 0L
    private var gamePkg: String? = null
    @Volatile private var detectedGamePkg: String? = null
    private var sessionStartMs = 0L
    private var maxTempC = 0f
    private val fpsSamples = ArrayList<Int>()
    private var cpu: Int? = null
    private var gpu: Int? = null
    private var panelOpen = false
    private var exiting = false
    private val output = StringBuilder()

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        if (i?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan \"Tampil di atas aplikasi lain\" untuk overlay GAME PRIME.", Toast.LENGTH_LONG).show()
            stopSelf()
            return START_NOT_STICKY
        }

        isRunning = true
        if (i?.action == ACTION_REFRESH_CROSSHAIR && root != null) {
            refreshCrosshairOverlay()
            updateToggleChipStates()
            return START_NOT_STICKY
        }

        if (root == null) {
            sessionTs = i?.getLongExtra(EXTRA_SESSION_TS, 0L) ?: 0L
            gamePkg = i?.getStringExtra(EXTRA_GAME_PKG)
            keepScreenOn = i?.getBooleanExtra(EXTRA_KEEP_SCREEN_ON, false) ?: false
            sessionStartMs = System.currentTimeMillis()
            PrimeLive.clear()
            config = PrimeStore.loadOverlayConfig(this)
            buildOverlay()
            applyAutoProfileIfEnabled(gamePkg)
            buildCrosshair()
            startMonitoring()
        }

        if (i?.action == ACTION_RUN_SCRIPT) {
            val paths = i.getStringArrayExtra(EXTRA_SCRIPT_PATHS)?.toList().orEmpty()
            if (paths.isNotEmpty()) {
                setPanelOpen(true)
                termBoxView?.visibility = View.VISIBLE
                runScriptFiles(paths)
            }
        }
        return START_NOT_STICKY
    }

    // ---------- Notifikasi foreground ----------

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel("gs", "GAME PRIME", NotificationManager.IMPORTANCE_LOW))
        }
        val stop = PendingIntent.getService(
            this, 0, Intent(this, OverlayService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val n = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "gs")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("GAME PRIME • Edge Sidebar Aktif")
                .setContentText("Geser bilah tepi di pinggir layar untuk membuka Game Sidebar")
                .addAction(Notification.Action.Builder(null, "Berhenti", stop).build())
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("GAME PRIME • Edge Sidebar Aktif")
                .setContentText("Geser bilah tepi di pinggir layar untuk membuka Game Sidebar")
                .addAction(android.R.drawable.ic_media_play, "Berhenti", stop)
                .build()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(this, 1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    // ---------- Pembuatan tampilan Edge Sidebar ----------

    private fun effectiveDensity(): Float {
        val dm = resources.displayMetrics
        val shortSide = minOf(dm.widthPixels, dm.heightPixels).toFloat()
        return (shortSide / 400f).coerceIn(0.65f, 3.2f)
    }

    private fun dp(v: Int): Int = (v * effectiveDensity()).roundToInt().coerceAtLeast(1)

    private fun spPx(v: Float): Float = v * effectiveDensity()

    private fun roundedBg(color: Int, radiusDp: Int, strokeColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }

    private fun buildEdgeSurfaceBg(expanded: Boolean): GradientDrawable {
        val r = dp(if (expanded) 16 else 12).toFloat()
        val radii = if (isDockedRight) {
            floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        } else {
            floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            setColor(if (expanded) SIDEBAR_BG else HANDLE_BG)
            setStroke(dp(1), if (expanded) Color.argb(195, 30, 230, 163) else Color.argb(205, 56, 189, 248))
        }
    }

    private fun chip(label: String, danger: Boolean = false, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setSingleLine(true)
        ellipsize = TextUtils.TruncateAt.END
        setTextColor(if (danger) RED else Color.parseColor("#ECF4F8"))
        setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10f))
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(7), dp(6), dp(7), dp(6))
        background = roundedBg(
            CHIP_BG, 8,
            if (danger) Color.argb(195, 255, 107, 122) else Color.argb(115, 65, 102, 130)
        )
        setOnClickListener { onClick() }
    }

    private fun sectionLabel(title: String): TextView = TextView(this).apply {
        text = title
        setTextColor(MUTED)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(6), 0, dp(3))
    }

    private fun buildOverlay() {
        wm = getSystemService(WindowManager::class.java)
        val ctx: Context = this

        val rootView = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = buildEdgeSurfaceBg(expanded = false)
            elevation = dp(12).toFloat()
        }

        // --- 1. Bilah Tepi Tipis (Collapsed Edge Handle ala ROG / Black Shark) ---
        val handle = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(76))
            setPadding(dp(3), dp(8), dp(3), dp(8))
        }
        edgeHandleView = handle

        val accentBar = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(3), dp(46))
            background = roundedBg(GREEN, 4)
        }
        edgeAccentBar = accentBar

        val miniFps = TextView(ctx).apply {
            text = "⚡"
            gravity = Gravity.CENTER
            setTextColor(GREEN)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(8.5f))
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(2) }
        }
        edgeMiniFpsText = miniFps

        handle.addView(accentBar)
        handle.addView(miniFps)
        rootView.addView(handle)

        // --- 2. Sidebar Gaming Vertikal (Expanded ROG / Black Shark Panel) ---
        val sidebarWidth = dp(248)
        val panelView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(sidebarWidth, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(dp(11), dp(10), dp(11), dp(10))
            visibility = View.GONE
        }

        // Header Sidebar: Judul + Tombol Lipat (‹) + Tutup Overlay (×)
        val headerRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val headerTitle = TextView(ctx).apply {
            text = "⚡ GAME PRIME"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(12f))
            typeface = Typeface.DEFAULT_BOLD
            setSingleLine(true)
        }
        val collapseChip = chip("‹") { setPanelOpen(false) }.apply {
            setPadding(dp(9), dp(4), dp(9), dp(4))
        }
        toggleBtn = collapseChip
        val closeChip = chip("×", danger = true) { stopSelf() }.apply {
            setPadding(dp(9), dp(4), dp(9), dp(4))
        }
        headerRow.addView(headerTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(collapseChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        headerRow.addView(closeChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        panelView.addView(headerRow)

        // Kartu Telemetri Real-Time
        val telemetryCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(CARD_BG, 10, Color.argb(110, 56, 189, 248))
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val stats = TextView(ctx).apply {
            setTextColor(GREEN)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(config.textSizeSp.toFloat().coerceIn(9.5f, 12.5f)))
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            text = "FPS -- • CPU -- • RAM --"
        }
        statsText = stats

        val subStats = TextView(ctx).apply {
            setTextColor(MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
            typeface = Typeface.MONOSPACE
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            text = "GPU -- • --°C • PING --"
            setPadding(0, dp(2), 0, 0)
        }
        subStatsText = subStats

        val alert = TextView(ctx).apply {
            setTextColor(GOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
            typeface = Typeface.DEFAULT_BOLD
            setSingleLine(true)
            visibility = View.GONE
            setPadding(0, dp(3), 0, 0)
        }
        alert.setOnClickListener { quickToggleCoolDown() }
        alertText = alert

        telemetryCard.addView(stats)
        telemetryCard.addView(subStats)
        telemetryCard.addView(alert)
        panelView.addView(telemetryCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) })

        // Tab Switcher ringkas (Kontrol | Tools | Shell) agar tidak penuh
        val kontrolContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.VISIBLE
        }
        val toolsContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val shellContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        lateinit var tabKontrolBtn: TextView
        lateinit var tabToolsBtn: TextView
        lateinit var tabShellBtn: TextView

        fun selectOverlayTab(index: Int) {
            closeSideMenu()
            kontrolContainer.visibility = if (index == 0) View.VISIBLE else View.GONE
            toolsContainer.visibility = if (index == 1) View.VISIBLE else View.GONE
            shellContainer.visibility = if (index == 2) View.VISIBLE else View.GONE
            styleToggle(tabKontrolBtn, index == 0, GREEN)
            styleToggle(tabToolsBtn, index == 1, CYAN)
            styleToggle(tabShellBtn, index == 2, GOLD)
            if (index != 2) setWindowFocusable(false)
        }

        val tabRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(7), 0, dp(2))
        }
        tabKontrolBtn = chip("Kontrol") { selectOverlayTab(0) }
        tabToolsBtn = chip("Tools") { selectOverlayTab(1) }
        tabShellBtn = chip("Shell") { selectOverlayTab(2) }
        styleToggle(tabKontrolBtn, true, GREEN)
        tabRow.addView(tabKontrolBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tabRow.addView(tabToolsBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        tabRow.addView(tabShellBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        panelView.addView(tabRow)

        val bodyScroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
        }
        val bodyCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(2))
        }

        // ---------- TAB 1: KONTROL CEPAT ----------
        val row1 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val aimBtn = chip("Aim") { quickToggleCrosshair() }
        val dndBtn = chip("DND") { quickToggleDnd() }
        aimChip = aimBtn
        dndChip = dndBtn
        row1.addView(chip("RAM") { quickCleanRam() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row1.addView(aimBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        row1.addView(dndBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        kontrolContainer.addView(row1)

        val row2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val saverBtn = chip("Hemat") { quickSaverProfile() }
        saverChip = saverBtn
        row2.addView(saverBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row2.addView(chip("Shot") { quickScreenshot() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        row2.addView(chip("Keluar", danger = true) { exitGame() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        kontrolContainer.addView(row2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        val row3 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val coolBtn = chip("Adem") { quickToggleCoolDown() }
        val focusBtn = chip("Fokus") { quickToggleFocusAntiNotif() }
        coolDownChip = coolBtn
        focusChip = focusBtn
        row3.addView(coolBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row3.addView(focusBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        row3.addView(chip("Reset DNS") { quickResetDns() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        kontrolContainer.addView(row3, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        val dpiToggle = chip("Atur DPI ▸") { toggleSideMenu("dpi") }
        sideMenuButtons["dpi"] = dpiToggle
        kontrolContainer.addView(dpiToggle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        val chToggle = chip("Atur Crosshair ▸") { toggleSideMenu("crosshair") }
        sideMenuButtons["crosshair"] = chToggle
        kontrolContainer.addView(chToggle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        bodyCol.addView(kontrolContainer)

        // ---------- TAB 2: TOOLS GAMING (Semua fitur Tools kecuali Thermal Guard & Tekstur) ----------
        val hyperBtn = chip("HyperBoost ▸") { toggleSideMenu("hyper") }
        val artBtn = chip("ART ▸") { toggleSideMenu("art") }
        val freezeBtn = chip("Freeze BG ▸") { toggleSideMenu("freeze") }
        sideMenuButtons["hyper"] = hyperBtn
        sideMenuButtons["art"] = artBtn
        sideMenuButtons["freeze"] = freezeBtn

        val boostToolsRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        boostToolsRow.addView(hyperBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        boostToolsRow.addView(artBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        boostToolsRow.addView(freezeBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        toolsContainer.addView(boostToolsRow)

                val sensiBtn = chip("Sensi X+Y ▸") { toggleSideMenu("sensi") }
        val touchBtn = chip("Touch ▸") { toggleSideMenu("touch") }
        val hzBtn = chip("Hz & Perf ▸") { toggleSideMenu("hz") }
        sideMenuButtons["sensi"] = sensiBtn
        sideMenuButtons["touch"] = touchBtn
        sideMenuButtons["hz"] = hzBtn

        val toolsRow2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        toolsRow2.addView(sensiBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        toolsRow2.addView(touchBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        toolsRow2.addView(hzBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        toolsContainer.addView(toolsRow2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        val dnsBtn = chip("DNS ▸") { toggleSideMenu("dns") }
        val animBtn = chip("Anim ▸") { toggleSideMenu("anim") }
        sideMenuButtons["dns"] = dnsBtn
        sideMenuButtons["anim"] = animBtn

        val toolsRow3 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        toolsRow3.addView(dnsBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        toolsRow3.addView(animBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })
        toolsContainer.addView(toolsRow3, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        bodyCol.addView(toolsContainer)

        // ---------- TAB 3: SHELL / TERMINAL MINI ----------
        val termBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.VISIBLE
        }
        termBoxView = termBox

        val outTv = TextView(ctx).apply {
            setTextColor(Color.parseColor("#F2F2F5"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(false)
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        outputText = outTv
        val scroll = ScrollView(ctx).apply {
            background = roundedBg(FIELD_BG, 7, Color.argb(65, 255, 255, 255))
            addView(outTv)
        }
        outputScroll = scroll
        termBox.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(88)))

        val cmdRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val cmdInput = EditText(ctx).apply {
            hint = "perintah shell…"
            setHintTextColor(MUTED)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            typeface = Typeface.MONOSPACE
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND
            background = roundedBg(FIELD_BG, 7, Color.argb(85, 255, 255, 255))
            setPadding(dp(7), dp(5), dp(7), dp(5))
            setOnTouchListener { v, ev ->
                if (ev.action == MotionEvent.ACTION_DOWN) setWindowFocusable(true)
                v.onTouchEvent(ev)
            }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    submitCommand()
                    true
                } else false
            }
        }
        input = cmdInput
        cmdRow.addView(cmdInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        cmdRow.addView(
            chip("Run") { submitCommand() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) }
        )
        cmdRow.addView(
            chip("Stop", danger = true) { stopRunning() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) }
        )
        termBox.addView(cmdRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(5) })

        val statusTv = TextView(ctx).apply {
            setTextColor(CYAN)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            text = "Siap"
            setPadding(0, dp(5), 0, 0)
        }
        statusLine = statusTv

        shellContainer.addView(termBox)
        shellContainer.addView(statusTv)
        bodyCol.addView(shellContainer)

        bodyScroll.addView(bodyCol)
        panelView.addView(bodyScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })

        panel = panelView
        rootView.addView(panelView)

        // --- 3. Sub-Menu Samping (Flyout untuk fitur dengan banyak opsi) ---
        val flyoutView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(SIDEBAR_BG, 14, Color.argb(195, 56, 189, 248))
            setPadding(dp(10), dp(9), dp(10), dp(10))
            visibility = View.GONE
        }
        sideFlyout = flyoutView

        val flyoutHeader = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val flyoutTitle = TextView(ctx).apply {
            text = "Pengaturan"
            setTextColor(CYAN)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
            typeface = Typeface.DEFAULT_BOLD
            setSingleLine(true)
        }
        sideTitleText = flyoutTitle
        val flyoutClose = chip("×", danger = true) { closeSideMenu() }.apply {
            setPadding(dp(8), dp(3), dp(8), dp(3))
        }
        flyoutHeader.addView(flyoutTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        flyoutHeader.addView(flyoutClose)
        flyoutView.addView(flyoutHeader)

        val flyoutScroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
        }
        val flyoutBody = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        fun addChipRow(parent: LinearLayout, items: List<Pair<String, () -> Unit>>, topDp: Int = 4) {
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            items.forEachIndexed { idx, (lbl, act) ->
                row.addView(
                    chip(lbl, onClick = act),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) marginStart = dp(4)
                    }
                )
            }
            parent.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(topDp)
                }
            )
        }

        // Konten Flyout: Atur Crosshair
        val chBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        crosshairBarView = chBar
        chBar.addView(sectionLabel("BENTUK RETICLE"))
        addChipRow(chBar, listOf(
            "Titik" to { updateOverlayCrosshair { it.copy(enabled = true, style = 0) } },
            "Plus (+)" to { updateOverlayCrosshair { it.copy(enabled = true, style = 1) } },
            "Lingkar" to { updateOverlayCrosshair { it.copy(enabled = true, style = 2) } }
        ), topDp = 2)
        addChipRow(chBar, listOf(
            "Silang (✕)" to { updateOverlayCrosshair { it.copy(enabled = true, style = 3) } },
            "T-Aim" to { updateOverlayCrosshair { it.copy(enabled = true, style = 4) } }
        ))

        chBar.addView(sectionLabel("UKURAN"))
        addChipRow(chBar, listOf(
            "Kecil" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 12) } },
            "Sedang" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 18) } },
            "Besar" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 26) } },
            "XL" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 32) } }
        ), topDp = 2)

        chBar.addView(sectionLabel("TEBAL & KONTRAS"))
        addChipRow(chBar, listOf(
            "Tipis" to { updateOverlayCrosshair { it.copy(enabled = true, thicknessDp = 1) } },
            "Normal" to { updateOverlayCrosshair { it.copy(enabled = true, thicknessDp = 2) } },
            "Tebal" to { updateOverlayCrosshair { it.copy(enabled = true, thicknessDp = 3) } },
            "Outline" to { updateOverlayCrosshair { it.copy(enabled = true, outlineEnabled = !it.outlineEnabled) } }
        ), topDp = 2)

        chBar.addView(sectionLabel("WARNA"))
        addChipRow(chBar, listOf(
            "Hijau" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#00FF88") } },
            "Merah" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#FF3B30") } },
            "Cyan" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#00E5FF") } }
        ), topDp = 2)
        addChipRow(chBar, listOf(
            "Kuning" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#FFD60A") } },
            "Putih" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#FFFFFF") } },
            "Ungu" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#D946EF") } }
        ))

        chBar.addView(sectionLabel("GESER POSISI (PX)"))
        addChipRow(chBar, listOf(
            "←" to { updateOverlayCrosshair { it.copy(enabled = true, offsetX = (it.offsetX - 2).coerceIn(-24, 24)) } },
            "↑" to { updateOverlayCrosshair { it.copy(enabled = true, offsetY = (it.offsetY - 2).coerceIn(-24, 24)) } },
            "↓" to { updateOverlayCrosshair { it.copy(enabled = true, offsetY = (it.offsetY + 2).coerceIn(-24, 24)) } },
            "→" to { updateOverlayCrosshair { it.copy(enabled = true, offsetX = (it.offsetX + 2).coerceIn(-24, 24)) } },
            "0,0" to { updateOverlayCrosshair { it.copy(enabled = true, offsetX = 0, offsetY = 0) } }
        ), topDp = 2)
        flyoutBody.addView(chBar)

        // Konten Flyout: Atur DPI
        val dpiBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        dpiBarView = dpiBar
        dpiBar.addView(sectionLabel("PRESET DPI CEPAT"))
        addChipRow(dpiBar, listOf(
            "Reset" to { applyLiveDpi(null) },
            "500dp" to { applyLiveDpi(500) },
            "600dp" to { applyLiveDpi(600) },
            "720dp" to { applyLiveDpi(720) }
        ), topDp = 2)
        dpiBar.addView(sectionLabel("CUSTOM DPI (320–1200)"))
        val dpiCustomRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dpiInput = EditText(ctx).apply {
            hint = "contoh: 540"
            setHintTextColor(MUTED)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10f))
            typeface = Typeface.MONOSPACE
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_NUMBER
            background = roundedBg(FIELD_BG, 7, Color.argb(85, 255, 255, 255))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnTouchListener { v, ev ->
                if (ev.action == MotionEvent.ACTION_DOWN) setWindowFocusable(true)
                v.onTouchEvent(ev)
            }
        }
        dpiCustomRow.addView(dpiInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        dpiCustomRow.addView(
            chip("Terapkan") {
                val v = dpiInput.text?.toString()?.trim()?.toIntOrNull()
                if (v != null && v in 320..1200) {
                    setWindowFocusable(false)
                    applyLiveDpi(v)
                } else {
                    appendOutput("Masukkan angka DPI 320–1200.\n")
                }
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) }
        )
        dpiBar.addView(dpiCustomRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
        flyoutBody.addView(dpiBar)

        sideMenuViews.clear()
        sideMenuViews["crosshair"] = "Atur Crosshair" to chBar
        sideMenuViews["dpi"] = "Atur DPI" to dpiBar

        fun buildToolsFlyout(
            key: String,
            title: String,
            section: String,
            rows: List<List<Pair<String, () -> Unit>>>
        ) {
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
            }
            box.addView(sectionLabel(section))
            rows.forEachIndexed { idx, rItems ->
                addChipRow(box, rItems, topDp = if (idx == 0) 2 else 4)
            }
            flyoutBody.addView(box)
            sideMenuViews[key] = title to box
        }

        buildToolsFlyout(
            key = "hyper",
            title = "HyperBoost Ultra",
            section = "MODE BOOST PERFORMA",
            rows = listOf(
                listOf(
                    "Ultra" to {
                        runOverlayToolCommand(
                            "HyperBoost Ultra",
                            "settings put system pointer_speed 7; settings put secure long_press_timeout 180; cmd power set-fixed-performance-mode-enabled true; pm trim-caches 999G"
                        )
                    },
                    "Balanced" to {
                        runOverlayToolCommand(
                            "HyperBoost Balanced",
                            "settings put system pointer_speed 4; settings put secure long_press_timeout 220; cmd power set-fixed-performance-mode-enabled false"
                        )
                    },
                    "Reset" to {
                        runOverlayToolCommand(
                            "Reset HyperBoost",
                            "settings put system pointer_speed 0; settings put secure long_press_timeout 400; cmd power set-fixed-performance-mode-enabled false"
                        )
                    }
                )
            )
        )

        buildToolsFlyout(
            key = "art",
            title = "ART Native Compiler",
            section = "OPTIMASI KOMPILASI GAME",
            rows = listOf(
                listOf(
                    "Speed Profile" to {
                        val pkg = gamePkg ?: detectedGamePkg
                        val cmd = if (!pkg.isNullOrBlank()) "cmd package compile -m speed-profile -f $pkg" else "cmd package bg-dexopt-job"
                        runOverlayToolCommand("ART Speed Profile", cmd)
                    },
                    "Full Speed" to {
                        val pkg = gamePkg ?: detectedGamePkg
                        val cmd = if (!pkg.isNullOrBlank()) "cmd package compile -m speed -f $pkg" else "cmd package bg-dexopt-job"
                        runOverlayToolCommand("ART Full Speed", cmd)
                    }
                ),
                listOf(
                    "Everything" to {
                        val pkg = gamePkg ?: detectedGamePkg
                        val cmd = if (!pkg.isNullOrBlank()) "cmd package compile -m everything -f $pkg" else "cmd package bg-dexopt-job"
                        runOverlayToolCommand("ART Everything", cmd)
                    },
                    "Dexopt All" to {
                        runOverlayToolCommand("ART Bg-Dexopt", "cmd package bg-dexopt-job")
                    }
                )
            )
        )

        buildToolsFlyout(
            key = "freeze",
            title = "Background Freezer",
            section = "BERSIHKAN PROSES & CACHE",
            rows = listOf(
                listOf(
                    "Kill + Trim" to { runOverlayToolCommand("Freeze + Trim", "am kill-all; pm trim-caches 999G") },
                    "Kill BG" to { runOverlayToolCommand("Kill Background", "am kill-all") },
                    "Trim Cache" to { runOverlayToolCommand("Trim Cache", "pm trim-caches 999G") }
                )
            )
        )

        buildToolsFlyout(
            key = "sensi",
            title = "Sensitivitas X + Y",
            section = "PRESET SENSITIVITAS",
            rows = listOf(
                listOf(
                    "1:1" to { runOverlayToolCommand("Sensi X+Y 1:1", "settings put system pointer_speed 3; settings put secure long_press_timeout 220") },
                    "HS Drag" to { runOverlayToolCommand("Sensi X+Y Headshot", "settings put system pointer_speed 5; settings put secure long_press_timeout 160; settings put secure multi_press_timeout 160") },
                    "Flick" to { runOverlayToolCommand("Sensi X+Y Flick", "settings put system pointer_speed 5; settings put secure long_press_timeout 170") }
                ),
                listOf(
                    "Ultra" to { runOverlayToolCommand("Sensi X+Y Ultra", "settings put system pointer_speed 7; settings put secure long_press_timeout 120; settings put secure multi_press_timeout 120") },
                    "Reset" to { runOverlayToolCommand("Reset Sensi X+Y", "settings put system pointer_speed 0; settings put secure long_press_timeout 400") }
                )
            )
        )

        buildToolsFlyout(
            key = "touch",
            title = "Touch Response",
            section = "KECEPATAN SENTUHAN",
            rows = listOf(
                listOf(
                    "Normal" to { runOverlayToolCommand("Touch Normal", "settings put system pointer_speed 0; settings put secure long_press_timeout 400") },
                    "Fast" to { runOverlayToolCommand("Touch Fast", "settings put system pointer_speed 4; settings put secure long_press_timeout 200") },
                    "Pro" to { runOverlayToolCommand("Touch Pro", "settings put system pointer_speed 7; settings put secure long_press_timeout 150") }
                )
            )
        )

        buildToolsFlyout(
            key = "hz",
            title = "Refresh Rate & Perf",
            section = "MODE PERFORMA & LAYAR",
            rows = listOf(
                listOf(
                    "Perf ON" to { runOverlayToolCommand("Fixed Perf ON", "cmd power set-fixed-performance-mode-enabled true") },
                    "60Hz" to { runOverlayToolCommand("Lock 60Hz", "settings put system min_refresh_rate 60.0; settings put system peak_refresh_rate 60.0") },
                    "90Hz" to { runOverlayToolCommand("Lock 90Hz", "settings put system min_refresh_rate 90.0; settings put system peak_refresh_rate 90.0") }
                ),
                listOf(
                    "120Hz" to { runOverlayToolCommand("Lock 120Hz", "settings put system min_refresh_rate 120.0; settings put system peak_refresh_rate 120.0") },
                    "Auto" to { runOverlayToolCommand("Reset Hz & Perf", "cmd power set-fixed-performance-mode-enabled false; settings delete system min_refresh_rate; settings delete system peak_refresh_rate") }
                )
            )
        )

        buildToolsFlyout(
            key = "dns",
            title = "DNS Gaming",
            section = "PRIVATE DNS",
            rows = listOf(
                listOf(
                    "1.1.1.1" to { runOverlayToolCommand("DNS Cloudflare", "settings put global private_dns_mode hostname; settings put global private_dns_specifier one.one.one.one") },
                    "8.8.8.8" to { runOverlayToolCommand("DNS Google", "settings put global private_dns_mode hostname; settings put global private_dns_specifier dns.google") }
                ),
                listOf(
                    "AdGuard" to { runOverlayToolCommand("DNS AdGuard", "settings put global private_dns_mode hostname; settings put global private_dns_specifier dns.adguard.com") },
                    "Auto" to { runOverlayToolCommand("DNS Auto", "settings put global private_dns_mode opportunistic") },
                    "Reset 1-Tap" to { quickResetDns() }
                )
            )
        )

        buildToolsFlyout(
            key = "anim",
            title = "Skala Animasi",
            section = "KECEPATAN TRANSISI UI",
            rows = listOf(
                listOf(
                    "0.0x" to { runOverlayToolCommand("Animasi 0.0x", "settings put global window_animation_scale 0.0; settings put global transition_animation_scale 0.0; settings put global animator_duration_scale 0.0") },
                    "0.5x" to { runOverlayToolCommand("Animasi 0.5x", "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5") },
                    "1.0x" to { runOverlayToolCommand("Animasi 1.0x", "settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0") }
                )
            )
        )

        flyoutScroll.addView(flyoutBody)
        flyoutView.addView(
            flyoutScroll,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )
        rootView.addView(flyoutView)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = dp(72)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }
        params = lp

        // Gesture bilah tepi: ketuk / geser ke dalam untuk buka; geser vertikal / lempar sisi untuk auto-snap
        handle.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            private var moved = false

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val p = params ?: return false
                val screenW = resources.displayMetrics.widthPixels
                val screenH = resources.displayMetrics.heightPixels
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = p.x; startY = p.y
                        touchX = e.rawX; touchY = e.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - touchX).roundToInt()
                        val dy = (e.rawY - touchY).roundToInt()
                        if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                        p.x = (startX + dx).coerceIn(0, (screenW - dp(22)).coerceAtLeast(0))
                        p.y = (startY + dy).coerceIn(dp(12), (screenH - dp(84)).coerceAtLeast(dp(24)))
                        runCatching { wm.updateViewLayout(rootView, p) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = e.rawX - touchX
                        val dy = e.rawY - touchY
                        val swipedInward = (!isDockedRight && dx > dp(24) && abs(dx) > abs(dy)) ||
                            (isDockedRight && dx < -dp(24) && abs(dx) > abs(dy))
                        if (!moved || swipedInward) {
                            setPanelOpen(true)
                        } else {
                            isDockedRight = e.rawX > (screenW / 2f)
                            snapToEdge(expanded = false)
                        }
                        return true
                    }
                }
                return false
            }
        })

        // Gesture header sidebar: geser vertikal atau geser keluar ke tepi untuk melipat kembali
        headerRow.setOnTouchListener(object : View.OnTouchListener {
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val p = params ?: return false
                val screenH = resources.displayMetrics.heightPixels
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startY = p.y
                        touchX = e.rawX; touchY = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dy = (e.rawY - touchY).roundToInt()
                        p.y = (startY + dy).coerceIn(dp(8), (screenH - dp(120)).coerceAtLeast(dp(24)))
                        runCatching { wm.updateViewLayout(rootView, p) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = e.rawX - touchX
                        val dy = e.rawY - touchY
                        val swipedOutward = (!isDockedRight && dx < -dp(32) && abs(dx) > abs(dy)) ||
                            (isDockedRight && dx > dp(32) && abs(dx) > abs(dy))
                        if (swipedOutward) {
                            setPanelOpen(false)
                        }
                        return true
                    }
                }
                return false
            }
        })

        root = rootView
        wm.addView(rootView, lp)
    }

    private fun hasTier(required: LicenseTier): Boolean {
        val res = LicenseManager.get(this).state.value
        val tier = (res as? LicenseResult.Valid)?.info?.tier ?: return false
        return tier.code >= required.code
    }

    private fun toggleSideMenu(menu: String) {
        val required = when (menu) {
            "dpi", "crosshair" -> LicenseTier.STANDARD
            "hyper", "art", "freeze", "touch", "hz", "dns", "anim" -> LicenseTier.PRO
            else -> null
        }
        if (required != null && !hasTier(required)) {
            val msg = "Khusus Key ${required.label}. Upgrade lisensi untuk membuka menu ini."
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            appendOutput("$msg\n")
            return
        }
        if (activeSideMenu == menu) {
            closeSideMenu()
            return
        }
        val entry = sideMenuViews[menu] ?: return
        activeSideMenu = menu
        sideTitleText?.text = entry.first
        sideMenuViews.forEach { (k, pair) ->
            pair.second.visibility = if (k == menu) View.VISIBLE else View.GONE
        }
        sideMenuButtons.forEach { (k, btn) ->
            styleToggle(btn, k == menu, if (k == "crosshair") GREEN else CYAN)
        }
        sideFlyout?.visibility = View.VISIBLE
        snapToEdge(expanded = true)
    }

    private fun closeSideMenu() {
        activeSideMenu = null
        sideFlyout?.visibility = View.GONE
        sideMenuViews.values.forEach { it.second.visibility = View.GONE }
        sideMenuButtons.values.forEach { styleToggle(it, false, CYAN) }
        if (panelOpen) snapToEdge(expanded = true)
    }

    private fun snapToEdge(expanded: Boolean) {
        val lp = params ?: return
        val r = root ?: return
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val panelW = dp(248).coerceAtMost(screenW - dp(24))
        val flyoutOpen = expanded && activeSideMenu != null
        val flyoutW = if (flyoutOpen) dp(224).coerceAtMost((screenW - panelW - dp(20)).coerceAtLeast(dp(168))) else 0
        val totalW = if (expanded) panelW + (if (flyoutOpen) flyoutW + dp(8) else 0) else dp(22)

        if (expanded) {
            r.background = null
            panel?.background = buildEdgeSurfaceBg(true)
            panel?.layoutParams = LinearLayout.LayoutParams(panelW, LinearLayout.LayoutParams.WRAP_CONTENT)
            val fly = sideFlyout
            if (fly != null) {
                val flyLp = LinearLayout.LayoutParams(flyoutW, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (isDockedRight) marginEnd = dp(8) else marginStart = dp(8)
                }
                fly.layoutParams = flyLp
                val pIdx = r.indexOfChild(panel)
                val fIdx = r.indexOfChild(fly)
                if (pIdx >= 0 && fIdx >= 0) {
                    if (isDockedRight && fIdx > pIdx) {
                        r.removeView(fly)
                        r.addView(fly, pIdx)
                    } else if (!isDockedRight && fIdx < pIdx) {
                        r.removeView(fly)
                        r.addView(fly)
                    }
                }
            }
        } else {
            r.background = buildEdgeSurfaceBg(false)
        }

        toggleBtn?.text = if (isDockedRight) "›" else "‹"
        lp.width = if (expanded) totalW else WindowManager.LayoutParams.WRAP_CONTENT
        lp.x = if (isDockedRight) (screenW - totalW).coerceAtLeast(0) else 0
        lp.y = lp.y.coerceIn(dp(8), (screenH - dp(84)).coerceAtLeast(dp(24)))
        runCatching { wm.updateViewLayout(r, lp) }
    }

    private fun setPanelOpen(open: Boolean) {
        panelOpen = open
        edgeHandleView?.visibility = if (open) View.GONE else View.VISIBLE
        panel?.visibility = if (open) View.VISIBLE else View.GONE
        if (!open) {
            activeSideMenu = null
            sideFlyout?.visibility = View.GONE
            sideMenuViews.values.forEach { it.second.visibility = View.GONE }
            sideMenuButtons.values.forEach { styleToggle(it, false, CYAN) }
        }
        val lp = params ?: return
        if (!open) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        snapToEdge(expanded = open)
    }

    private fun setWindowFocusable(focusable: Boolean) {
        val lp = params ?: return
        lp.flags = if (focusable) {
            lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { root?.let { wm.updateViewLayout(it, lp) } }
    }

    private fun hideKeyboard() {
        val e = input ?: return
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(e.windowToken, 0)
        e.clearFocus()
    }

    private fun submitCommand() {
        val cmd = input?.text?.toString()?.trim().orEmpty()
        if (cmd.isEmpty()) return
        input?.setText("")
        hideKeyboard()
        setWindowFocusable(false)
        runCommand(cmd)
    }

    private fun appendOutput(text: String) {
        output.append(text)
        if (output.length > MAX_OUTPUT_CHARS) output.delete(0, output.length - MAX_OUTPUT_CHARS)
        outputText?.text = output.toString()
        val lastLine = text.trim().lineSequence().lastOrNull { it.isNotBlank() }
        if (!lastLine.isNullOrBlank()) {
            statusLine?.text = lastLine
        }
        outputScroll?.post { outputScroll?.fullScroll(View.FOCUS_DOWN) }
    }

    private suspend fun collectToOutput(flow: Flow<ShellStreamEvent>) {
        flow.collect { ev ->
            when (ev) {
                is ShellStreamEvent.Stdout -> appendOutput(ev.text)
                is ShellStreamEvent.Stderr -> appendOutput(ev.text)
                is ShellStreamEvent.Info -> appendOutput(ev.text + "\n")
                is ShellStreamEvent.Completed -> appendOutput("[exit ${ev.exitCode}]\n")
            }
        }
    }

    private fun runCommand(cmd: String) {
        val sh = shell ?: return
        if (runJob?.isActive == true) {
            appendOutput("Masih ada proses berjalan. Tekan Stop dulu.\n")
            return
        }
        appendOutput("\$ $cmd\n")
        runJob = scope.launch {
            try {
                collectToOutput(sh.runCommand(cmd))
            } catch (c: CancellationException) {
                appendOutput("[dihentikan]\n")
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
            }
        }
    }

    private fun runScriptFiles(paths: List<String>) {
        val sh = shell ?: return
        if (runJob?.isActive == true) {
            appendOutput("Masih ada proses berjalan. Tekan Stop dulu.\n")
            return
        }
        runJob = scope.launch {
            try {
                for (path in paths) {
                    val file = File(path)
                    val content = withContext(Dispatchers.IO) { runCatching { file.readText() }.getOrNull() }
                    if (content == null) {
                        appendOutput("Gagal membaca ${file.name}\n")
                        continue
                    }
                    appendOutput("▶ Pasang & jalankan ${file.name}\n")
                    collectToOutput(sh.runScript(content))
                    withContext(Dispatchers.IO) { runCatching { file.delete() } }
                }
            } catch (c: CancellationException) {
                appendOutput("[dihentikan]\n")
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
            }
        }
    }

    private fun stopRunning() {
        if (runJob?.isActive == true) runJob?.cancel() else appendOutput("Tidak ada proses yang berjalan.\n")
    }

    private fun pickScript() {
        val i = Intent(this, ScriptPickerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(i) }.onFailure {
            appendOutput("Tidak bisa membuka pemilih file: ${it.message}\n")
        }
    }

    // ---------- Pemantauan FPS / CPU / GPU / RAM / PING ----------

    private fun isSystemOrLauncher(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return true
        return pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg.contains("launcher", ignoreCase = true) ||
            pkg.contains("home", ignoreCase = true)
    }

    private fun startMonitoring() {
        val sh = OverlayShell(applicationContext)
        shell = sh
        if (!sh.isPrivileged()) {
            appendOutput(
                "Shizuku belum aktif: shell berjalan dengan hak terbatas. " +
                    "CPU/GPU dan FPS game mungkin tidak terbaca.\n"
            )
        }

        val monitor = FpsMonitor(applicationContext, null, sh.shizuku).also { it.start() }
        fpsMonitor = monitor
        fpsJob = scope.launch {
            monitor.metrics.collect { m: FpsMetrics ->
                fps = m.fps
                fpsSource = m.sourceLabel
                renderStats()
            }
        }

        statsJob = scope.launch {
            val gameManager = GameSpaceManager(applicationContext)
            while (isActive) {
                val fg = withContext(Dispatchers.IO) { runCatching { gameManager.detectForegroundPackage() }.getOrNull() }
                if (!isSystemOrLauncher(fg)) {
                    detectedGamePkg = fg
                }
                if (!gamePkg.isNullOrBlank()) {
                    val isExited = !fg.isNullOrBlank() && fg != gamePkg && !isSystemOrLauncher(fg)
                    withContext(Dispatchers.Main) {
                        root?.visibility = if (isExited) View.GONE else View.VISIBLE
                    }
                }

                val raw = withContext(Dispatchers.IO) {
                    runCatching { sh.readStdout(OverlayStatsReader.STATS_COMMAND) }.getOrDefault("")
                }
                val reading = statsReader.parse(raw)
                cpu = reading.cpuPercent ?: cpu
                gpu = reading.gpuPercent
                if (config.showPing) {
                    pingMs = withContext(Dispatchers.IO) { measurePingMs() }
                }
                readBattery()
                config = PrimeStore.loadOverlayConfig(this@OverlayService)
                onSample()
                renderStats()
                delay(2_000L)
            }
        }
    }

    private fun readBattery() {
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        tempC = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        val level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        batteryPct = if (level >= 0) level * 100 / scale else 0
        charging = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) > 0
        if (tempC > maxTempC) maxTempC = tempC
    }

    /** Dipanggil tiap 2 detik: catat data sesi + grafik dan evaluasi peringatan. */
    private fun onSample() {
        val systemFps = if (fpsSource != "UI") fps else 0
        if (systemFps > 0) fpsSamples.add(systemFps)
        PrimeLive.push(LiveSample(systemFps, cpu, tempC))

        lowFpsStreak = if (systemFps in 1..29) lowFpsStreak + 1 else 0

        val primaryAlert = when {
            tempC >= HOT_TEMP_C -> "⚠ ${"%.1f".format(tempC)}°C Panas! Tap untuk Mode Adem"
            tempC >= WARN_TEMP_C -> "⚠ ${"%.1f".format(tempC)}°C Rawan Throttle (Tap Adem)"
            !charging && batteryPct in 1..LOW_BATTERY -> "⚠ Baterai tinggal $batteryPct%"
            lowFpsStreak >= 3 -> "⚠ FPS rendah ($systemFps)"
            else -> null
        }

        alertText?.apply {
            if (primaryAlert == null) visibility = View.GONE else {
                text = primaryAlert
                visibility = View.VISIBLE
            }
        }
        val now = System.currentTimeMillis()
        if (tempC >= HOT_TEMP_C && now - lastHotToast > 120_000L) {
            lastHotToast = now
            Toast.makeText(this, "Suhu perangkat ${"%.1f".format(tempC)}°C. Pertimbangkan profil Hemat.", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderStats() {
        val mi = ActivityManager.MemoryInfo()
        getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
        val ramGb = mi.availMem / 1_073_741_824.0

        val accent = when {
            tempC >= HOT_TEMP_C -> RED
            fps in 1..29 -> GOLD
            else -> GREEN
        }
        (edgeAccentBar?.background as? GradientDrawable)?.setColor(accent)
        edgeMiniFpsText?.apply {
            text = if (fps > 0) "$fps" else "⚡"
            setTextColor(accent)
        }

        val primaryItems = ArrayList<String>()
        if (config.showFps) primaryItems += "FPS ${if (fps > 0) "$fps" else "--"}"
        if (config.showCpu) primaryItems += "CPU ${cpu?.let { "$it%" } ?: "--"}"
        if (config.showRam) primaryItems += "RAM ${"%.1f".format(ramGb)}G"

        val secondaryItems = ArrayList<String>()
        if (config.showGpu) secondaryItems += "GPU ${gpu?.let { "$it%" } ?: "--"}"
        if (config.showTemp) secondaryItems += "${"%.1f".format(tempC)}°C"
        if (config.showBattery) secondaryItems += "BAT $batteryPct%"
        if (config.showPing) secondaryItems += "PING ${pingMs?.let { "${it}ms" } ?: "--"}"

        statsText?.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(config.textSizeSp.toFloat().coerceIn(9.5f, 12.5f)))
            setTextColor(accent)
            text = if (primaryItems.isEmpty()) "GAME PRIME" else primaryItems.joinToString(" • ")
        }
        subStatsText?.apply {
            visibility = if (secondaryItems.isEmpty()) View.GONE else View.VISIBLE
            text = secondaryItems.joinToString(" • ")
        }

        updateToggleChipStates()
        val bgAlpha = (config.opacityPercent * 255 / 100).coerceIn(130, 245)
        root?.background?.alpha = bgAlpha
    }

    private fun styleToggle(view: TextView?, active: Boolean, activeColor: Int) {
        view ?: return
        view.setTextColor(if (active) Color.rgb(10, 14, 20) else Color.WHITE)
        view.background = roundedBg(
            if (active) activeColor else CHIP_BG,
            8,
            if (active) activeColor else Color.argb(85, 155, 155, 168)
        )
    }

    private fun updateToggleChipStates() {
        val aimOn = PrimeStore.loadCrosshairConfig(this).enabled
        val nm = getSystemService(NotificationManager::class.java)
        val dndOn = nm != null && nm.isNotificationPolicyAccessGranted &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        styleToggle(aimChip, aimOn, GREEN)
        styleToggle(dndChip, dndOn, CYAN)
        styleToggle(saverChip, saverActive, GOLD)
        styleToggle(coolDownChip, coolDownActive, CYAN)
        styleToggle(focusChip, focusAntiNotifActive, GREEN)
    }

    // ---------- Tombol cepat ----------

    private fun runOverlayToolCommand(label: String, command: String) {
        val sh = shell ?: return
        if (runJob?.isActive == true) {
            Toast.makeText(this, "Masih ada proses berjalan…", Toast.LENGTH_SHORT).show()
            return
        }
        appendOutput("▶ $label…\n")
        runJob = scope.launch {
            try {
                collectToOutput(sh.runCommand(command))
                Toast.makeText(this@OverlayService, "$label diterapkan", Toast.LENGTH_SHORT).show()
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
                Toast.makeText(this@OverlayService, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun quickCleanRam() {
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { gameModeOn(this@OverlayService, false, true) } }
            appendOutput("RAM dibersihkan.\n")
        }
    }

    private fun quickScreenshot() {
        val sh = shell ?: return
        if (runJob?.isActive == true) {
            appendOutput("Masih ada proses berjalan. Tekan Stop dulu.\n")
            return
        }
        val path = "/sdcard/Pictures/GamePrime_${System.currentTimeMillis()}.png"
        runJob = scope.launch {
            try {
                root?.visibility = View.INVISIBLE
                delay(400)
                appendOutput("Mengambil screenshot…\n")
                collectToOutput(sh.runCommand("mkdir -p /sdcard/Pictures; screencap -p $path && echo \"Tersimpan: $path\""))
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
            } finally {
                root?.visibility = View.VISIBLE
            }
        }
    }

    private fun quickToggleDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm == null || !nm.isNotificationPolicyAccessGranted) {
            appendOutput("Akses Jangan Ganggu belum diizinkan.\n")
            return
        }
        val active = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(
            if (active) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
        )
        appendOutput(if (active) "Jangan Ganggu dimatikan.\n" else "Jangan Ganggu aktif.\n")
        updateToggleChipStates()
    }

    private fun quickSaverProfile() {
        val sh = shell ?: return
        if (runJob?.isActive == true) {
            appendOutput("Masih ada proses berjalan. Tekan Stop dulu.\n")
            return
        }
        if (!sh.isPrivileged()) {
            appendOutput("Profil Hemat butuh Shizuku aktif.\n")
            return
        }
        val nextState = !saverActive
        saverActive = nextState
        updateToggleChipStates()
        val targetProfile = if (nextState) GamePerformanceProfile.BATTERY_SAVER else GamePerformanceProfile.BALANCED
        appendOutput(if (nextState) "▶ Menerapkan profil Hemat Daya…\n" else "▶ Kembali ke profil Seimbang…\n")
        val script = GameSpaceManager.buildTuningScript(targetProfile, true, null, true)
        runJob = scope.launch {
            try {
                collectToOutput(sh.runScript(script))
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
            }
        }
    }

    // ---------- Keluar dari game ----------

    private fun exitGame() {
        if (exiting) return
        val sh = shell ?: return
        exiting = true
        scope.launch {
            val resolvedPkg = gamePkg?.takeIf { it.isNotBlank() }
                ?: detectedGamePkg?.takeIf { it.isNotBlank() }
                ?: withContext(Dispatchers.IO) {
                    runCatching { GameSpaceManager(applicationContext).detectForegroundPackage() }.getOrNull()
                }?.takeIf { !isSystemOrLauncher(it) }

            if (resolvedPkg.isNullOrBlank()) {
                exiting = false
                appendOutput("Paket game belum terdeteksi; kembali ke Game Space.\n")
                openGameSpace()
                return@launch
            }

            if (!Regex("[A-Za-z0-9._]+").matches(resolvedPkg)) {
                exiting = false
                appendOutput("Nama paket game tidak valid.\n")
                return@launch
            }

            appendOutput("Menutup $resolvedPkg…\n")
            val privileged = sh.isPrivileged()
            openGameSpace()
            try {
                if (privileged) {
                    val component = ComponentName(this@OverlayService, GameSpaceMainActivity::class.java)
                        .flattenToString()
                    val cmd = "am start -n $component -f 0x34000000 >/dev/null 2>&1; am force-stop $resolvedPkg"
                    withTimeoutOrNull(4_000L) { sh.runCommand(cmd).collect { } }
                } else {
                    delay(700L)
                    withContext(Dispatchers.IO) {
                        runCatching { getSystemService(ActivityManager::class.java).killBackgroundProcesses(resolvedPkg) }
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                // Tetap lanjut mengakhiri sesi.
            }
            stopSelf()
        }
    }

    private fun openGameSpace() {
        val i = Intent(this, GameSpaceMainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        runCatching { startActivity(i) }.onFailure {
            appendOutput("Gagal membuka Game Space: ${it.message}\n")
        }
    }

    // ---------- Siklus hidup ----------

    override fun onDestroy() {
        if (sessionTs > 0L) {
            val dur = ((System.currentTimeMillis() - sessionStartMs) / 1000).toInt()
            val avg = if (fpsSamples.isEmpty()) 0 else fpsSamples.average().roundToInt()
            runCatching { PrimeStore.finishSession(this, sessionTs, dur, avg, maxTempC.roundToInt()) }
        }
        runJob?.cancel()
        statsJob?.cancel()
        fpsJob?.cancel()
        fpsMonitor?.stop()
        fpsMonitor = null
        val sh = shell
        shell = null
        if (sh != null && sessionTs > 0L && sh.isPrivileged()) {
            val baseRestore = GameSpaceManager.buildTuningScript(GamePerformanceProfile.BALANCED, false, gamePkg, false)
            var restore = if (dpiChangedInOverlay) baseRestore + "\nwm density reset >/dev/null 2>&1 || true\n" else baseRestore
            if (focusAntiNotifActive) {
                restore += "\nsettings put global heads_up_notifications_enabled 1 >/dev/null 2>&1 || true\n"
            }
            if (coolDownActive) {
                restore += "\nsettings delete system min_refresh_rate >/dev/null 2>&1 || true; settings delete system peak_refresh_rate >/dev/null 2>&1 || true; settings put global window_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global transition_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global animator_duration_scale 1.0 >/dev/null 2>&1 || true\n"
            }
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { withTimeoutOrNull(6_000L) { sh.runScript(restore).collect { } } }
                sh.dispose()
            }
        } else {
            sh?.dispose()
        }
        scope.cancel()
        crosshairView?.let { runCatching { wm.removeView(it) } }
        crosshairView = null
        root?.let { runCatching { wm.removeView(it) } }
        root = null
        isRunning = false
        gameModeOff(this)
        super.onDestroy()
    }

    private fun refreshCrosshairOverlay() {
        crosshairView?.let { runCatching { wm.removeView(it) } }
        crosshairView = null
        buildCrosshair()
    }

    private fun updateOverlayCrosshair(transform: (CrosshairConfig) -> CrosshairConfig) {
        val next = transform(PrimeStore.loadCrosshairConfig(this))
        PrimeStore.saveCrosshairConfig(this, next)
        refreshCrosshairOverlay()
        updateToggleChipStates()
    }

    private fun buildCrosshair() {
        val ch = PrimeStore.loadCrosshairConfig(this)
        if (!ch.enabled) return
        val sizePx = dp(ch.sizeDp * 2 + 16)
        val alphaInt = ((ch.opacityPct.coerceIn(35, 100) / 100f) * 255f).roundToInt().coerceIn(80, 255)
        val baseColor = runCatching { Color.parseColor(ch.colorHex) }.getOrDefault(Color.GREEN)
        val fgColor = Color.argb(alphaInt, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
        val outlineColor = Color.argb((alphaInt * 0.85f).roundToInt().coerceIn(60, 220), 0, 0, 0)
        val strokePx = dp(ch.thicknessDp).toFloat().coerceAtLeast(2f)

        val view = object : View(this) {
            private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outlineColor
                strokeWidth = strokePx + dp(2).toFloat()
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
            private val outlineFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outlineColor
                style = Paint.Style.FILL
            }
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                style = Paint.Style.FILL
            }

            private fun drawCrosshairPass(canvas: Canvas, strokeP: Paint, fillP: Paint, dotPad: Float) {
                val cx = width / 2f
                val cy = height / 2f
                val r = dp(ch.sizeDp / 2).toFloat()
                val gap = dp(ch.gapDp).toFloat()
                when (ch.style) {
                    0 -> canvas.drawCircle(cx, cy, (dp(ch.thicknessDp + 1).toFloat()).coerceAtLeast(3f) + dotPad, fillP)
                    2 -> {
                        canvas.drawCircle(cx, cy, r, strokeP)
                        canvas.drawCircle(cx, cy, dp(2).toFloat() + dotPad, fillP)
                    }
                    3 -> {
                        val d = r * 0.78f
                        val g = gap * 0.78f
                        canvas.drawLine(cx - d, cy - d, cx - g, cy - g, strokeP)
                        canvas.drawLine(cx + g, cy + g, cx + d, cy + d, strokeP)
                        canvas.drawLine(cx - d, cy + d, cx - g, cy + g, strokeP)
                        canvas.drawLine(cx + g, cy - g, cx + d, cy - d, strokeP)
                        canvas.drawCircle(cx, cy, dp(1).toFloat() + dotPad, fillP)
                    }
                    4 -> {
                        canvas.drawLine(cx - r, cy, cx - gap, cy, strokeP)
                        canvas.drawLine(cx + gap, cy, cx + r, cy, strokeP)
                        canvas.drawLine(cx, cy + gap, cx, cy + r, strokeP)
                        canvas.drawCircle(cx, cy, dp(1).toFloat() + dotPad, fillP)
                    }
                    else -> {
                        canvas.drawLine(cx - r, cy, cx - gap, cy, strokeP)
                        canvas.drawLine(cx + gap, cy, cx + r, cy, strokeP)
                        canvas.drawLine(cx, cy - r, cx, cy - gap, strokeP)
                        canvas.drawLine(cx, cy + gap, cx, cy + r, strokeP)
                    }
                }
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (ch.outlineEnabled) {
                    drawCrosshairPass(canvas, outlinePaint, outlineFill, dp(1).toFloat())
                }
                drawCrosshairPass(canvas, paint, fillPaint, 0f)
            }
        }
        val lp = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            x = ch.offsetX
            y = ch.offsetY
        }
        runCatching {
            wm.addView(view, lp)
            crosshairView = view
        }
    }

    private fun quickToggleCrosshair() {
        val current = PrimeStore.loadCrosshairConfig(this)
        val next = current.copy(enabled = !current.enabled)
        PrimeStore.saveCrosshairConfig(this, next)
        refreshCrosshairOverlay()
        if (next.enabled) {
            appendOutput("Crosshair aktif.\n")
        } else {
            appendOutput("Crosshair mati.\n")
        }
        updateToggleChipStates()
    }

    private fun applyLiveDpi(targetWidthDp: Int?) {
        val sh = shell ?: return
        if (!sh.isPrivileged()) {
            appendOutput("Ubah DPI butuh Shizuku aktif.\n")
            return
        }
        if (runJob?.isActive == true) {
            appendOutput("Masih ada proses berjalan. Tekan Stop dulu.\n")
            return
        }
        val cmd = if (targetWidthDp == null) {
            dpiChangedInOverlay = false
            "wm density reset && echo 'DPI dikembalikan ke default.'"
        } else {
            dpiChangedInOverlay = true
            "phys=\$(wm size 2>/dev/null | sed -n 's/.*Physical size: *\\([0-9]*x[0-9]*\\).*/\\1/p' | head -n 1); " +
                "pw=\$(echo \"\$phys\" | cut -dx -f1); ph=\$(echo \"\$phys\" | cut -dx -f2); " +
                "short_px=\$pw; if [ \"\$ph\" -lt \"\$pw\" ] 2>/dev/null; then short_px=\$ph; fi; " +
                "ndpi=\$(( (short_px * 160) / $targetWidthDp )); if [ \"\$ndpi\" -lt 160 ]; then ndpi=160; fi; " +
                "wm density \"\$ndpi\" && echo \"DPI disetel ke ${targetWidthDp}dp (density \$ndpi).\""
        }
        runJob = scope.launch {
            try {
                collectToOutput(sh.runCommand(cmd))
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                appendOutput("Error: ${e.message}\n")
            }
        }
    }

    private fun measurePingMs(): Int? = runCatching {
        val start = android.os.SystemClock.elapsedRealtime()
        Socket().use { s ->
            s.connect(InetSocketAddress("1.1.1.1", 53), 1200)
        }
        (android.os.SystemClock.elapsedRealtime() - start).toInt().coerceAtLeast(1)
    }.getOrNull()

    private fun applyAutoProfileIfEnabled(pkg: String?) {
        if (pkg.isNullOrBlank()) return
        val ap = PrimeStore.loadGameAutoProfile(this, pkg)
        if (!ap.enabled) return
        if (ap.autoCrosshair) {
            val cur = PrimeStore.loadCrosshairConfig(this)
            PrimeStore.saveCrosshairConfig(
                this,
                cur.copy(enabled = true, style = ap.crosshairStyle, colorHex = ap.crosshairColor)
            )
        }
        val cmds = mutableListOf<String>()
        if (ap.touchBoost) {
            cmds += "settings put system pointer_speed 7; settings put secure long_press_timeout 150"
        }
        if (ap.focusAntiNotif) {
            focusAntiNotifActive = true
            cmds += "settings put global heads_up_notifications_enabled 0"
        }
        if (ap.coolDownMode) {
            coolDownActive = true
            cmds += "settings put system min_refresh_rate 60.0; settings put system peak_refresh_rate 60.0; settings put global window_animation_scale 0.0; settings put global transition_animation_scale 0.0; settings put global animator_duration_scale 0.0; am kill-all"
        } else if (ap.targetHz != "default") {
            cmds += "settings put system min_refresh_rate ${ap.targetHz}.0; settings put system peak_refresh_rate ${ap.targetHz}.0"
        }
        updateToggleChipStates()
        if (cmds.isNotEmpty()) {
            runOverlayToolCommand("Auto-Profile aktif", cmds.joinToString("; "))
        }
    }

    private fun quickToggleCoolDown() {
        coolDownActive = !coolDownActive
        updateToggleChipStates()
        if (coolDownActive) {
            runOverlayToolCommand(
                "Mode Adem ON (60Hz + Trim BG)",
                "cmd power set-fixed-performance-mode-enabled false; settings put system min_refresh_rate 60.0; settings put system peak_refresh_rate 60.0; settings put global window_animation_scale 0.0; settings put global transition_animation_scale 0.0; settings put global animator_duration_scale 0.0; am kill-all"
            )
        } else {
            runOverlayToolCommand(
                "Mode Adem OFF (Normal)",
                "settings delete system min_refresh_rate; settings delete system peak_refresh_rate; settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0"
            )
        }
    }

    private fun quickToggleFocusAntiNotif() {
        focusAntiNotifActive = !focusAntiNotifActive
        updateToggleChipStates()
        val valInt = if (focusAntiNotifActive) 0 else 1
        val label = if (focusAntiNotifActive) "Fokus Anti-Notif ON" else "Fokus Anti-Notif OFF"
        runOverlayToolCommand(label, "settings put global heads_up_notifications_enabled $valInt")
    }

    private fun quickResetDns() {
        runOverlayToolCommand(
            "Reset & Reconnect DNS",
            "settings put global private_dns_mode off; sleep 1; settings put global private_dns_mode opportunistic"
        )
    }
}
