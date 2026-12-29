package com.dartotsu.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dartotsu.app.data.model.Media
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "media_entries")
data class MediaEntryEntity(
    @PrimaryKey val id: String,
    val isAnime: Boolean,
    val titleEnglish: String?,
    val titleRomaji: String?,
    val titleNative: String?,
    val titlePreferred: String?,
    val coverUrl: String?,
    val bannerUrl: String?,
    val format: String?,
    val status: String?,
    val meanScore: Int?,
    val totalUnits: Int?,
    val genresCsv: String,
    val userStatus: String,
    val userProgress: Int,
    val userScore: Int,
    val userRepeat: Int,
    val userNotes: String?,
    val userPrivate: Boolean,
    val isFavourite: Boolean,
    val siteUrl: String?,
    val updatedAt: Long,
) {
    fun toMedia(): Media = Media(
        id = id,
        isAnime = isAnime,
        titleEnglish = titleEnglish,
        titleRomaji = titleRomaji,
        titleNative = titleNative,
        titlePreferred = titlePreferred,
        coverUrl = coverUrl,
        bannerUrl = bannerUrl,
        format = format,
        status = status,
        meanScore = meanScore,
        episodes = if (isAnime) totalUnits else null,
        chapters = if (!isAnime) totalUnits else null,
        genres = if (genresCsv.isBlank()) emptyList() else genresCsv.split("|"),
        siteUrl = siteUrl,
        isFavourite = isFavourite,
        userStatus = userStatus,
        userProgress = userProgress,
        userScore = userScore,
        userRepeat = userRepeat,
        userNotes = userNotes,
        userPrivate = userPrivate,
        userUpdatedAt = updatedAt,
    )

    companion object {
        fun fromMedia(
            media: Media,
            status: String,
            progress: Int,
            score: Int,
            repeat: Int = media.userRepeat,
            notes: String? = media.userNotes,
            isPrivate: Boolean = media.userPrivate,
            isFavourite: Boolean = media.isFavourite,
            updatedAt: Long = System.currentTimeMillis(),
        ): MediaEntryEntity = MediaEntryEntity(
            id = media.id,
            isAnime = media.isAnime,
            titleEnglish = media.titleEnglish,
            titleRomaji = media.titleRomaji,
            titleNative = media.titleNative,
            titlePreferred = media.titlePreferred,
            coverUrl = media.coverUrl,
            bannerUrl = media.bannerUrl,
            format = media.format,
            status = media.status,
            meanScore = media.meanScore,
            totalUnits = media.totalUnits,
            genresCsv = media.genres.joinToString("|"),
            userStatus = status,
            userProgress = progress.coerceAtLeast(0),
            userScore = score.coerceIn(0, 100),
            userRepeat = repeat.coerceAtLeast(0),
            userNotes = notes,
            userPrivate = isPrivate,
            isFavourite = isFavourite,
            siteUrl = media.siteUrl,
            updatedAt = updatedAt,
        )
    }
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val term: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Dao
interface MediaEntryDao {
    @Query("SELECT * FROM media_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MediaEntryEntity>>

    @Query("SELECT * FROM media_entries WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<MediaEntryEntity?>

    @Query("SELECT * FROM media_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaEntryEntity?

    @Query("SELECT * FROM media_entries ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MediaEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MediaEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MediaEntryEntity>)

    @Query("DELETE FROM media_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM media_entries")
    suspend fun deleteAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 20")
    fun observeHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE term = :term")
    suspend fun delete(term: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}

@Database(
    entities = [MediaEntryEntity::class, SearchHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DartotsuDatabase : RoomDatabase() {
    abstract fun mediaEntryDao(): MediaEntryDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var instance: DartotsuDatabase? = null

        fun getInstance(context: Context): DartotsuDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DartotsuDatabase::class.java,
                    "dartotsu_local.db",
                ).build().also { instance = it }
            }
    }
}
