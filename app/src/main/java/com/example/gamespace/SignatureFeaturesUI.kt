package com.example.gamespace

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldOn
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PrimeCard
import com.example.ui.theme.PrimeGold
import com.example.ui.theme.PrimeOutline
import com.example.ui.theme.PrimeOutlineSoft
import com.example.ui.theme.PrimeSurfaceLow
import com.example.ui.theme.PrimeSurfaceMid
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import kotlin.math.roundToInt

/**
 * Fitur 1: Auto-Profile Lengkap per Game (Crosshair + Touch + Hz + Focus Anti-Notif + Mode Adem).
 * Disematkan di dalam GameDetailBottomSheet.
 */
@Composable
fun GameAutoProfileSection(pkg: String) {
    val ctx = LocalContext.current
    var profile by remember(pkg) { mutableStateOf(PrimeStore.loadGameAutoProfile(ctx, pkg)) }

    fun updateProfile(next: GameAutoProfile) {
        profile = next
        PrimeStore.saveGameAutoProfile(ctx, pkg, next)
    }

    HorizontalDivider(color = PrimeOutlineSoft, thickness = 1.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ApexEmerald, modifier = Modifier.size(17.dp))
            Column {
                Text(
                    text = "Auto-Profile Game",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = TextPrimaryDark
                )
                Text(
                    text = "Otomatis aktif saat game dibuka",
                    color = TextSecondaryDark,
                    fontSize = 11.sp
                )
            }
        }
        Switch(
            checked = profile.enabled,
            onCheckedChange = { updateProfile(profile.copy(enabled = it)) },
            colors = SwitchDefaults.colors(checkedThumbColor = ApexEmeraldOn, checkedTrackColor = ApexEmerald)
        )
    }

    // Preset cepat 1-tap
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = {
                updateProfile(
                    profile.copy(
                        enabled = true,
                        autoCrosshair = true,
                        touchBoost = true,
                        targetHz = "120",
                        focusAntiNotif = true,
                        coolDownMode = false
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexEmerald),
            border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f)
        ) {
            Text("Preset Shooter", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = {
                updateProfile(
                    profile.copy(
                        enabled = true,
                        autoCrosshair = false,
                        touchBoost = true,
                        targetHz = "120",
                        focusAntiNotif = true,
                        coolDownMode = false
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f)
        ) {
            Text("Preset MOBA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
            onClick = {
                updateProfile(
                    profile.copy(
                        enabled = true,
                        autoCrosshair = false,
                        touchBoost = false,
                        targetHz = "60",
                        focusAntiNotif = false,
                        coolDownMode = true
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimeGold),
            border = BorderStroke(1.dp, PrimeGold.copy(alpha = 0.45f)),
            modifier = Modifier.weight(1f)
        ) {
            Text("Preset Adem", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (profile.enabled) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PrimeSurfaceLow,
            border = BorderStroke(1.dp, PrimeOutlineSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AutoProfileToggleRow("Auto Crosshair saat masuk game", profile.autoCrosshair) {
                    updateProfile(profile.copy(autoCrosshair = it))
                }
                AutoProfileToggleRow("Touch Boost Pro (Respon cepat)", profile.touchBoost) {
                    updateProfile(profile.copy(touchBoost = it))
                }
                AutoProfileToggleRow("Focus Mode (Blokir notif mengambang)", profile.focusAntiNotif) {
                    updateProfile(profile.copy(focusAntiNotif = it))
                }
                AutoProfileToggleRow("Mode Adem (60Hz + Trim BG)", profile.coolDownMode) {
                    updateProfile(profile.copy(coolDownMode = it))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Target Hz:", color = TextSecondaryDark, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                    listOf("default" to "Auto", "60" to "60Hz", "90" to "90Hz", "120" to "120Hz").forEach { (hzVal, label) ->
                        val selected = profile.targetHz == hzVal
                        Surface(
                            onClick = { updateProfile(profile.copy(targetHz = hzVal)) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) NeonCyan.copy(alpha = 0.2f) else PrimeSurfaceMid,
                            border = BorderStroke(1.dp, if (selected) NeonCyan else PrimeOutlineSoft)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) NeonCyan else TextSecondaryDark,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoProfileToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimaryDark, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ApexEmeraldOn, checkedTrackColor = ApexEmerald)
        )
    }
}

/**
 * Fitur 3: Touch Sampling Rate Tester & Aim-Zone Calibration.
 * Mengukur Hz sentuhan layar secara real-time lalu memberi rekomendasi sensitivitas.
 */
@Composable
fun TouchSamplingTesterCard(
    isBridgeReady: Boolean,
    onApplyRecommended: (pointerSpeed: Int, longPressMs: Int) -> Unit
) {
    var measuredHz by remember { mutableIntStateOf(0) }
    var peakHz by remember { mutableIntStateOf(0) }
    var sampleCount by remember { mutableIntStateOf(0) }
    var jitterMs by remember { mutableFloatStateOf(0f) }

    val recommendation = remember(peakHz) {
        when {
            peakHz >= 180 -> "Touch Pro (Pointer +7 • Long Press 150ms)" to (7 to 150)
            peakHz >= 100 -> "Touch Fast (Pointer +5 • Long Press 180ms)" to (5 to 180)
            peakHz > 0 -> "Touch Boost (Pointer +4 • Long Press 200ms)" to (4 to 200)
            else -> null
        }
    }

    PrimeCard(
        accent = NeonCyan,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Touch Sampling & Aim Tester",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = TextPrimaryDark
                    )
                    Text(
                        text = "Gesek cepat di kotak di bawah untuk ukur Hz layar asli",
                        color = TextSecondaryDark,
                        fontSize = 11.5.sp
                    )
                }
                if (peakHz > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ApexEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Peak $peakHz Hz",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = ApexEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(PrimeSurfaceLow, Color(0xFF0A1A24))
                        )
                    )
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var lastNs = System.nanoTime()
                            var emaDeltaMs = 0f
                            var localCount = 0
                            while (true) {
                                val event = awaitPointerEvent()
                                val nowNs = System.nanoTime()
                                val dtMs = ((nowNs - lastNs) / 1_000_000f)
                                lastNs = nowNs
                                if (dtMs in 1.5f..80f) {
                                    emaDeltaMs = if (emaDeltaMs == 0f) dtMs else (emaDeltaMs * 0.7f + dtMs * 0.3f)
                                    val hz = (1000f / emaDeltaMs).roundToInt().coerceIn(30, 480)
                                    measuredHz = hz
                                    if (hz > peakHz) peakHz = hz
                                    jitterMs = emaDeltaMs
                                    localCount++
                                    sampleCount = localCount
                                }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (measuredHz > 0) "$measuredHz Hz" else "GESEK / TAP DI SINI",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (measuredHz > 0) 24.sp else 13.sp,
                        color = if (measuredHz > 0) ApexEmerald else NeonCyan
                    )
                    Text(
                        text = if (sampleCount > 0) {
                            "Interval ${"%.1f".format(jitterMs)} ms • $sampleCount sampel"
                        } else {
                            "Uji respons sentuhan & stabilitas aim tanpa keluar aplikasi"
                        },
                        color = TextSecondaryDark,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (recommendation != null) {
                val (label, pair) = recommendation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rekomendasi: $label",
                        color = PrimeGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onApplyRecommended(pair.first, pair.second) },
                        enabled = isBridgeReady,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald, contentColor = ApexEmeraldOn)
                    ) {
                        Text("Terapkan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Fitur 4: Kartu Rekap Performa Sesi Main (Shareable ke TikTok / WhatsApp).
 */
@Composable
fun ShareableRecapCard(session: SessionRecord) {
    val ctx = LocalContext.current
    val mins = (session.durationSec / 60).coerceAtLeast(1)
    val fpsPart = if (session.avgFps > 0) session.avgFps.coerceIn(20, 120) else 60
    val tempPenalty = if (session.maxTemp > 41) (session.maxTemp - 41) * 4 else 0
    val stabilityScore = ((fpsPart * 100 / 60).coerceAtMost(100) - tempPenalty).coerceIn(50, 99)

    PrimeCard(
        accent = ApexEmerald,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REKAP SESI TERAKHIR",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ApexEmerald
                    )
                    Text(
                        text = session.gameName,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimaryDark
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ApexEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Skor $stabilityScore/100",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ApexEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecapMetricBox("Avg FPS", if (session.avgFps > 0) "${session.avgFps}" else "Stabil", NeonCyan, Modifier.weight(1f))
                RecapMetricBox("Suhu Puncak", if (session.maxTemp > 0) "${session.maxTemp}°C" else "--", PrimeGold, Modifier.weight(1f))
                RecapMetricBox("Durasi", "$mins mnt", ApexEmerald, Modifier.weight(1f))
            }

            Button(
                onClick = {
                    val shareText = buildString {
                        appendLine("⚡ REKAP PERFORMA MIZZX PRIME+")
                        appendLine("🎮 Game: ${session.gameName}")
                        appendLine("📊 Skor Stabilitas: $stabilityScore/100")
                        if (session.avgFps > 0) appendLine("🚀 Rata-rata FPS: ${session.avgFps} FPS")
                        if (session.maxTemp > 0) appendLine("🌡️ Suhu Puncak: ${session.maxTemp}°C")
                        appendLine("⏱️ Durasi Main: $mins menit")
                        append("Dioptimalkan pakai Mizzx PRIME+ (Non-Root Shizuku)")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(Intent.createChooser(intent, "Bagikan Rekap Performa"))
                },
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald, contentColor = ApexEmeraldOn),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bagikan Rekap ke WA / TikTok", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun RecapMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PrimeSurfaceLow,
        border = BorderStroke(1.dp, PrimeOutlineSoft),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = color)
            Text(label, fontSize = 10.5.sp, color = TextSecondaryDark)
        }
    }
}
