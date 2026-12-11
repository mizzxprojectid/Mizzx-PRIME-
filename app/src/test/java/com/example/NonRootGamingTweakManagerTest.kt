package com.example

import com.example.tweak.NonRootGamingProfile
import com.example.tweak.NonRootGamingTweakManager
import com.example.tweak.NonRootPreset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NonRootGamingTweakManagerTest {

    @Test
    fun disabledProfile_returnsEmptyApplyScript() {
        val script = NonRootGamingTweakManager.buildApplyScript(
            NonRootGamingProfile(enabled = false),
            "com.dts.freefireth"
        )
        assertTrue(script.isEmpty())
    }

    @Test
    fun antiLagPreset_hibernatesSelectedAppsExcludingActiveGame_andRestoresThem() {
        val game = "com.dts.freefireth"
        val profile = NonRootGamingTweakManager.applyPreset(
            NonRootGamingProfile(
                enabled = true,
                hibernatedPackages = setOf("com.zhiliaoapp.musically", game, "bad pkg; rm -rf /")
            ),
            NonRootPreset.ANTI_LAG
        )
        val apply = NonRootGamingTweakManager.buildApplyScript(profile, game)
        assertTrue(apply.contains("force-low-latency-mode enabled"))
        assertTrue(apply.contains("deviceidle whitelist +$game"))
        assertTrue(apply.contains("low_power 0"))
        assertTrue(apply.contains("cmd appops set com.zhiliaoapp.musically RUN_ANY_IN_BACKGROUND ignore"))
        assertFalse(apply.contains("cmd appops set $game"))
        assertFalse(apply.contains("rm -rf"))

        val restore = NonRootGamingTweakManager.buildRestoreScript(profile, game)
        assertTrue(restore.contains("force-low-latency-mode disabled"))
        assertTrue(restore.contains("deviceidle whitelist -$game"))
        assertTrue(restore.contains("cmd appops set com.zhiliaoapp.musically RUN_ANY_IN_BACKGROUND allow"))
        assertTrue(restore.contains("am set-standby-bucket com.zhiliaoapp.musically active"))
    }

    @Test
    fun quickOptimize_includesSpeedProfileOnlyWhenEnabled() {
        val game = "com.mobile.legends"
        val withoutCompile = NonRootGamingTweakManager.buildQuickOptimizeScript(
            NonRootGamingProfile(speedProfileCompile = false),
            game
        )
        assertTrue(withoutCompile.contains("am kill-all"))
        assertFalse(withoutCompile.contains("cmd package compile"))

        val withCompile = NonRootGamingTweakManager.buildQuickOptimizeScript(
            NonRootGamingProfile(speedProfileCompile = true),
            game
        )
        assertTrue(withCompile.contains("cmd package compile -m speed-profile -f $game"))
    }
}
