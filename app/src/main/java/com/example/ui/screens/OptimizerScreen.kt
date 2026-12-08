package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class OptimizerSubTab(val title: String, val icon: ImageVector) {
    OPTIMIZER("Optimizer", Icons.Rounded.RocketLaunch),
    CADANGAN("Cadangan", Icons.Rounded.Restore),
    BENCHMARK("Benchmark", Icons.Rounded.Speed),
    RIWAYAT("Riwayat", Icons.Rounded.History)
}

@Composable
fun OptimizerScreen(
    backupCount: Int = 0,
    optimizerTabContent: @Composable () -> Unit,
    cadanganTabContent: @Composable () -> Unit,
    benchmarkTabContent: @Composable () -> Unit,
    riwayatTabContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableStateOf(OptimizerSubTab.OPTIMIZER) }
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TabRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                selectedTabIndex = selectedSubTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                OptimizerSubTab.entries.forEach { tab ->
                    val isSelected = selectedSubTab == tab
                    val labelText = if (tab == OptimizerSubTab.CADANGAN) {
                        "Cadangan ($backupCount)"
                    } else {
                        tab.title
                    }

                    Tab(
                        selected = isSelected,
                        onClick = { selectedSubTab = tab },
                        modifier = Modifier.testTag("optimizer_tab_${tab.name.lowercase()}"),
                        text = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = labelText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    )
                }
            }

            if (selectedSubTab == OptimizerSubTab.RIWAYAT) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    riwayatTabContent()
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedSubTab) {
                        OptimizerSubTab.OPTIMIZER -> optimizerTabContent()
                        OptimizerSubTab.CADANGAN -> cadanganTabContent()
                        OptimizerSubTab.BENCHMARK -> benchmarkTabContent()
                        OptimizerSubTab.RIWAYAT -> Unit
                    }
                }
            }
        }
    }
}
