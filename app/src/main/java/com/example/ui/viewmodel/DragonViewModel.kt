package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiSignalInsight
import com.example.data.ai.DragonAiService
import com.example.data.analysis.PatternSyncEngine
import com.example.data.model.DrawColor
import com.example.data.model.DrawEntry
import com.example.data.model.GameMode
import com.example.data.model.PatternAnalysisReport
import com.example.data.model.SignalOutcome
import com.example.data.model.SignalRecord
import com.example.data.model.SizePrediction
import com.example.data.network.WingoApiClient
import com.example.data.repository.DragonRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface CloudListState<out T> {
    data object Loading : CloudListState<Nothing>
    data class Success<T>(val data: T) : CloudListState<T>
    data class Error(val message: String) : CloudListState<Nothing>
}

sealed interface AiAnalysisState {
    data object Idle : AiAnalysisState
    data class Analyzing(val streamedChars: Int = 0) : AiAnalysisState
    data class Ready(val insight: AiSignalInsight) : AiAnalysisState
    data class Error(val message: String) : AiAnalysisState
}

enum class CelebrationType {
    WIN,
    JACKPOT
}

data class CelebrationBanner(
    val type: CelebrationType,
    val issueNumber: String,
    val digit: Int
)

data class PredictorUiState(
    val gameMode: GameMode = GameMode.WINGO_1M,
    val secondsRemaining: Int = 60,
    val isSyncingServer: Boolean = false,
    val serverConnected: Boolean = false,
    val serverError: String? = null,
    val lastSyncedTimestamp: Long = 0L,
    val liveDraws: List<DrawEntry> = emptyList(),
    val patternReport: PatternAnalysisReport? = null,
    val aiState: AiAnalysisState = AiAnalysisState.Idle,
    val celebration: CelebrationBanner? = null,
    val feedbackMessage: String? = null
)

