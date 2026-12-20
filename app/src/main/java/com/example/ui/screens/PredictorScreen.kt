package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DrawColor
import com.example.data.model.DrawEntry
import com.example.data.model.GameMode
import com.example.data.model.SizePrediction
import com.example.ui.components.DrawSphereBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepEmeraldContainer
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldCardElevated
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LuminousEmerald
import com.example.ui.theme.ObsidianEmerald
import com.example.ui.viewmodel.AiAnalysisState
import com.example.ui.viewmodel.PredictorUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PredictorScreen(
    state: PredictorUiState,
    onSelectMode: (GameMode) -> Unit,
    onSyncServer: () -> Unit,
    onRunAiSignal: () -> Unit,
    onSaveEngineSignal: () -> Unit,
    onRecordManualDigit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showKeypad by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "signalBorder")
    val borderAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "borderAlpha"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero VIP Server Header Banner
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, EmeraldBorder),
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dragon_banner),
                        contentDescription = "VIP Dragon Banner",
                        contentScale = ContentScale.Crop,
                        alpha = 0.35f,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianEmerald.copy(alpha = 0.55f),
                                        ObsidianEmerald.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.dragon_icon_fg),
                                    contentDescription = "Dragon Emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, ImperialGold, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "DRAGON VIP PANEL",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = BrightGold
                                    )
                                    Text(
                                        text = stringResource(R.string.vip_panel_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = onSyncServer,
                                modifier = Modifier.testTag("sync_server_button")
                            ) {
                                if (state.isSyncingServer) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = LuminousEmerald,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Sync Live Server",
                                        tint = BrightGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Mode Toggle & Countdown Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GameMode.entries.forEach { mode ->
                                    val selected = state.gameMode == mode
                                    Surface(
                                        color = if (selected) ImperialGold else EmeraldCardElevated,
                                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) BrightGold else EmeraldBorder
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onSelectMode(mode) }
                                            .testTag("mode_chip_${mode.shortLabel.lowercase()}")
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = DeepEmeraldContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LuminousEmerald.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = "Countdown Timer",
                                        tint = LuminousEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = String.format("00:%02d", state.secondsRemaining),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LuminousEmerald
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Server Connection Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (state.serverConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = "Server Status",
                                    tint = if (state.serverConnected) LuminousEmerald else ImperialGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.isSyncingServer -> "Connecting to live draw server..."
                                        state.serverConnected -> "Live API Connected (${state.liveDraws.size} draws)"
                                        state.liveDraws.isNotEmpty() -> "Cloud Draw Sequence Active (${state.liveDraws.size})"
                                        else -> "Server Offline — Sync or Record Draw"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.serverConnected) LuminousEmerald else BrightGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (state.serverError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "API Notice: ${state.serverError}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Main Big/Small & Two-Digit Target Predictor Card
        item {
            val report = state.patternReport
            val aiReady = (state.aiState as? AiAnalysisState.Ready)?.insight
            val displaySize = aiReady?.predictedSize ?: report?.recommendedSize
            val displayTargets = aiReady?.targetDigits ?: report?.targetDigits.orEmpty()
            val displayConfidence = aiReady?.confidence ?: report?.confidence ?: 0
            val displayPattern = aiReady?.patternSync ?: report?.patternSyncLabel ?: "AWAITING DATA"

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            ImperialGold.copy(alpha = borderAlpha),
                            LuminousEmerald.copy(alpha = borderAlpha)
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "NEXT TARGET PERIOD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = report?.nextIssueNumber ?: "--",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold
                            )
                        }
                        Surface(
                            color = DeepGoldContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (aiReady != null) "AI + DRAGON SYNC" else "PATTERN ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (report == null || displaySize == null) {
                        Surface(
                            color = EmeraldCardElevated,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.error_no_draws),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = { showKeypad = true },
                                    border = BorderStroke(1.dp, ImperialGold),
                                    modifier = Modifier.testTag("open_keypad_empty_button")
                                ) {
                                    Text("Record Draw Digit (0-9)", color = BrightGold)
                                }
                            }
                        }
                    } else {
                        // Big/Small & Two-Digit Target Boxes
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // BIG / SMALL CALL
                            Surface(
                                color = if (displaySize == SizePrediction.BIG) DeepGoldContainer else DeepEmeraldContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (displaySize == SizePrediction.BIG) ImperialGold else LuminousEmerald
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "BIG / SMALL MOD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = displaySize.name,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (displaySize == SizePrediction.BIG) BrightGold else LuminousEmerald
                                    )
                                    Text(
                                        text = if (displaySize == SizePrediction.BIG) "Range 5 - 9" else "Range 0 - 4",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // TWO-DIGIT TARGET NUMBER MOD
                            Surface(
                                color = EmeraldCardElevated,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, EmeraldBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "2-DIGIT TARGET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        displayTargets.forEach { digit ->
                                            DrawSphereBadge(
                                                digit = digit,
                                                color = DrawColor.fromDigit(digit),
                                                size = 46.dp,
                                                highlighted = true
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Confidence $displayConfidence%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { (displayConfidence / 100f).coerceIn(0f, 1f) },
                            color = LuminousEmerald,
                            trackColor = ObsidianEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayPattern,
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Delta ${report.deltaDirection}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrightGold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onRunAiSignal,
                                enabled = state.aiState !is AiAnalysisState.Analyzing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialGold,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(50.dp)
                                    .testTag("run_ai_signal_button")
                            ) {
                                if (state.aiState is AiAnalysisState.Analyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyzing...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Run AI Signal",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dragon AI",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onSaveEngineSignal,
                                border = BorderStroke(1.dp, LuminousEmerald),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = LuminousEmerald
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("lock_signal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BookmarkAdd,
                                    contentDescription = "Lock Signal",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lock VIP", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 3. Gemini AI Deep Analysis Card
        if (state.aiState !is AiAnalysisState.Idle) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = EmeraldCardElevated),
                    border = BorderStroke(1.dp, LuminousEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI Insight",
                                tint = BrightGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DRAGON AI DEEP ANALYSIS",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        when (val ai = state.aiState) {
                            is AiAnalysisState.Analyzing -> {
                                Text(
                                    text = "Synthesizing Zig-Zag, Delta & Last-3 Pivot telemetry (${ai.streamedChars} chars)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LuminousEmerald
                                )
                            }
                            is AiAnalysisState.Ready -> {
                                Text(
                                    text = ai.insight.deepAnalysis,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            is AiAnalysisState.Error -> {
                                Text(
                                    text = ai.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }

        // 4. Quick Manual Draw Keypad (for custom sequence / instant verification)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { showKeypad = !showKeypad }
                            .testTag("toggle_manual_keypad")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = "Record Draw",
                                tint = LuminousEmerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Record Draw Digit (0-9)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Append a draw result & auto-settle pending VIP calls",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = if (showKeypad) "HIDE" else "OPEN",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightGold
                        )
                    }

                    AnimatedVisibility(visible = showKeypad) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                (0..9).forEach { digit ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onRecordManualDigit(digit) }
                                            .padding(4.dp)
                                            .testTag("manual_digit_$digit")
                                    ) {
                                        DrawSphereBadge(
                                            digit = digit,
                                            color = DrawColor.fromDigit(digit),
                                            size = 44.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Live Sequence Strip
        if (state.liveDraws.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT DRAW STREAM (${state.gameMode.shortLabel})",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrightGold
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(state.liveDraws.take(20), key = { "${it.gameMode}_${it.issueNumber}" }) { draw ->
                        DrawChipCard(draw = draw)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawChipCard(draw: DrawEntry) {
    Surface(
        color = EmeraldCard,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = Modifier.width(86.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = "#${draw.issueNumber.takeLast(5)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            DrawSphereBadge(
                digit = draw.digit,
                color = draw.colorLabel,
                size = 38.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = draw.sizeLabel.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (draw.sizeLabel == SizePrediction.BIG) BrightGold else LuminousEmerald
            )
        }
    }
}
