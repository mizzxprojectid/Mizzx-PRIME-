package com.example.tweak

import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * Profil tekstur / Mode Ringan yang diterapkan OTOMATIS hanya selama game target berjalan,
 * lalu dikembalikan ke nilai asli saat game ditutup (supaya setprop global tidak "bocor"
 * ke aplikasi lain).
 */
@Serializable
data class TextureSessionProfile(
    val enabled: Boolean = false,
    val packages: Set<String> = emptySet(),
    /** false = hanya Mode Ringan (mis. GPU Mali), true = tekstur + Mode Ringan. */
    val textureEnabled: Boolean = true,
    val lodBias: Float = 0f,
    val sharpPixel: Boolean = false,
    val hardMipBoundary: Boolean = false,
    val renderScale: Float = 1f
) {
    /** True bila profil ini benar-benar mengubah sesuatu dari nilai asli. */
    val isNonDefault: Boolean
        get() = if (textureEnabled) {
            lodBias != 0f || sharpPixel || hardMipBoundary || renderScale < 1f
        } else {
            renderScale < 1f
        }
}

enum class VerifyState { OK, MISMATCH, UNKNOWN }

data class VerifyLine(val label: String, val state: VerifyState, val detail: String)

data class TextureVerifyResult(val lines: List<VerifyLine>) {
    val hasMismatch: Boolean get() = lines.any { it.state == VerifyState.MISMATCH }
    val allOk: Boolean get() = lines.isNotEmpty() && lines.all { it.state == VerifyState.OK }
}

/**
 * Membaca balik nilai yang terpasang di sistem. Ini HANYA membuktikan nilainya terpasang;
 * apakah game benar-benar memakainya (mis. game yang memaksa Vulkan mengabaikan ANGLE)
 * tetap harus dicek secara visual di dalam game.
 */
object TextureVerifier {

    suspend fun verify(
        packages: List<String>,
        textureEnabled: Boolean,
        lodBias: Float,
        renderScale: Float,
        expectActive: Boolean,
        runShell: suspend (String) -> String
    ): TextureVerifyResult {
        val pkgs = TextureTweakManager.sanitizePackages(packages)
        val lines = mutableListOf<VerifyLine>()

        if (textureEnabled) {
            val expectedLod = if (expectActive) lodBias else 0f
            val lodRaw = safeShell(runShell, "getprop debug.gles.texture_lod_bias").trim()
            val lodValue = lodRaw.toFloatOrNull()
            lines += when {
                lodValue == null && expectedLod == 0f ->
                    VerifyLine("LOD bias", VerifyState.OK, "tidak diatur (asli)")
                lodValue == null ->
                    VerifyLine("LOD bias", VerifyState.MISMATCH, "kosong, seharusnya $expectedLod")
                lodValue != null && abs(lodValue - expectedLod) < 0.01f ->
                    VerifyLine("LOD bias", VerifyState.OK, "$lodValue")
                else ->
                    VerifyLine("LOD bias", VerifyState.MISMATCH, "terbaca $lodValue, seharusnya $expectedLod")
            }

            val angleRaw = safeShell(runShell, "settings get global angle_gl_driver_selection_pkgs").trim()
            val angleList = angleRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() && it != "null" }
            if (expectActive) {
                val missing = pkgs.filter { it !in angleList }
                lines += if (missing.isEmpty()) {
                    VerifyLine("Driver ANGLE", VerifyState.OK, "aktif untuk ${pkgs.size} aplikasi")
                } else {
                    VerifyLine("Driver ANGLE", VerifyState.MISMATCH, "belum terpasang: ${missing.joinToString()}")
                }
            } else {
                lines += if (angleList.isEmpty()) {
                    VerifyLine("Driver ANGLE", VerifyState.OK, "tidak diatur (asli)")
                } else {
                    VerifyLine("Driver ANGLE", VerifyState.MISMATCH, "masih terpasang: ${angleList.joinToString()}")
                }
            }
        }

        for (pkg in pkgs) {
            val modes = safeShell(runShell, "cmd game list-modes $pkg").trim()
            val current = parseCurrentMode(modes)
            val wantPerformance = expectActive && renderScale < 1f
            val label = "Mode game ($pkg)"
            lines += when {
                current == null ->
                    VerifyLine(label, VerifyState.UNKNOWN, modes.lineSequence().firstOrNull()?.take(100).orEmpty()
                        .ifBlank { "perintah tidak mengembalikan data (ROM mungkin tidak mendukung)" })
                wantPerformance && current == "performance" ->
                    VerifyLine(label, VerifyState.OK, "performance")
                !wantPerformance && current != "performance" ->
                    VerifyLine(label, VerifyState.OK, current)
                else ->
                    VerifyLine(label, VerifyState.MISMATCH, "mode saat ini $current")
            }

            if (wantPerformance) {
                val cfg = safeShell(runShell, "cmd game list-configs $pkg")
                val scaleText = renderScale.toString()
                lines += if (cfg.contains(scaleText)) {
                    VerifyLine("Skala resolusi ($pkg)", VerifyState.OK, scaleText)
                } else {
                    VerifyLine("Skala resolusi ($pkg)", VerifyState.UNKNOWN, "tidak terbaca dari ROM ini")
                }
            }
        }

        return TextureVerifyResult(lines)
    }

    private val CURRENT_MODE_REGEX =
        Regex("""current\s+(?:game\s+)?mode\s*[:=]?\s*(\w+)""", RegexOption.IGNORE_CASE)

    /** Mengembalikan "standard" / "performance" / "battery", atau null bila format tidak dikenali. */
    internal fun parseCurrentMode(output: String): String? {
        val raw = CURRENT_MODE_REGEX.find(output)?.groupValues?.get(1)?.lowercase() ?: return null
        return when (raw) {
            "1", "standard" -> "standard"
            "2", "performance" -> "performance"
            "3", "battery" -> "battery"
            else -> null
        }
    }

    private suspend fun safeShell(runShell: suspend (String) -> String, cmd: String): String =
        runCatching { runShell(cmd) }.getOrDefault("")
}
