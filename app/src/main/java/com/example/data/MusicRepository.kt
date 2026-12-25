package com.example.data

import android.content.Context
import com.example.R
import com.example.auth.isVerifiedAdmin
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MusicRepository(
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
            throw IllegalStateException("Bu işlem için Google hesabınızla giriş yapmalısınız.")
        }
        return uid
    }

    private fun requireAdminUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Yönetici işlemi için giriş yapmalısınız.")
        if (!isVerifiedAdmin(user)) {
            throw SecurityException("Bu panele ve işleme yalnızca yetkili yönetici erişebilir.")
        }
        return user.uid
    }

    private fun authUidFlow(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.uid)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    fun observeTracks(asAdmin: Boolean): Flow<List<Track>> = flow {
        val uid = requireUserId()
        val query = if (asAdmin && isVerifiedAdmin(auth.currentUser)) {
            db.collection("tracks")
        } else {
            db.collection("tracks").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Track::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "tracks")
                    }
                    throw error
                }
        )
    }

    fun observeHeroConfig(): Flow<CatalogConfig?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("catalog_config").document("hero")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CatalogConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observePromoConfig(): Flow<PromoConfig?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("promo_config").document("default")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PromoConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettings?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("app_settings").document("default")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeOwnProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu değişti." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    throw error
                }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAllUsers(): Flow<List<UserProfile>> = authUidFlow().flatMapLatest { uid ->
        val currentUser = auth.currentUser
        if (uid.isNullOrBlank() || currentUser?.uid != uid || !isVerifiedAdmin(currentUser)) {
            return@flatMapLatest flowOf(emptyList())
        }
        db.collection("users").snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val stillValidAdmin = auth.currentUser?.uid == uid && isVerifiedAdmin(auth.currentUser)
                if (!stillValidAdmin) {
                    emit(emptyList())
                    return@catch
                }
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, "users")
                }
                emit(emptyList())
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAuditLogs(): Flow<List<AuditLog>> = authUidFlow().flatMapLatest { uid ->
        val currentUser = auth.currentUser
        if (uid.isNullOrBlank() || currentUser?.uid != uid || !isVerifiedAdmin(currentUser)) {
            return@flatMapLatest flowOf(emptyList())
        }
        db.collection("audit_logs").snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(150)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val stillValidAdmin = auth.currentUser?.uid == uid && isVerifiedAdmin(auth.currentUser)
                if (!stillValidAdmin) {
                    emit(emptyList())
                    return@catch
                }
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, "audit_logs")
                }
                emit(emptyList())
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeUserNotifications(userId: String): Flow<List<AdminNotification>> = authUidFlow().flatMapLatest { uid ->
        if (uid.isNullOrBlank() || uid != userId) {
            return@flatMapLatest flowOf(emptyList())
        }
        db.collection("notifications")
            .whereIn("targetUserId", listOf("ALL", userId))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AdminNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(50)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAllNotifications(): Flow<List<AdminNotification>> = authUidFlow().flatMapLatest { uid ->
        val currentUser = auth.currentUser
        if (uid.isNullOrBlank() || currentUser?.uid != uid || !isVerifiedAdmin(currentUser)) {
            return@flatMapLatest flowOf(emptyList())
        }
        db.collection("notifications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AdminNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(100)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
    }

    fun observeFavorites(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu değişti." }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlaylists(userId: String): Flow<List<UserPlaylist>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu değişti." }
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserPlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncUserProfile(telemetry: DeviceTelemetry? = null): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: error("Oturum açık değil.")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            val safeName = (user.displayName?.trim().takeUnless { it.isNullOrEmpty() }
                ?: user.email?.substringBefore("@")
                ?: "Dinleyici").take(80)
            val safeEmail = (user.email ?: "").take(160)
            val model = telemetry?.deviceModel.orEmpty().take(100)
            val brand = telemetry?.deviceBrand.orEmpty().take(60)
            val os = telemetry?.androidVersion.orEmpty().take(60)
            val appVer = telemetry?.appVersion.orEmpty().take(32)
            val network = telemetry?.networkType.orEmpty().take(40)
            val locale = telemetry?.locale.orEmpty().take(24)
            val ip = telemetry?.ipAddress.orEmpty().take(64)

            if (snapshot.exists()) {
                val prevSessions = snapshot.getLong("sessionCount") ?: 0L
                val payload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "accountType" to "GOOGLE",
                    "sessionCount" to (prevSessions + 1L).coerceIn(1L, 1_000_000L),
                    "lastActiveAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (telemetry != null) {
                    payload["deviceModel"] = model
                    payload["deviceBrand"] = brand
                    payload["androidVersion"] = os
                    payload["appVersion"] = appVer
                    payload["networkType"] = network
                    payload["locale"] = locale
                    payload["ipAddress"] = ip
                }
                docRef.update(payload).await()
            } else {
                val initialStatus = if (isVerifiedAdmin(user)) RegistrationStatus.APPROVED else RegistrationStatus.NONE
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "firstName" to "",
                        "lastName" to "",
                        "phone" to "",
                        "email" to safeEmail,
                        "accountType" to "GOOGLE",
                        "registrationStatus" to initialStatus,
                        "registrationNote" to "",
                        "deviceModel" to model,
                        "deviceBrand" to brand,
                        "androidVersion" to os,
                        "appVersion" to appVer,
                        "networkType" to network,
                        "locale" to locale,
                        "ipAddress" to ip,
                        "sessionCount" to 1L,
                        "totalPlays" to 0L,
                        "lastActiveAtMs" to System.currentTimeMillis(),
                        "currentTrackTitle" to "",
                        "blocked" to false,
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser != null) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun updatePresenceHeartbeat(currentTrackTitle: String = "") {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("users").document(uid).update(
                mapOf(
                    "lastActiveAtMs" to System.currentTimeMillis(),
                    "currentTrackTitle" to currentTrackTitle.trim().take(140),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort heartbeat; never crash UI
        }
    }

    suspend fun submitRegistration(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        telemetry: DeviceTelemetry?
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: error("Oturum açık değil.")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path

            val cleanFirst = firstName.trim().take(60)
            val cleanLast = lastName.trim().take(60)
            val cleanPhone = phone.trim().take(32)
            val cleanEmail = email.trim().take(160)
            require(cleanFirst.length >= 2) { "Lütfen adınızı girin." }
            require(cleanLast.length >= 2) { "Lütfen soyadınızı girin." }
            require(cleanPhone.length >= 7) { "Geçerli bir telefon numarası girin." }
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "Geçerli bir e-posta adresi girin." }

            val fullName = "$cleanFirst $cleanLast".trim().take(80)
            val snapshot = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "displayName" to fullName,
                "firstName" to cleanFirst,
                "lastName" to cleanLast,
                "phone" to cleanPhone,
                "email" to cleanEmail,
                "registrationStatus" to RegistrationStatus.PENDING,
                "lastActiveAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (telemetry != null) {
                payload["deviceModel"] = telemetry.deviceModel.take(100)
                payload["deviceBrand"] = telemetry.deviceBrand.take(60)
                payload["androidVersion"] = telemetry.androidVersion.take(60)
                payload["appVersion"] = telemetry.appVersion.take(32)
                payload["networkType"] = telemetry.networkType.take(40)
                payload["locale"] = telemetry.locale.take(24)
                payload["ipAddress"] = telemetry.ipAddress.take(64)
            }

            if (snapshot.exists()) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = uid
                payload["accountType"] = "GOOGLE"
                payload["registrationNote"] = ""
                payload["sessionCount"] = 1L
                payload["totalPlays"] = 0L
                payload["currentTrackTitle"] = ""
                payload["blocked"] = false
                payload["adminNote"] = ""
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logAuditEvent(
        action: String,
        details: String,
        telemetry: DeviceTelemetry? = null
    ): Result<Unit> {
        var path = "audit_logs"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum açık değil."))
            val docRef = db.collection("audit_logs").document()
            path = docRef.path
            val safeName = (user.displayName?.trim().takeUnless { it.isNullOrEmpty() }
                ?: user.email?.substringBefore("@")
                ?: "Dinleyici").take(80)
            docRef.set(
                mapOf(
                    "userId" to user.uid,
                    "displayName" to safeName,
                    "email" to (user.email ?: "").take(160),
                    "action" to action.trim().take(40),
                    "details" to details.trim().take(300),
                    "deviceModel" to telemetry?.deviceModel.orEmpty().take(100),
                    "ipAddress" to telemetry?.ipAddress.orEmpty().take(64),
                    "networkType" to telemetry?.networkType.orEmpty().take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser != null) {
                handleFirestoreError(e, OperationType.CREATE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun recordTrackPlay(trackTitle: String, telemetry: DeviceTelemetry? = null) {
        try {
            val user = auth.currentUser ?: return
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val plays = snap.getLong("totalPlays") ?: 0L
                docRef.update(
                    mapOf(
                        "totalPlays" to (plays + 1L).coerceIn(0L, 10_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAuditEvent(
                action = "PLAY_TRACK",
                details = "Dinlendi: ${trackTitle.take(120)}",
                telemetry = telemetry
            )
        } catch (_: Exception) {
            // Best-effort telemetry; never block playback
        }
    }

    suspend fun toggleFavorite(userId: String, trackId: String, isCurrentlyFavorite: Boolean): Result<Unit> {
        val path = "users/$userId/favorites/$trackId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Kullanıcı oturumu değişti." }
            require(trackId.isNotBlank()) { "Parça kimliği geçersiz." }
            val docRef = db.collection("users").document(userId)
                .collection("favorites").document(trackId)
            if (isCurrentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "trackId" to trackId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(userId: String, name: String, description: String): Result<String> {
        var path = "users/$userId/playlists"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Kullanıcı oturumu değişti." }
            val trimmedName = name.trim()
            require(trimmedName.length in 1..60) { "Liste adı 1-60 karakter olmalıdır." }
            val trimmedDesc = description.trim().take(200)
            val docRef = db.collection("users").document(userId).collection("playlists").document()
            path = docRef.path
            val payload = mapOf(
                "name" to trimmedName,
                "description" to trimmedDesc,
                "trackIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistTracks(userId: String, playlistId: String, trackIds: List<String>): Result<Unit> {
        val path = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Kullanıcı oturumu değişti." }
            require(playlistId.isNotBlank()) { "Liste kimliği geçersiz." }
            val bounded = trackIds.distinct().take(100)
            db.collection("users").document(userId)
                .collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "trackIds" to bounded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> {
        val path = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Kullanıcı oturumu değişti." }
            db.collection("users").document(userId)
                .collection("playlists").document(playlistId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN-ONLY OPERATIONS ---

    suspend fun saveTrack(track: Track): Result<String> {
        val isEdit = track.id.isNotBlank()
        var path = if (isEdit) "tracks/${track.id}" else "tracks"
        return try {
            val adminUid = requireAdminUid()
            val title = track.title.trim()
            val artist = track.artist.trim()
            val album = track.album.trim()
            val genre = track.genre.trim()
            val audioUrl = track.audioUrl.trim()
            val coverUrl = track.coverUrl.trim().ifEmpty { "preset:midnight" }
            val lyrics = track.lyrics.trim()
            val durationSec = track.durationSec.coerceIn(0L, 36000L)

            require(title.length in 1..120) { "Parça adı 1-120 karakter olmalıdır." }
            require(artist.length in 1..100) { "Sanatçı adı 1-100 karakter olmalıdır." }
            require(album.length <= 100) { "Albüm adı en fazla 100 karakter olabilir." }
            require(genre.length in 1..40) { "Tür seçilmelidir." }
            require(audioUrl.startsWith("https://") && audioUrl.length <= 1000) {
                "Ses bağlantısı https:// ile başlamalı ve en fazla 1000 karakter olmalıdır."
            }
            val validCover = coverUrl.startsWith("https://") ||
                COVER_PRESETS.any { it.key == coverUrl }
            require(validCover && coverUrl.length <= 1000) {
                "Geçerli bir kapak seçin veya https:// görsel bağlantısı girin."
            }
            require(lyrics.length <= 4000) { "Şarkı sözleri en fazla 4000 karakter olabilir." }

            if (isEdit) {
                val docRef = db.collection("tracks").document(track.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to title,
                        "artist" to artist,
                        "album" to album,
                        "genre" to genre,
                        "audioUrl" to audioUrl,
                        "coverUrl" to coverUrl,
                        "durationSec" to durationSec,
                        "lyrics" to lyrics,
                        "featured" to track.featured,
                        "published" to track.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(track.id)
            } else {
                val docRef = db.collection("tracks").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "title" to title,
                        "artist" to artist,
                        "album" to album,
                        "genre" to genre,
                        "audioUrl" to audioUrl,
                        "coverUrl" to coverUrl,
                        "durationSec" to durationSec,
                        "lyrics" to lyrics,
                        "featured" to track.featured,
                        "published" to track.published,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTrackPublished(trackId: String, published: Boolean): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireAdminUid()
            db.collection("tracks").document(trackId).update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTrackFeatured(trackId: String, featured: Boolean): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireAdminUid()
            db.collection("tracks").document(trackId).update(
                mapOf(
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrack(trackId: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireAdminUid()
            db.collection("tracks").document(trackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHeroConfig(
        headline: String,
        subtitle: String,
        featuredTrackId: String,
        active: Boolean
    ): Result<Unit> {
        val path = "catalog_config/hero"
        return try {
            val adminUid = requireAdminUid()
            val cleanHeadline = headline.trim()
            val cleanSubtitle = subtitle.trim().take(200)
            val cleanTrackId = featuredTrackId.trim().take(128)
            require(cleanHeadline.length in 1..80) { "Vitrin başlığı 1-80 karakter olmalıdır." }

            val docRef = db.collection("catalog_config").document("hero")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "headline" to cleanHeadline,
                        "subtitle" to cleanSubtitle,
                        "featuredTrackId" to cleanTrackId,
                        "active" to active,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "headline" to cleanHeadline,
                        "subtitle" to cleanSubtitle,
                        "featuredTrackId" to cleanTrackId,
                        "active" to active,
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePromoConfig(
        enabled: Boolean,
        title: String,
        message: String,
        actionLabel: String,
        actionUrl: String,
        intervalTracks: Long,
        cooldownMinutes: Long
    ): Result<Unit> {
        val path = "promo_config/default"
        return try {
            val adminUid = requireAdminUid()
            val cleanTitle = title.trim().take(80)
            val cleanMsg = message.trim().take(300)
            val cleanLabel = actionLabel.trim().take(40)
            val cleanUrl = actionUrl.trim().take(500)
            require(cleanUrl.isEmpty() || cleanUrl.startsWith("https://")) {
                "Bağlantı boş olmalı veya https:// ile başlamalıdır."
            }
            val safeInterval = intervalTracks.coerceIn(0L, 50L)
            val safeCooldown = cooldownMinutes.coerceIn(0L, 1440L)

            val docRef = db.collection("promo_config").document("default")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "enabled" to enabled,
                        "title" to cleanTitle,
                        "message" to cleanMsg,
                        "actionLabel" to cleanLabel,
                        "actionUrl" to cleanUrl,
                        "intervalTracks" to safeInterval,
                        "cooldownMinutes" to safeCooldown,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "enabled" to enabled,
                        "title" to cleanTitle,
                        "message" to cleanMsg,
                        "actionLabel" to cleanLabel,
                        "actionUrl" to cleanUrl,
                        "intervalTracks" to safeInterval,
                        "cooldownMinutes" to safeCooldown,
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Int> {
        return try {
            requireAdminUid()
            val starters = listOf(
                Track(
                    title = "Gece Frekansı",
                    artist = "Sonora Collective",
                    album = "Obsidian Sessions",
                    genre = "Elektronik",
                    audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                    coverUrl = "preset:midnight",
                    durationSec = 372L,
                    lyrics = "Gece inerken stüdyoya\nAnalog dalgalar yükselir\nHer nota sıcak bir ışık gibi\nSessizliğe ritim verir.",
                    featured = true,
                    published = true
                ),
                Track(
                    title = "Kızıl Ufuk",
                    artist = "Deniz Alkan",
                    album = "Alacakaranlık",
                    genre = "Lo-Fi",
                    audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                    coverUrl = "preset:horizon",
                    durationSec = 425L,
                    lyrics = "Dalgaların üstünde sönen güneş\nHafif bir rüzgar ve sakin akorlar\nUzaklarda parlayan tek bir ışık\nZamanı yavaşlatır.",
                    featured = true,
                    published = true
                ),
                Track(
                    title = "Pirinç & Modüler",
                    artist = "Atölye 84",
                    album = "Analog Tape Vol. 1",
                    genre = "Caz",
                    audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                    coverUrl = "preset:analog",
                    durationSec = 344L,
                    lyrics = "Kabloların ucunda sıcak bir ton\nBas çizgisi geceyi taşır\nHer dönüş yeni bir doğaçlama.",
                    featured = false,
                    published = true
                )
            )
            var count = 0
            for (item in starters) {
                val res = saveTrack(item)
                if (res.isSuccess) count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tracks")
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val path = "app_settings/default"
        return try {
            val adminUid = requireAdminUid()
            val docRef = db.collection("app_settings").document("default")
            val exists = docRef.get().await().exists()
            val payload = mutableMapOf<String, Any>(
                "maintenanceMode" to settings.maintenanceMode,
                "maintenanceMessage" to settings.maintenanceMessage.trim().take(300),
                "allowGuestMode" to settings.allowGuestMode,
                "allowDownloads" to settings.allowDownloads,
                "minAppVersion" to settings.minAppVersion.trim().take(32),
                "welcomeBanner" to settings.welcomeBanner.trim().take(200),
                "defaultThemeId" to settings.defaultThemeId.trim().take(64).ifBlank { "obsidyen_altin" },
                "forceDefaultTheme" to settings.forceDefaultTheme,
                "allowCustomThemes" to settings.allowCustomThemes,
                "allowPhotoBackgrounds" to settings.allowPhotoBackgrounds,
                "customPresetsJson" to settings.customPresetsJson.take(16000),
                "enableSleepTimer" to settings.enableSleepTimer,
                "enablePlaybackSpeed" to settings.enablePlaybackSpeed,
                "enableEqualizer" to settings.enableEqualizer,
                "enableVisualizer" to settings.enableVisualizer,
                "enableSearchFilters" to settings.enableSearchFilters,
                "enableOfflineBadges" to settings.enableOfflineBadges,
                "enableWelcomeBanner" to settings.enableWelcomeBanner,
                "enablePromoBanner" to settings.enablePromoBanner,
                "enableProfileStats" to settings.enableProfileStats,
                "enableAutoplay" to settings.enableAutoplay,
                "pluginConfigJson" to settings.pluginConfigJson.take(16000),
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun duplicateTrack(track: Track): Result<String> {
        val copy = track.copy(
            id = "",
            title = "${track.title} (Kopya)".take(120),
            published = false,
            featured = false
        )
        return saveTrack(copy)
    }

    suspend fun moderateUser(userId: String, blocked: Boolean, adminNote: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireAdminUid()
            db.collection("users").document(userId).update(
                mapOf(
                    "blocked" to blocked,
                    "adminNote" to adminNote.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewRegistration(
        userId: String,
        status: String,
        note: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireAdminUid()
            require(status in listOf(
                RegistrationStatus.PENDING,
                RegistrationStatus.REVIEWING,
                RegistrationStatus.APPROVED,
                RegistrationStatus.REJECTED
            )) { "Geçersiz başvuru durumu." }
            db.collection("users").document(userId).update(
                mapOf(
                    "registrationStatus" to status,
                    "registrationNote" to note.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(notif: AdminNotification): Result<String> {
        var path = "notifications"
        return try {
            val adminUid = requireAdminUid()
            val cleanTitle = notif.title.trim().take(120)
            val cleanBody = notif.body.trim().take(1500)
            val cleanImageUrl = notif.imageUrl.trim().take(1000)
            val cleanImageBase64 = notif.imageBase64.take(195_000)
            val cleanActionLabel = notif.actionLabel.trim().take(40)
            val cleanActionUrl = notif.actionUrl.trim().take(500)
            require(cleanTitle.isNotEmpty()) { "Bildirim başlığı boş olamaz." }
            require(cleanBody.isNotEmpty()) { "Bildirim içeriği boş olamaz." }
            require(cleanImageUrl.isEmpty() || cleanImageUrl.startsWith("https://")) {
                "Görsel URL boş olmalı veya https:// ile başlamalıdır."
            }
            require(cleanActionUrl.isEmpty() || cleanActionUrl.startsWith("https://")) {
                "Aksiyon bağlantısı boş olmalı veya https:// ile başlamalıdır."
            }
            val safeType = notif.type.takeIf { it in listOf("STANDARD", "BIG", "POPUP") } ?: "STANDARD"
            val safePriority = notif.priority.takeIf { it in listOf("NORMAL", "HIGH", "CRITICAL") } ?: "NORMAL"
            val safeAudience = notif.targetAudience.takeIf {
                it in listOf("ALL", "GOOGLE", "ACTIVE", "APPROVED", "SINGLE")
            } ?: "ALL"
            val safeTargetUid = notif.targetUserId.trim().ifBlank { "ALL" }.take(128)

            val docRef = db.collection("notifications").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "type" to safeType,
                    "priority" to safePriority,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "imageUrl" to cleanImageUrl,
                    "imageBase64" to cleanImageBase64,
                    "actionLabel" to cleanActionLabel,
                    "actionUrl" to cleanActionUrl,
                    "targetAudience" to safeAudience,
                    "targetUserId" to safeTargetUid,
                    "targetUserName" to notif.targetUserName.trim().ifBlank { "Tüm Kullanıcılar" }.take(100),
                    "autoEnhanced" to notif.autoEnhanced,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireAdminUid()
            db.collection("notifications").document(notifId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserRecord(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireAdminUid()
            db.collection("users").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkSetPublished(trackIds: List<String>, published: Boolean): Result<Int> {
        return try {
            requireAdminUid()
            var updated = 0
            for (id in trackIds.take(100)) {
                db.collection("tracks").document(id).update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                updated++
            }
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tracks")
            Result.failure(e)
        }
    }

    suspend fun clearAuditLogs(): Result<Int> {
        return try {
            requireAdminUid()
            val snap = db.collection("audit_logs").get().await()
            var count = 0
            for (doc in snap.documents) {
                doc.reference.delete().await()
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "audit_logs")
            Result.failure(e)
        }
    }
}
