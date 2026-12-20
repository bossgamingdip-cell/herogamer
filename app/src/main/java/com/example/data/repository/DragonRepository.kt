package com.example.data.repository

import com.example.data.model.DrawEntry
import com.example.data.model.DrawRecord
import com.example.data.model.GameMode
import com.example.data.model.SignalOutcome
import com.example.data.model.SignalRecord
import com.example.data.model.SizePrediction
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DragonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeSignals(userId: String): Flow<List<SignalRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/signals"
        emitAll(
            db.collection("users").document(userId).collection("signals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SignalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedDraws(userId: String): Flow<List<DrawRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/draws"
        emitAll(
            db.collection("users").document(userId).collection("draws")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DrawRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSignal(
        userId: String,
        issueNumber: String,
        gameMode: GameMode,
        predictedSize: SizePrediction,
        targetDigits: List<Int>,
        confidence: Int,
        patternSync: String,
        deltaScore: Double,
        aiInsight: String
    ): Result<String> {
        var docPath = "users/$userId/signals"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanIssue = issueNumber.trim().take(40).ifBlank { "ISSUE_${System.currentTimeMillis()}" }
            val safeTargets = targetDigits.map { it.coerceIn(0, 9).toLong() }.take(3)
                .ifEmpty { listOf(if (predictedSize == SizePrediction.BIG) 7L else 2L) }
            val docRef = db.collection("users").document(uid).collection("signals").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "issueNumber" to cleanIssue,
                "gameMode" to gameMode.name,
                "predictedSize" to predictedSize.name,
                "targetNumbers" to safeTargets,
                "confidence" to confidence.coerceIn(0, 100),
                "patternSync" to patternSync.trim().take(100).ifBlank { "PATTERN SYNC" },
                "deltaScore" to deltaScore.coerceIn(-20.0, 20.0),
                "aiInsight" to aiInsight.trim().take(1200),
                "outcome" to SignalOutcome.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveSignal(
        userId: String,
        signalId: String,
        actualDigit: Int,
        outcome: SignalOutcome
    ): Result<Unit> {
        var docPath = "users/$userId/signals/$signalId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(signalId.isNotBlank()) { "Signal ID must not be blank." }
            require(outcome != SignalOutcome.PENDING) { "Outcome must be a terminal state." }

            val docRef = db.collection("users").document(uid)
                .collection("signals").document(signalId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "actualNumber" to actualDigit.coerceIn(0, 9),
                    "outcome" to outcome.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSignal(userId: String, signalId: String): Result<Unit> {
        var docPath = "users/$userId/signals/$signalId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(signalId.isNotBlank()) { "Signal ID must not be blank." }

            val docRef = db.collection("users").document(uid)
                .collection("signals").document(signalId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDraw(userId: String, entry: DrawEntry): Result<Unit> {
        var docPath = "users/$userId/draws"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeId = "${entry.gameMode.name}_${entry.issueNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
                .take(120)
            val docRef = db.collection("users").document(uid).collection("draws").document(safeId)
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "issueNumber" to entry.issueNumber.trim().take(40),
                "gameMode" to entry.gameMode.name,
                "digit" to entry.digit.coerceIn(0, 9),
                "sizeLabel" to entry.sizeLabel.name,
                "colorLabel" to entry.colorLabel.name,
                "source" to if (entry.source == "MANUAL") "MANUAL" else "API_LIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDraw(userId: String, drawId: String): Result<Unit> {
        var docPath = "users/$userId/draws/$drawId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("draws").document(drawId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
