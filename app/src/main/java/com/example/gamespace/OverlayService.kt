package com.example.gamespace
import com.example.tweak.RootGamingTweakManager
import com.example.tweak.TextureTweakManager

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
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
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
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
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
import androidx.core.content.ContextCompat
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Overlay Gaming HUD Mizzx PRIME+ (mengikuti palet warna aplikasi: Dark Glass + Apex Emerald + Neon Cyan):
 * - Saat diminimize: tampil sebagai pill mini mengambang (Ping | FPS | Baterai) yang bisa digeser.
 * - Saat dibuka: menampilkan HUD Gaming lengkap (Top Banner, Left Sidebar, Performa + Sparkline Live,
 *   Status Pill, Quick Tools Grid 2x3, Sub-panel Tools/Crosshair/DPI/Shell, dan Bottom Pill).
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "STOP"
        const val ACTION_RUN_SCRIPT = "com.example.gamespace.ACTION_RUN_SCRIPT"
        const val ACTION_REFRESH_CROSSHAIR = "com.example.gamespace.ACTION_REFRESH_CROSSHAIR"
        const val ACTION_SHOW_PANEL = "com.example.gamespace.ACTION_SHOW_PANEL"
        @Volatile var isRunning: Boolean = false
        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()
        private val _activeGameName = MutableStateFlow<String?>(null)
        val activeGameName: StateFlow<String?> = _activeGameName.asStateFlow()
        @Volatile private var sharedMonitorProvider: (() -> FpsMonitor?)? = null

        fun attachSharedMonitorProvider(provider: () -> FpsMonitor?) {
            sharedMonitorProvider = provider
        }

        fun start(
            context: Context,
            expandPanel: Boolean = false,
            gamePkg: String? = null,
            gameName: String? = null
        ): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, OverlayService::class.java).apply {
                if (expandPanel) action = ACTION_SHOW_PANEL
                if (!gamePkg.isNullOrBlank()) putExtra(EXTRA_GAME_PKG, gamePkg)
                if (!gameName.isNullOrBlank()) putExtra(EXTRA_GAME_NAME, gameName)
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, OverlayService::class.java)) }
        }

        const val EXTRA_SCRIPT_PATHS = "script_paths"
        const val EXTRA_SESSION_TS = "session_ts"
        const val EXTRA_GAME_PKG = "game_pkg"
        const val EXTRA_GAME_NAME = "game_name"
        const val EXTRA_KEEP_SCREEN_ON = "keep_screen_on"
        const val EXTRA_TEXTURE_SESSION_ACTIVE = "extra_texture_session_active"
        const val EXTRA_TEXTURE_SESSION_TEXTURE_ENABLED = "extra_texture_session_texture_enabled"
        const val EXTRA_ROOT_RESTORE_SCRIPT = "extra_root_restore_script"
        const val EXTRA_ROOT_THERMAL_ACTIVE = "extra_root_thermal_active"
        const val EXTRA_NON_ROOT_RESTORE_SCRIPT = "extra_non_root_restore_script"
        private const val WARN_TEMP_C = 40f
        private const val HOT_TEMP_C = 42f
        private const val LOW_BATTERY = 15
        private const val MAX_OUTPUT_CHARS = 12_000

        // Palet warna Mizzx PRIME+ (Apex Emerald + Neon Cyan + Prime Dark Glass)
        private val EMERALD = Color.parseColor("#1EE6A3")
        private val CYAN = Color.parseColor("#38BDF8")
        private val GOLD = Color.parseColor("#F4B860")
        private val RED = Color.parseColor("#FF6B7A")
        private val TEXT_PRIMARY = Color.parseColor("#ECF4F8")
        private val MUTED = Color.parseColor("#8FA7B8")
        private val GLASS_DARK = Color.argb(145, 8, 15, 22)
        private val GLASS_CARD = Color.argb(135, 13, 24, 34)
        private val GLASS_TILE = Color.argb(120, 17, 31, 44)
        private val FIELD_BG = Color.argb(135, 9, 17, 25)
        private val SCRIM_BG = Color.argb(45, 4, 9, 14)
        private val BORDER_SOFT = Color.argb(125, 30, 230, 163)
        private val BORDER_CYAN = Color.argb(120, 56, 189, 248)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var wm: WindowManager

    // Window 1: Mini floating pill (saat diminimize)
    private var miniRoot: LinearLayout? = null
    private var miniParams: WindowManager.LayoutParams? = null
    private var miniText: TextView? = null
    private var miniDot: View? = null

    // Window 2: Full Gaming HUD (saat dibuka)
    private var hudRoot: FrameLayout? = null
    private var hudTopBanner: LinearLayout? = null
    private var hudLeftDock: LinearLayout? = null
    private var launchIntroRoot: LinearLayout? = null
    private var hudParams: WindowManager.LayoutParams? = null
    private var crosshairView: View? = null

    // Elemen HUD Dinamis
    private var topStatusText: TextView? = null
    private var toastBanner: LinearLayout? = null
    private var perfFpsVal: TextView? = null
    private var perfPingVal: TextView? = null
    private var perfCpuVal: TextView? = null
    private var perfRamVal: TextView? = null
    private var perfTempVal: TextView? = null
    private var perfGpuVal: TextView? = null
    private var perfBatVal: TextView? = null
    private var perfExtraBox: LinearLayout? = null
    private var alertText: TextView? = null
    private var sparklineView: SparklineGraphView? = null

    // Panel navigasi kiri & konten kanan/tengah
    private val navButtons = LinkedHashMap<String, TextView>()
    private var activeNav: String = "beranda"
    private var homePerfCard: LinearLayout? = null
    private var homeQuickToolsCard: LinearLayout? = null
    private var subPanelCard: LinearLayout? = null
    private var subPanelTitle: TextView? = null
    private var subPanelBody: LinearLayout? = null

    // Kontrol Terminal mini
    private var statusLine: TextView? = null
    private var outputText: TextView? = null
    private var outputScroll: ScrollView? = null
    private var input: EditText? = null
    private var termBoxView: LinearLayout? = null

    // Quick state chips
    private var quickRamTile: TextView? = null
    private var quickChTile: TextView? = null
    private var quickCoolTile: TextView? = null
    private var quickFocusTile: TextView? = null
    private var quickSaverBtn: TextView? = null
    private var quickFixLagBtn: TextView? = null
    private var fixLagVvipActive = false
    private var quickDndBtn: TextView? = null

    @Volatile private var pingMs: Int? = null
    private var keepScreenOn: Boolean = false
    private var textureSessionActive = false
    private var textureSessionTextureEnabled = true
    private var rootRestoreScript: String = ""
    private var rootThermalActive = false
    private var nonRootRestoreScript: String = ""
    @Volatile private var dpiChangedInOverlay: Boolean = false
    private var coolDownActive = false
    private var focusAntiNotifActive = false
    private var saverActive = false
    private var autoCoolEnabled = true
    private var autoCoolTriggered = false
    private var singleGameFocusActive = false
    private var lastFocusSweepMs = 0L
    @Volatile private var renderScaleChanged = false

    private var shell: OverlayShell? = null
    private var fpsMonitor: FpsMonitor? = null
    private var ownsFpsMonitor: Boolean = false
    private var statsJob: Job? = null
    private var fpsJob: Job? = null
    private var runJob: Job? = null

    private val statsReader = OverlayStatsReader()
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
    private val sparkHistory = ArrayList<Int>()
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
        _isRunningFlow.value = true
        i?.getStringExtra(EXTRA_GAME_NAME)?.takeIf { it.isNotBlank() }?.let { _activeGameName.value = it }
        if (i?.action == ACTION_REFRESH_CROSSHAIR && miniRoot != null) {
            refreshCrosshairOverlay()
            updateToggleStates()
            return START_NOT_STICKY
        }

        if (miniRoot == null) {
            sessionTs = i?.getLongExtra(EXTRA_SESSION_TS, 0L) ?: 0L
            gamePkg = i?.getStringExtra(EXTRA_GAME_PKG)
            keepScreenOn = i?.getBooleanExtra(EXTRA_KEEP_SCREEN_ON, false) ?: false
            textureSessionActive = i?.getBooleanExtra(EXTRA_TEXTURE_SESSION_ACTIVE, false) ?: false
            textureSessionTextureEnabled = i?.getBooleanExtra(EXTRA_TEXTURE_SESSION_TEXTURE_ENABLED, true) ?: true
            rootRestoreScript = i?.getStringExtra(EXTRA_ROOT_RESTORE_SCRIPT).orEmpty()
            rootThermalActive = i?.getBooleanExtra(EXTRA_ROOT_THERMAL_ACTIVE, false) ?: false
            nonRootRestoreScript = i?.getStringExtra(EXTRA_NON_ROOT_RESTORE_SCRIPT).orEmpty()
            sessionStartMs = System.currentTimeMillis()
            PrimeLive.clear()
            config = PrimeStore.loadOverlayConfig(this)
            buildMiniPill()
            buildHudOverlay()
            showLaunchIntroBanner(gamePkg)
            applyAutoProfileIfEnabled(gamePkg)
            buildCrosshair()
            startMonitoring()
        }

        if (i?.action == ACTION_SHOW_PANEL) {
            setPanelOpen(true)
        }

        if (i?.action == ACTION_RUN_SCRIPT) {
            val paths = i.getStringArrayExtra(EXTRA_SCRIPT_PATHS)?.toList().orEmpty()
            if (paths.isNotEmpty()) {
                setPanelOpen(true)
                selectNav("shell")
                runScriptFiles(paths)
            }
        }
        return START_NOT_STICKY
    }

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
                .setContentTitle("Mizzx PRIME+ • Gaming HUD Aktif")
                .setContentText("Ketuk pill mengambang untuk membuka Gaming HUD")
                .addAction(Notification.Action.Builder(null, "Berhenti", stop).build())
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Mizzx PRIME+ • Gaming HUD Aktif")
                .setContentText("Ketuk pill mengambang untuk membuka Gaming HUD")
                .addAction(android.R.drawable.ic_media_play, "Berhenti", stop)
                .build()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(this, 1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    // ---------- Helpers UI ----------

    private fun effectiveDensity(): Float {
        val dm = resources.displayMetrics
        val shortSide = minOf(dm.widthPixels, dm.heightPixels).toFloat()
        return (shortSide / 400f).coerceIn(0.65f, 3.0f)
    }

    private fun dp(v: Int): Int = (v * effectiveDensity()).roundToInt().coerceAtLeast(1)
    private fun spPx(v: Float): Float = v * effectiveDensity()

    private fun glassBg(
        fillColor: Int = GLASS_DARK,
        radiusDp: Int = 14,
        strokeColor: Int? = BORDER_SOFT,
        strokeDp: Int = 1
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(fillColor)
        if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
    }

    private fun pillBtn(
        label: String,
        accent: Int = EMERALD,
        bgColor: Int = GLASS_TILE,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(TEXT_PRIMARY)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        background = glassBg(bgColor, 10, Color.argb(110, Color.red(accent), Color.green(accent), Color.blue(accent)))
        setPadding(dp(10), dp(7), dp(10), dp(7))
        setOnClickListener { onClick() }
    }

    private fun tileBtn(
        title: String,
        accent: Int = EMERALD,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = title
        setTextColor(TEXT_PRIMARY)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        background = glassBg(GLASS_TILE, 12, Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)))
        setPadding(dp(6), dp(10), dp(6), dp(10))
        setOnClickListener { onClick() }
    }

    private fun styleTile(v: TextView?, active: Boolean, accent: Int) {
        v ?: return
        val bg = if (active) Color.argb(56, Color.red(accent), Color.green(accent), Color.blue(accent)) else GLASS_TILE
        val stroke = if (active) accent else Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent))
        v.background = glassBg(bg, 12, stroke)
        v.setTextColor(if (active) accent else TEXT_PRIMARY)
    }

    // ---------- Window 1: Mini Floating Pill ----------

    private fun buildMiniPill() {
        wm = getSystemService(WindowManager::class.java)
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glassBg(GLASS_DARK, 18, BORDER_SOFT)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(EMERALD)
            }
        }
        miniDot = dot
        pill.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(6) })

        val tv = TextView(this).apply {
            text = "MIZZX • -- FPS"
            setTextColor(TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setSingleLine(true)
        }
        miniText = tv
        pill.addView(tv)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(12)
        }
        miniParams = lp

        pill.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var tx = 0f
            private var ty = 0f
            private var moved = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val p = miniParams ?: return false
                val screenW = resources.displayMetrics.widthPixels
                val screenH = resources.displayMetrics.heightPixels
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = p.x; startY = p.y
                        tx = e.rawX; ty = e.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (tx - e.rawX).roundToInt() // Gravity.END: drag left increases x
                        val dy = (e.rawY - ty).roundToInt()
                        if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                        p.x = (startX + dx).coerceIn(0, (screenW - dp(80)).coerceAtLeast(0))
                        p.y = (startY + dy).coerceIn(dp(6), (screenH - dp(40)).coerceAtLeast(dp(12)))
                        runCatching { wm.updateViewLayout(pill, p) }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) setPanelOpen(true)
                        return true
                    }
                }
                return false
            }
        })

        miniRoot = pill
        wm.addView(pill, lp)

        pill.alpha = 0f
        pill.scaleX = 0.65f
        pill.scaleY = 0.65f
        pill.translationY = -dp(16).toFloat()
        pill.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(320L)
            .setInterpolator(OvershootInterpolator(1.3f))
            .start()
    }

    private fun showLaunchIntroBanner(pkg: String?) {
        launchIntroRoot?.let { old -> runCatching { wm.removeView(old) } }
        launchIntroRoot = null

        val appName = pkg?.let { p ->
            runCatching {
                val ai = packageManager.getApplicationInfo(p, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: "GAME"

        val ctx = this
        val cutBig = dp(12).toFloat()
        val cutSmall = dp(4).toFloat()
        val rogBg = object : android.graphics.drawable.Drawable() {
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225, 8, 14, 20)
                style = Paint.Style.FILL
            }
            private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = EMERALD
                style = Paint.Style.STROKE
                strokeWidth = dp(1).toFloat().coerceAtLeast(2f)
            }
            private val path = Path()
            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                if (w <= 0f || h <= 0f) return
                path.reset()
                path.moveTo(cutBig, 0f)
                path.lineTo(w - cutSmall, 0f)
                path.lineTo(w, cutSmall)
                path.lineTo(w, h - cutBig)
                path.lineTo(w - cutBig, h)
                path.lineTo(cutSmall, h)
                path.lineTo(0f, h - cutSmall)
                path.lineTo(0f, cutBig)
                path.close()
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; strokePaint.alpha = alpha }
            override fun setColorFilter(cf: android.graphics.ColorFilter?) { fillPaint.colorFilter = cf; strokePaint.colorFilter = cf }
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = rogBg
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(TextView(ctx).apply {
            text = "⚡ GAME PRIME"
            setTextColor(EMERALD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        })
        topRow.addView(TextView(ctx).apply {
            text = "  •  "
            setTextColor(MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10f))
        })
        topRow.addView(TextView(ctx).apply {
            text = appName.uppercase()
            setTextColor(TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        card.addView(topRow)

        card.addView(TextView(ctx).apply {
            text = "BOOST MODE ACTIVE"
            setTextColor(CYAN)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(8.5f))
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.16f
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(0, dp(2), 0, dp(5))
        })

        val barTrack = FrameLayout(ctx).apply {
            background = glassBg(Color.argb(65, 56, 189, 248), 2, null)
        }
        val barFill = View(ctx).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(CYAN, EMERALD, CYAN)
            ).apply { cornerRadius = dp(2).toFloat() }
            scaleX = 0.05f
        }
        barTrack.addView(barFill, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(2)))
        card.addView(barTrack, LinearLayout.LayoutParams(dp(168), dp(2)))

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(14)
        }

        launchIntroRoot = card
        runCatching { wm.addView(card, lp) }.onFailure {
            launchIntroRoot = null
            return
        }

        card.alpha = 0f
        card.scaleX = 0.82f
        card.scaleY = 0.82f
        card.translationY = -dp(16).toFloat()
        card.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(220L)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()

        barFill.post {
            barFill.pivotX = barFill.width / 2f
            barFill.animate()
                .scaleX(1f)
                .setDuration(1100L)
                .setInterpolator(DecelerateInterpolator(1.4f))
                .start()
        }

        scope.launch {
            delay(1450L)
            val v = launchIntroRoot ?: return@launch
            v.animate()
                .alpha(0f)
                .scaleX(0.9f)
                .scaleY(0.9f)
                .translationY(-dp(14).toFloat())
                .setDuration(180L)
                .setInterpolator(AccelerateInterpolator())
                .withEndAction {
                    runCatching { wm.removeView(v) }
                    if (launchIntroRoot === v) launchIntroRoot = null
                }
                .start()
        }
    }

    // ---------- Window 2: Full Cyber-Emerald Gaming HUD ----------

    private fun buildHudOverlay() {
        val ctx = this
        val rootFrame = FrameLayout(ctx).apply {
            setBackgroundColor(SCRIM_BG)
            visibility = View.GONE
            setOnClickListener { setPanelOpen(false) }
        }

        // 1. TOP CENTER BANNER: MIZZX PRIME+ GAMING OVERLAY
        val topBanner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = glassBg(GLASS_DARK, 16, EMERALD, strokeDp = 1)
            setPadding(dp(22), dp(6), dp(22), dp(6))
            isClickable = true
        }
        hudTopBanner = topBanner
        topBanner.addView(TextView(ctx).apply {
            text = "GAME PRIME"
            setTextColor(EMERALD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(13f))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        topBanner.addView(TextView(ctx).apply {
            text = "GAMING OVERLAY"
            setTextColor(MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(8.5f))
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.16f
            gravity = Gravity.CENTER
        })
        rootFrame.addView(
            topBanner,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = dp(8)
            }
        )

        // 2. TOP RIGHT STATUS BAR (Ping | FPS | Baterai | Minimize)
        val topRightBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glassBg(GLASS_DARK, 14, BORDER_CYAN)
            setPadding(dp(10), dp(6), dp(8), dp(6))
            isClickable = true
        }
        val statusTv = TextView(ctx).apply {
            text = "--ms  |  -- FPS  |  --%"
            setTextColor(TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        topStatusText = statusTv
        topRightBar.addView(statusTv)
        val minBtn = TextView(ctx).apply {
            text = "  ✕"
            setTextColor(RED)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(12f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), 0, dp(2), 0)
            setOnClickListener { setPanelOpen(false) }
        }
        topRightBar.addView(minBtn)
        rootFrame.addView(
            topRightBar,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dp(10)
                marginEnd = dp(12)
            }
        )

        // 3. OVERLAY AKTIF TOAST PILL (Kanan Atas di bawah Status Bar)
        val toastCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glassBg(GLASS_CARD, 14, BORDER_SOFT)
            setPadding(dp(12), dp(8), dp(10), dp(8))
            isClickable = true
        }
        toastBanner = toastCard
        toastCard.addView(TextView(ctx).apply {
            text = "✓"
            setTextColor(Color.parseColor("#041A12"))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = glassBg(EMERALD, 8, null)
            setPadding(dp(7), dp(4), dp(7), dp(4))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(8)
        })
        toastCard.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(ctx).apply {
                text = "Overlay Aktif"
                setTextColor(TEXT_PRIMARY)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(ctx).apply {
                text = "Selamat bermain!"
                setTextColor(MUTED)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
            })
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        toastCard.addView(TextView(ctx).apply {
            text = "✕"
            setTextColor(MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
            setPadding(dp(6), dp(2), dp(2), dp(2))
            setOnClickListener { toastCard.visibility = View.GONE }
        })
        rootFrame.addView(
            toastCard,
            FrameLayout.LayoutParams(dp(205), FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dp(48)
                marginEnd = dp(12)
            }
        )

        // 4. LEFT SIDEBAR NAVIGATION
        val leftDock = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(GLASS_DARK, 16, EMERALD)
            setPadding(dp(8), dp(10), dp(8), dp(10))
            isClickable = true
        }
        hudLeftDock = leftDock
        val navScroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false }
        val navList = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val navItems = listOf(
            "beranda" to "Beranda",
            "performa" to "Performa",
            "tools" to "Tools",
            "crosshair" to "Crosshair",
            "mode" to "Mode Game",
            "shell" to "Shell",
            "keluar" to "Keluar Game"
        )
        navItems.forEach { (key, label) ->
            val btn = TextView(ctx).apply {
                text = label
                setTextColor(if (key == "keluar") RED else TEXT_PRIMARY)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    if (key == "keluar") exitGame() else selectNav(key)
                }
            }
            if (key != "keluar") navButtons[key] = btn
            navList.addView(btn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(4)
            })
        }
        navScroll.addView(navList)
        leftDock.addView(navScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        leftDock.addView(TextView(ctx).apply {
            text = "MIZZX PRIME+\nv1.1"
            setTextColor(EMERALD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9f))
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })
        rootFrame.addView(
            leftDock,
            FrameLayout.LayoutParams(dp(122), FrameLayout.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.START or Gravity.TOP
                marginStart = dp(10)
                topMargin = dp(52)
                bottomMargin = dp(12)
            }
        )

        // 5. FLOATING PERFORMA CARD (Tengah-Kiri di sebelah Sidebar)
        val perfCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(GLASS_CARD, 14, BORDER_SOFT)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
        }
        homePerfCard = perfCard
        perfCard.addView(TextView(ctx).apply {
            text = "Performa"
            setTextColor(TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(12.5f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(6))
        })

        fun metricRow(label: String, defaultVal: String, color: Int): TextView {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(TextView(ctx).apply {
                text = label
                setTextColor(MUTED)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val valTv = TextView(ctx).apply {
                text = defaultVal
                setTextColor(color)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f))
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            row.addView(valTv)
            perfCard.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(3)
            })
            return valTv
        }

        perfFpsVal = metricRow("FPS", "--", EMERALD)
        perfPingVal = metricRow("Ping", "-- ms", EMERALD)
        perfCpuVal = metricRow("CPU", "--%", CYAN)
        perfRamVal = metricRow("RAM", "-- GB", TEXT_PRIMARY)
        perfTempVal = metricRow("Suhu", "--°C", GOLD)
        val extraBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        perfExtraBox = extraBox
        fun extraRow(label: String, def: String, col: Int): TextView {
            val r = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(ctx).apply { text = label; setTextColor(MUTED); setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f)) }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val tv = TextView(ctx).apply { text = def; setTextColor(col); setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(11f)); typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
            r.addView(tv)
            extraBox.addView(r, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(3) })
            return tv
        }
        perfGpuVal = extraRow("GPU", "--%", CYAN)
        perfBatVal = extraRow("Baterai", "--%", EMERALD)
        extraBox.addView(pillBtn("❄️ Mode Adem (60Hz)", CYAN) { quickToggleCoolDown() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
        perfCard.addView(extraBox)

        val graph = SparklineGraphView(ctx)
        sparklineView = graph
        perfCard.addView(graph, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)).apply {
            topMargin = dp(6)
        })

        val alertTv = TextView(ctx).apply {
            setTextColor(GOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
            typeface = Typeface.DEFAULT_BOLD
            visibility = View.GONE
            setPadding(0, dp(5), 0, 0)
            setOnClickListener { quickToggleCoolDown() }
        }
        alertText = alertTv
        perfCard.addView(alertTv)

        rootFrame.addView(
            perfCard,
            FrameLayout.LayoutParams(dp(186), FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
                marginStart = dp(142)
                topMargin = dp(56)
            }
        )

        // 6. RIGHT QUICK TOOLS CARD (Grid 2x3 + Kontrol Cepat)
        val qtCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(GLASS_CARD, 14, BORDER_CYAN)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isClickable = true
        }
        homeQuickToolsCard = qtCard
        qtCard.addView(TextView(ctx).apply {
            text = "⚡ Quick Tools"
            setTextColor(TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(12f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })

        val ramT = tileBtn("⚡\nRAM", EMERALD) { quickCleanRam() }
        val hzT = tileBtn("🚀\nHz/Perf", CYAN) { selectNav("tools") }
        val dnsT = tileBtn("🌐\nDNS", CYAN) { quickResetDns() }
        val chT = tileBtn("🎯\nCrosshair", EMERALD) { quickToggleCrosshair() }
        val coolT = tileBtn("❄️\nAdem", GOLD) { quickToggleCoolDown() }
        val focusT = tileBtn("🔕\nFokus", EMERALD) { quickToggleFocusAntiNotif() }
        quickRamTile = ramT
        quickChTile = chT
        quickCoolTile = coolT
        quickFocusTile = focusT

        val gridRow1 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        gridRow1.addView(ramT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        gridRow1.addView(hzT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        gridRow1.addView(dnsT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        qtCard.addView(gridRow1)

        val gridRow2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        gridRow2.addView(chT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        gridRow2.addView(coolT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        gridRow2.addView(focusT, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        qtCard.addView(gridRow2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })

        val quickExtraRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val dndB = pillBtn("DND", CYAN) { quickToggleDnd() }
        val savB = pillBtn("Hemat", GOLD) { quickSaverProfile() }
        val shotB = pillBtn("Shot", EMERALD) { quickScreenshot() }
        quickDndBtn = dndB
        quickSaverBtn = savB
        quickExtraRow.addView(dndB, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        quickExtraRow.addView(savB, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        quickExtraRow.addView(shotB, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        qtCard.addView(quickExtraRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })

        val fixLagB = pillBtn("⚡ FixLag VVIP • Lancar Maksimal", EMERALD) { quickFixLagVvip() }
        quickFixLagBtn = fixLagB
        qtCard.addView(fixLagB, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })

        rootFrame.addView(
            qtCard,
            FrameLayout.LayoutParams(dp(236), FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                marginEnd = dp(12)
                bottomMargin = dp(12)
            }
        )

        // 7. SUB-PANEL KANAN/TENGAH (Untuk menu Tools, Crosshair, DPI, Shell)
        val subCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(GLASS_DARK, 16, EMERALD)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            visibility = View.GONE
            isClickable = true
        }
        subPanelCard = subCard
        val subHead = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val subTitle = TextView(ctx).apply {
            text = "Tools Gaming"
            setTextColor(EMERALD)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(13f))
            typeface = Typeface.DEFAULT_BOLD
        }
        subPanelTitle = subTitle
        subHead.addView(subTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        subHead.addView(pillBtn("Tutup", RED) { selectNav("beranda") })
        subCard.addView(subHead)

        val subScroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = true }
        val subBody = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        subPanelBody = subBody
        subScroll.addView(subBody)
        subCard.addView(subScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(8)
        })

        rootFrame.addView(
            subCard,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT).apply {
                marginStart = dp(142)
                marginEnd = dp(12)
                topMargin = dp(56)
                bottomMargin = dp(12)
            }
        )

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }
        hudParams = lp
        hudRoot = rootFrame
        wm.addView(rootFrame, lp)

        selectNav("beranda")
        updateToggleStates()
    }

    // ---------- Navigasi & Isi Sub-Panel ----------

    private fun hasTier(required: LicenseTier): Boolean {
        val res = LicenseManager.get(this).state.value
        val tier = (res as? LicenseResult.Valid)?.info?.tier ?: return false
        return tier.allows(required)
    }

    private fun selectNav(key: String) {
        activeNav = key
        navButtons.forEach { (k, btn) ->
            val sel = k == key
            btn.background = if (sel) glassBg(Color.argb(46, 30, 230, 163), 10, EMERALD) else null
            btn.setTextColor(if (sel) EMERALD else TEXT_PRIMARY)
        }

        when (key) {
            "beranda" -> {
                homePerfCard?.visibility = View.VISIBLE
                perfExtraBox?.visibility = View.GONE
                homeQuickToolsCard?.visibility = View.VISIBLE
                subPanelCard?.visibility = View.GONE
            }
            "performa" -> {
                homePerfCard?.visibility = View.VISIBLE
                perfExtraBox?.visibility = View.VISIBLE
                homeQuickToolsCard?.visibility = View.GONE
                subPanelCard?.visibility = View.GONE
            }
            else -> {
                homePerfCard?.visibility = View.GONE
                perfExtraBox?.visibility = View.GONE
                homeQuickToolsCard?.visibility = View.GONE
                toastBanner?.visibility = View.GONE
                subPanelCard?.visibility = View.VISIBLE
                populateSubPanel(key)
            }
        }
    }

    private fun populateSubPanel(key: String) {
        val body = subPanelBody ?: return
        body.removeAllViews()

        fun addSection(title: String, rows: List<List<Pair<String, () -> Unit>>>, accent: Int = CYAN) {
            body.addView(TextView(this).apply {
                text = title
                setTextColor(accent)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(5), 0, dp(3))
            })
            rows.forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEachIndexed { idx, (label, action) ->
                    row.addView(
                        pillBtn(label, accent) { action() },
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            if (idx > 0) marginStart = dp(5)
                        }
                    )
                }
                body.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                })
            }
        }

        when (key) {
            "tools" -> {
                subPanelTitle?.text = "Tools Gaming"
                addSection(
                    "BOOST, CACHE & RUNTIME ART",
                    listOf(
                        listOf(
                            "FixLag VVIP" to { quickFixLagVvip() },
                            "HyperBoost" to { runOverlayToolCommand("HyperBoost", "cmd power set-fixed-performance-mode-enabled true 2>/dev/null || true; settings put global activity_manager_constants max_cached_processes=4") },
                            "Kill + Trim" to { runOverlayToolCommand("Kill BG + Trim Cache", "am kill-all; pm trim-caches 999G") },
                            "Kill BG" to { runOverlayToolCommand("Kill Background", "am kill-all") }
                        ),
                        listOf(
                            "Trim Cache" to { runOverlayToolCommand("Trim Cache", "pm trim-caches 999G") },
                            "ART Speed" to { runOverlayTargetCommand("ART Speed") { p -> "cmd package compile -m speed -f $p" } },
                            "ART Max" to { runOverlayTargetCommand("ART Everything") { p -> "cmd package compile -m everything -f $p" } },
                            "Reset ART" to { runOverlayTargetCommand("Reset ART") { p -> "cmd package compile --reset $p" } }
                        )
                    ),
                    EMERALD
                )
                addSection(
                    "SENSI X+Y & TOUCH RESPONSE",
                    listOf(
                        listOf(
                            "Seimbang" to { runOverlayToolCommand("Sensi Seimbang", "settings put system pointer_speed 3; settings put secure long_press_timeout 250") },
                            "Licin" to { runOverlayToolCommand("Sensi Licin", "settings put system pointer_speed 5; settings put secure long_press_timeout 180") },
                            "Headshot" to { runOverlayToolCommand("Sensi Headshot", "settings put system pointer_speed 7; settings put secure long_press_timeout 140") },
                            "Reset" to { runOverlayToolCommand("Reset Sensi", "settings put system pointer_speed 0; settings put secure long_press_timeout 400") }
                        )
                    ),
                    CYAN
                )
                addSection(
                    "LAYAR, PERFORMA & ANIMASI",
                    listOf(
                        listOf(
                            "60Hz" to { runOverlayToolCommand("Lock 60Hz", "settings put system min_refresh_rate 60.0; settings put system peak_refresh_rate 60.0") },
                            "90Hz" to { runOverlayToolCommand("Lock 90Hz", "settings put system min_refresh_rate 90.0; settings put system peak_refresh_rate 90.0") },
                            "120Hz" to { runOverlayToolCommand("Lock 120Hz", "settings put system min_refresh_rate 120.0; settings put system peak_refresh_rate 120.0") },
                            "Reset Hz" to { runOverlayToolCommand("Reset Hz", "settings delete system min_refresh_rate; settings delete system peak_refresh_rate") }
                        ),
                        listOf(
                            "Perf ON" to { runOverlayToolCommand("Perf Mode ON", "cmd power set-fixed-performance-mode-enabled true 2>/dev/null || true") },
                            "Anim 0.0x" to { runOverlayToolCommand("Animasi 0.0x", "settings put global window_animation_scale 0.0; settings put global transition_animation_scale 0.0; settings put global animator_duration_scale 0.0") },
                            "Anim 0.5x" to { runOverlayToolCommand("Animasi 0.5x", "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5") },
                            "Anim 1.0x" to { runOverlayToolCommand("Animasi 1.0x", "settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0") }
                        )
                    ),
                    GOLD
                )
                addSection(
                    "ROOT KERNEL & PERFORMANCE (SU)",
                    listOf(
                        listOf(
                            "CPU+GPU Max" to {
                                runRootKernelCommand(
                                    "Root CPU+GPU Performance",
                                    "for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do [ -w \"\$g\" ] && echo performance > \"\$g\" 2>/dev/null; done; " +
                                        "[ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ] && echo performance > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true; " +
                                        "[ -w /sys/class/misc/mali0/device/power_policy ] && echo always_on > /sys/class/misc/mali0/device/power_policy 2>/dev/null || true"
                                )
                            },
                            "Drop RAM" to {
                                runRootKernelCommand(
                                    "Root Drop Caches + Swappiness",
                                    "sync; [ -w /proc/sys/vm/drop_caches ] && echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true; " +
                                        "[ -w /proc/sys/vm/swappiness ] && echo 10 > /proc/sys/vm/swappiness 2>/dev/null || true"
                                )
                            },
                            "I/O Boost" to {
                                runRootKernelCommand(
                                    "Root Storage I/O Boost",
                                    "for q in /sys/block/*/queue/read_ahead_kb; do [ -w \"\$q\" ] && echo 2048 > \"\$q\" 2>/dev/null; done; " +
                                        "for s in /sys/block/*/queue/iostats; do [ -w \"\$s\" ] && echo 0 > \"\$s\" 2>/dev/null; done"
                                )
                            },
                            "Reset Kernel" to {
                                runRootKernelCommand(
                                    "Reset Kernel Normal",
                                    "for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do [ -w \"\$g\" ] && echo schedutil > \"\$g\" 2>/dev/null; done; " +
                                        "[ -w /sys/class/kgsl/kgsl-3d0/devfreq/governor ] && echo msm-adreno-tz > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true; " +
                                        "[ -w /proc/sys/vm/swappiness ] && echo 60 > /proc/sys/vm/swappiness 2>/dev/null || true; " +
                                        "for q in /sys/block/*/queue/read_ahead_kb; do [ -w \"\$q\" ] && echo 128 > \"\$q\" 2>/dev/null; done"
                                )
                            }
                        )
                    ),
                    GOLD
                )
                addSection(
                    "RENDER SCALE GPU (RINGANKAN & ANTI PANAS)",
                    listOf(
                        listOf(
                            "0.75x Adem" to {
                                renderScaleChanged = true
                                runOverlayTargetCommand("Render Scale 0.75x") { p -> "cmd game set --mode 2 --downscale 0.75 $p 2>/dev/null || true" }
                            },
                            "0.85x Lancar" to {
                                renderScaleChanged = true
                                runOverlayTargetCommand("Render Scale 0.85x") { p -> "cmd game set --mode 2 --downscale 0.85 $p 2>/dev/null || true" }
                            },
                            "0.90x Tajam" to {
                                renderScaleChanged = true
                                runOverlayTargetCommand("Render Scale 0.90x") { p -> "cmd game set --mode 2 --downscale 0.90 $p 2>/dev/null || true" }
                            },
                            "Normal" to {
                                renderScaleChanged = false
                                runOverlayTargetCommand("Render Scale Normal") { p -> "cmd game set --mode 1 --downscale disable $p 2>/dev/null || true" }
                            }
                        )
                    ),
                    EMERALD
                )
                addSection(
                    "PRIVATE DNS GAMING",
                    listOf(
                        listOf(
                            "1.1.1.1" to { runOverlayToolCommand("DNS Cloudflare", "settings put global private_dns_mode hostname; settings put global private_dns_specifier one.one.one.one") },
                            "8.8.8.8" to { runOverlayToolCommand("DNS Google", "settings put global private_dns_mode hostname; settings put global private_dns_specifier dns.google") },
                            "AdGuard" to { runOverlayToolCommand("DNS AdGuard", "settings put global private_dns_mode hostname; settings put global private_dns_specifier dns.adguard.com") },
                            "Reset DNS" to { quickResetDns() }
                        )
                    ),
                    CYAN
                )
            }
            "crosshair" -> {
                subPanelTitle?.text = "Crosshair Custom"
                addSection(
                    "STATUS & GAYA BIDIKAN",
                    listOf(
                        listOf(
                            "ON / OFF" to { quickToggleCrosshair() },
                            "Titik" to { updateOverlayCrosshair { it.copy(enabled = true, style = 0) } },
                            "Plus (+)" to { updateOverlayCrosshair { it.copy(enabled = true, style = 1) } }
                        ),
                        listOf(
                            "Lingkar" to { updateOverlayCrosshair { it.copy(enabled = true, style = 2) } },
                            "Silang (✕)" to { updateOverlayCrosshair { it.copy(enabled = true, style = 3) } },
                            "T-Aim" to { updateOverlayCrosshair { it.copy(enabled = true, style = 4) } }
                        )
                    ),
                    EMERALD
                )
                addSection(
                    "WARNA & UKURAN",
                    listOf(
                        listOf(
                            "Emerald" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#00FF88") } },
                            "Cyan" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#00E5FF") } },
                            "Merah" to { updateOverlayCrosshair { it.copy(enabled = true, colorHex = "#FF4D6A") } }
                        ),
                        listOf(
                            "Kecil" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 12, gapDp = 2) } },
                            "Sedang" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 18, gapDp = 3) } },
                            "Besar" to { updateOverlayCrosshair { it.copy(enabled = true, sizeDp = 26, gapDp = 5) } }
                        )
                    ),
                    CYAN
                )
            }
            "mode" -> {
                subPanelTitle?.text = "Mode Game"
                val statusChip = TextView(this).apply {
                    text = "Hemat ${if (saverActive) "ON" else "OFF"} • AutoAdem ${if (autoCoolEnabled) "ON" else "OFF"} • Fokus1Game ${if (singleGameFocusActive) "ON" else "OFF"} • DND ${if (isDndActive()) "ON" else "OFF"}"
                    setTextColor(TEXT_PRIMARY)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
                    typeface = Typeface.MONOSPACE
                    background = glassBg(FIELD_BG, 10, BORDER_SOFT)
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                }
                body.addView(statusChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                })
                fun refreshModeChip() {
                    statusChip.text = "Hemat ${if (saverActive) "ON" else "OFF"} • AutoAdem ${if (autoCoolEnabled) "ON" else "OFF"} • Fokus1Game ${if (singleGameFocusActive) "ON" else "OFF"} • DND ${if (isDndActive()) "ON" else "OFF"}"
                }
                addSection(
                    "PROFIL PERFORMA CEPAT",
                    listOf(
                        listOf(
                            "Turbo" to {
                                saverActive = false
                                coolDownActive = false
                                updateToggleStates()
                                refreshModeChip()
                                runOverlayToolCommand("Profil Turbo", GameSpaceManager.buildTuningScript(GamePerformanceProfile.PRO_GAMING, false, gamePkg, false))
                            },
                            "Seimbang" to {
                                saverActive = false
                                coolDownActive = false
                                updateToggleStates()
                                refreshModeChip()
                                runOverlayToolCommand("Profil Seimbang", GameSpaceManager.buildTuningScript(GamePerformanceProfile.BALANCED, false, gamePkg, false))
                            },
                            "Hemat" to {
                                quickSaverProfile()
                                refreshModeChip()
                            },
                            "Mode Adem" to {
                                quickToggleCoolDown()
                                refreshModeChip()
                            }
                        )
                    ),
                    EMERALD
                )
                addSection(
                    "KECERAHAN LAYAR CEPAT",
                    listOf(
                        listOf(
                            "40%" to { runOverlayToolCommand("Kecerahan 40%", "settings put system screen_brightness_mode 0; settings put system screen_brightness 102") },
                            "75%" to { runOverlayToolCommand("Kecerahan 75%", "settings put system screen_brightness_mode 0; settings put system screen_brightness 191") },
                            "100%" to { runOverlayToolCommand("Kecerahan 100%", "settings put system screen_brightness_mode 0; settings put system screen_brightness 255") },
                            "Auto" to { runOverlayToolCommand("Kecerahan Auto", "settings put system screen_brightness_mode 1") }
                        )
                    ),
                    CYAN
                )
                addSection(
                    "ANTI PANAS & FOKUS 1 GAME",
                    listOf(
                        listOf(
                            "Fokus 1 Game" to {
                                quickToggleSingleGameFocus()
                                refreshModeChip()
                            },
                            "Auto-Adem 42°C" to {
                                autoCoolEnabled = !autoCoolEnabled
                                refreshModeChip()
                                Toast.makeText(this, if (autoCoolEnabled) "Auto-Adem saat panas: AKTIF" else "Auto-Adem: MATI", Toast.LENGTH_SHORT).show()
                            },
                            "Fokus Notif" to {
                                quickToggleFocusAntiNotif()
                                refreshModeChip()
                            }
                        ),
                        listOf(
                            "Mode DND" to {
                                quickToggleDnd()
                                refreshModeChip()
                            },
                            "Keep Screen" to {
                                keepScreenOn = !keepScreenOn
                                val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                                hudParams?.let { lp ->
                                    lp.flags = if (keepScreenOn) (lp.flags or flag) else (lp.flags and flag.inv())
                                    hudRoot?.let { r -> runCatching { wm.updateViewLayout(r, lp) } }
                                }
                                miniParams?.let { bp ->
                                    bp.flags = if (keepScreenOn) (bp.flags or flag) else (bp.flags and flag.inv())
                                    miniRoot?.let { br -> runCatching { wm.updateViewLayout(br, bp) } }
                                }
                                Toast.makeText(this, if (keepScreenOn) "Layar Tetap Menyala: ON" else "Layar Tetap Menyala: OFF", Toast.LENGTH_SHORT).show()
                            },
                            "Adem Manual" to {
                                quickToggleCoolDown()
                                refreshModeChip()
                            }
                        )
                    ),
                    GOLD
                )
                addSection(
                    "UTILITAS & SKRIP GAME",
                    listOf(
                        listOf(
                            "Bersihkan RAM" to { quickCleanRam() },
                            "Screenshot" to { quickScreenshot() },
                            "Skrip (.sh)" to {
                                setPanelOpen(false)
                                runCatching { startActivity(Intent(this, ScriptPickerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        )
                    ),
                    EMERALD
                )
            }
            "shell" -> {
                subPanelTitle?.text = "Shell Terminal Mini"
                val statusTv = TextView(this).apply {
                    text = if (shell?.isPrivileged() == true) "Siap (${shell?.modeLabel()})" else "Mode Terbatas (Butuh Root / Shizuku)"
                    setTextColor(MUTED)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10f))
                    setPadding(0, 0, 0, dp(6))
                }
                statusLine = statusTv
                body.addView(statusTv)

                val outTv = TextView(this).apply {
                    text = output.toString().ifEmpty { "Terminal siap. Ketik perintah shell...\n" }
                    setTextColor(TEXT_PRIMARY)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(9.5f))
                    typeface = Typeface.MONOSPACE
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                }
                outputText = outTv
                val scroll = ScrollView(this).apply {
                    background = glassBg(FIELD_BG, 10, BORDER_SOFT)
                    addView(outTv)
                }
                outputScroll = scroll
                body.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(130)))

                val cmdRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val et = EditText(this).apply {
                    hint = "Ketik perintah (mis. wm size)..."
                    setHintTextColor(MUTED)
                    setTextColor(TEXT_PRIMARY)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, spPx(10.5f))
                    typeface = Typeface.MONOSPACE
                    background = glassBg(FIELD_BG, 10, BORDER_CYAN)
                    setPadding(dp(10), dp(7), dp(10), dp(7))
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    imeOptions = EditorInfo.IME_ACTION_SEND
                    setOnFocusChangeListener { _, hasFocus -> setHudFocusable(hasFocus) }
                    setOnEditorActionListener { _, actionId, _ ->
                        if (actionId == EditorInfo.IME_ACTION_SEND) {
                            submitInput(); true
                        } else false
                    }
                }
                input = et
                cmdRow.addView(et, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                cmdRow.addView(
                    pillBtn("Kirim", EMERALD) { submitInput() },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        marginStart = dp(6)
                    }
                )
                body.addView(cmdRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(8)
                })
            }
        }
    }

    private fun setHudFocusable(focusable: Boolean) {
        val lp = hudParams ?: return
        val r = hudRoot ?: return
        val nextFlags = if (focusable) {
            (lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv())
        } else {
            lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (lp.flags != nextFlags) {
            lp.flags = nextFlags
            runCatching { wm.updateViewLayout(r, lp) }
        }
    }

    private fun setPanelOpen(open: Boolean) {
        panelOpen = open
        val hud = hudRoot
        val mini = miniRoot

        if (open) {
            updateToggleStates()
            mini?.animate()?.cancel()
            mini?.visibility = View.GONE

            hud?.let { h ->
                h.animate().cancel()
                h.visibility = View.VISIBLE
                h.alpha = 0f
                h.scaleX = 0.94f
                h.scaleY = 0.94f
                h.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(220L)
                    .setInterpolator(DecelerateInterpolator(1.6f))
                    .start()

                hudTopBanner?.let { b ->
                    b.animate().cancel()
                    b.translationY = -dp(14).toFloat()
                    b.alpha = 0f
                    b.animate().translationY(0f).alpha(1f).setDuration(240L).setInterpolator(DecelerateInterpolator()).start()
                }
                hudLeftDock?.let { d ->
                    d.animate().cancel()
                    d.translationX = -dp(18).toFloat()
                    d.alpha = 0f
                    d.animate().translationX(0f).alpha(1f).setDuration(240L).setInterpolator(DecelerateInterpolator()).start()
                }
                listOfNotNull(homePerfCard, homeQuickToolsCard, subPanelCard)
                    .filter { it.visibility == View.VISIBLE }
                    .forEach { card ->
                        card.animate().cancel()
                        card.translationY = dp(12).toFloat()
                        card.alpha = 0f
                        card.animate().translationY(0f).alpha(1f).setDuration(250L).setInterpolator(DecelerateInterpolator()).start()
                    }
            }
        } else {
            setHudFocusable(false)
            input?.clearFocus()
            (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
                ?.hideSoftInputFromWindow(input?.windowToken, 0)

            if (hud != null && hud.visibility == View.VISIBLE) {
                hud.animate().cancel()
                hud.animate()
                    .alpha(0f)
                    .scaleX(0.95f)
                    .scaleY(0.95f)
                    .setDuration(150L)
                    .setInterpolator(AccelerateInterpolator())
                    .withEndAction {
                        if (!panelOpen) {
                            hud.visibility = View.GONE
                            hud.alpha = 1f
                            hud.scaleX = 1f
                            hud.scaleY = 1f
                        }
                    }
                    .start()
            } else {
                hud?.visibility = View.GONE
            }

            mini?.let { m ->
                m.animate().cancel()
                m.visibility = View.VISIBLE
                m.alpha = 0f
                m.scaleX = 0.85f
                m.scaleY = 0.85f
                m.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(190L)
                    .setInterpolator(OvershootInterpolator(1.2f))
                    .start()
            }
        }
    }

    // ---------- Monitoring & Telemetri ----------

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
        statusLine?.text = "Memeriksa Root / Shizuku..."
        scope.launch {
            sh.ensureRootChecked()
            statusLine?.text = "Siap (${sh.modeLabel()})"
        }

        val shared = sharedMonitorProvider?.invoke()
        val monitor = if (shared != null) {
            ownsFpsMonitor = false
            shared.also { it.start() }
        } else {
            ownsFpsMonitor = true
            FpsMonitor(applicationContext, null, sh.shizuku).also { it.start() }
        }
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
                        if (isExited) {
                            miniRoot?.visibility = View.GONE
                            hudRoot?.visibility = View.GONE
                        } else {
                            miniRoot?.visibility = if (panelOpen) View.GONE else View.VISIBLE
                            hudRoot?.visibility = if (panelOpen) View.VISIBLE else View.GONE
                        }
                    }
                }

                val raw = withContext(Dispatchers.IO) {
                    try { sh.readStdout(OverlayStatsReader.STATS_COMMAND) } catch (_: Exception) { "" }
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

    private fun onSample() {
        val systemFps = if (fpsSource != "UI") fps else 0
        if (systemFps > 0) fpsSamples.add(systemFps)
        val graphVal = if (fps > 0) fps else (cpu ?: 45)
        sparkHistory.add(graphVal)
        if (sparkHistory.size > 30) sparkHistory.removeAt(0)
        sparklineView?.updateData(sparkHistory)

        PrimeLive.push(LiveSample(systemFps, cpu, tempC))
        lowFpsStreak = if (systemFps in 1..29) lowFpsStreak + 1 else 0

        val primaryAlert = when {
            tempC >= HOT_TEMP_C -> "⚠ ${"%.1f".format(tempC)}°C Panas! Tap Mode Adem"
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
        if (rootThermalActive && tempC >= 44.5f) {
            rootThermalActive = false
            val thermalReset = RootGamingTweakManager.buildThermalSafeResetScript()
            shell?.let { sh ->
                scope.launch { runCatching { sh.runScript(thermalReset).collect { } } }
            }
            Toast.makeText(this, "Suhu ≥ 44.5°C: Thermal otomatis dikembalikan ke mode aman.", Toast.LENGTH_LONG).show()
        }
        if (autoCoolEnabled && !coolDownActive && tempC >= HOT_TEMP_C) {
            autoCoolTriggered = true
            quickToggleCoolDown()
            Toast.makeText(this, "❄️ Auto-Adem aktif (${"%.1f".format(tempC)}°C) cegah lag panas", Toast.LENGTH_SHORT).show()
        } else if (autoCoolTriggered && coolDownActive && tempC in 1f..37.5f) {
            autoCoolTriggered = false
            quickToggleCoolDown()
            Toast.makeText(this, "Suhu normal (${"%.1f".format(tempC)}°C), Mode Adem selesai", Toast.LENGTH_SHORT).show()
        } else if (tempC >= HOT_TEMP_C && now - lastHotToast > 120_000L) {
            lastHotToast = now
            Toast.makeText(this, "Suhu ${"%.1f".format(tempC)}°C tinggi! Ketuk Mode Adem di HUD.", Toast.LENGTH_LONG).show()
        }

        if (singleGameFocusActive && now - lastFocusSweepMs >= 20_000L) {
            lastFocusSweepMs = now
            sweepOtherBackgroundApps()
        }
    }

    private fun renderStats() {
        val mi = ActivityManager.MemoryInfo()
        getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
        val usedGb = (mi.totalMem - mi.availMem) / 1_073_741_824.0
        val totalGb = mi.totalMem / 1_073_741_824.0

        val accent = when {
            tempC >= HOT_TEMP_C -> RED
            fps in 1..29 -> GOLD
            else -> EMERALD
        }
        (miniDot?.background as? GradientDrawable)?.setColor(accent)
        val pingStr = pingMs?.let { "${it}ms" } ?: "--ms"
        val fpsStr = if (fps > 0) "$fps FPS" else "-- FPS"
        val batStr = if (batteryPct > 0) "$batteryPct%" else "--%"

        miniText?.text = "$pingStr  |  $fpsStr  |  $batStr"
        topStatusText?.text = "$pingStr  |  $fpsStr  |  $batStr"

        val fpsColor = when {
            fps in 1..29 -> RED
            fps in 30..44 -> GOLD
            else -> EMERALD
        }
        perfFpsVal?.apply {
            text = if (fps > 0) "$fps" else "--"
            setTextColor(fpsColor)
        }
        perfPingVal?.apply {
            text = pingStr
            setTextColor(if ((pingMs ?: 0) > 110) GOLD else EMERALD)
        }
        perfCpuVal?.text = cpu?.let { "$it%" } ?: "--%"
        perfRamVal?.text = "${"%.1f".format(usedGb)} / ${"%.1f".format(totalGb)} GB"
        perfTempVal?.apply {
            text = if (tempC > 0f) "${"%.1f".format(tempC)}°C" else "--°C"
            setTextColor(if (tempC >= WARN_TEMP_C) RED else GOLD)
        }
        perfGpuVal?.text = gpu?.let { "$it%" } ?: "--%"
        perfBatVal?.apply {
            text = if (batteryPct > 0) "$batteryPct%${if (charging) " ⚡" else ""}" else "--%"
            setTextColor(if (!charging && batteryPct in 1..LOW_BATTERY) RED else EMERALD)
        }
    }

    private fun updateToggleStates() {
        val chOn = PrimeStore.loadCrosshairConfig(this).enabled
        val nm = getSystemService(NotificationManager::class.java)
        val dndOn = nm.isNotificationPolicyAccessGranted && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        styleTile(quickChTile, chOn, EMERALD)
        styleTile(quickCoolTile, coolDownActive, CYAN)
        styleTile(quickFocusTile, focusAntiNotifActive, EMERALD)
        quickDndBtn?.background = glassBg(if (dndOn) Color.argb(48, 56, 189, 248) else GLASS_TILE, 10, if (dndOn) CYAN else BORDER_CYAN)
        quickSaverBtn?.background = glassBg(if (saverActive) Color.argb(48, 244, 184, 96) else GLASS_TILE, 10, if (saverActive) GOLD else BORDER_SOFT)
        quickFixLagBtn?.apply {
            text = if (fixLagVvipActive) "⚡ FixLag VVIP: AKTIF" else "⚡ FixLag VVIP • Lancar Maksimal"
            background = glassBg(if (fixLagVvipActive) Color.argb(56, 30, 230, 163) else GLASS_TILE, 10, if (fixLagVvipActive) EMERALD else BORDER_SOFT)
            setTextColor(if (fixLagVvipActive) EMERALD else TEXT_PRIMARY)
        }
    }

    // ---------- Aksi & Perintah Shell ----------

    private fun runRootKernelCommand(label: String, command: String) {
        if (!RootAccessManager.isRootActive(this)) {
            Toast.makeText(this, "Aktivasi Root (Level 3) di menu Home terlebih dahulu untuk memakai $label.", Toast.LENGTH_LONG).show()
            return
        }
        val sh = shell ?: return
        scope.launch {
            val isRoot = sh.ensureRootChecked()
            if (!isRoot) {
                Toast.makeText(this@OverlayService, "Izin Root (su) belum aktif. Cek aktivasi Root di menu Home.", Toast.LENGTH_LONG).show()
                return@launch
            }
            appendOutput("[ROOT] $label...\n")
            try { collectToOutput(sh.runCommand(command)) } catch (c: CancellationException) { throw c } catch (_: Exception) {}
            Toast.makeText(this@OverlayService, "$label diterapkan (Root LV 3)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runOverlayToolCommand(label: String, command: String) {
        val sh = shell ?: return
        if (!sh.isPrivileged()) {
            Toast.makeText(this, "$label butuh Shizuku / ADB aktif.", Toast.LENGTH_SHORT).show()
            return
        }
        appendOutput("[HUD] $label...\n")
        scope.launch {
            try { collectToOutput(sh.runCommand(command)) } catch (c: CancellationException) { throw c } catch (_: Exception) {}
            Toast.makeText(this@OverlayService, "$label diterapkan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runOverlayTargetCommand(label: String, builder: (String) -> String) {
        val pkg = gamePkg?.takeIf { it.isNotBlank() } ?: detectedGamePkg?.takeIf { it.isNotBlank() }
        if (pkg == null) {
            Toast.makeText(this, "Buka game terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        runOverlayToolCommand(label, builder(pkg))
    }

    private fun submitInput() {
        val et = input ?: return
        val cmd = et.text.toString().trim()
        if (cmd.isEmpty()) return
        et.setText("")
        runCommand(cmd)
    }

    private fun runCommand(cmd: String) {
        val sh = shell ?: return
        if (runJob?.isActive == true) return
        appendOutput("$ $cmd\n")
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

    private fun runScriptFiles(paths: List<String>) {
        val sh = shell ?: return
        runJob?.cancel()
        runJob = scope.launch {
            for (path in paths) {
                val file = File(path)
                if (!file.isFile) continue
                appendOutput("▶ ${file.name}\n")
                val body = withContext(Dispatchers.IO) { file.readText() }
                try {
                    collectToOutput(sh.runScript(body))
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    appendOutput("Error: ${e.message}\n")
                }
            }
        }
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

    private fun appendOutput(s: String) {
        output.append(s)
        if (output.length > MAX_OUTPUT_CHARS) output.delete(0, output.length - MAX_OUTPUT_CHARS)
        outputText?.text = output.toString()
        outputScroll?.post { outputScroll?.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sweepOtherBackgroundApps(): Int {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        var killed = 0
        am.runningAppProcesses?.forEach { proc ->
            val pkg = proc.pkgList?.firstOrNull() ?: return@forEach
            if (!isSystemOrLauncher(pkg) && pkg != gamePkg && pkg != detectedGamePkg) {
                runCatching { am.killBackgroundProcesses(pkg); killed++ }
            }
        }
        return killed
    }

    private fun quickToggleSingleGameFocus() {
        singleGameFocusActive = !singleGameFocusActive
        lastFocusSweepMs = System.currentTimeMillis()
        val killed = if (singleGameFocusActive) sweepOtherBackgroundApps() else 0

        if (singleGameFocusActive && !focusAntiNotifActive) {
            focusAntiNotifActive = true
        } else if (!singleGameFocusActive && focusAntiNotifActive) {
            focusAntiNotifActive = false
        }

        val nm = getSystemService(NotificationManager::class.java)
        if (nm.isNotificationPolicyAccessGranted) {
            runCatching {
                nm.setInterruptionFilter(
                    if (singleGameFocusActive) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
            }
        }
        updateToggleStates()

        val sh = shell
        val targetPkg = gamePkg?.takeIf { it.isNotBlank() } ?: detectedGamePkg?.takeIf { it.isNotBlank() }
        if (sh == null || !sh.isPrivileged()) {
            Toast.makeText(
                this,
                if (singleGameFocusActive) "Fokus 1 Game ON ($killed app latar ditutup)" else "Fokus 1 Game OFF",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val cmd = if (singleGameFocusActive) {
            buildString {
                append("am kill-all >/dev/null 2>&1 || true; ")
                append("settings put global heads_up_notifications_enabled 0 >/dev/null 2>&1 || true; ")
                append("settings put global activity_manager_constants max_cached_processes=2 >/dev/null 2>&1 || true")
                if (!targetPkg.isNullOrBlank()) {
                    append("; cmd game mode performance $targetPkg >/dev/null 2>&1 || true")
                    append("; cmd appops set $targetPkg RUN_IN_BACKGROUND allow >/dev/null 2>&1 || true")
                }
            }
        } else {
            buildString {
                append("settings put global heads_up_notifications_enabled 1 >/dev/null 2>&1 || true; ")
                append("settings delete global activity_manager_constants >/dev/null 2>&1 || true")
                if (!targetPkg.isNullOrBlank()) {
                    append("; cmd game mode standard $targetPkg >/dev/null 2>&1 || true")
                }
            }
        }
        appendOutput(if (singleGameFocusActive) "[HUD] Fokus 1 Game AKTIF (Lock RAM + Anti-Notif)...\n" else "[HUD] Fokus 1 Game OFF...\n")
        scope.launch {
            try { collectToOutput(sh.runCommand(cmd)) } catch (c: CancellationException) { throw c } catch (_: Exception) {}
            Toast.makeText(
                this@OverlayService,
                if (singleGameFocusActive) "🎯 Fokus 1 Game Aktif ($killed proses ditutup)" else "Fokus 1 Game dimatikan",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun quickFixLagVvip() {
        fixLagVvipActive = !fixLagVvipActive
        if (fixLagVvipActive) {
            saverActive = false
            coolDownActive = false
        }
        updateToggleStates()

        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        var killed = 0
        am.runningAppProcesses?.forEach { proc ->
            val pkg = proc.pkgList?.firstOrNull() ?: return@forEach
            if (!isSystemOrLauncher(pkg) && pkg != gamePkg && pkg != detectedGamePkg) {
                runCatching { am.killBackgroundProcesses(pkg); killed++ }
            }
        }

        val sh = shell
        val targetPkg = gamePkg?.takeIf { it.isNotBlank() } ?: detectedGamePkg?.takeIf { it.isNotBlank() }
        if (sh == null || !sh.isPrivileged()) {
            Toast.makeText(
                this,
                if (fixLagVvipActive) "FixLag RAM dibersihkan ($killed proses). Aktifkan Shizuku untuk mode penuh." else "FixLag VVIP dimatikan.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val cmd = if (fixLagVvipActive) {
            buildString {
                append("am kill-all >/dev/null 2>&1 || true; ")
                append("pm trim-caches 999G >/dev/null 2>&1 || true; ")
                append("cmd power set-fixed-performance-mode-enabled true 2>/dev/null || true; ")
                append("settings put global activity_manager_constants max_cached_processes=4 >/dev/null 2>&1 || true; ")
                append("settings put global window_animation_scale 0.0 >/dev/null 2>&1 || true; ")
                append("settings put global transition_animation_scale 0.0 >/dev/null 2>&1 || true; ")
                append("settings put global animator_duration_scale 0.0 >/dev/null 2>&1 || true; ")
                append("settings put system pointer_speed 5 >/dev/null 2>&1 || true; ")
                append("settings put secure long_press_timeout 180 >/dev/null 2>&1 || true")
                if (sh.hasRoot) {
                    append("; sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true")
                    append("; echo 10 > /proc/sys/vm/swappiness 2>/dev/null || true")
                    append("; for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo performance > \$g 2>/dev/null; done")
                    append("; echo performance > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true")
                }
                if (!targetPkg.isNullOrBlank()) {
                    append("; cmd game mode performance $targetPkg >/dev/null 2>&1 || true")
                    append("; cmd package compile -m speed-profile -f $targetPkg >/dev/null 2>&1 || true")
                }
            }
        } else {
            buildString {
                append("cmd power set-fixed-performance-mode-enabled false 2>/dev/null || true; ")
                append("settings delete global activity_manager_constants >/dev/null 2>&1 || true; ")
                append("settings put global window_animation_scale 1.0 >/dev/null 2>&1 || true; ")
                append("settings put global transition_animation_scale 1.0 >/dev/null 2>&1 || true; ")
                append("settings put global animator_duration_scale 1.0 >/dev/null 2>&1 || true; ")
                append("settings put system pointer_speed 0 >/dev/null 2>&1 || true; ")
                append("settings put secure long_press_timeout 400 >/dev/null 2>&1 || true")
                if (sh.hasRoot) {
                    append("; for g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo schedutil > \$g 2>/dev/null; done")
                    append("; echo msm-adreno-tz > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true")
                    append("; echo 60 > /proc/sys/vm/swappiness 2>/dev/null || true")
                }
                if (!targetPkg.isNullOrBlank()) {
                    append("; cmd game mode standard $targetPkg >/dev/null 2>&1 || true")
                }
            }
        }

        appendOutput(if (fixLagVvipActive) "[HUD] FixLag VVIP AKTIF (Kill BG + Trim + Perf + ART + Touch)...\n" else "[HUD] FixLag VVIP OFF (Normal)...\n")
        scope.launch {
            try { collectToOutput(sh.runCommand(cmd)) } catch (c: CancellationException) { throw c } catch (_: Exception) {}
            Toast.makeText(
                this@OverlayService,
                if (fixLagVvipActive) "⚡ FixLag VVIP Aktif ($killed proses dibersihkan)" else "FixLag VVIP dimatikan",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun quickCleanRam() {
        val am = getSystemService(ActivityManager::class.java)
        val wl = PrimeStore.ramWhitelist(this) + setOfNotNull(gamePkg, packageName)
        var killed = 0
        @Suppress("DEPRECATION")
        am.getRunningAppProcesses()?.forEach { p ->
            if (p.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE) {
                p.pkgList?.filter { it !in wl }?.forEach { pkg ->
                    am.killBackgroundProcesses(pkg)
                    killed++
                }
            }
        }
        Toast.makeText(this, "RAM dibersihkan ($killed proses).", Toast.LENGTH_SHORT).show()
    }

    private fun isDndActive(): Boolean {
        val nm = getSystemService(NotificationManager::class.java)
        return nm.isNotificationPolicyAccessGranted && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    private fun quickToggleDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Toast.makeText(this, "Izinkan akses DND terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        val on = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
        Toast.makeText(this, if (on) "Mode DND aktif" else "Mode DND mati", Toast.LENGTH_SHORT).show()
        updateToggleStates()
    }

    private fun quickSaverProfile() {
        val sh = shell ?: return
        saverActive = !saverActive
        updateToggleStates()
        val p = if (saverActive) GamePerformanceProfile.BATTERY_SAVER else GamePerformanceProfile.BALANCED
        runOverlayToolCommand(if (saverActive) "Profil Hemat" else "Profil Seimbang", GameSpaceManager.buildTuningScript(p, false, gamePkg, false))
    }

    private fun quickScreenshot() {
        val sh = shell ?: return
        if (!sh.isPrivileged()) {
            Toast.makeText(this, "Screenshot butuh Shizuku / ADB aktif.", Toast.LENGTH_SHORT).show()
            return
        }
        val name = "GamePrime_${System.currentTimeMillis()}.png"
        val cmd = "mkdir -p /sdcard/Pictures/GamePrime && screencap -p /sdcard/Pictures/GamePrime/$name && echo 'Disimpan: Pictures/GamePrime/$name'"
        setPanelOpen(false)
        scope.launch {
            delay(250L)
            try { collectToOutput(sh.runCommand(cmd)) } catch (c: CancellationException) { throw c } catch (_: Exception) {}
            Toast.makeText(this@OverlayService, "Screenshot disimpan ke Pictures/GamePrime/$name", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyAutoProfileIfEnabled(pkg: String?) {
        if (pkg.isNullOrBlank()) return
        val ap = PrimeStore.loadGameAutoProfile(this, pkg)
        if (!ap.enabled) return
        if (ap.autoCrosshair) {
            val cur = PrimeStore.loadCrosshairConfig(this)
            PrimeStore.saveCrosshairConfig(this, cur.copy(enabled = true, style = ap.crosshairStyle, colorHex = ap.crosshairColor))
        }
        val cmds = mutableListOf<String>()
        if (ap.touchBoost) cmds += "settings put system pointer_speed 7; settings put secure long_press_timeout 150"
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
        updateToggleStates()
        if (cmds.isNotEmpty()) runOverlayToolCommand("Auto-Profile aktif", cmds.joinToString("; "))
    }

    private fun quickToggleCoolDown() {
        coolDownActive = !coolDownActive
        updateToggleStates()
        if (coolDownActive) {
            runOverlayToolCommand(
                "Mode Adem ON (60Hz + Trim BG)",
                "cmd power set-fixed-performance-mode-enabled false 2>/dev/null || true; settings put system min_refresh_rate 60.0; settings put system peak_refresh_rate 60.0; settings put global window_animation_scale 0.0; settings put global transition_animation_scale 0.0; settings put global animator_duration_scale 0.0; am kill-all"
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
        updateToggleStates()
        val v = if (focusAntiNotifActive) 0 else 1
        runOverlayToolCommand(
            if (focusAntiNotifActive) "Fokus Anti-Notif ON" else "Fokus Anti-Notif OFF",
            "settings put global heads_up_notifications_enabled $v"
        )
    }

    private fun quickResetDns() {
        runOverlayToolCommand(
            "Reset & Reconnect DNS",
            "settings put global private_dns_mode off; sleep 1; settings put global private_dns_mode opportunistic"
        )
    }

    private fun quickToggleCrosshair() {
        val current = PrimeStore.loadCrosshairConfig(this)
        val next = current.copy(enabled = !current.enabled)
        PrimeStore.saveCrosshairConfig(this, next)
        refreshCrosshairOverlay()
        updateToggleStates()
        Toast.makeText(this, if (next.enabled) "Crosshair aktif" else "Crosshair mati", Toast.LENGTH_SHORT).show()
    }

    private fun updateOverlayCrosshair(transform: (CrosshairConfig) -> CrosshairConfig) {
        val next = transform(PrimeStore.loadCrosshairConfig(this))
        PrimeStore.saveCrosshairConfig(this, next)
        refreshCrosshairOverlay()
        updateToggleStates()
    }

    private fun applyLiveDpi(targetWidthDp: Int?) {
        val sh = shell ?: return
        if (!sh.isPrivileged()) {
            Toast.makeText(this, "Ubah DPI butuh Shizuku aktif.", Toast.LENGTH_SHORT).show()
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
                "wm density \"\$ndpi\" && echo \"DPI disetel ke ${targetWidthDp}dp.\""
        }
        runOverlayToolCommand(if (targetWidthDp == null) "Reset DPI" else "DPI ${targetWidthDp}dp", cmd)
    }

    private fun exitGame() {
        if (exiting) return
        exiting = true
        val sh = shell ?: run {
            stopSelf(); return
        }
        scope.launch {
            val resolvedPkg = gamePkg?.takeIf { it.isNotBlank() }
                ?: detectedGamePkg?.takeIf { it.isNotBlank() }
                ?: withContext(Dispatchers.IO) { runCatching { GameSpaceManager(applicationContext).detectForegroundPackage() }.getOrNull() }
            val selfPkg = packageName
            if (resolvedPkg.isNullOrBlank() || resolvedPkg == selfPkg) {
                exiting = false
                openGameSpace()
                return@launch
            }
            val privileged = sh.isPrivileged()
            openGameSpace()
            try {
                if (privileged) {
                    val component = ComponentName(this@OverlayService, GameSpaceMainActivity::class.java).flattenToString()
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
            }
            stopSelf()
        }
    }

    private fun openGameSpace() {
        val i = Intent(this, GameSpaceMainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        runCatching { startActivity(i) }
    }

    // ---------- Crosshair & Lifecycle ----------

    private fun refreshCrosshairOverlay() {
        crosshairView?.let { runCatching { wm.removeView(it) } }
        crosshairView = null
        buildCrosshair()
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
                if (ch.outlineEnabled) drawCrosshairPass(canvas, outlinePaint, outlineFill, dp(1).toFloat())
                drawCrosshairPass(canvas, paint, fillPaint, 0f)
            }
        }
        val lp = WindowManager.LayoutParams(
            sizePx, sizePx,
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

    override fun onDestroy() {
        if (sessionTs > 0L) {
            val dur = ((System.currentTimeMillis() - sessionStartMs) / 1000).toInt()
            val avg = if (fpsSamples.isEmpty()) 0 else fpsSamples.average().roundToInt()
            runCatching { PrimeStore.finishSession(this, sessionTs, dur, avg, maxTempC.roundToInt()) }
        }
        runJob?.cancel()
        statsJob?.cancel()
        isRunning = false
        _isRunningFlow.value = false
        _activeGameName.value = null
        fpsJob?.cancel()
        if (ownsFpsMonitor) {
            fpsMonitor?.stop()
        }
        fpsMonitor = null
        val sh = shell
        shell = null
        if (sh != null && sessionTs > 0L && sh.isPrivileged()) {
            val baseRestore = GameSpaceManager.buildTuningScript(GamePerformanceProfile.BALANCED, false, gamePkg, false)
            var restore = if (dpiChangedInOverlay) baseRestore + "\nwm density reset >/dev/null 2>&1 || true\n" else baseRestore
            if (focusAntiNotifActive) restore += "\nsettings put global heads_up_notifications_enabled 1 >/dev/null 2>&1 || true\n"
            if (singleGameFocusActive) {
                restore += "\nsettings put global heads_up_notifications_enabled 1 >/dev/null 2>&1 || true; settings delete global activity_manager_constants >/dev/null 2>&1 || true\n"
            }
            if (renderScaleChanged && !gamePkg.isNullOrBlank()) {
                restore += "\ncmd game set --mode 1 --downscale disable $gamePkg >/dev/null 2>&1 || true\n"
            }
            if (fixLagVvipActive && sh.hasRoot) {
                restore += "\nfor g in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo schedutil > \$g 2>/dev/null; done; echo msm-adreno-tz > /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>/dev/null || true; echo 60 > /proc/sys/vm/swappiness 2>/dev/null || true\n"
            }
            if (fixLagVvipActive) {
                restore += "\ncmd power set-fixed-performance-mode-enabled false >/dev/null 2>&1 || true; settings delete global activity_manager_constants >/dev/null 2>&1 || true; settings put global window_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global transition_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global animator_duration_scale 1.0 >/dev/null 2>&1 || true; settings put system pointer_speed 0 >/dev/null 2>&1 || true; settings put secure long_press_timeout 400 >/dev/null 2>&1 || true\n"
            }
            if (coolDownActive) {
                restore += "\nsettings delete system min_refresh_rate >/dev/null 2>&1 || true; settings delete system peak_refresh_rate >/dev/null 2>&1 || true; settings put global window_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global transition_animation_scale 1.0 >/dev/null 2>&1 || true; settings put global animator_duration_scale 1.0 >/dev/null 2>&1 || true\n"
            }
            val activePkg = gamePkg
            if (textureSessionActive && !activePkg.isNullOrBlank()) {
                val includeLightMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val texReset = if (textureSessionTextureEnabled) {
                    TextureTweakManager.buildTextureCommands(
                        packageNames = listOf(activePkg),
                        lodBias = 0f,
                        sharpPixel = false,
                        hardMipBoundary = false,
                        renderScale = 1.0f,
                        includeLightMode = includeLightMode
                    )
                } else if (includeLightMode) {
                    TextureTweakManager.buildLightModeCommands(listOf(activePkg), 1.0f)
                } else {
                    emptyList()
                }
                if (texReset.isNotEmpty()) {
                    restore += "\n" + texReset.joinToString("\n") + "\n"
                }
            }
            if (rootRestoreScript.isNotBlank()) {
                restore += "\n" + rootRestoreScript + "\n"
            }
            if (nonRootRestoreScript.isNotBlank()) {
                restore += "\n" + nonRootRestoreScript + "\n"
            }
            CoroutineScope(Dispatchers.IO).launch {
                try { withTimeoutOrNull(6_000L) { sh.runScript(restore).collect { } } } catch (_: Exception) {}
                sh.dispose()
            }
        } else {
            sh?.dispose()
        }
        scope.cancel()
        crosshairView?.let { runCatching { wm.removeView(it) } }
        crosshairView = null
        launchIntroRoot?.let { runCatching { wm.removeView(it) } }
        launchIntroRoot = null
        miniRoot?.let { runCatching { wm.removeView(it) } }
        miniRoot = null
        hudRoot?.let { runCatching { wm.removeView(it) } }
        hudRoot = null
        isRunning = false
        super.onDestroy()
    }

    private fun measurePingMs(): Int? = runCatching {
        val start = android.os.SystemClock.elapsedRealtime()
        Socket().use { s -> s.connect(InetSocketAddress("1.1.1.1", 53), 1200) }
        (android.os.SystemClock.elapsedRealtime() - start).toInt().coerceAtLeast(1)
    }.getOrNull()

    /** Grafik sparkline live untuk kartu Performa. */
    private class SparklineGraphView(context: Context) : View(context) {
        private val points = ArrayList<Int>()
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            strokeWidth = 3f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        fun updateData(data: List<Int>) {
            points.clear()
            points.addAll(data)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val src = if (points.size >= 2) points else listOf(45, 52, 48, 58, 60, 56, 60)
            val maxV = (src.maxOrNull() ?: 60).coerceAtLeast(60).toFloat()
            val path = Path()
            val fill = Path()
            val step = w / (src.size - 1).coerceAtLeast(1)
            src.forEachIndexed { i, v ->
                val x = i * step
                val y = h - ((v.coerceIn(0, maxV.toInt()) / maxV) * (h - 6f)) - 3f
                if (i == 0) {
                    path.moveTo(x, y)
                    fill.moveTo(x, h)
                    fill.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo((src.size - 1) * step, h)
            fill.close()
            fillPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                Color.argb(95, 30, 230, 163),
                Color.argb(5, 30, 230, 163),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(fill, fillPaint)
            canvas.drawPath(path, linePaint)
        }
    }
}