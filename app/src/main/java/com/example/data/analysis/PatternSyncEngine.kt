package com.example.data.analysis

import com.example.data.model.DrawEntry
import com.example.data.model.GameMode
import com.example.data.model.PatternAnalysisReport
import com.example.data.model.SizePrediction
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.roundToInt

object PatternSyncEngine {

    fun analyze(draws: List<DrawEntry>, mode: GameMode): PatternAnalysisReport? {
        if (draws.isEmpty()) return null

        val newest = draws.first()
        val nextIssue = computeNextIssueNumber(newest.issueNumber)
        val window = draws.take(30)
        val digits = window.map { it.digit }

        // 1. Zig-Zag Pattern Sync across latest 12 draws
        val zigWindow = window.take(12).map { it.sizeLabel }
        var alternations = 0
        for (i in 0 until zigWindow.size - 1) {
            if (zigWindow[i] != zigWindow[i + 1]) {
                alternations++
            }
        }
        val maxPairs = (zigWindow.size - 1).coerceAtLeast(1)
        val zigZagScore = ((alternations.toDouble() / maxPairs) * 100).roundToInt().coerceIn(0, 100)
        val zigZagDetected = zigWindow.size >= 4 &&
            zigWindow[0] != zigWindow[1] &&
            zigWindow[1] != zigWindow[2]

        // 2. Trend Streak (consecutive same Big/Small from newest)
        val headSize = zigWindow.first()
        var streak = 0
        for (s in zigWindow) {
            if (s == headSize) streak++ else break
        }

        // 3. Delta Method Movement (consecutive digit movements)
        val recentDeltas = mutableListOf<Int>()
        for (i in 0 until (digits.size - 1).coerceAtMost(8)) {
            recentDeltas.add(digits[i] - digits[i + 1])
        }
        val weightedDelta = recentDeltas.mapIndexed { idx, delta ->
            delta * (1.0 / (idx + 1))
        }.sum()
        val deltaDirection = when {
            weightedDelta > 0.65 -> "SURGE (+)"
            weightedDelta < -0.65 -> "DIP (-)"
            else -> "PIVOT (=)"
        }

        // 4. Last 3 Number Sync & Jig-Jag Pivot
        val lastThree = digits.take(3)
        val lastThreePivot = if (lastThree.isNotEmpty()) lastThree.average() else 4.5
        val lastThreeSyncLabel = when {
            lastThree.size >= 3 &&
                SizePrediction.fromDigit(lastThree[0]) != SizePrediction.fromDigit(lastThree[1]) &&
                SizePrediction.fromDigit(lastThree[1]) != SizePrediction.fromDigit(lastThree[2]) ->
                "Jig-Jag 3-Sync"
            lastThree.size >= 3 &&
                SizePrediction.fromDigit(lastThree[0]) == SizePrediction.fromDigit(lastThree[1]) &&
                SizePrediction.fromDigit(lastThree[1]) == SizePrediction.fromDigit(lastThree[2]) ->
                "3-Dragon Run"
            lastThree.size >= 2 && lastThree[0] == lastThree[1] ->
                "Twin Pivot Lock"
            else -> "Delta Pivot Sync"
        }

        // 5. Big/Small Ratio & Digit Frequency Distribution (0..9)
        val bigCount = window.count { it.sizeLabel == SizePrediction.BIG }
        val bigRatioPercent = ((bigCount.toDouble() / window.size) * 100).roundToInt()
        val frequencies = IntArray(10)
        draws.take(100).forEach { frequencies[it.digit]++ }

        // 6. Confluence Signal Synthesis (Big/Small + Two-Digit Target 0-9)
        var bigScore = 0.0
        var smallScore = 0.0

        // Zig-Zag rule: if zig-zag is active, predict alternation; if streak >= 4, dragon reversion pressure builds
        if (zigZagDetected) {
            if (headSize == SizePrediction.BIG) smallScore += 2.2 else bigScore += 2.2
        } else if (streak >= 3) {
            // Dragon streak vs reversal balance
            if (streak >= 5) {
                if (headSize == SizePrediction.BIG) smallScore += 1.8 else bigScore += 1.8
            } else {
                if (headSize == SizePrediction.BIG) bigScore += 1.4 else smallScore += 1.4
            }
        }

        // Delta pivot rule: strong negative dip below 4.5 pulls back toward BIG; high surge near 8-9 pulls back toward SMALL
        if (lastThreePivot < 3.8 && weightedDelta < 0) {
            bigScore += 1.6
        } else if (lastThreePivot > 5.8 && weightedDelta > 0) {
            smallScore += 1.6
        } else if (weightedDelta >= 0) {
            bigScore += 1.1
        } else {
            smallScore += 1.1
        }

        // Mean reversion across 30-draw window
        if (bigRatioPercent >= 62) smallScore += 1.0
        if (bigRatioPercent <= 38) bigScore += 1.0

        val recommendedSize = if (bigScore >= smallScore) SizePrediction.BIG else SizePrediction.SMALL

        // 7. Two-Digit Target Number Mod (0-9): pick top 2 digits within recommended band using mirror + pivot + cold/hot balance
        val candidateRange = if (recommendedSize == SizePrediction.BIG) 5..9 else 0..4
        val mirrorDigit = (9 - digits.first()).coerceIn(0, 9)
        val deltaProjected = ((digits.first() + recentDeltas.firstOrNull().orZero() * -1).mod(10))
        val pivotRounded = lastThreePivot.roundToInt().coerceIn(0, 9)

        val scoredCandidates = candidateRange.sortedByDescending { candidate ->
            var score = 0.0
            if (candidate == mirrorDigit) score += 3.0
            if (candidate == deltaProjected) score += 2.5
            if (abs(candidate - pivotRounded) <= 1) score += 1.8
            // Slight preference for balanced frequency (avoid dead-cold or saturated extremes)
            val freq = frequencies[candidate]
            score += (12 - abs(freq - 8)).coerceAtLeast(0) * 0.15
            score
        }
        val targetDigits = scoredCandidates.take(2)

        val margin = abs(bigScore - smallScore)
        val confidence = (64 + (margin * 9.5) + (if (zigZagDetected) 7 else 0))
            .roundToInt()
            .coerceIn(58, 96)

        val patternSyncLabel = buildString {
            append(if (zigZagDetected) "ZIG-ZAG" else if (streak >= 3) "DRAGON ${streak}X" else "WAVE SYNC")
            append(" • ")
            append(lastThreeSyncLabel.uppercase())
        }

        return PatternAnalysisReport(
            nextIssueNumber = nextIssue,
            gameMode = mode,
            recommendedSize = recommendedSize,
            targetDigits = targetDigits,
            confidence = confidence,
            patternSyncLabel = patternSyncLabel,
            zigZagScore = zigZagScore,
            zigZagDetected = zigZagDetected,
            deltaMomentum = (weightedDelta * 100.0).roundToInt() / 100.0,
            deltaDirection = deltaDirection,
            lastThreeDigits = lastThree,
            lastThreePivot = (lastThreePivot * 100.0).roundToInt() / 100.0,
            lastThreeSyncLabel = lastThreeSyncLabel,
            trendStreak = streak,
            bigRatioPercent = bigRatioPercent,
            digitFrequencies = frequencies.toList(),
            recentDeltas = recentDeltas
        )
    }

    fun computeNextIssueNumber(currentIssue: String): String {
        val numeric = currentIssue.trim().toBigIntegerOrNull()
        return if (numeric != null) {
            numeric.add(BigInteger.ONE).toString()
        } else {
            "${currentIssue}-NEXT"
        }
    }

    private fun Int?.orZero(): Int = this ?: 0
}
