package com.example.optimizer

import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.view.Choreographer
import android.view.WindowManager
import com.example.gamespace.GameHardwareTelemetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class BenchmarkPhase(val label: String) {
    CPU_SINGLE("CPU Single-Core"),
    CPU_MULTI("CPU Multi-Core"),
    MEMORY("Memori RAM"),
    STORAGE("Storage I/O"),
    GPU_UX("GPU & Frame Pacing"),
    THERMAL("Stabilitas Termal"),
    STRESS("Thermal Stress Test (3m)")
}

enum class BenchmarkGrade(val badge: String, val label: String) {
    S_PLUS("S+", "Flagship"),
    S("S", "Gaming Pro"),
    A("A", "Competitive"),
    B("B", "Mainstream"),
    C("C", "Entry");

    companion object {
        fun fromScore(score: Int): BenchmarkGrade = when {
            score >= 380_000 -> S_PLUS
            score >= 280_000 -> S
            score >= 190_000 -> A
            score >= 110_000 -> B
            else -> C
        }
    }
}

@Serializable
data class PrimeBenchmarkDetail(
    val packageName: String,
    val stage: String,
    val totalScore: Int,
    val cpuScore: Int,
    val cpuSingleScore: Int = 0,
    val cpuMultiScore: Int = 0,
    val memScore: Int,
    val storageScore: Int = 0,
    val gpuUxScore: Int,
    val stabilityScore: Int,
    val avgFps: Float,
    val minFps: Float,
    val maxFps: Float,
    val onePercentLowFps: Float,
    val avgFrameTimeMs: Float,
    val frameDrops: Int,
    val ramBandwidthMbPerSec: Int,
    val storageReadMbPerSec: Int = 0,
    val storageWriteMbPerSec: Int = 0,
    val startTempC: Float,
    val endTempC: Float,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val recordedAt: Long = System.currentTimeMillis()
)

@Serializable
data class StressSample(
    val elapsedSec: Int,
    val fps: Float,
    val tempC: Float
)

@Serializable
data class PrimeStressTestResult(
    val packageName: String,
    val appName: String,
    val samples: List<StressSample>,
    val avgFps: Float,
    val minFps: Float,
    val maxFps: Float,
    val startTempC: Float,
    val peakTempC: Float,
    val stabilityPercent: Int,
    val throttled: Boolean,
    val durationSec: Int,
    val recordedAt: Long = System.currentTimeMillis()
)

data class PrimeHardwareInfo(
    val deviceModel: String,
    val socName: String,
    val abi: String,
    val androidVersion: String,
    val cpuCores: Int,
    val coreFreqsMhz: List<Int>,
    val totalRamMb: Int,
    val availRamMb: Int,
    val screenResolution: String,
    val refreshRateHz: Int,
    val hasGyroscope: Boolean,
    val hasAccelerometer: Boolean,
    val hasMagnetometer: Boolean
)

data class PrimeBenchmarkLiveState(
    val phase: BenchmarkPhase,
    val progress: Float,
    val statusText: String,
    val liveFps: Float,
    val liveTempC: Float,
    val isStressRenderActive: Boolean,
    val stressSamples: List<StressSample> = emptyList()
)

object PrimeBenchmarkStore {
    private const val PREFS = "prime_benchmark_details"
    private const val KEY_MAP = "details_json"
    private const val KEY_STRESS = "stress_json"
    private val json = Json { ignoreUnknownKeys = true }

    fun keyFor(packageName: String, stage: String): String = "$packageName|$stage"

    fun load(context: Context): Map<String, PrimeBenchmarkDetail> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MAP, null)
            ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, PrimeBenchmarkDetail>>(raw)
        }.getOrDefault(emptyMap())
    }

    fun save(context: Context, detail: PrimeBenchmarkDetail): Map<String, PrimeBenchmarkDetail> {
        val current = load(context).toMutableMap()
        current[keyFor(detail.packageName, detail.stage)] = detail
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP, json.encodeToString(current))
            .apply()
        return current
    }

    fun loadStress(context: Context): PrimeStressTestResult? {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STRESS, null)
            ?: return null
        return runCatching {
            json.decodeFromString<PrimeStressTestResult>(raw)
        }.getOrNull()
    }

    fun saveStress(context: Context, result: PrimeStressTestResult): PrimeStressTestResult {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STRESS, json.encodeToString(result))
            .apply()
        return result
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

