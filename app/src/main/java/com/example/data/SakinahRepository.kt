package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.config.FirebaseConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

import kotlinx.coroutines.flow.combine

private val Context.sakinahDataStore by preferencesDataStore(name = "sakinah_preferences")

class SakinahRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        db = FirebaseConfig.getFirestoreInstance(context),
        appContext = context.applicationContext
    )

    private object PrefKeys {
        val SEEN_BROADCASTS = stringSetPreferencesKey("seen_broadcast_ids")
        val SELECTED_BG_ID = stringPreferencesKey("selected_bg_id")
        val USER_THEME_ID = stringPreferencesKey("user_theme_id")
        val USER_LANGUAGE_CODE = stringPreferencesKey("user_language_code")
        val LOCAL_APP_CONFIG_JSON = stringPreferencesKey("local_app_config_json")
        val LOCAL_AMBIENT_SOUNDS_JSON = stringPreferencesKey("local_ambient_sounds_json")
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun isPrimaryAdminEmail(email: String?): Boolean =
        email?.equals(FirebaseConfig.ADMIN_EMAIL, ignoreCase = true) == true

    suspend fun ensureUserProfileAndCheckAdmin(user: FirebaseUser): Boolean {
        val uid = user.uid
        val isEmailAdmin = isPrimaryAdminEmail(user.email) && user.isEmailVerified
        var isDocAdmin = false

        try {
            val adminSnap = db.collection("admins").document(uid).get().await()
            isDocAdmin = adminSnap.exists()
        } catch (_: Exception) {
        }

        val isAdmin = isEmailAdmin || isDocAdmin
        val userRef = db.collection("users").document(uid)
        try {
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Listener"),
                    "email" to user.email,
                    "role" to if (isAdmin) "admin" else "listener",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        }
        return isAdmin
    }

    suspend fun seedCatalogIfEmptyAsAdmin() {
        try {
            val existingReciters = db.collection("reciters").limit(1).get().await()
            if (existingReciters.isEmpty) {
                DefaultReciters.seededReciters.forEach { reciter ->
                    val payload = mapOf(
                        "name" to reciter.name,
                        "arabicName" to reciter.arabicName,
                        "country" to reciter.country,
                        "bio" to reciter.bio,
                        "photoUrl" to reciter.photoUrl,
                        "serverBaseUrl" to reciter.serverBaseUrl,
                        "availableSurahs" to reciter.availableSurahs,
                        "orderIndex" to reciter.orderIndex,
                        "published" to reciter.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    db.collection("reciters").document(reciter.id).set(payload).await()
                }
            }

            val existingStories = db.collection("stories").limit(1).get().await()
            if (existingStories.isEmpty) {
                DefaultReciters.seededStories.forEach { story ->
                    val payload = mapOf(
                        "title" to story.title,
                        "speaker" to story.speaker,
                        "category" to story.category,
                        "mediaType" to story.mediaType,
                        "mediaUrl" to story.mediaUrl,
                        "coverUrl" to story.coverUrl,
                        "description" to story.description,
                        "durationLabel" to story.durationLabel,
                        "published" to story.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    db.collection("stories").document(story.id).set(payload).await()
                }
            }

            val existingBg = db.collection("background_videos").limit(1).get().await()
            if (existingBg.isEmpty) {
                DefaultReciters.seededBackgroundVideos.forEach { video ->
                    val payload = mapOf(
                        "title" to video.title,
                        "videoUrl" to video.videoUrl,
                        "presetKey" to video.presetKey,
                        "published" to video.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    db.collection("background_videos").document(video.id).set(payload).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedCatalog")
        }
    }

    // --- Real-time Observers ---

    fun observeReciters(isAdmin: Boolean): Flow<List<Reciter>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("reciters")
        } else {
            db.collection("reciters").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    val list = snap.toObjects(Reciter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                    if (list.isEmpty() && !isAdmin) DefaultReciters.seededReciters else list
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "reciters")
                    }
                    emit(DefaultReciters.seededReciters)
                }
        )
    }

    fun observeManualSurahs(isAdmin: Boolean): Flow<List<ManualSurah>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("manual_surahs")
        } else {
            db.collection("manual_surahs").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ManualSurah::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.surahNumber }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "manual_surahs")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeStories(isAdmin: Boolean): Flow<List<StoryEpisode>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("stories")
        } else {
            db.collection("stories").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    val list = snap.toObjects(StoryEpisode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty() && !isAdmin) DefaultReciters.seededStories else list
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "stories")
                    }
                    emit(DefaultReciters.seededStories)
                }
        )
    }

    fun observeBackgroundVideos(isAdmin: Boolean): Flow<List<BackgroundVideo>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("background_videos")
        } else {
            db.collection("background_videos").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    val list = snap.toObjects(BackgroundVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) DefaultReciters.seededBackgroundVideos else list
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "background_videos")
                    }
                    emit(DefaultReciters.seededBackgroundVideos)
                }
        )
    }

    fun observeBroadcasts(isAdmin: Boolean): Flow<List<Broadcast>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("broadcasts")
        } else {
            db.collection("broadcasts").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Broadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "broadcasts")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeFavorites(): Flow<List<UserFavorite>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserFavorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/favorites")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeSeenBroadcastIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val localIds = appContext.sakinahDataStore.data.map { prefs ->
            prefs[PrefKeys.SEEN_BROADCASTS] ?: emptySet()
        }.first()
        emit(localIds)

        emitAll(
            db.collection("users").document(uid).collection("seen_broadcasts")
                .snapshots()
                .map { snap ->
                    val remote = snap.documents.map { it.id }.toSet()
                    val combined = remote + localIds
                    combined
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/seen_broadcasts")
                    }
                    emit(localIds)
                }
        )
    }

    fun observeUploadLogs(isAdmin: Boolean): Flow<List<AdminUploadLog>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("admin_upload_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminUploadLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "admin_upload_logs")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeCustomAmbientSounds(isAdmin: Boolean): Flow<List<CustomAmbientSound>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("ambient_sounds")
        } else {
            db.collection("ambient_sounds").whereEqualTo("published", true)
        }
        val remoteFlow = query.snapshots()
            .map { snap ->
                snap.toObjects(CustomAmbientSound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "ambient_sounds")
                }
                emit(emptyList())
            }
        val localFlow = appContext.sakinahDataStore.data.map { prefs ->
            decodeLocalAmbientSounds(prefs[PrefKeys.LOCAL_AMBIENT_SOUNDS_JSON])
        }
        emitAll(
            combine(remoteFlow, localFlow) { remote, local ->
                if (remote.isEmpty() && local.isEmpty()) emptyList()
                else {
                    val byId = LinkedHashMap<String, CustomAmbientSound>()
                    remote.forEach { byId[it.id] = it }
                    local.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
                    byId.values.filter { isAdmin || it.published }
                }
            }
        )
    }

    fun observeAppCustomization(): Flow<AppCustomizationSettings> = flow {
        val uid = requireUserId()
        val remoteFlow = db.collection("app_config").document("global")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppCustomizationSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "app_config/global")
                }
                emit(null)
            }
        val localFlow = appContext.sakinahDataStore.data.map { prefs ->
            decodeAppConfig(prefs[PrefKeys.LOCAL_APP_CONFIG_JSON])
        }
        emitAll(
            combine(remoteFlow, localFlow) { remote, local ->
                remote ?: local ?: AppCustomizationSettings()
            }
        )
    }

    fun observeSelectedBackgroundId(): Flow<String> =
        appContext.sakinahDataStore.data.map { prefs ->
            prefs[PrefKeys.SELECTED_BG_ID] ?: "bg_preset_sanctuary"
        }

    suspend fun setSelectedBackgroundId(id: String) {
        appContext.sakinahDataStore.edit { prefs ->
            prefs[PrefKeys.SELECTED_BG_ID] = id
        }
    }

    fun observeUserThemeId(): Flow<String?> =
        appContext.sakinahDataStore.data.map { prefs ->
            prefs[PrefKeys.USER_THEME_ID]
        }

    suspend fun setUserThemeId(themeId: String) {
        appContext.sakinahDataStore.edit { prefs ->
            prefs[PrefKeys.USER_THEME_ID] = themeId
        }
    }

    fun observeUserLanguageCode(): Flow<String?> =
        appContext.sakinahDataStore.data.map { prefs ->
            prefs[PrefKeys.USER_LANGUAGE_CODE]
        }

    suspend fun setUserLanguageCode(languageCode: String) {
        appContext.sakinahDataStore.edit { prefs ->
            prefs[PrefKeys.USER_LANGUAGE_CODE] = languageCode
        }
    }

    // --- User Mutations ---

    suspend fun toggleFavoriteReciter(reciter: Reciter, currentlyFavorite: Boolean): Result<Unit> {
        val favId = "rec_${reciter.id}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/favorites/$favId"
        return try {
            val docRef = db.collection("users").document(uid).collection("favorites").document(favId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "favType" to "reciter",
                    "targetId" to reciter.id,
                    "reciterId" to reciter.id,
                    "surahNumber" to 0L,
                    "title" to reciter.name,
                    "subtitle" to "${reciter.arabicName} • ${reciter.country}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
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

    suspend fun toggleFavoriteSurah(track: PlayableSurahTrack, currentlyFavorite: Boolean): Result<Unit> {
        val favId = "sur_${track.reciterId}_${track.surahInfo.number}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/favorites/$favId"
        return try {
            val docRef = db.collection("users").document(uid).collection("favorites").document(favId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "favType" to "surah",
                    "targetId" to track.trackId,
                    "reciterId" to track.reciterId,
                    "surahNumber" to track.surahInfo.number.toLong(),
                    "title" to (track.customTitle ?: track.surahInfo.englishName),
                    "subtitle" to "${track.reciterName} • ${track.surahInfo.arabicName}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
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

    suspend fun markBroadcastSeen(broadcastId: String): Result<Unit> {
        appContext.sakinahDataStore.edit { prefs ->
            val current = prefs[PrefKeys.SEEN_BROADCASTS] ?: emptySet()
            prefs[PrefKeys.SEEN_BROADCASTS] = current + broadcastId
        }
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeId = broadcastId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$uid/seen_broadcasts/$safeId"
        return try {
            db.collection("users").document(uid).collection("seen_broadcasts").document(safeId)
                .set(
                    mapOf(
                        "broadcastId" to safeId,
                        "seenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Mutations ---

    suspend fun upsertReciter(reciter: Reciter): Result<Unit> {
        val docId = reciter.id.ifBlank { "rec_${System.currentTimeMillis()}" }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "reciters/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("reciters").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "name" to reciter.name.trim().take(120),
                    "arabicName" to reciter.arabicName.trim().take(120),
                    "country" to reciter.country.trim().take(80),
                    "bio" to reciter.bio.trim().take(1000),
                    "serverBaseUrl" to reciter.serverBaseUrl.trim().take(500),
                    "availableSurahs" to reciter.availableSurahs.distinct().sorted().take(114),
                    "orderIndex" to reciter.orderIndex,
                    "published" to reciter.published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                reciter.photoUrl?.takeIf { it.isNotBlank() }?.let { updates["photoUrl"] = it.take(2000) }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "name" to reciter.name.trim().take(120),
                    "arabicName" to reciter.arabicName.trim().take(120),
                    "country" to reciter.country.trim().take(80),
                    "bio" to reciter.bio.trim().take(1000),
                    "photoUrl" to reciter.photoUrl?.takeIf { it.isNotBlank() }?.take(2000),
                    "serverBaseUrl" to reciter.serverBaseUrl.trim().take(500),
                    "availableSurahs" to reciter.availableSurahs.distinct().sorted().take(114),
                    "orderIndex" to reciter.orderIndex,
                    "published" to reciter.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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

    suspend fun swapReciterOrder(first: Reciter, second: Reciter): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val ref1 = db.collection("reciters").document(first.id)
            val ref2 = db.collection("reciters").document(second.id)
            batch.update(ref1, mapOf("orderIndex" to second.orderIndex, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(ref2, mapOf("orderIndex" to first.orderIndex, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reciters/reorder")
            Result.failure(e)
        }
    }

    suspend fun publishManualSurah(
        reciter: Reciter,
        surahNumber: Int,
        title: String,
        audioUrl: String,
        durationLabel: String?
    ): Result<Unit> {
        val docId = "man_${reciter.id}_${surahNumber}_${System.currentTimeMillis()}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "manual_surahs/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "reciterId" to reciter.id,
                "surahNumber" to surahNumber.toLong(),
                "title" to title.trim().take(120),
                "audioUrl" to audioUrl.trim().take(2000),
                "durationLabel" to durationLabel?.takeIf { it.isNotBlank() }?.take(40),
                "published" to true,
                "uploadedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("manual_surahs").document(docId).set(payload).await()

            val logId = "log_${System.currentTimeMillis()}"
            db.collection("admin_upload_logs").document(logId).set(
                mapOf(
                    "action" to "MANUAL_SURAH_PUBLISHED",
                    "targetName" to "${reciter.name} • Surah $surahNumber ($title)".take(160),
                    "adminUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoryEpisode(episode: StoryEpisode): Result<Unit> {
        val docId = episode.id.ifBlank { "story_${System.currentTimeMillis()}" }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "stories/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("stories").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "title" to episode.title.trim().take(140),
                    "speaker" to episode.speaker.trim().take(100),
                    "category" to episode.category.trim().take(60),
                    "mediaType" to episode.mediaType,
                    "mediaUrl" to episode.mediaUrl.trim().take(2000),
                    "description" to episode.description.trim().take(2000),
                    "published" to episode.published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                episode.coverUrl?.takeIf { it.isNotBlank() }?.let { updates["coverUrl"] = it.take(2000) }
                episode.durationLabel?.takeIf { it.isNotBlank() }?.let { updates["durationLabel"] = it.take(40) }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "title" to episode.title.trim().take(140),
                    "speaker" to episode.speaker.trim().take(100),
                    "category" to episode.category.trim().take(60),
                    "mediaType" to episode.mediaType,
                    "mediaUrl" to episode.mediaUrl.trim().take(2000),
                    "coverUrl" to episode.coverUrl?.takeIf { it.isNotBlank() }?.take(2000),
                    "description" to episode.description.trim().take(2000),
                    "durationLabel" to episode.durationLabel?.takeIf { it.isNotBlank() }?.take(40),
                    "published" to episode.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }

            if (episode.published) {
                db.collection("admin_upload_logs").document("log_${System.currentTimeMillis()}").set(
                    mapOf(
                        "action" to "STORY_${episode.mediaType}_PUBLISHED",
                        "targetName" to episode.title.take(160),
                        "adminUid" to uid,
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

    suspend fun deleteStoryEpisode(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBackgroundVideo(title: String, videoUrl: String, presetKey: String? = null): Result<Unit> {
        val docId = "bg_${System.currentTimeMillis()}"
        val path = "background_videos/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "title" to title.trim().take(100),
                "videoUrl" to videoUrl.trim().take(2000),
                "presetKey" to presetKey?.takeIf { it.isNotBlank() }?.take(60),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("background_videos").document(docId).set(payload).await()
            db.collection("admin_upload_logs").document("log_${System.currentTimeMillis()}").set(
                mapOf(
                    "action" to "BACKGROUND_VIDEO_ADDED",
                    "targetName" to title.take(160),
                    "adminUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomAmbientSound(
        soundId: String = "",
        title: String,
        audioUrl: String,
        fileExtension: String? = null,
        iconName: String? = null
    ): Result<Unit> {
        val isUpdate = soundId.isNotBlank()
        val docId = (if (isUpdate) soundId else "amb_${System.currentTimeMillis()}")
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "ambient_sounds/$docId"
        val cleanTitle = title.trim().take(100)
        val cleanUrl = audioUrl.trim().take(2000)
        val cleanExt = fileExtension?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.take(20)
        val cleanIcon = iconName?.trim()?.takeIf { it.isNotBlank() }?.take(60) ?: "Volume2"
        val uid = auth.currentUser?.uid ?: "local_admin"

        // Always save to local DataStore fallback immediately
        saveLocalAmbientSoundFallback(
            CustomAmbientSound(
                id = docId,
                title = cleanTitle,
                audioUrl = cleanUrl,
                fileExtension = cleanExt,
                iconName = cleanIcon,
                published = true,
                uploadedBy = uid
            )
        )

        return try {
            val authUid = requireUserId()
            val docRef = db.collection("ambient_sounds").document(docId)
            val snap = if (isUpdate) docRef.get().await() else null
            if (snap != null && snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "audioUrl" to cleanUrl,
                    "iconName" to cleanIcon,
                    "published" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanExt != null) updates["fileExtension"] = cleanExt
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "title" to cleanTitle,
                    "audioUrl" to cleanUrl,
                    "fileExtension" to cleanExt,
                    "iconName" to cleanIcon,
                    "published" to true,
                    "uploadedBy" to authUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            db.collection("admin_upload_logs").document("log_${System.currentTimeMillis()}").set(
                mapOf(
                    "action" to if (isUpdate) "CUSTOM_AMBIENT_UPDATED" else "CUSTOM_AMBIENT_PUBLISHED",
                    "targetName" to cleanTitle.take(160),
                    "adminUid" to authUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            // Fallback already saved locally so UI updates smoothly even offline
            Result.success(Unit)
        }
    }

    suspend fun deleteCustomAmbientSound(soundId: String): Result<Unit> {
        val path = "ambient_sounds/$soundId"
        removeLocalAmbientSoundFallback(soundId)
        return try {
            requireUserId()
            db.collection("ambient_sounds").document(soundId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.success(Unit)
        }
    }

    suspend fun saveAppCustomization(settings: AppCustomizationSettings): Result<Unit> {
        val clean = settings.copy(
            id = "global",
            contactEmail = settings.contactEmail.trim().take(200),
            whatsapp = settings.whatsapp.trim().take(120),
            telegram = settings.telegram.trim().take(120),
            websiteUrl = settings.websiteUrl.trim().take(500),
            socialLink = settings.socialLink.trim().take(500),
            aboutText = settings.aboutText.trim().take(1000),
            defaultThemeId = settings.defaultThemeId.trim().ifBlank { "obsidian" }.take(40),
            defaultLanguageCode = settings.defaultLanguageCode.trim().ifBlank { "en" }.take(16),
            customAppTitle = settings.customAppTitle.trim().ifBlank { FirebaseConfig.APP_NAME }.take(60),
            customAppSubtitle = settings.customAppSubtitle.trim().take(120)
        )
        saveAppConfigLocal(clean)

        val path = "app_config/global"
        return try {
            requireUserId()
            val payload = mapOf(
                "contactEmail" to clean.contactEmail,
                "whatsapp" to clean.whatsapp,
                "telegram" to clean.telegram,
                "websiteUrl" to clean.websiteUrl,
                "socialLink" to clean.socialLink,
                "aboutText" to clean.aboutText,
                "defaultThemeId" to clean.defaultThemeId,
                "defaultLanguageCode" to clean.defaultLanguageCode,
                "customAppTitle" to clean.customAppTitle,
                "customAppSubtitle" to clean.customAppSubtitle,
                "autoPlayBackgroundVideo" to clean.autoPlayBackgroundVideo,
                "showStoriesSection" to clean.showStoriesSection,
                "showAmbientMixerOnHome" to clean.showAmbientMixerOnHome,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            // Already persisted locally in DataStore fallback
            Result.success(Unit)
        }
    }

    suspend fun publishBroadcast(title: String, message: String): Result<Unit> {
        val docId = "bcast_${System.currentTimeMillis()}"
        val path = "broadcasts/$docId"
        return try {
            requireUserId()
            val payload = mapOf(
                "title" to title.trim().take(120),
                "message" to message.trim().take(600),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("broadcasts").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun buildBackupJson(
        reciters: List<Reciter>,
        manualSurahs: List<ManualSurah>,
        stories: List<StoryEpisode>,
        backgroundVideos: List<BackgroundVideo>,
        broadcasts: List<Broadcast>,
        customAmbientSounds: List<CustomAmbientSound> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("appName", FirebaseConfig.APP_NAME)
        root.put("version", FirebaseConfig.APP_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        root.put("reciters", JSONArray().apply {
            reciters.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("arabicName", r.arabicName)
                    put("country", r.country)
                    put("bio", r.bio)
                    put("photoUrl", r.photoUrl ?: "")
                    put("serverBaseUrl", r.serverBaseUrl)
                    put("availableSurahs", JSONArray(r.availableSurahs))
                    put("orderIndex", r.orderIndex)
                    put("published", r.published)
                })
            }
        })

        root.put("manualSurahs", JSONArray().apply {
            manualSurahs.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("reciterId", m.reciterId)
                    put("surahNumber", m.surahNumber)
                    put("title", m.title)
                    put("audioUrl", m.audioUrl)
                    put("durationLabel", m.durationLabel ?: "")
                    put("published", m.published)
                })
            }
        })

        root.put("stories", JSONArray().apply {
            stories.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("speaker", s.speaker)
                    put("category", s.category)
                    put("mediaType", s.mediaType)
                    put("mediaUrl", s.mediaUrl)
                    put("coverUrl", s.coverUrl ?: "")
                    put("description", s.description)
                    put("published", s.published)
                })
            }
        })

        root.put("backgroundVideos", JSONArray().apply {
            backgroundVideos.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("title", v.title)
                    put("videoUrl", v.videoUrl)
                    put("presetKey", v.presetKey ?: "")
                    put("published", v.published)
                })
            }
        })

        root.put("broadcasts", JSONArray().apply {
            broadcasts.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("message", b.message)
                    put("published", b.published)
                })
            }
        })

        root.put("customAmbientSounds", JSONArray().apply {
            customAmbientSounds.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("audioUrl", s.audioUrl)
                    put("fileExtension", s.fileExtension ?: "")
                    put("iconName", s.iconName ?: "Volume2")
                    put("published", s.published)
                })
            }
        })

        return root.toString(2)
    }

    private suspend fun saveLocalAmbientSoundFallback(sound: CustomAmbientSound) {
        try {
            appContext.sakinahDataStore.edit { prefs ->
                val current = decodeLocalAmbientSounds(prefs[PrefKeys.LOCAL_AMBIENT_SOUNDS_JSON]).toMutableList()
                val idx = current.indexOfFirst { it.id == sound.id }
                if (idx >= 0) current[idx] = sound else current.add(0, sound)
                prefs[PrefKeys.LOCAL_AMBIENT_SOUNDS_JSON] = encodeLocalAmbientSounds(current)
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun removeLocalAmbientSoundFallback(soundId: String) {
        try {
            appContext.sakinahDataStore.edit { prefs ->
                val current = decodeLocalAmbientSounds(prefs[PrefKeys.LOCAL_AMBIENT_SOUNDS_JSON])
                    .filterNot { it.id == soundId }
                prefs[PrefKeys.LOCAL_AMBIENT_SOUNDS_JSON] = encodeLocalAmbientSounds(current)
            }
        } catch (_: Exception) {
        }
    }

    private fun decodeLocalAmbientSounds(raw: String?): List<CustomAmbientSound> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomAmbientSound(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            audioUrl = o.optString("audioUrl"),
                            fileExtension = o.optString("fileExtension").takeIf { it.isNotBlank() },
                            iconName = o.optString("iconName").takeIf { it.isNotBlank() } ?: "Volume2",
                            published = o.optBoolean("published", true),
                            uploadedBy = o.optString("uploadedBy")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeLocalAmbientSounds(list: List<CustomAmbientSound>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("audioUrl", s.audioUrl)
                put("fileExtension", s.fileExtension ?: "")
                put("iconName", s.iconName ?: "Volume2")
                put("published", s.published)
                put("uploadedBy", s.uploadedBy)
            })
        }
        return arr.toString()
    }

    private suspend fun saveAppConfigLocal(settings: AppCustomizationSettings) {
        try {
            val obj = JSONObject().apply {
                put("contactEmail", settings.contactEmail)
                put("whatsapp", settings.whatsapp)
                put("telegram", settings.telegram)
                put("websiteUrl", settings.websiteUrl)
                put("socialLink", settings.socialLink)
                put("aboutText", settings.aboutText)
                put("defaultThemeId", settings.defaultThemeId)
                put("defaultLanguageCode", settings.defaultLanguageCode)
                put("customAppTitle", settings.customAppTitle)
                put("customAppSubtitle", settings.customAppSubtitle)
                put("autoPlayBackgroundVideo", settings.autoPlayBackgroundVideo)
                put("showStoriesSection", settings.showStoriesSection)
                put("showAmbientMixerOnHome", settings.showAmbientMixerOnHome)
            }
            appContext.sakinahDataStore.edit { prefs ->
                prefs[PrefKeys.LOCAL_APP_CONFIG_JSON] = obj.toString()
            }
        } catch (_: Exception) {
        }
    }

    private fun decodeAppConfig(raw: String?): AppCustomizationSettings? {
        if (raw.isNullOrBlank()) return null
        return try {
            val o = JSONObject(raw)
            AppCustomizationSettings(
                contactEmail = o.optString("contactEmail", "support@sakinah.app"),
                whatsapp = o.optString("whatsapp", ""),
                telegram = o.optString("telegram", ""),
                websiteUrl = o.optString("websiteUrl", ""),
                socialLink = o.optString("socialLink", ""),
                aboutText = o.optString("aboutText", "Sakinah — Quran recitation, ambient soundscapes, and Prophet stories."),
                defaultThemeId = o.optString("defaultThemeId", "obsidian"),
                defaultLanguageCode = o.optString("defaultLanguageCode", "en"),
                customAppTitle = o.optString("customAppTitle", FirebaseConfig.APP_NAME),
                customAppSubtitle = o.optString("customAppSubtitle", FirebaseConfig.APP_SUBTITLE),
                autoPlayBackgroundVideo = o.optBoolean("autoPlayBackgroundVideo", true),
                showStoriesSection = o.optBoolean("showStoriesSection", true),
                showAmbientMixerOnHome = o.optBoolean("showAmbientMixerOnHome", true)
            )
        } catch (_: Exception) {
            null
        }
    }
}
