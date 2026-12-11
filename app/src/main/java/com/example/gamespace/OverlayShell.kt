package com.example.gamespace

import android.content.Context
import com.example.adb.ShellStreamEvent
import com.example.shizuku.ShizukuManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Mengelola aktivasi Root (`su` - Level 3) secara eksplisit oleh pengguna.
 * Fitur root hanya terbuka jika pengguna sudah melakukan aktivasi Root terlebih dahulu.
 */
object RootAccessManager {
    private const val PREF_NAME = "mizzx_root_prefs"
    private const val KEY_ACTIVATED = "root_activated"

    @Volatile
    private var initialized = false

    private val _isActivated = MutableStateFlow(false)
    val isActivated: StateFlow<Boolean> = _isActivated.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _isActivated.value = prefs.getBoolean(KEY_ACTIVATED, false)
            initialized = true
        }
    }

    fun isRootActive(context: Context): Boolean {
        init(context)
        return _isActivated.value
    }

    fun hasSuBinary(): Boolean = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/adb/magisk/magisk",
        "/data/adb/ksu/bin/su"
    ).any { File(it).exists() }

    suspend fun activateRoot(context: Context): Boolean {
        init(context)
        if (_isChecking.value) return _isActivated.value
        _isChecking.value = true
        _lastError.value = null

        val granted = withContext(Dispatchers.IO) {
            runCatching {
                val p = ProcessBuilder("su", "-c", "id").start()
                val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText()
                p.waitFor()
                out.contains("uid=0")
            }.getOrDefault(false)
        }

        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVATED, granted)
            .apply()

        _isActivated.value = granted
        if (!granted) {
            _lastError.value = if (hasSuBinary()) {
                "Izin Root (su) ditolak. Izinkan di Magisk / KernelSU lalu coba lagi."
            } else {
                "Perangkat belum terdeteksi Root (su tidak ditemukan)."
            }
        }
        _isChecking.value = false
        return granted
    }

    fun deactivateRoot(context: Context) {
        init(context)
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVATED, false)
            .apply()
        _isActivated.value = false
        _lastError.value = null
    }

    fun runCommandFlow(context: Context, command: String): Flow<ShellStreamEvent> =
        streamSu(context, command, isScript = false)

    fun runScriptFlow(context: Context, content: String): Flow<ShellStreamEvent> =
        streamSu(context, content, isScript = true)

    private fun streamSu(context: Context, payload: String, isScript: Boolean): Flow<ShellStreamEvent> = channelFlow {
        if (!isRootActive(context)) {
            send(ShellStreamEvent.Stderr("Aktivasi Root (Level 3) di menu Home terlebih dahulu.\n"))
            send(ShellStreamEvent.Completed(-1))
            return@channelFlow
        }
        val process = try {
            withContext(Dispatchers.IO) {
                if (isScript) ProcessBuilder("su").start()
                else ProcessBuilder("su", "-c", payload).start()
            }
        } catch (e: Exception) {
            send(ShellStreamEvent.Stderr(e.message ?: "Gagal memulai shell su."))
            send(ShellStreamEvent.Completed(-1))
            return@channelFlow
        }
        try {
            if (isScript) {
                launch(Dispatchers.IO) {
                    runCatching {
                        process.outputStream.bufferedWriter(Charsets.UTF_8).use { w ->
                            val text = payload.replace("\r\n", "\n").replace('\r', '\n')
                            w.write(text)
                            if (!text.endsWith("\n")) w.newLine()
                            w.write("exit\n")
                        }
                    }
                }
            } else {
                runCatching { process.outputStream.close() }
            }
            val out = launch(Dispatchers.IO) {
                val reader = process.inputStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stdout(line + "\n"))
                }
            }
            val err = launch(Dispatchers.IO) {
                val reader = process.errorStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stderr(line + "\n"))
                }
            }
            val code = withContext(Dispatchers.IO) { process.waitFor() }
            out.join()
            err.join()
            send(ShellStreamEvent.Completed(code))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            send(ShellStreamEvent.Stderr(e.message ?: "Shell su terputus."))
            send(ShellStreamEvent.Completed(-1))
        } finally {
            runCatching { process.destroy() }
        }
    }
}

/**
 * Menjalankan perintah / skrip .sh untuk overlay game.
 * Urutan prioritas hak akses:
 * 1. Root (`su` - Level 3, hanya jika sudah diaktivasi di RootAccessManager)
 * 2. Shizuku (hak ADB shell)
 * 3. Shell lokal aplikasi (hak terbatas)
 */