object PrimeHardwareInspector {
    fun read(context: Context, refreshRateHz: Int = 60): PrimeHardwareInfo {
        val app = context.applicationContext
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).toInt()
        val availRamMb = (memInfo.availMem / (1024L * 1024L)).toInt()

        val metrics = app.resources.displayMetrics
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        @Suppress("DEPRECATION")
        val displayHz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                app.display?.refreshRate?.roundToInt() ?: refreshRateHz
            } else {
                wm?.defaultDisplay?.refreshRate?.roundToInt() ?: refreshRateHz
            }
        }.getOrDefault(refreshRateHz)

        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val coreFreqs = (0 until cores).map { idx ->
            runCatching {
                val f = File("/sys/devices/system/cpu/cpu$idx/cpufreq/scaling_cur_freq")
                if (f.exists() && f.canRead()) {
                    f.readText().trim().toInt() / 1000
                } else 0
            }.getOrDefault(0)
        }

        val sm = app.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val hasGyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
        val hasAccel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        val hasMag = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        return PrimeHardwareInfo(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            socName = soc,
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            cpuCores = cores,
            coreFreqsMhz = coreFreqs,
            totalRamMb = totalRamMb,
            availRamMb = availRamMb,
            screenResolution = "${metrics.widthPixels}x${metrics.heightPixels}",
            refreshRateHz = displayHz,
            hasGyroscope = hasGyro,
            hasAccelerometer = hasAccel,
            hasMagnetometer = hasMag
        )
    }
}

object PrimeBenchmarkEngine {

