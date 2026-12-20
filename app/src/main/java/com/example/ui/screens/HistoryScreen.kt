package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DrawColor
import com.example.data.model.SignalOutcome
import com.example.data.model.SignalRecord
import com.example.ui.components.DrawSphereBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.JackpotAmber
import com.example.ui.theme.LuminousEmerald
import com.example.ui.viewmodel.CloudListState

@Composable
fun HistoryScreen(
    signalsState: CloudListState<List<SignalRecord>>,
    onResolveSignal: (SignalRecord, Int) -> Unit,
    onDeleteSignal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (signalsState) {
        is CloudListState.Loading -> {
            Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
                CircularProgressIndicator(color = ImperialGold)
            }
        }
        is CloudListState.Error -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Text(
                    text = signalsState.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ErrorCrimson
                )
            }
        }
        is CloudListState.Success -> {
            val signals = signalsState.data
            if (signals.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Empty History",
                            tint = ImperialGold,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No VIP Signals Yet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Run Dragon AI or Lock VIP on the Predictor tab to save signals to Firebase.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val settled = signals.filter { it.resolvedOutcome() != SignalOutcome.PENDING }
                val wins = settled.count {
                    it.resolvedOutcome() == SignalOutcome.WIN || it.resolvedOutcome() == SignalOutcome.JACKPOT
                }
                val jackpots = settled.count { it.resolvedOutcome() == SignalOutcome.JACKPOT }
                val winRate = if (settled.isNotEmpty()) (wins * 100) / settled.size else 0

                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HistoryStatPill(
                                label = "SIGNALS",
                                value = signals.size.toString(),
                                color = BrightGold,
                                modifier = Modifier.weight(1f)
                            )
                            HistoryStatPill(
                                label = "WIN RATE",
                                value = if (settled.isNotEmpty()) "$winRate%" else "--",
                                color = LuminousEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            HistoryStatPill(
                                label = "JACKPOTS",
                                value = jackpots.toString(),
                                color = JackpotAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    items(signals, key = { it.id }) { signal ->
                        SignalHistoryCard(
                            signal = signal,
                            onResolve = { digit -> onResolveSignal(signal, digit) },
                            onDelete = { onDeleteSignal(signal.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStatPill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EmeraldCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignalHistoryCard(
    signal: SignalRecord,
    onResolve: (Int) -> Unit,
    onDelete: () -> Unit
) {
    var showResolver by remember { mutableStateOf(false) }
    val outcome = signal.resolvedOutcome()

    val (badgeColor, badgeBg) = when (outcome) {
        SignalOutcome.JACKPOT -> JackpotAmber to DeepGoldContainer
        SignalOutcome.WIN -> LuminousEmerald to DeepEmeraldContainer
        SignalOutcome.MISS -> ErrorCrimson to ErrorCrimson.copy(alpha = 0.14f)
        SignalOutcome.PENDING -> BrightGold to EmeraldCardElevated
    }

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
                        text = "#${signal.issueNumber} • ${signal.resolvedGameMode().shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrightGold
                    )
                    Text(
                        text = signal.patternSync,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (outcome == SignalOutcome.JACKPOT) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Jackpot",
                                    tint = badgeColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = outcome.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_signal_${signal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Signal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmeraldCardElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${signal.resolvedSize().name} (${signal.confidence}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    signal.resolvedTargets().forEach { t ->
                        DrawSphereBadge(
                            digit = t,
                            color = DrawColor.fromDigit(t),
                            size = 30.dp,
                            highlighted = true
                        )
                    }
                }

                if (signal.actualNumber != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Actual: ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DrawSphereBadge(
                            digit = signal.actualNumber.toInt().coerceIn(0, 9),
                            color = DrawColor.fromDigit(signal.actualNumber.toInt().coerceIn(0, 9)),
                            size = 30.dp
                        )
                    }
                } else if (outcome == SignalOutcome.PENDING) {
                    Surface(
                        color = DeepEmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LuminousEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showResolver = !showResolver }
                            .testTag("verify_signal_${signal.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Verify Actual Digit",
                                tint = LuminousEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Verify",
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousEmerald
                            )
                        }
                    }
                }
            }

            if (signal.aiInsight.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = signal.aiInsight,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showResolver && outcome == SignalOutcome.PENDING) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Select actual drawn digit to settle:",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0..9).forEach { digit ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    showResolver = false
                                    onResolve(digit)
                                }
                                .padding(2.dp)
                        ) {
                            DrawSphereBadge(
                                digit = digit,
                                color = DrawColor.fromDigit(digit),
                                size = 38.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