class OverlayShell(context: Context) {

    private val appContext = context.applicationContext
    val shizuku = ShizukuManager(appContext)

    init {
        RootAccessManager.init(appContext)
    }

    val hasRoot: Boolean
        get() = RootAccessManager.isRootActive(appContext)

    fun isPrivileged(): Boolean = hasRoot || shizuku.status.value.isReady

    fun modeLabel(): String = when {
        hasRoot -> "Root (su) • LV 3"
        shizuku.status.value.isReady -> "Shizuku / ADB"
        else -> "Mode Terbatas"
    }

    /** Mengecek akses root hanya jika pengguna sudah mengaktifkan Root (Level 3). */
    fun checkRootSync(): Boolean {
        if (!RootAccessManager.isRootActive(appContext)) return false
        return runCatching {
            val p = ProcessBuilder("su", "-c", "id").start()
            val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText()
            p.waitFor()
            out.contains("uid=0")
        }.getOrDefault(false)
    }

    suspend fun ensureRootChecked(): Boolean = withContext(Dispatchers.IO) {
        checkRootSync()
    }

    fun runCommand(command: String): Flow<ShellStreamEvent> = when {
        hasRoot -> processRun("su", command, isScript = false)
        shizuku.status.value.isReady -> shizuku.executeCommand(command)
        else -> processRun("sh", command, isScript = false)
    }

    fun runScript(content: String): Flow<ShellStreamEvent> = when {
        hasRoot -> processRun("su", content, isScript = true)
        shizuku.status.value.isReady -> shizuku.executeScript(content)
        else -> processRun("sh", content, isScript = true)
    }

    /** Menjalankan perintah singkat dan mengembalikan stdout-nya (maks [timeoutMs]). */
    suspend fun readStdout(command: String, timeoutMs: Long = 3_000L): String {
        val sb = StringBuilder()
        withTimeoutOrNull(timeoutMs) {
            runCommand(command).collect { if (it is ShellStreamEvent.Stdout) sb.append(it.text) }
        }
        return sb.toString()
    }

    fun dispose() {
        runCatching { shizuku.dispose() }
    }

    private fun processRun(bin: String, payload: String, isScript: Boolean): Flow<ShellStreamEvent> = channelFlow {
        val process = try {
            withContext(Dispatchers.IO) {
                if (isScript) ProcessBuilder(bin).start()
                else ProcessBuilder(bin, "-c", payload).start()
            }
        } catch (e: Exception) {
            send(ShellStreamEvent.Stderr(e.message ?: "Gagal memulai shell ($bin)."))
            send(ShellStreamEvent.Completed(-1))
            return@channelFlow
        }

        try {
            if (isScript) {
                launch(Dispatchers.IO) {
                    runCatching {
                        process.outputStream.bufferedWriter(Charsets.UTF_8).use { w ->
                            val text = payload.replace("\r\n", "\n").replace('\r', '\n')
                            w.write(text)
                            if (!text.endsWith("\n")) w.newLine()
                            if (bin == "su") w.write("exit\n")
                        }
                    }
                }
            } else {
                runCatching { process.outputStream.close() }
            }

            val out = launch(Dispatchers.IO) {
                val reader = process.inputStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stdout(line + "\n"))
                }
            }
            val err = launch(Dispatchers.IO) {
                val reader = process.errorStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stderr(line + "\n"))
                }
            }
            val code = withContext(Dispatchers.IO) { process.waitFor() }
            out.join()
            err.join()
            send(ShellStreamEvent.Completed(code))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            send(ShellStreamEvent.Stderr(e.message ?: "Shell terputus."))
            send(ShellStreamEvent.Completed(-1))
        } finally {
            runCatching { process.destroy() }
        }
    }
}

/** Hasil satu kali pembacaan statistik perangkat untuk overlay. */
data class OverlayReading(val cpuPercent: Int?, val gpuPercent: Int?)

/**
 * Membaca CPU & GPU lewat shell. CPU dihitung dari selisih /proc/stat antar pembacaan,
 * GPU dari node sysfs (Adreno/kgsl, Mali, devfreq) yang tersedia di perangkat.
 */
class OverlayStatsReader {
    private var prevTotal = 0L
    private var prevIdle = 0L