    suspend fun run(
        context: Context,
        packageName: String,
        stage: String,
        telemetryProvider: () -> GameHardwareTelemetry,
        onProgress: (PrimeBenchmarkLiveState) -> Unit
    ): PrimeBenchmarkDetail {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val startTemp = readTemp(context, telemetryProvider)

        // 1A. CPU Single-Core (0.00 -> 0.14)
        onProgress(
            PrimeBenchmarkLiveState(
                phase = BenchmarkPhase.CPU_SINGLE,
                progress = 0.03f,
                statusText = "CPU Single-Core...",
                liveFps = 0f,
                liveTempC = startTemp,
                isStressRenderActive = false
            )
        )
        val singleOpsPerSec = runCpuWorkload(cores = 1, totalDurationMs = 1_400L) { frac ->
            onProgress(
                PrimeBenchmarkLiveState(
                    phase = BenchmarkPhase.CPU_SINGLE,
                    progress = 0.03f + frac * 0.11f,
                    statusText = "CPU Single-Core (${(frac * 100).roundToInt()}%)",
                    liveFps = 0f,
                    liveTempC = readTemp(context, telemetryProvider),
                    isStressRenderActive = false
                )
            )
        }
        val cpuSingleScore = (singleOpsPerSec * 0.055).roundToInt().coerceIn(2_000, 65_000)

        // 1B. CPU Multi-Core (0.14 -> 0.32)
        val multiOpsPerSec = runCpuWorkload(cores = cores, totalDurationMs = 2_000L) { frac ->
            onProgress(
                PrimeBenchmarkLiveState(
                    phase = BenchmarkPhase.CPU_MULTI,
                    progress = 0.14f + frac * 0.18f,
                    statusText = "CPU Multi-Core $cores Core (${(frac * 100).roundToInt()}%)",
                    liveFps = 0f,
                    liveTempC = readTemp(context, telemetryProvider),
                    isStressRenderActive = false
                )
            )
        }
        val cpuMultiScore = (multiOpsPerSec * 0.036).roundToInt().coerceIn(3_000, 140_000)
        val cpuScore = cpuSingleScore + cpuMultiScore

        // 2. Memory Bandwidth (0.32 -> 0.50)
        onProgress(
            PrimeBenchmarkLiveState(
                phase = BenchmarkPhase.MEMORY,
                progress = 0.34f,
                statusText = "Mengukur bandwidth RAM...",
                liveFps = 0f,
                liveTempC = readTemp(context, telemetryProvider),
                isStressRenderActive = false
            )
        )
        val ramMbPerSec = runMemoryWorkload { frac ->
            onProgress(
                PrimeBenchmarkLiveState(
                    phase = BenchmarkPhase.MEMORY,
                    progress = 0.34f + frac * 0.16f,
                    statusText = "Memori RAM (${(frac * 100).roundToInt()}%)",
                    liveFps = 0f,
                    liveTempC = readTemp(context, telemetryProvider),
                    isStressRenderActive = false
                )
            )
        }
        val memScore = (ramMbPerSec * 12.5).roundToInt().coerceIn(3_000, 100_000)

        // 3. Storage I/O Read/Write (0.50 -> 0.66)
        onProgress(
            PrimeBenchmarkLiveState(
                phase = BenchmarkPhase.STORAGE,
                progress = 0.52f,
                statusText = "Mengukur Storage Read/Write...",
                liveFps = 0f,
                liveTempC = readTemp(context, telemetryProvider),
                isStressRenderActive = false
            )
        )
        val (writeMbPerSec, readMbPerSec) = runStorageWorkload(context) { frac ->
            onProgress(
                PrimeBenchmarkLiveState(
                    phase = BenchmarkPhase.STORAGE,
                    progress = 0.52f + frac * 0.14f,
                    statusText = "Storage I/O (${(frac * 100).roundToInt()}%)",
                    liveFps = 0f,
                    liveTempC = readTemp(context, telemetryProvider),
                    isStressRenderActive = false
                )
            )
        }
        val storageScore = ((readMbPerSec * 45) + (writeMbPerSec * 60)).coerceIn(2_000, 80_000)

        // 4. GPU & Frame Pacing Stress (0.66 -> 0.92)
        val frameResult = runGpuFramePacingWorkload(
            durationMs = 3_600L,
            onSample = { frac, fps ->
                onProgress(
                    PrimeBenchmarkLiveState(
                        phase = BenchmarkPhase.GPU_UX,
                        progress = 0.66f + frac * 0.26f,
                        statusText = "GPU & Frame Pacing (${fps.roundToInt()} FPS)",
                        liveFps = fps,
                        liveTempC = readTemp(context, telemetryProvider),
                        isStressRenderActive = true
                    )
                )
            }
        )
        val gpuUxScore = (
            (frameResult.avgFps * 950f) +
                (frameResult.onePercentLowFps * 650f) -
                (frameResult.frameDrops * 450f)
            ).roundToInt().coerceIn(4_000, 180_000)

        // 5. Thermal & Stability (0.92 -> 1.00)
        onProgress(
            PrimeBenchmarkLiveState(
                phase = BenchmarkPhase.THERMAL,
                progress = 0.95f,
                statusText = "Menganalisis stabilitas termal...",
                liveFps = frameResult.avgFps,
                liveTempC = readTemp(context, telemetryProvider),
                isStressRenderActive = false
            )
        )
        delay(450L)
        val endTemp = readTemp(context, telemetryProvider)
        val tempDelta = (endTemp - startTemp).coerceAtLeast(0f)
        val consistency = if (frameResult.avgFps > 0f) {
            (frameResult.onePercentLowFps / frameResult.avgFps).coerceIn(0f, 1f)
        } else 0.8f
        val thermalPenalty = (tempDelta * 1_800f).roundToInt()
        val stabilityScore = ((consistency * 45_000f).roundToInt() - thermalPenalty).coerceIn(2_000, 50_000)

        val totalScore = cpuScore + memScore + storageScore + gpuUxScore + stabilityScore

        onProgress(
            PrimeBenchmarkLiveState(
                phase = BenchmarkPhase.THERMAL,
                progress = 1f,
                statusText = "Selesai • Skor $totalScore",
                liveFps = frameResult.avgFps,
                liveTempC = endTemp,
                isStressRenderActive = false
            )
        )

        return PrimeBenchmarkDetail(
            packageName = packageName,
            stage = stage,
            totalScore = totalScore,
            cpuScore = cpuScore,
            cpuSingleScore = cpuSingleScore,
            cpuMultiScore = cpuMultiScore,
            memScore = memScore,
            storageScore = storageScore,
            gpuUxScore = gpuUxScore,
            stabilityScore = stabilityScore,
            avgFps = round1(frameResult.avgFps),
            minFps = round1(frameResult.minFps),
            maxFps = round1(frameResult.maxFps),
            onePercentLowFps = round1(frameResult.onePercentLowFps),
            avgFrameTimeMs = round1(frameResult.avgFrameTimeMs),
            frameDrops = frameResult.frameDrops,
            ramBandwidthMbPerSec = ramMbPerSec,
            storageReadMbPerSec = readMbPerSec,
            storageWriteMbPerSec = writeMbPerSec,
            startTempC = round1(startTemp),
            endTempC = round1(endTemp),
            cpuCores = cores
        )
    }

