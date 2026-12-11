package com.example.tweak

import android.os.Build

/** Game yang bisa dijadikan target tweak tekstur / Mode Ringan. */
data class TextureTarget(
    val packageName: String,
    val appName: String,
    /** false = aplikasi bukan game yang dikenal / belum teruji; UI memberi label "Belum teruji". */
    val isKnownGame: Boolean = true
)

enum class TextureLevel(
    val label: String,
    val lodBias: Float,
    val sharpPixel: Boolean,
    val hardMipBoundary: Boolean
) {
    ASLI("Asli", 0.0f, false, false),
    RINGAN("Ringan", 1.5f, false, false),
    RETRO("Retro", 3.0f, true, false),
    KOTAK("Kotak", 4.5f, true, true),
    EKSTREM("Ekstrem", 6.0f, true, true)
}

enum class LightModeScale(val label: String, val scaleFactor: Float, val desc: String) {
    NORMAL("100% (Asli)", 1.0f, "Resolusi render bawaan game."),
    HEMAT("85% (Ringan)", 0.85f, "Sedikit menurunkan resolusi render agar FPS stabil."),
    PERFORMA("75% (Kentang)", 0.75f, "Mengurangi beban GPU secara signifikan."),
    ULTRA_RINGAN("60% (Ekstrem)", 0.60f, "Maksimal FPS untuk HP RAM kecil / GPU lemah.")
}

object TextureTweakManager {

    internal val DEFAULT_SDK_VERSION: Int
        get() = runCatching { Build.VERSION.SDK_INT }.getOrDefault(0)

    /** Package Free Fire ori & Free Fire MAX, dipakai sebagai target gabungan. */
    val FREE_FIRE_PACKAGES: List<String> = listOf(
        "com.dts.freefireth",   // Free Fire (ori)
        "com.dts.freefiremax"   // Free Fire MAX
    )

