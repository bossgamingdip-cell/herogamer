package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(
    val apiSegment: String,
    val label: String,
    val shortLabel: String,
    val intervalSeconds: Int
) {
    WINGO_1M("WINGO_1M", "Wingo 1 Min", "1M", 60),
    WINGO_30S("WINGO_30S", "Wingo 30 Sec", "30S", 30);

    companion object {
        fun fromRaw(raw: String?): GameMode =
            entries.firstOrNull { it.name == raw } ?: WINGO_1M
    }
}

enum class SizePrediction {
    BIG,
    SMALL;

    companion object {
        fun fromDigit(digit: Int): SizePrediction = if (digit >= 5) BIG else SMALL
        fun fromRaw(raw: String?): SizePrediction =
            entries.firstOrNull { it.name == raw } ?: BIG
    }
}

enum class DrawColor {
    GREEN,
    RED,
    VIOLET;

    companion object {
        fun fromDigit(digit: Int): DrawColor = when (digit) {
            0, 5 -> VIOLET
            1, 3, 7, 9 -> GREEN
            else -> RED
        }

        fun fromRaw(raw: String?, fallbackDigit: Int): DrawColor {
            val normalized = raw?.uppercase().orEmpty()
            return when {
                "VIOLET" in normalized -> VIOLET
                "GREEN" in normalized -> GREEN
                "RED" in normalized -> RED
                else -> fromDigit(fallbackDigit)
            }
        }
    }
}

enum class SignalOutcome {
    PENDING,
    WIN,
    JACKPOT,
    MISS;

    companion object {
        fun fromRaw(raw: String?): SignalOutcome =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class DrawEntry(
    val issueNumber: String,
    val digit: Int,
    val colorLabel: DrawColor,
    val sizeLabel: SizePrediction,
    val gameMode: GameMode,
    val source: String = "API_LIVE"
)

data class PatternAnalysisReport(
    val nextIssueNumber: String,
    val gameMode: GameMode,
    val recommendedSize: SizePrediction,
    val targetDigits: List<Int>,
    val confidence: Int,
    val patternSyncLabel: String,
    val zigZagScore: Int,
    val zigZagDetected: Boolean,
    val deltaMomentum: Double,
    val deltaDirection: String,
    val lastThreeDigits: List<Int>,
    val lastThreePivot: Double,
    val lastThreeSyncLabel: String,
    val trendStreak: Int,
    val bigRatioPercent: Int,
    val digitFrequencies: List<Int>,
    val recentDeltas: List<Int>
)

@Keep
@IgnoreExtraProperties
data class SignalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val issueNumber: String = "",
    val gameMode: String = GameMode.WINGO_1M.name,
    val predictedSize: String = SizePrediction.BIG.name,
    val targetNumbers: List<Long> = emptyList(),
    val confidence: Long = 0L,
    val patternSync: String = "",
    val deltaScore: Double = 0.0,
    val aiInsight: String = "",
    val actualNumber: Long? = null,
    val outcome: String = SignalOutcome.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedGameMode(): GameMode = GameMode.fromRaw(gameMode)
    fun resolvedSize(): SizePrediction = SizePrediction.fromRaw(predictedSize)
    fun resolvedOutcome(): SignalOutcome = SignalOutcome.fromRaw(outcome)
    fun resolvedTargets(): List<Int> = targetNumbers.map { it.toInt().coerceIn(0, 9) }
}

@Keep
@IgnoreExtraProperties
data class DrawRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val issueNumber: String = "",
    val gameMode: String = GameMode.WINGO_1M.name,
    val digit: Long = 0L,
    val sizeLabel: String = SizePrediction.SMALL.name,
    val colorLabel: String = DrawColor.GREEN.name,
    val source: String = "API_LIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDrawEntry(): DrawEntry {
        val d = digit.toInt().coerceIn(0, 9)
        return DrawEntry(
            issueNumber = issueNumber,
            digit = d,
            colorLabel = DrawColor.fromRaw(colorLabel, d),
            sizeLabel = SizePrediction.fromRaw(sizeLabel),
            gameMode = GameMode.fromRaw(gameMode),
            source = source
        )
    }
}