    suspend fun runStressTest(
        context: Context,
        packageName: String,
        appName: String,
        durationSec: Int = 180,
        telemetryProvider: () -> GameHardwareTelemetry,
        onProgress: (PrimeBenchmarkLiveState) -> Unit
    ): PrimeStressTestResult {
        val cores = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
        val startTemp = readTemp(context, telemetryProvider)
        val samples = mutableListOf<StressSample>()
        val allFps = mutableListOf<Float>()

        val frameDeltasMs = mutableListOf<Float>()
        var lastFrameNs = 0L
        var active = true

        val choreographer = withContext(Dispatchers.Main) { Choreographer.getInstance() }
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                    if (deltaMs in 2f..500f) {
                        frameDeltasMs.add(deltaMs)
                    }
                }
                lastFrameNs = frameTimeNanos
                choreographer.postFrameCallback(this)
            }
        }

        withContext(Dispatchers.Main) { choreographer.postFrameCallback(callback) }
        try {
            coroutineScope {
                val cpuLoadJob = async(Dispatchers.Default) {
                    var x = 1.2345
                    while (isActive && active) {
                        for (i in 1..1500) {
                            x = sin(x) * cos(x) + sqrt(x.coerceAtLeast(1.0) + (i % 17))
                        }
                        if (cores > 1) delay(4L)
                    }
                    x
                }

                val intervalSec = 5
                val steps = (durationSec / intervalSec).coerceAtLeast(1)
                for (step in 1..steps) {
                    delay(intervalSec * 1000L)
                    val elapsed = step * intervalSec
                    val window = withContext(Dispatchers.Main) {
                        val copy = frameDeltasMs.toList()
                        frameDeltasMs.clear()
                        copy
                    }
                    val fps = if (window.isNotEmpty()) {
                        (1000f / window.average().toFloat()).coerceIn(1f, 240f)
                    } else 60f
                    allFps.add(fps)
                    val temp = readTemp(context, telemetryProvider)
                    samples.add(StressSample(elapsedSec = elapsed, fps = round1(fps), tempC = round1(temp)))

                    val remainingSec = (durationSec - elapsed).coerceAtLeast(0)
                    onProgress(
                        PrimeBenchmarkLiveState(
                            phase = BenchmarkPhase.STRESS,
                            progress = elapsed.toFloat() / durationSec,
                            statusText = "Stress Test • ${elapsed}s/${durationSec}s (Sisa ${remainingSec}s)",
                            liveFps = round1(fps),
                            liveTempC = round1(temp),
                            isStressRenderActive = true,
                            stressSamples = samples.toList()
                        )
                    )
                }

                active = false
                cpuLoadJob.cancel()
            }
        } catch (c: CancellationException) {
            throw c
        } finally {
            active = false
            withContext(Dispatchers.Main) { choreographer.removeFrameCallback(callback) }
        }

        val avgFps = if (allFps.isNotEmpty()) allFps.average().toFloat() else 60f
        val minFps = allFps.minOrNull() ?: avgFps
        val maxFps = allFps.maxOrNull() ?: avgFps
        val peakTemp = samples.maxOfOrNull { it.tempC } ?: startTemp
        val earlyFps = allFps.take((allFps.size / 3).coerceAtLeast(1)).average().toFloat()
        val lateFps = allFps.takeLast((allFps.size / 3).coerceAtLeast(1)).average().toFloat()
        val stabilityPct = if (maxFps > 0f) ((minFps / maxFps) * 100f).roundToInt().coerceIn(10, 100) else 100
        val throttled = (earlyFps - lateFps >= 6f) || (peakTemp >= 43.5f && stabilityPct < 85)

        return PrimeStressTestResult(
            packageName = packageName,
            appName = appName,
            samples = samples,
            avgFps = round1(avgFps),
            minFps = round1(minFps),
            maxFps = round1(maxFps),
            startTempC = round1(startTemp),
            peakTempC = round1(peakTemp),
            stabilityPercent = stabilityPct,
            throttled = throttled,
            durationSec = durationSec
        )
    }

    private suspend fun runCpuWorkload(
        cores: Int,
        totalDurationMs: Long,
        onTick: (Float) -> Unit
    ): Double = withContext(Dispatchers.Default) {
        val stepMs = 240L
        val steps = (totalDurationMs / stepMs).toInt().coerceAtLeast(1)
        var totalUnits = 0L
        val startNs = SystemClock.elapsedRealtimeNanos()

        for (step in 1..steps) {
            val unitsThisStep = coroutineScope {
                (0 until cores).map { workerIdx ->
                    async {
                        var acc = (workerIdx + 1).toDouble()
                        var count = 0L
                        val deadline = SystemClock.elapsedRealtime() + stepMs
                        while (SystemClock.elapsedRealtime() < deadline) {
                            var x = acc
                            for (k in 1..400) {
                                x = sin(x) * cos(x) + sqrt(x.coerceAtLeast(1.0) + k)
                            }
                            acc = x
                            count += 400L
                        }
                        if (acc.isNaN()) 0L else count
                    }
                }.awaitAll().sum()
            }
            totalUnits += unitsThisStep
            onTick(step.toFloat() / steps)
        }

        val elapsedSec = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0).coerceAtLeast(0.1)
        totalUnits / elapsedSec
    }

    private suspend fun runMemoryWorkload(
        onTick: (Float) -> Unit
    ): Int = withContext(Dispatchers.Default) {
        val bufferInts = 2 * 1024 * 1024 // 8 MB per buffer
        val src = IntArray(bufferInts) { it * 31 + 7 }
        val dst = IntArray(bufferInts)
        val steps = 6
        var bytesMoved = 0L
        val startNs = SystemClock.elapsedRealtimeNanos()

        for (s in 1..steps) {
            val deadline = SystemClock.elapsedRealtime() + 250L
            while (SystemClock.elapsedRealtime() < deadline) {
                System.arraycopy(src, 0, dst, 0, bufferInts)
                var checksum = 0
                var i = 0
                while (i < bufferInts) {
                    checksum += dst[i]
                    i += 64
                }
                src[0] = checksum
                bytesMoved += bufferInts.toLong() * 4L * 2L
            }
            onTick(s.toFloat() / steps)
        }

        val elapsedSec = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0).coerceAtLeast(0.1)
        ((bytesMoved / (1024.0 * 1024.0)) / elapsedSec).roundToInt().coerceAtLeast(100)
    }

    private suspend fun runStorageWorkload(
        context: Context,
        onTick: (Float) -> Unit
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "prime_io_bench.tmp")
        val chunk = ByteArray(1024 * 1024) { (it * 13).toByte() } // 1 MB
        val totalMb = 16
        var writeMbPerSec = 120
        var readMbPerSec = 250

        try {
            val wStart = SystemClock.elapsedRealtimeNanos()
            FileOutputStream(tempFile).use { fos ->
                for (i in 1..totalMb) {
                    fos.write(chunk)
                    if (i % 4 == 0) onTick((i.toFloat() / totalMb) * 0.5f)
                }
                fos.fd.sync()
            }
            val wSec = ((SystemClock.elapsedRealtimeNanos() - wStart) / 1_000_000_000.0).coerceAtLeast(0.02)
            writeMbPerSec = (totalMb / wSec).roundToInt().coerceAtLeast(10)

            val rStart = SystemClock.elapsedRealtimeNanos()
            val readBuf = ByteArray(1024 * 1024)
            var readCount = 0
            FileInputStream(tempFile).use { fis ->
                while (fis.read(readBuf) > 0) {
                    readCount++
                    if (readCount % 4 == 0) onTick(0.5f + (readCount.toFloat() / totalMb) * 0.5f)
                }
            }
            val rSec = ((SystemClock.elapsedRealtimeNanos() - rStart) / 1_000_000_000.0).coerceAtLeast(0.02)
            readMbPerSec = (totalMb / rSec).roundToInt().coerceAtLeast(10)
        } finally {
            runCatching { tempFile.delete() }
        }
        writeMbPerSec to readMbPerSec
    }

    private data class FrameMeasurement(
        val avgFps: Float,
        val minFps: Float,
        val maxFps: Float,
        val onePercentLowFps: Float,
        val avgFrameTimeMs: Float,
        val frameDrops: Int
    )

    private suspend fun runGpuFramePacingWorkload(
        durationMs: Long,
        onSample: (Float, Float) -> Unit
    ): FrameMeasurement = withContext(Dispatchers.Main) {
        val frameDeltasMs = mutableListOf<Float>()
        var lastFrameNs = 0L
        var active = true

        val choreographer = Choreographer.getInstance()
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                    if (deltaMs in 2f..500f) {
                        frameDeltasMs.add(deltaMs)
                    }
                }
                lastFrameNs = frameTimeNanos
                choreographer.postFrameCallback(this)
            }
        }

        choreographer.postFrameCallback(callback)
        try {
            val steps = 9
            val stepDelay = durationMs / steps
            for (i in 1..steps) {
                delay(stepDelay)
                val recent = frameDeltasMs.takeLast(30)
                val instantFps = if (recent.isNotEmpty()) {
                    (1000f / recent.average().toFloat()).coerceIn(1f, 240f)
                } else 60f
                onSample(i.toFloat() / steps, instantFps)
            }
        } catch (c: CancellationException) {
            throw c
        } finally {
            active = false
            choreographer.removeFrameCallback(callback)
        }

        if (frameDeltasMs.isEmpty()) {
            return@withContext FrameMeasurement(60f, 60f, 60f, 58f, 16.7f, 0)
        }

        val fpsList = frameDeltasMs.map { (1000f / it).coerceIn(1f, 240f) }
        val sortedAsc = fpsList.sorted()
        val onePercentCount = (sortedAsc.size / 100).coerceAtLeast(1)
        val onePercentLow = sortedAsc.take(onePercentCount).average().toFloat()
        val avgFrameMs = frameDeltasMs.average().toFloat()
        val drops = frameDeltasMs.count { it > 22.2f }

        FrameMeasurement(
            avgFps = fpsList.average().toFloat(),
            minFps = sortedAsc.first(),
            maxFps = sortedAsc.last(),
            onePercentLowFps = onePercentLow,
            avgFrameTimeMs = avgFrameMs,
            frameDrops = drops
        )
    }

    private fun readTemp(context: Context, telemetryProvider: () -> GameHardwareTelemetry): Float {
        val fromTelemetry = telemetryProvider().batteryTempC
        if (fromTelemetry > 0f) return fromTelemetry
        val direct = ProGamingFeaturesEngine.readBatteryTemperatureCelsius(context)
        return if (direct > 0f) direct else 35.0f
    }

    private fun round1(v: Float): Float = (v * 10f).roundToInt() / 10f
}
