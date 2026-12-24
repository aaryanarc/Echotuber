package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Auth-gated cloud repository backed by the provisioned named Firestore database.
 * Never performs reads/writes when signed out.
 */
class EchotuberCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeProfileSettings(userId: String): Flow<FirestoreProfileSettings?> = flow {
        val path = "users/$userId/profile/main"
        emitAll(
            db.collection("users").document(userId)
                .collection("profile").document("main")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreProfileSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<FirestoreSubscription>> = flow {
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId)
                .collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreSubscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLibrary(userId: String): Flow<List<FirestoreLibraryState>> = flow {
        val path = "users/$userId/library"
        emitAll(
            db.collection("users").document(userId)
                .collection("library")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreLibraryState::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSearchHistory(userId: String): Flow<List<FirestoreSearchEntry>> = flow {
        val path = "users/$userId/search_history"
        emitAll(
            db.collection("users").document(userId)
                .collection("search_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreSearchEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfileSettings(
        displayName: String,
        photoUrl: String?,
        settings: AppSettings
    ): Result<Unit> {
        var docPath = "users/unauthenticated/profile/main"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("profile").document("main")
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            val baseMap = mutableMapOf<String, Any?>(
                "displayName" to displayName.take(100),
                "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                "themeMode" to settings.themeMode.name,
                "videoQualityWifi" to settings.videoQualityWifi.name,
                "videoQualityMobile" to settings.videoQualityMobile.name,
                "downloadQuality" to settings.downloadQuality.name,
                "wifiOnlyDownloads" to settings.wifiOnlyDownloads,
                "recommendedDownloads" to settings.recommendedDownloads,
                "pipEnabled" to settings.pipEnabled,
                "autoplayEnabled" to settings.autoplayEnabled,
                "backgroundAudio" to settings.backgroundAudio,
                "captionsEnabled" to settings.captionsEnabled,
                "captionSize" to settings.captionSize.name,
                "captionLanguage" to settings.captionLanguage.take(40).ifBlank { "English" },
                "doubleTapSeconds" to settings.doubleTapSeconds.coerceIn(5, 60).toLong(),
                "defaultSpeed" to settings.defaultSpeed.coerceIn(0.25f, 2.0f).toDouble(),
                "playbackInFeeds" to settings.playbackInFeeds.name,
                "restrictedMode" to settings.restrictedMode,
                "pauseWatchHistory" to settings.pauseWatchHistory,
                "pauseSearchHistory" to settings.pauseSearchHistory,
                "breakReminder" to settings.breakReminder,
                "bedtimeReminder" to settings.bedtimeReminder,
                "notifySubscriptions" to settings.notifySubscriptions,
                "notifyRecommended" to settings.notifyRecommended,
                "notifyComments" to settings.notifyComments,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                val updatePayload = baseMap.filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            } else {
                baseMap["userId"] = uid
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                val createPayload = baseMap.filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setSubscription(channel: Channel, subscribed: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/subscriptions/${channel.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("subscriptions").document(channel.id)
            docPath = docRef.path
            if (subscribed) {
                val exists = docRef.get().await().exists()
                if (exists) {
                    docRef.update(
                        mapOf(
                            "channelName" to channel.name.take(100),
                            "channelHandle" to channel.handle.take(60),
                            "notificationsEnabled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "channelId" to channel.id,
                            "channelName" to channel.name.take(100),
                            "channelHandle" to channel.handle.take(60),
                            "notificationsEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertLibraryState(
        videoId: String,
        liked: Boolean,
        disliked: Boolean,
        savedWatchLater: Boolean,
        watched: Boolean,
        lastPositionMs: Long
    ): Result<Unit> {
        var docPath = "users/unauthenticated/library/$videoId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("library").document(videoId)
            docPath = docRef.path
            val safePos = lastPositionMs.coerceIn(0L, 86_400_000L)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "liked" to liked,
                        "disliked" to disliked,
                        "savedWatchLater" to savedWatchLater,
                        "watched" to watched,
                        "lastPositionMs" to safePos,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to videoId,
                        "liked" to liked,
                        "disliked" to disliked,
                        "savedWatchLater" to savedWatchLater,
                        "watched" to watched,
                        "lastPositionMs" to safePos,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSearchHistory(query: String): Result<Unit> {
        val trimmed = query.trim().take(120)
        if (trimmed.isEmpty()) return Result.success(Unit)
        var docPath = "users/unauthenticated/search_history"
        return try {
            val uid = requireUserId()
            val entryId = "q_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("users").document(uid)
                .collection("search_history").document(entryId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "query" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSearchHistory(): Result<Unit> {
        var colPath = "users/unauthenticated/search_history"
        return try {
            val uid = requireUserId()
            colPath = "users/$uid/search_history"
            val snap = db.collection("users").document(uid)
                .collection("search_history").get().await()
            snap.documents.forEach { it.reference.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }
}