    fun parse(raw: String): OverlayReading {
        var cpu: Int? = null
        var gpuDirect: Int? = null
        var gpuBusy: Int? = null

        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trim()
            when {
                line.startsWith("cpu ") -> {
                    val n = line.split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                    if (n.size >= 4) {
                        val idle = n[3] + (n.getOrNull(4) ?: 0L)
                        val total = n.take(8).sum()
                        if (prevTotal > 0L && total > prevTotal) {
                            val dTotal = total - prevTotal
                            val dBusy = dTotal - (idle - prevIdle)
                            cpu = (dBusy * 100 / dTotal).toInt().coerceIn(0, 100)
                        }
                        prevTotal = total
                        prevIdle = idle
                    }
                }
                line.startsWith("GPUBUSY=") -> {
                    val nums = Regex("\\d+").findAll(line.substringAfter('=')).map { it.value.toLong() }.toList()
                    if (nums.size >= 2 && nums[1] > 0L) {
                        gpuBusy = (nums[0] * 100 / nums[1]).toInt().coerceIn(0, 100)
                    }
                }
                line.startsWith("GPU=") -> {
                    val first = Regex("\\d+").find(line.substringAfter('='))?.value?.toIntOrNull()
                    if (first != null) gpuDirect = first.coerceIn(0, 100)
                }
            }
        }
        return OverlayReading(cpu, gpuDirect ?: gpuBusy)
    }

    companion object {
        /** Satu perintah shell yang mengeluarkan baris "cpu ...", "GPU=..." dan "GPUBUSY=...". */
        val STATS_COMMAND: String = listOf(
            "head -n 1 /proc/stat 2>/dev/null",
            "for f in /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage /sys/kernel/gpu/gpu_busy " +
                "/sys/class/misc/mali0/device/utilisation /sys/devices/platform/*.mali/utilization " +
                "/sys/class/devfreq/*gpu*/load /sys/class/devfreq/*mali*/load; do",
            "  if [ -r \"\$f\" ]; then echo \"GPU=\$(cat \"\$f\" 2>/dev/null)\"; break; fi",
            "done",
            "if [ -r /sys/class/kgsl/kgsl-3d0/gpubusy ]; then " +
                "echo \"GPUBUSY=\$(cat /sys/class/kgsl/kgsl-3d0/gpubusy 2>/dev/null)\"; fi"
        ).joinToString("\n")
    }
}


data class RootModuleInfo(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val enabled: Boolean,
    val pendingRemove: Boolean
)

/**
 * Pengelola instalasi & kontrol Module Root (Magisk / KernelSU / APatch).
 * Memerlukan aktivasi Root (Level 3) di [RootAccessManager].
 */
object RootModuleManager {

    suspend fun detectManagerName(context: Context): String = withContext(Dispatchers.IO) {
        if (!RootAccessManager.isRootActive(context)) return@withContext "Belum Aktivasi"
        runCatching {
            val p = ProcessBuilder(
                "su", "-c",
                "if command -v magisk >/dev/null 2>&1; then echo Magisk; " +
                    "elif command -v ksud >/dev/null 2>&1; then echo KernelSU; " +
                    "elif command -v apd >/dev/null 2>&1; then echo APatch; " +
                    "else echo Root; fi"
            ).start()
            val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText().trim()
            p.waitFor()
            out.ifBlank { "Root" }
        }.getOrDefault("Root")
    }

