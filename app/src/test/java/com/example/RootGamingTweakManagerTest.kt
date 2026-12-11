package com.example

import com.example.tweak.RootGamingPreset
import com.example.tweak.RootGamingProfile
import com.example.tweak.RootGamingTweakManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootGamingTweakManagerTest {

    @Test
    fun disabledProfile_generatesEmptyApplyScript() {
        val script = RootGamingTweakManager.buildApplyScript(RootGamingProfile(enabled = false), "com.dts.freefireth")
        assertTrue(script.isEmpty())
    }

    @Test
    fun pushRankPreset_enablesGpuUclampProcessTouchAndBypassCharging() {
        val profile = RootGamingTweakManager.applyPreset(
            RootGamingProfile(enabled = true),
            RootGamingPreset.PUSH_RANK
        )
        assertTrue(profile.gpuBoost)
        assertTrue(profile.cpuUclampBoost)
        assertTrue(profile.processPriority)
        assertTrue(profile.bypassCharging)
        assertTrue(profile.touchGameMode)
        assertFalse(profile.smartThermal)

        val apply = RootGamingTweakManager.buildApplyScript(profile, "com.dts.freefireth")
        assertTrue(apply.contains("kgsl-3d0"))
        assertTrue(apply.contains("mali"))
        assertTrue(apply.contains("uclamp.min"))
        assertTrue(apply.contains("input_suspend"))
        assertTrue(apply.contains("oom_score_adj"))

        val restore = RootGamingTweakManager.buildRestoreScript(profile)
        assertTrue(restore.contains("msm-adreno-tz"))
        assertTrue(restore.contains("echo 0 > /sys/class/power_supply/battery/input_suspend"))
    }

    @Test
    fun wrapSetpropWithResetprop_onlyWrapsSetpropLines() {
        val cmds = listOf(
            "setprop debug.hwui.texture_lod_bias 4.5",
            "settings put global angle_gl_driver_selection_pkgs com.dts.freefireth"
        )
        val wrapped = RootGamingTweakManager.wrapSetpropWithResetprop(cmds)
        assertTrue(wrapped[0].contains("resetprop debug.hwui.texture_lod_bias 4.5"))
        assertTrue(wrapped[1] == cmds[1])
    }

    @Test
    fun invalidPackage_skipsProcessPriorityBoost() {
        val script = RootGamingTweakManager.buildProcessBoostScript("com.bad; rm -rf /")
        assertTrue(script.isEmpty())
    }
}
