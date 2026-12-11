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
        runShell: suspend (String) -> String,
        sharpPixel: Boolean = false,
        hardMipBoundary: Boolean = false
    ): TextureVerifyResult {
        val pkgs = TextureTweakManager.sanitizePackages(packages)
        val lines = mutableListOf<VerifyLine>()

        if (textureEnabled) {
            val expectedLod = if (expectActive) lodBias else 0f
            lines += verifyFloatProp(
                label = "LOD bias (GLES)",
                prop = "debug.gles.texture_lod_bias",
                expected = expectedLod,
                runShell = runShell
            )
            lines += verifyFloatProp(
                label = "LOD bias (HWUI)",
                prop = "debug.hwui.texture_lod_bias",
                expected = expectedLod,
                runShell = runShell
            )

            val expectNearest = expectActive && hardMipBoundary
            val nearestRaw = safeShell(runShell, "getprop debug.gles.force_nearest_mipmap").trim()
            lines += when {
                expectNearest && nearestRaw == "1" ->
                    VerifyLine("Batas mipmap tegas", VerifyState.OK, "1 (aktif)")
                expectNearest ->
                    VerifyLine("Batas mipmap tegas", VerifyState.MISMATCH, "terbaca '${nearestRaw.ifEmpty { "kosong" }}', seharusnya 1")
                nearestRaw.isEmpty() || nearestRaw == "0" ->
                    VerifyLine("Batas mipmap tegas", VerifyState.OK, "tidak diatur (asli)")
                else ->
                    VerifyLine("Batas mipmap tegas", VerifyState.MISMATCH, "terbaca $nearestRaw, seharusnya 0")
            }

            val expectSharp = expectActive && sharpPixel
            val trilinearRaw = safeShell(runShell, "getprop debug.hwui.filter_trilinear").trim().lowercase()
            lines += when {
                expectSharp && trilinearRaw == "false" ->
                    VerifyLine("Piksel tajam (HWUI)", VerifyState.OK, "false (aktif)")
                expectSharp ->
                    VerifyLine("Piksel tajam (HWUI)", VerifyState.MISMATCH, "terbaca '${trilinearRaw.ifEmpty { "kosong" }}', seharusnya false")
                trilinearRaw.isEmpty() || trilinearRaw == "true" ->
                    VerifyLine("Piksel tajam (HWUI)", VerifyState.OK, "tidak diatur (asli)")
                else ->
                    VerifyLine("Piksel tajam (HWUI)", VerifyState.MISMATCH, "terbaca $trilinearRaw, seharusnya asli")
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

            val expectedFeatures = if (expectActive) {
                TextureTweakManager.buildAngleEnabledFeatures(lodBias, sharpPixel, hardMipBoundary)
            } else {
                emptyList()
            }
            val actualFeaturesRaw = safeShell(runShell, "getprop debug.angle.feature_overrides_enabled").trim()
            val actualFeatures = actualFeaturesRaw.split(':').map { it.trim() }.filter { it.isNotEmpty() }
            lines += when {
                expectedFeatures.isEmpty() && actualFeatures.isEmpty() ->
                    VerifyLine("Fitur ANGLE", VerifyState.OK, "tidak diatur (asli)")
                expectedFeatures.isEmpty() ->
                    VerifyLine("Fitur ANGLE", VerifyState.MISMATCH, "masih terpasang: $actualFeaturesRaw")
                expectedFeatures.all { it in actualFeatures } ->
                    VerifyLine("Fitur ANGLE", VerifyState.OK, actualFeaturesRaw)
                else ->
                    VerifyLine(
                        "Fitur ANGLE",
                        VerifyState.MISMATCH,
                        "terbaca '${actualFeaturesRaw.ifEmpty { "kosong" }}', seharusnya ${expectedFeatures.joinToString(":")}"
                    )
            }
        }

        for (pkg in pkgs) {
            val modes = safeShell(runShell, "cmd game list-modes $pkg").trim()
            val current = parseCurrentMode(modes)
            val overlay = if (current == null) {
                safeShell(runShell, "device_config get game_overlay $pkg").trim()
            } else {
                ""
            }
            val wantPerformance = expectActive && renderScale < 1f
            val label = "Mode game ($pkg)"
            lines += when {
                current == null -> when {
                    wantPerformance && overlay.contains("mode=2") ->
                        VerifyLine(label, VerifyState.OK, "performance (game_overlay)")
                    !wantPerformance && overlay.equals("null", ignoreCase = true) ->
                        VerifyLine(label, VerifyState.OK, "standard (game_overlay bersih)")
                    else ->
                        VerifyLine(
                            label,
                            VerifyState.UNKNOWN,
                            modes.lineSequence().firstOrNull()?.take(100).orEmpty()
                                .ifBlank { "perintah tidak mengembalikan data (ROM mungkin tidak mendukung)" }
                        )
                }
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
                val overlayCheck = overlay.ifEmpty {
                    safeShell(runShell, "device_config get game_overlay $pkg").trim()
                }
                lines += when {
                    cfg.contains(scaleText) ->
                        VerifyLine("Skala resolusi ($pkg)", VerifyState.OK, scaleText)
                    overlayCheck.contains("downscaleFactor=$scaleText") ->
                        VerifyLine("Skala resolusi ($pkg)", VerifyState.OK, "$scaleText (game_overlay)")
                    else ->
                        VerifyLine("Skala resolusi ($pkg)", VerifyState.UNKNOWN, "tidak terbaca dari ROM ini")
                }
            }
        }

        return TextureVerifyResult(lines)
    }

    private suspend fun verifyFloatProp(
        label: String,
        prop: String,
        expected: Float,
        runShell: suspend (String) -> String
    ): VerifyLine {
        val raw = safeShell(runShell, "getprop $prop").trim()
        val value = raw.toFloatOrNull()
        return when {
            value == null && expected == 0f ->
                VerifyLine(label, VerifyState.OK, "tidak diatur (asli)")
            value == null ->
                VerifyLine(label, VerifyState.MISMATCH, "kosong, seharusnya $expected")
            abs(value - expected) < 0.01f ->
                VerifyLine(label, VerifyState.OK, "$value")
            else ->
                VerifyLine(label, VerifyState.MISMATCH, "terbaca $value, seharusnya $expected")
        }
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
