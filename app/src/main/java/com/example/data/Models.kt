package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = "listener",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reciter(
    @DocumentId val id: String = "",
    val name: String = "",
    val arabicName: String = "",
    val country: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val serverBaseUrl: String = "",
    val availableSurahs: List<Long> = emptyList(),
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManualSurah(
    @DocumentId val id: String = "",
    val reciterId: String = "",
    val surahNumber: Long = 1L,
    val title: String = "",
    val audioUrl: String = "",
    val durationLabel: String? = null,
    val published: Boolean = true,
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryEpisode(
    @DocumentId val id: String = "",
    val title: String = "",
    val speaker: String = "",
    val category: String = "Prophet Stories",
    val mediaType: String = "AUDIO", // AUDIO or VIDEO
    val mediaUrl: String = "",
    val coverUrl: String? = null,
    val description: String = "",
    val durationLabel: String? = null,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackgroundVideo(
    @DocumentId val id: String = "",
    val title: String = "",
    val videoUrl: String = "",
    val presetKey: String? = null,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Broadcast(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserFavorite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val favType: String = "reciter", // reciter or surah
    val targetId: String = "",
    val reciterId: String? = null,
    val surahNumber: Long? = null,
    val title: String = "",
    val subtitle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUploadLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val targetName: String = "",
    val adminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomAmbientSound(
    @DocumentId val id: String = "",
    val title: String = "",
    val audioUrl: String = "",
    val fileExtension: String? = null,
    val iconName: String? = null,
    val published: Boolean = true,
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppCustomizationSettings(
    @DocumentId val id: String = "global",
    val contactEmail: String = "support@sakinah.app",
    val whatsapp: String = "",
    val telegram: String = "",
    val websiteUrl: String = "",
    val socialLink: String = "",
    val aboutText: String = "Sakinah — Quran recitation, ambient soundscapes, and Prophet stories.",
    val defaultThemeId: String = "obsidian",
    val defaultLanguageCode: String = "en",
    val customAppTitle: String = "Sakinah",
    val customAppSubtitle: String = "Quran, Ambient Focus & Reflections",
    val autoPlayBackgroundVideo: Boolean = true,
    val showStoriesSection: Boolean = true,
    val showAmbientMixerOnHome: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DownloadedSurahRecord(
    val trackId: String,
    val reciterId: String,
    val reciterName: String,
    val reciterArabicName: String,
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val customTitle: String? = null,
    val localFilePath: String,
    val fileSizeBytes: Long = 0L,
    val downloadedAtMillis: Long = 0L
)

enum class SakinahThemeMode(val id: String, val label: String, val subtitle: String) {
    MIDNIGHT_OBSIDIAN("obsidian", "Midnight Sanctuary", "Obsidian depth with teal & gold accents"),
    MACOS_SMOKED_GLASS("smoked_glass", "macOS Smoked Glass", "Frosted translucent black, white & smoky dark"),
    CLASSIC_DARK("dark", "Obsidian Dark", "Minimal high-contrast slate dark mode"),
    DAYLIGHT("light", "Daylight", "Clean bright alabaster reading mode");

    companion object {
        fun fromId(id: String?): SakinahThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MIDNIGHT_OBSIDIAN
    }
}

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
    ENGLISH("en", "English", "English"),
    BENGALI("bn", "Bengali", "বাংলা"),
    ARABIC("ar", "Arabic", "العربية");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

// Domain / UI models
data class SurahInfo(
    val number: Int,
    val englishName: String,
    val arabicName: String,
    val meaning: String,
    val ayahCount: Int,
    val revelationType: String
)

data class PlayableSurahTrack(
    val trackId: String,
    val reciterId: String,
    val reciterName: String,
    val reciterArabicName: String,
    val surahInfo: SurahInfo,
    val audioUrl: String,
    val isManualUpload: Boolean = false,
    val customTitle: String? = null,
    val durationLabel: String? = null
)

enum class AmbientChannel(val label: String, val shortLabel: String, val subtitle: String) {
    RAIN("Gentle Rain", "Rain", "Soft rainfall ambiance"),
    OCEAN("Ocean Waves", "Ocean", "Slow rolling coastal surf"),
    WIND("Soft Night Wind", "Wind", "Tranquil desert breeze"),
    STREAM("Flowing Stream", "Stream", "Babbling sanctuary brook")
}

data class AmbientChannelState(
    val channel: AmbientChannel,
    val enabled: Boolean = false,
    val volume: Float = 0.45f
)

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_10("10 min", 10),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    MIN_60("60 min", 60),
    END_OF_SURAH("End of Current Surah", null)
}

data class SleepTimerUiState(
    val selectedOption: SleepTimerOption = SleepTimerOption.OFF,
    val remainingMs: Long = 0L
) {
    val isActive: Boolean
        get() = selectedOption != SleepTimerOption.OFF
}

sealed interface PlaybackSource {
    data class QuranTrack(val track: PlayableSurahTrack) : PlaybackSource
    data class AudioStory(val episode: StoryEpisode) : PlaybackSource
}

data class PlayerUiState(
    val currentSource: PlaybackSource? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val queue: List<PlayableSurahTrack> = emptyList(),
    val queueIndex: Int = -1
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
