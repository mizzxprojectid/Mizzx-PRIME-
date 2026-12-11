package com.example

import com.example.tweak.TextureVerifier
import com.example.tweak.VerifyState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextureVerifierTest {

    private val pkg = "com.mobile.legends"

    private fun shell(vararg answers: Pair<String, String>): suspend (String) -> String {
        val map = answers.toMap()
        return { cmd -> map[cmd] ?: "" }
    }

    @Test
    fun parseCurrentMode_understandsNamesAndNumbers() {
        assertEquals("performance", TextureVerifier.parseCurrentMode("$pkg current mode: 2, available: [1,2,3]"))
        assertEquals("standard", TextureVerifier.parseCurrentMode("Current game mode: STANDARD"))
        assertEquals("battery", TextureVerifier.parseCurrentMode("current mode=3"))
        assertEquals(null, TextureVerifier.parseCurrentMode("format yang tidak dikenal"))
    }

    @Test
    fun appliedValues_areReportedOk() = runTest {
        val result = TextureVerifier.verify(
            packages = listOf(pkg), textureEnabled = true, lodBias = 4.5f, renderScale = 0.75f,
            expectActive = true,
            sharpPixel = true,
            hardMipBoundary = true,
            runShell = shell(
                "getprop debug.gles.texture_lod_bias" to "4.5\n",
                "getprop debug.hwui.texture_lod_bias" to "4.5\n",
                "getprop debug.gles.force_nearest_mipmap" to "1\n",
                "getprop debug.hwui.filter_trilinear" to "false\n",
                "settings get global angle_gl_driver_selection_pkgs" to "$pkg\n",
                "getprop debug.angle.feature_overrides_enabled" to "forceNearestFiltering:forceNearestMipFiltering:forceTextureLodOffset3\n",
                "cmd game list-modes $pkg" to "$pkg current mode: 2",
                "cmd game list-configs $pkg" to "downscale=0.75"
            )
        )
        assertTrue(result.allOk)
    }

    @Test
    fun android13_gameOverlayFallback_isReportedOk() = runTest {
        val result = TextureVerifier.verify(
            packages = listOf(pkg), textureEnabled = false, lodBias = 0f, renderScale = 0.75f,
            expectActive = true,
            runShell = shell(
                "cmd game list-modes $pkg" to "Unknown command: list-modes",
                "cmd game list-configs $pkg" to "Unknown command: list-configs",
                "device_config get game_overlay $pkg" to "mode=2,downscaleFactor=0.75"
            )
        )
        assertTrue(result.allOk)
    }

    @Test
    fun wrongLodBias_andMissingAngle_areMismatch() = runTest {
        val result = TextureVerifier.verify(
            packages = listOf(pkg), textureEnabled = true, lodBias = 4.5f, renderScale = 1f,
            expectActive = true,
            sharpPixel = true,
            hardMipBoundary = true,
            runShell = shell(
                "getprop debug.gles.texture_lod_bias" to "0",
                "getprop debug.hwui.texture_lod_bias" to "0",
                "getprop debug.gles.force_nearest_mipmap" to "0",
                "getprop debug.hwui.filter_trilinear" to "",
                "settings get global angle_gl_driver_selection_pkgs" to "null",
                "getprop debug.angle.feature_overrides_enabled" to "",
                "cmd game list-modes $pkg" to "$pkg current mode: 1"
            )
        )
        assertTrue(result.hasMismatch)
        assertFalse(result.allOk)
        assertEquals(6, result.lines.count { it.state == VerifyState.MISMATCH })
    }

    @Test
    fun afterReset_cleanSystemIsOk_andUnreadableRomIsUnknownNotMismatch() = runTest {
        val clean = TextureVerifier.verify(
            packages = listOf(pkg), textureEnabled = true, lodBias = 0f, renderScale = 1f,
            expectActive = false,
            runShell = shell(
                "getprop debug.gles.texture_lod_bias" to "",
                "getprop debug.hwui.texture_lod_bias" to "",
                "getprop debug.gles.force_nearest_mipmap" to "",
                "getprop debug.hwui.filter_trilinear" to "",
                "settings get global angle_gl_driver_selection_pkgs" to "null",
                "getprop debug.angle.feature_overrides_enabled" to "",
                "cmd game list-modes $pkg" to "$pkg current mode: 1"
            )
        )
        assertTrue(clean.allOk)

        val unreadable = TextureVerifier.verify(
            packages = listOf(pkg), textureEnabled = false, lodBias = 0f, renderScale = 0.75f,
            expectActive = true, runShell = { "" }
        )
        assertFalse(unreadable.hasMismatch)
        assertTrue(unreadable.lines.all { it.state == VerifyState.UNKNOWN })
    }
}
