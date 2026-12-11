package com.example

import com.example.tweak.TextureSessionProfile
import com.example.tweak.TextureTweakManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextureTweakManagerTest {

    private val ff = "com.dts.freefireth"
    private val max = "com.dts.freefiremax"

    @Test
    fun singlePackage_stillWorksForFreeFireMax() {
        val cmds = TextureTweakManager.buildTextureCommands(max, 4.5f, true, true, 0.85f)
        assertTrue(cmds.contains("settings put global angle_gl_driver_selection_pkgs $max"))
        assertTrue(cmds.contains("setprop debug.angle.feature_overrides_enabled forceNearestFiltering:forceNearestMipFiltering:forceTextureLodOffset3"))
        assertTrue(cmds.any { it.contains("--downscale 0.85 $max") })
    }

    @Test
    fun bothFreeFire_appliesAngleAndGameModeToEachPackage() {
        val cmds = TextureTweakManager.buildTextureCommands(
            TextureTweakManager.FREE_FIRE_PACKAGES, 4.5f, true, true, 0.75f
        )
        assertTrue(cmds.contains("settings put global angle_gl_driver_selection_pkgs $ff,$max"))
        assertTrue(cmds.contains("settings put global angle_gl_driver_selection_values angle,angle"))
        assertTrue(cmds.any { it.endsWith("--downscale 0.75 $ff") })
        assertTrue(cmds.any { it.endsWith("--downscale 0.75 $max") })
    }

    @Test
    fun angleEnabledFeatures_mapsLodAndFiltersCorrectly() {
        assertEquals(
            listOf("forceTextureLodOffset1"),
            TextureTweakManager.buildAngleEnabledFeatures(1.5f, sharpPixel = false, hardMipBoundary = false)
        )
        assertEquals(
            listOf("forceNearestFiltering", "forceTextureLodOffset2"),
            TextureTweakManager.buildAngleEnabledFeatures(3.0f, sharpPixel = true, hardMipBoundary = false)
        )
        assertEquals(
            listOf("forceNearestFiltering", "forceNearestMipFiltering", "forceTextureLodOffset4"),
            TextureTweakManager.buildAngleEnabledFeatures(6.0f, sharpPixel = true, hardMipBoundary = true)
        )
        assertEquals(
            listOf("forceNearestFiltering", "forceNearestMipFiltering", "forceTextureLodOffset2"),
            TextureTweakManager.buildAngleEnabledFeatures(4.5f, sharpPixel = true, hardMipBoundary = true, sdkVersion = 33)
        )
    }

    @Test
    fun android13_usesDeviceConfigGameOverlayAndCmdGameMode() {
        val apply = TextureTweakManager.buildLightModeCommands(listOf(ff), 0.75f, sdkVersion = 33)
        assertEquals(
            listOf(
                "device_config put game_overlay $ff mode=2,downscaleFactor=0.75",
                "cmd game mode performance $ff"
            ),
            apply
        )

        val reset = TextureTweakManager.buildLightModeCommands(listOf(ff), 1.0f, sdkVersion = 33)
        assertEquals(
            listOf(
                "cmd game mode standard $ff",
                "device_config delete game_overlay $ff"
            ),
            reset
        )
    }

    @Test
    fun android12_usesCmdGameDownscale() {
        assertEquals(
            listOf("cmd game downscale 0.85 $ff"),
            TextureTweakManager.buildLightModeCommands(listOf(ff), 0.85f, sdkVersion = 31)
        )
        assertEquals(
            listOf("cmd game downscale disable $ff"),
            TextureTweakManager.buildLightModeCommands(listOf(ff), 1.0f, sdkVersion = 31)
        )
    }

    @Test
    fun resetBothFreeFire_restoresStandardModeAndTrilinearFilter() {
        val cmds = TextureTweakManager.buildTextureCommands(
            TextureTweakManager.FREE_FIRE_PACKAGES, 0f, false, false, 1.0f
        )
        assertTrue(cmds.contains("cmd game set --mode standard $ff"))
        assertTrue(cmds.contains("cmd game set --mode standard $max"))
        assertTrue(cmds.contains("settings delete global angle_gl_driver_selection_pkgs"))
        assertTrue(cmds.contains("setprop debug.angle.feature_overrides_enabled \"\""))
        assertTrue(cmds.contains("setprop debug.hwui.filter_trilinear \"\""))
    }

    @Test
    fun nonSharpPreset_clearsTrilinearFilter_andAndroid11SkipsCmdGame() {
        val cmds = TextureTweakManager.buildTextureCommands(
            packageNames = listOf(ff),
            lodBias = 1.5f,
            sharpPixel = false,
            hardMipBoundary = false,
            renderScale = 1.0f,
            includeLightMode = false
        )
        assertTrue(cmds.contains("setprop debug.hwui.filter_trilinear \"\""))
        assertTrue(cmds.contains("setprop debug.angle.feature_overrides_enabled forceTextureLodOffset1"))
        assertTrue(cmds.none { it.startsWith("cmd game") })
    }

    @Test
    fun lightMode_standardWhenScaleIsOne_andEmptyListIsNoop() {
        assertEquals(
            listOf("cmd game set --mode standard $max"),
            TextureTweakManager.buildLightModeCommands(listOf(max), 1.0f)
        )
        assertTrue(TextureTweakManager.buildTextureCommands(emptyList(), 3f, true, true).isEmpty())
    }

    @Test
    fun anyInstalledGame_isAccepted_notOnlyFreeFire() {
        val mlbb = "com.mobile.legends"
        val cmds = TextureTweakManager.buildTextureCommands(mlbb, 3f, true, false, 0.75f)
        assertTrue(cmds.contains("settings put global angle_gl_driver_selection_pkgs $mlbb"))
        assertTrue(cmds.any { it.endsWith("--downscale 0.75 $mlbb") })
    }

    @Test
    fun invalidPackageNames_areDroppedBeforeReachingShell() {
        val bad = listOf("com.x; rm -rf /", "a b", "x`id`", "\$(id)", "", "  ")
        assertTrue(TextureTweakManager.sanitizePackages(bad).isEmpty())
        assertTrue(TextureTweakManager.buildTextureCommands(bad, 3f, true, true).isEmpty())
        assertTrue(TextureTweakManager.buildLightModeCommands(bad, 0.75f).isEmpty())
        assertEquals(listOf(ff), TextureTweakManager.sanitizePackages(listOf(" $ff ", "bad pkg", ff)))
    }

    @Test
    fun session_applyOnlyTargetsOnePackage_andResetRestoresIt() {
        val profile = TextureSessionProfile(
            enabled = true, packages = setOf(ff, max), textureEnabled = true,
            lodBias = 4.5f, sharpPixel = true, hardMipBoundary = true, renderScale = 0.75f
        )
        val apply = TextureTweakManager.buildSessionApplyCommands(profile, ff)
        assertTrue(apply.contains("settings put global angle_gl_driver_selection_pkgs $ff"))
        assertTrue(apply.none { it.contains(max) })

        val reset = TextureTweakManager.buildSessionResetCommands(profile, ff)
        assertTrue(reset.contains("cmd game set --mode standard $ff"))
        assertTrue(reset.contains("settings delete global angle_gl_driver_selection_pkgs"))
    }

    @Test
    fun session_lightModeOnly_neverTouchesAngleOrProps() {
        val profile = TextureSessionProfile(
            enabled = true, packages = setOf(max), textureEnabled = false, renderScale = 0.6f
        )
        val apply = TextureTweakManager.buildSessionApplyCommands(profile, max)
        assertTrue(apply.none { it.contains("angle") || it.startsWith("setprop") })
        assertTrue(apply.any { it.endsWith("--downscale 0.6 $max") })
        assertEquals(
            listOf("cmd game set --mode standard $max"),
            TextureTweakManager.buildSessionResetCommands(profile, max)
        )
        assertFalse(TextureTweakManager.buildSessionApplyCommands(profile, max, includeLightMode = false).isNotEmpty())
    }

    @Test
    fun sessionProfile_isNonDefault_matchesWhatWouldChange() {
        assertTrue(!TextureSessionProfile().isNonDefault)
        assertTrue(TextureSessionProfile(lodBias = 1.5f).isNonDefault)
        assertTrue(TextureSessionProfile(textureEnabled = false, renderScale = 0.85f).isNonDefault)
        // lodBias diabaikan bila hanya Mode Ringan
        assertTrue(!TextureSessionProfile(textureEnabled = false, lodBias = 3f).isNonDefault)
    }
}