    private val PACKAGE_NAME_REGEX = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)*$")

    /**
     * Nama package disisipkan ke perintah shell, jadi hanya format package Android yang valid
     * yang diizinkan (mencegah karakter shell seperti ; | $ ` masuk ke perintah).
     */
    fun sanitizePackages(packageNames: List<String>): List<String> =
        packageNames.map { it.trim() }
            .filter { it.isNotEmpty() && PACKAGE_NAME_REGEX.matches(it) }
            .distinct()

    /**
     * Membangun daftar fitur resmi ANGLE untuk `debug.angle.feature_overrides_enabled`
     * (mis. `forceNearestFiltering:forceNearestMipFiltering:forceTextureLodOffset3`).
     */
    fun buildAngleEnabledFeatures(
        lodBias: Float,
        sharpPixel: Boolean,
        hardMipBoundary: Boolean,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> {
        val features = mutableListOf<String>()
        if (sharpPixel) features.add("forceNearestFiltering")
        if (hardMipBoundary) features.add("forceNearestMipFiltering")
        // Android 11-13 (API <= 33) membawa ANGLE versi lebih lama yang hanya mendukung forceTextureLodOffset1..2.
        val maxLodOffset = if (sdkVersion in 1..33) 2 else 4
        val offset = when {
            lodBias >= 5.5f -> 4
            lodBias >= 4.0f -> 3
            lodBias >= 2.5f -> 2
            lodBias >= 1.0f -> 1
            else -> 0
        }.coerceAtMost(maxLodOffset)
        if (offset > 0) features.add("forceTextureLodOffset$offset")
        return features
    }

    /** Perintah untuk menerapkan [profile] pada satu game selama sesi bermain. */
    fun buildSessionApplyCommands(
        profile: TextureSessionProfile,
        packageName: String,
        includeLightMode: Boolean = true,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> =
        if (profile.textureEnabled) {
            buildTextureCommands(
                packageNames = listOf(packageName),
                lodBias = profile.lodBias,
                sharpPixel = profile.sharpPixel,
                hardMipBoundary = profile.hardMipBoundary,
                renderScale = profile.renderScale,
                includeLightMode = includeLightMode,
                sdkVersion = sdkVersion
            )
        } else if (includeLightMode) {
            buildLightModeCommands(listOf(packageName), profile.renderScale, sdkVersion)
        } else {
            emptyList()
        }

    /** Perintah untuk mengembalikan satu game ke nilai asli setelah sesi bermain selesai. */
    fun buildSessionResetCommands(
        profile: TextureSessionProfile,
        packageName: String,
        includeLightMode: Boolean = true,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> =
        if (profile.textureEnabled) {
            buildTextureCommands(
                packageNames = listOf(packageName),
                lodBias = 0f,
                sharpPixel = false,
                hardMipBoundary = false,
                renderScale = 1.0f,
                includeLightMode = includeLightMode,
                sdkVersion = sdkVersion
            )
        } else if (includeLightMode) {
            buildLightModeCommands(listOf(packageName), 1.0f, sdkVersion)
        } else {
            emptyList()
        }

    /** Kompatibel dengan pemanggil lama: satu package. */
    fun buildTextureCommands(
        packageName: String,
        lodBias: Float,
        sharpPixel: Boolean,
        hardMipBoundary: Boolean,
        renderScale: Float = 1.0f,
        includeLightMode: Boolean = true,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> = buildTextureCommands(
        packageNames = listOf(packageName),
        lodBias = lodBias,
        sharpPixel = sharpPixel,
        hardMipBoundary = hardMipBoundary,
        renderScale = renderScale,
        includeLightMode = includeLightMode,
        sdkVersion = sdkVersion
    )

    /** Satu atau beberapa package sekaligus (mis. FF ori + FF MAX). */
    fun buildTextureCommands(
        packageNames: List<String>,
        lodBias: Float,
        sharpPixel: Boolean,
        hardMipBoundary: Boolean,
        renderScale: Float = 1.0f,
        includeLightMode: Boolean = true,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> {
        val pkgs = sanitizePackages(packageNames)
        if (pkgs.isEmpty()) return emptyList()

        val cmds = mutableListOf<String>()

        val isDefault = lodBias == 0.0f && !sharpPixel && !hardMipBoundary && renderScale == 1.0f
        if (isDefault) {
            cmds.add("setprop debug.angle.feature_overrides_enabled \"\"")
            cmds.add("setprop debug.angle.feature_overrides_disabled \"\"")
            cmds.add("setprop debug.hwui.texture_lod_bias 0")
            cmds.add("setprop debug.gles.texture_lod_bias 0")
            cmds.add("setprop debug.gles.force_nearest_mipmap 0")
            cmds.add("setprop debug.hwui.filter_trilinear \"\"")
            cmds.add("settings delete global angle_gl_driver_selection_pkgs")
            cmds.add("settings delete global angle_gl_driver_selection_values")
            if (includeLightMode) {
                cmds.addAll(buildLightModeCommands(pkgs, 1.0f, sdkVersion))
            }
            return cmds
        }

        // 1. Aktifkan driver ANGLE pada semua game target (daftar dipisah koma, nilai sejajar per package)
        cmds.add("settings put global angle_gl_driver_selection_pkgs ${pkgs.joinToString(",")}")
        cmds.add("settings put global angle_gl_driver_selection_values ${pkgs.joinToString(",") { "angle" }}")

        // 2. Fitur resmi ANGLE (forceNearestFiltering / forceNearestMipFiltering / forceTextureLodOffset1..4)
        val enabledAngleFeatures = buildAngleEnabledFeatures(lodBias, sharpPixel, hardMipBoundary, sdkVersion)
        cmds.add(
            if (enabledAngleFeatures.isNotEmpty())
                "setprop debug.angle.feature_overrides_enabled ${enabledAngleFeatures.joinToString(":")}"
            else
                "setprop debug.angle.feature_overrides_enabled \"\""
        )
        cmds.add("setprop debug.angle.feature_overrides_disabled \"\"")

        // 3. Properti pelengkap (LOD Bias & filter)
        cmds.add("setprop debug.hwui.texture_lod_bias $lodBias")
        cmds.add("setprop debug.gles.texture_lod_bias $lodBias")

        if (sharpPixel) {
            cmds.add("setprop debug.hwui.filter_trilinear false")
        } else {
            cmds.add("setprop debug.hwui.filter_trilinear \"\"")
        }
        if (hardMipBoundary) {
            cmds.add("setprop debug.gles.force_nearest_mipmap 1")
        } else {
            cmds.add("setprop debug.gles.force_nearest_mipmap 0")
        }

        // 4. Mode Ringan (Game Intervention API Android 12+ untuk render scale)
        if (includeLightMode) {
            cmds.addAll(buildLightModeCommands(pkgs, renderScale, sdkVersion))
        }

        return cmds
    }

    /**
     * Perintah Mode Ringan (downscale resolusi) untuk satu atau beberapa package.
     * - Android 14+ (API 34+): `cmd game set --mode performance --downscale <scale> <pkg>`
     * - Android 13 (API 33): `device_config put game_overlay <pkg> mode=2,downscaleFactor=<scale>` + `cmd game mode performance <pkg>`
     * - Android 12 (API 31-32): `cmd game downscale <scale> <pkg>`
     */
    fun buildLightModeCommands(
        packageNames: List<String>,
        renderScale: Float,
        sdkVersion: Int = DEFAULT_SDK_VERSION
    ): List<String> {
        val pkgs = sanitizePackages(packageNames)
        return pkgs.flatMap { pkg ->
            when {
                sdkVersion in 31..32 -> {
                    if (renderScale < 1.0f) {
                        listOf("cmd game downscale $renderScale $pkg")
                    } else {
                        listOf("cmd game downscale disable $pkg")
                    }
                }
                sdkVersion == 33 -> {
                    if (renderScale < 1.0f) {
                        listOf(
                            "device_config put game_overlay $pkg mode=2,downscaleFactor=$renderScale",
                            "cmd game mode performance $pkg"
                        )
                    } else {
                        listOf(
                            "cmd game mode standard $pkg",
                            "device_config delete game_overlay $pkg"
                        )
                    }
                }
                else -> {
                    if (renderScale < 1.0f) {
                        listOf(
                            "cmd game mode performance $pkg",
                            "cmd game set --mode performance --downscale $renderScale $pkg"
                        )
                    } else {
                        listOf("cmd game set --mode standard $pkg")
                    }
                }
            }
        }
    }
}