    suspend fun listModules(context: Context): List<RootModuleInfo> = withContext(Dispatchers.IO) {
        if (!RootAccessManager.isRootActive(context)) return@withContext emptyList()
        val script =
            "for d in /data/adb/modules/*; do\n" +
            "  [ -d \"\$d\" ] || continue\n" +
            "  id=\$(basename \"\$d\")\n" +
            "  name=\"\$id\"; ver=\"\"; author=\"\"; desc=\"\"\n" +
            "  if [ -f \"\$d/module.prop\" ]; then\n" +
            "    name=\$(grep -m1 '^name=' \"\$d/module.prop\" | cut -d= -f2-)\n" +
            "    ver=\$(grep -m1 '^version=' \"\$d/module.prop\" | cut -d= -f2-)\n" +
            "    author=\$(grep -m1 '^author=' \"\$d/module.prop\" | cut -d= -f2-)\n" +
            "    desc=\$(grep -m1 '^description=' \"\$d/module.prop\" | cut -d= -f2-)\n" +
            "  fi\n" +
            "  en=1; [ -f \"\$d/disable\" ] && en=0\n" +
            "  rmf=0; [ -f \"\$d/remove\" ] && rmf=1\n" +
            "  printf '%s|%s|%s|%s|%s|%s|%s\n' \"\$id\" \"\$name\" \"\$ver\" \"\$author\" \"\$desc\" \"\$en\" \"\$rmf\"\n" +
            "done"

        val raw = runCatching {
            val p = ProcessBuilder("su", "-c", script).start()
            val out = p.inputStream.bufferedReader(Charsets.UTF_8).readText()
            p.waitFor()
            out
        }.getOrDefault("")

        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("|") }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 7)
                if (parts.size < 7) null else RootModuleInfo(
                    id = parts[0],
                    name = parts[1].ifBlank { parts[0] },
                    version = parts[2],
                    author = parts[3],
                    description = parts[4],
                    enabled = parts[5] == "1",
                    pendingRemove = parts[6] == "1"
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    suspend fun setModuleEnabled(context: Context, id: String, enable: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!RootAccessManager.isRootActive(context)) return@withContext false
        val safeId = id.replace(Regex("[^a-zA-Z0-9._-]"), "")
        if (safeId.isBlank()) return@withContext false
        val cmd = if (enable) {
            "rm -f /data/adb/modules/$safeId/disable"
        } else {
            "touch /data/adb/modules/$safeId/disable"
        }
        runCatching {
            val p = ProcessBuilder("su", "-c", cmd).start()
            p.waitFor() == 0
        }.getOrDefault(false)
    }

    suspend fun toggleRemoveModule(context: Context, id: String, markRemove: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!RootAccessManager.isRootActive(context)) return@withContext false
        val safeId = id.replace(Regex("[^a-zA-Z0-9._-]"), "")
        if (safeId.isBlank()) return@withContext false
        val cmd = if (markRemove) {
            "touch /data/adb/modules/$safeId/remove"
        } else {
            "rm -f /data/adb/modules/$safeId/remove"
        }
        runCatching {
            val p = ProcessBuilder("su", "-c", cmd).start()
            p.waitFor() == 0
        }.getOrDefault(false)
    }

    fun installModuleZip(context: Context, uri: android.net.Uri): Flow<ShellStreamEvent> = channelFlow {
        if (!RootAccessManager.isRootActive(context)) {
            send(ShellStreamEvent.Stderr("Aktivasi Root (Level 3) di menu Home terlebih dahulu.\n"))
            send(ShellStreamEvent.Completed(-1))
            return@channelFlow
        }

        val tmpZip = File(context.cacheDir, "root_mod_${System.currentTimeMillis()}.zip")
        val copied = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmpZip.outputStream().use { out -> input.copyTo(out) }
                }
                tmpZip.exists() && tmpZip.length() > 0L
            }.getOrDefault(false)
        }

        if (!copied) {
            send(ShellStreamEvent.Stderr("Gagal membaca file module .zip.\n"))
            send(ShellStreamEvent.Completed(-1))
            return@channelFlow
        }

        val installCmd =
            "ZIP=\"${tmpZip.absolutePath}\"; " +
            "if command -v magisk >/dev/null 2>&1; then " +
            "  echo '[ROOT] Memasang lewat Magisk...'; magisk --install-module \"\$ZIP\"; " +
            "elif command -v ksud >/dev/null 2>&1; then " +
            "  echo '[ROOT] Memasang lewat KernelSU...'; ksud module install \"\$ZIP\"; " +
            "elif command -v apd >/dev/null 2>&1; then " +
            "  echo '[ROOT] Memasang lewat APatch...'; apd module install \"\$ZIP\"; " +
            "else " +
            "  echo '[ERR] Binary Magisk / KernelSU / APatch tidak ditemukan.' >&2; exit 1; " +
            "fi"

        var process: Process? = null
        try {
            process = withContext(Dispatchers.IO) { ProcessBuilder("su", "-c", installCmd).start() }
            val out = launch(Dispatchers.IO) {
                val reader = process.inputStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stdout(line + "\n"))
                }
            }
            val err = launch(Dispatchers.IO) {
                val reader = process.errorStream.bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = reader.readLine() ?: break
                    send(ShellStreamEvent.Stderr(line + "\n"))
                }
            }
            val code = withContext(Dispatchers.IO) { process.waitFor() }
            out.join()
            err.join()
            send(ShellStreamEvent.Completed(code))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            send(ShellStreamEvent.Stderr((e.message ?: "Gagal memasang module root.") + "\n"))
            send(ShellStreamEvent.Completed(-1))
        } finally {
            runCatching { process?.destroy() }
            runCatching { tmpZip.delete() }
        }
    }

    suspend fun rebootDevice(context: Context) {
        if (!RootAccessManager.isRootActive(context)) return
        withContext(Dispatchers.IO) {
            runCatching { ProcessBuilder("su", "-c", "svc power reboot || reboot").start() }
        }
    }
}
