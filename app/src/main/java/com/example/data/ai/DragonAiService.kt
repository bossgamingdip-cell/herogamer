package com.example.data.ai

import android.util.Log
import com.example.data.model.DrawEntry
import com.example.data.model.PatternAnalysisReport
import com.example.data.model.SizePrediction
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiSignalInsight(
    val predictedSize: SizePrediction,
    val targetDigits: List<Int>,
    val confidence: Int,
    val patternSync: String,
    val deepAnalysis: String
)

class DragonAiService {
    private val signalSchema = Schema.obj(
        properties = mapOf(
            "predictedSize" to Schema.enumeration(
                values = listOf("BIG", "SMALL"),
                description = "Recommended size call for the next period: BIG (5-9) or SMALL (0-4)"
            ),
            "targetDigits" to Schema.array(
                items = Schema.integer(description = "Target digit between 0 and 9"),
                description = "Exactly 2 target numbers (0-9) matching the predicted size band"
            ),
            "confidence" to Schema.integer(description = "Confidence score from 55 to 98"),
            "patternSync" to Schema.string(description = "Short pattern tag under 50 characters"),
            "deepAnalysis" to Schema.string(
                description = "Concise 2-3 sentence breakdown of Zig-Zag rhythm, Delta momentum, and Last 3 pivot sync"
            )
        )
    )

    private fun signalGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = signalSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are the Dragon Signal VIP quantitative pattern analyst for Wingo 1M and 30S draw sequences. " +
                "Analyze recent digits (0-9), Big/Small sequence (0-4 SMALL, 5-9 BIG), Zig-Zag alternations, " +
                "Delta Method momentum shifts, and Last-3-Number Pivot symmetry. Be objective, analytical, " +
                "and concise. Always align targetDigits within the predictedSize band (BIG: 5..9, SMALL: 0..4)."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = signalGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = signalGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun generateDeepSignal(
        draws: List<DrawEntry>,
        report: PatternAnalysisReport,
        onStreamProgress: (Int) -> Unit = {}
    ): Result<AiSignalInsight> {
        val recentSlice = draws.take(15).joinToString(", ") { "${it.digit}(${it.sizeLabel.name.first()})" }
        val prompt = buildString {
            appendLine("Analyze Wingo ${report.gameMode.label} upcoming issue ${report.nextIssueNumber}:")
            appendLine("- Latest 15 draws (newest first): $recentSlice")
            appendLine("- Zig-Zag Score: ${report.zigZagScore}% (detected=${report.zigZagDetected}), Streak: ${report.trendStreak}")
            appendLine("- Delta Momentum: ${report.deltaMomentum} (${report.deltaDirection}), Recent Deltas: ${report.recentDeltas}")
            appendLine("- Last 3 Digits: ${report.lastThreeDigits}, Pivot Mean: ${report.lastThreePivot}, Sync: ${report.lastThreeSyncLabel}")
            appendLine("- Baseline Engine Suggestion: ${report.recommendedSize.name} with targets ${report.targetDigits}")
            append("Provide the refined VIP signal JSON.")
        }

        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text
                    if (!text.isNullOrEmpty()) {
                        buffer.append(text)
                        onStreamProgress(buffer.length)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val json = JSONObject(rawJson)
            val size = SizePrediction.fromRaw(json.optString("predictedSize", report.recommendedSize.name))
            val rawArr = json.optJSONArray("targetDigits")
            val parsedDigits = if (rawArr != null) {
                (0 until rawArr.length())
                    .map { rawArr.optInt(it, -1) }
                    .filter { it in 0..9 }
                    .distinct()
                    .take(2)
            } else emptyList()

            val finalDigits = if (parsedDigits.isNotEmpty()) parsedDigits else report.targetDigits
            val confidence = json.optInt("confidence", report.confidence).coerceIn(50, 99)
            val patternSync = json.optString("patternSync", report.patternSyncLabel).take(90)
            val deepAnalysis = json.optString("deepAnalysis", "Pattern sync confirmed.").take(1000)

            Result.success(
                AiSignalInsight(
                    predictedSize = size,
                    targetDigits = finalDigits,
                    confidence = confidence,
                    patternSync = patternSync,
                    deepAnalysis = deepAnalysis
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI signal timed out after fallback attempt", e)
            Result.failure(Exception("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI signal generation failed", e)
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private companion object {
        const val TAG = "DragonAiService"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
