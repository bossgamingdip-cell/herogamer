package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DrawColor
import com.example.data.model.SizePrediction
import com.example.ui.components.DrawSphereBadge
import com.example.ui.components.ZigZagDeltaWaveChart
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LuminousEmerald
import com.example.ui.theme.ObsidianEmerald
import com.example.ui.viewmodel.PredictorUiState

@Composable
fun PatternsScreen(
    state: PredictorUiState,
    modifier: Modifier = Modifier
) {
    val report = state.patternReport

    if (report == null || state.liveDraws.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = "No Pattern Data",
                    tint = ImperialGold,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Pattern Sync Ready",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.error_no_draws),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Zig-Zag & Delta Waveform Canvas
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "ZIG-ZAG & DELTA WAVEFORM",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold
                            )
                            Text(
                                text = "Last 15 digits (0-9) + dashed target projection",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = DeepEmeraldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = state.gameMode.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(ObsidianEmerald)
                    ) {
                        ZigZagDeltaWaveChart(
                            draws = state.liveDraws,
                            targetDigits = report.targetDigits,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // 2. Pattern Sync Telemetry Cards
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricTile(
                    icon = Icons.Filled.CompareArrows,
                    title = "ZIG-ZAG SYNC",
                    value = "${report.zigZagScore}%",
                    subtitle = if (report.zigZagDetected) "Alternation Active" else "Streak ${report.trendStreak}x",
                    accentColor = LuminousEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    icon = Icons.Filled.TrendingUp,
                    title = "DELTA METHOD",
                    value = report.deltaDirection,
                    subtitle = "Momentum ${report.deltaMomentum}",
                    accentColor = BrightGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Last 3 Number Sync & Jig-Jag Pivot Analysis
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = "Last 3 Sync",
                            tint = BrightGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LAST 3 NUMBER SYNC & JIG-JAG PIVOT",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            report.lastThreeDigits.forEach { d ->
                                DrawSphereBadge(
                                    digit = d,
                                    color = DrawColor.fromDigit(d),
                                    size = 44.dp
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = report.lastThreeSyncLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = LuminousEmerald
                            )
                            Text(
                                text = "Pivot Center: ${report.lastThreePivot}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (report.recentDeltas.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Recent Delta Steps: " + report.recentDeltas.joinToString("  |  ") {
                                if (it >= 0) "+$it" else "$it"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Big vs Small Balance & 0-9 Frequency Heatmap
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "BIG / SMALL BALANCE & 0-9 FREQUENCY",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrightGold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "BIG ${report.bigRatioPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold
                        )
                        Text(
                            text = "SMALL ${100 - report.bigRatioPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = LuminousEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (report.bigRatioPercent / 100f).coerceIn(0f, 1f) },
                        color = ImperialGold,
                        trackColor = DeepEmeraldContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val maxFreq = (report.digitFrequencies.maxOrNull() ?: 1).coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.digitFrequencies.forEachIndexed { digit, count ->
                            val isTarget = digit in report.targetDigits
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                DrawSphereBadge(
                                    digit = digit,
                                    color = DrawColor.fromDigit(digit),
                                    size = 28.dp,
                                    highlighted = isTarget
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                LinearProgressIndicator(
                                    progress = { (count.toFloat() / maxFreq.toFloat()).coerceIn(0f, 1f) },
                                    color = if (isTarget) ImperialGold else LuminousEmerald,
                                    trackColor = ObsidianEmerald,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${count}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isTarget) BrightGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EmeraldCardElevated,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