class DragonViewModel(
    private val repository: DragonRepository,
    private val apiClient: WingoApiClient,
    private val aiService: DragonAiService,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(PredictorUiState())
    val uiState: StateFlow<PredictorUiState> = _uiState.asStateFlow()

    val savedSignalsState: StateFlow<CloudListState<List<SignalRecord>>> =
        repository.observeSignals(currentUserId)
            .map<List<SignalRecord>, CloudListState<List<SignalRecord>>> { CloudListState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing signals", rootError)
                emit(CloudListState.Error(rootError.message ?: "Failed to load signals"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudListState.Loading
            )

    val savedDrawsState: StateFlow<CloudListState<List<DrawEntry>>> =
        repository.observeSavedDraws(currentUserId)
            .map<List<com.example.data.model.DrawRecord>, CloudListState<List<DrawEntry>>> { list ->
                CloudListState.Success(list.map { it.toDrawEntry() })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved draws", rootError)
                emit(CloudListState.Error(rootError.message ?: "Failed to load saved draws"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudListState.Loading
            )

    init {
        startCountdownLoop()
        observeMergedDrawsForAnalysis()
        syncLiveServer()
    }

    private fun startCountdownLoop() {
        viewModelScope.launch {
            var lastSecond = -1
            while (isActive) {
                val mode = _uiState.value.gameMode
                val epochSeconds = (System.currentTimeMillis() / 1000L).toInt()
                val interval = mode.intervalSeconds
                val remaining = interval - (epochSeconds % interval)
                if (remaining != lastSecond) {
                    lastSecond = remaining
                    _uiState.update { it.copy(secondsRemaining = remaining) }
                    if (remaining == interval) {
                        syncLiveServer(silent = true)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun observeMergedDrawsForAnalysis() {
        viewModelScope.launch {
            savedDrawsState.collect { cloudState ->
                if (cloudState is CloudListState.Success && _uiState.value.liveDraws.isEmpty()) {
                    val mode = _uiState.value.gameMode
                    val cloudModeDraws = cloudState.data.filter { it.gameMode == mode }
                    if (cloudModeDraws.isNotEmpty()) {
                        updateDrawsAndReport(cloudModeDraws)
                    }
                }
            }
        }
    }

    fun selectGameMode(mode: GameMode) {
        if (_uiState.value.gameMode == mode) return
        _uiState.update {
            it.copy(
                gameMode = mode,
                liveDraws = emptyList(),
                patternReport = null,
                aiState = AiAnalysisState.Idle,
                serverError = null
            )
        }
        syncLiveServer()
    }

    fun syncLiveServer(silent: Boolean = false) {
        val mode = _uiState.value.gameMode
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isSyncingServer = true, serverError = null) }
            }
            val result = apiClient.fetchHistory(mode)
            result.onSuccess { apiDraws ->
                val cloudDraws = (savedDrawsState.value as? CloudListState.Success)?.data
                    ?.filter { it.gameMode == mode }
                    .orEmpty()
                val merged = (apiDraws + cloudDraws)
                    .distinctBy { it.issueNumber }
                    .sortedByDescending { it.issueNumber }
                    .take(100)

                updateDrawsAndReport(merged)
                _uiState.update {
                    it.copy(
                        isSyncingServer = false,
                        serverConnected = true,
                        serverError = null,
                        lastSyncedTimestamp = System.currentTimeMillis()
                    )
                }
                autoSettlePendingSignals(merged)
            }.onFailure { err ->
                val cloudDraws = (savedDrawsState.value as? CloudListState.Success)?.data
                    ?.filter { it.gameMode == mode }
                    .orEmpty()
                if (cloudDraws.isNotEmpty()) {
                    updateDrawsAndReport(cloudDraws)
                }
                _uiState.update {
                    it.copy(
                        isSyncingServer = false,
                        serverConnected = false,
                        serverError = err.localizedMessage ?: "Unable to reach draw server."
                    )
                }
            }
        }
    }

    private fun updateDrawsAndReport(draws: List<DrawEntry>) {
        val mode = _uiState.value.gameMode
        val report = PatternSyncEngine.analyze(draws, mode)
        _uiState.update {
            it.copy(
                liveDraws = draws,
                patternReport = report
            )
        }
    }

    fun runDragonAiSignal() {
        val state = _uiState.value
        val draws = state.liveDraws
        val report = state.patternReport
        if (draws.isEmpty() || report == null) {
            _uiState.update {
                it.copy(feedbackMessage = "Sync live server or record at least 1 draw digit first.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(aiState = AiAnalysisState.Analyzing(0)) }
            val result = aiService.generateDeepSignal(
                draws = draws,
                report = report,
                onStreamProgress = { chars ->
                    _uiState.update { it.copy(aiState = AiAnalysisState.Analyzing(chars)) }
                }
            )
            result.onSuccess { insight ->
                _uiState.update { it.copy(aiState = AiAnalysisState.Ready(insight)) }
                repository.saveSignal(
                    userId = currentUserId,
                    issueNumber = report.nextIssueNumber,
                    gameMode = report.gameMode,
                    predictedSize = insight.predictedSize,
                    targetDigits = insight.targetDigits,
                    confidence = insight.confidence,
                    patternSync = insight.patternSync,
                    deltaScore = report.deltaMomentum,
                    aiInsight = insight.deepAnalysis
                ).onFailure { err ->
                    _uiState.update {
                        it.copy(feedbackMessage = err.localizedMessage ?: "Failed to save signal to cloud.")
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(aiState = AiAnalysisState.Error(err.localizedMessage ?: "AI analysis failed."))
                }
            }
        }
    }

    fun saveEngineSignalToCloud() {
        val report = _uiState.value.patternReport ?: return
        viewModelScope.launch {
            val summary = "Engine ${report.patternSyncLabel} | Zig-Zag ${report.zigZagScore}% | " +
                "Delta ${report.deltaDirection} (${report.deltaMomentum}) | Last-3 Pivot ${report.lastThreePivot}"
            repository.saveSignal(
                userId = currentUserId,
                issueNumber = report.nextIssueNumber,
                gameMode = report.gameMode,
                predictedSize = report.recommendedSize,
                targetDigits = report.targetDigits,
                confidence = report.confidence,
                patternSync = report.patternSyncLabel,
                deltaScore = report.deltaMomentum,
                aiInsight = summary
            ).onSuccess {
                _uiState.update { it.copy(feedbackMessage = "Signal locked to Firebase VIP history.") }
            }.onFailure { err ->
                _uiState.update { it.copy(feedbackMessage = err.localizedMessage ?: "Cloud save failed.") }
            }
        }
    }

    fun recordManualDraw(digit: Int, customIssue: String? = null) {
        val safeDigit = digit.coerceIn(0, 9)
        val mode = _uiState.value.gameMode
        val currentTopIssue = _uiState.value.liveDraws.firstOrNull()?.issueNumber
        val nextIssue = customIssue?.trim()?.takeIf { it.isNotBlank() }
            ?: if (currentTopIssue != null) {
                PatternSyncEngine.computeNextIssueNumber(currentTopIssue)
            } else {
                "${System.currentTimeMillis() / 1000}"
            }

        val entry = DrawEntry(
            issueNumber = nextIssue,
            digit = safeDigit,
            colorLabel = DrawColor.fromDigit(safeDigit),
            sizeLabel = SizePrediction.fromDigit(safeDigit),
            gameMode = mode,
            source = "MANUAL"
        )

        val updated = (listOf(entry) + _uiState.value.liveDraws)
            .distinctBy { it.issueNumber }
            .sortedByDescending { it.issueNumber }
            .take(100)
        updateDrawsAndReport(updated)

        viewModelScope.launch {
            repository.saveDraw(currentUserId, entry)
                .onSuccess {
                    autoSettlePendingSignals(updated)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(feedbackMessage = err.localizedMessage ?: "Failed to record draw.")
                    }
                }
        }
    }

    fun resolveSignalManually(signal: SignalRecord, actualDigit: Int) {
        val safeDigit = actualDigit.coerceIn(0, 9)
        val outcome = evaluateOutcome(signal, safeDigit)
        viewModelScope.launch {
            repository.resolveSignal(currentUserId, signal.id, safeDigit, outcome)
                .onSuccess {
                    if (outcome == SignalOutcome.JACKPOT || outcome == SignalOutcome.WIN) {
                        _uiState.update {
                            it.copy(
                                celebration = CelebrationBanner(
                                    type = if (outcome == SignalOutcome.JACKPOT) CelebrationType.JACKPOT else CelebrationType.WIN,
                                    issueNumber = signal.issueNumber,
                                    digit = safeDigit
                                )
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(feedbackMessage = err.localizedMessage ?: "Update failed.") }
                }
        }
    }

    fun deleteSignal(signalId: String) {
        viewModelScope.launch {
            repository.deleteSignal(currentUserId, signalId)
                .onFailure { err ->
                    _uiState.update { it.copy(feedbackMessage = err.localizedMessage ?: "Delete failed.") }
                }
        }
    }

    fun dismissCelebration() {
        _uiState.update { it.copy(celebration = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun autoSettlePendingSignals(draws: List<DrawEntry>) {
        val signals = (savedSignalsState.value as? CloudListState.Success)?.data ?: return
        val drawByIssue = draws.associateBy { it.issueNumber }
        signals.filter { it.resolvedOutcome() == SignalOutcome.PENDING }.forEach { pending ->
            val matchedDraw = drawByIssue[pending.issueNumber] ?: return@forEach
            val outcome = evaluateOutcome(pending, matchedDraw.digit)
            viewModelScope.launch {
                repository.resolveSignal(currentUserId, pending.id, matchedDraw.digit, outcome)
                    .onSuccess {
                        if (outcome == SignalOutcome.JACKPOT || outcome == SignalOutcome.WIN) {
                            _uiState.update {
                                it.copy(
                                    celebration = CelebrationBanner(
                                        type = if (outcome == SignalOutcome.JACKPOT) CelebrationType.JACKPOT else CelebrationType.WIN,
                                        issueNumber = pending.issueNumber,
                                        digit = matchedDraw.digit
                                    )
                                )
                            }
                        }
                    }
            }
        }
    }

    private fun evaluateOutcome(signal: SignalRecord, actualDigit: Int): SignalOutcome {
        val targets = signal.resolvedTargets()
        val actualSize = SizePrediction.fromDigit(actualDigit)
        return when {
            actualDigit in targets -> SignalOutcome.JACKPOT
            actualSize == signal.resolvedSize() -> SignalOutcome.WIN
            else -> SignalOutcome.MISS
        }
    }

    private companion object {
        const val TAG = "DragonViewModel"
    }
}
