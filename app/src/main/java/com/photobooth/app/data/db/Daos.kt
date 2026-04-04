package com.photobooth.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items ORDER BY createdAt DESC")
    fun getAllItems(): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaItemEntity)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE groupId = :groupId ORDER BY isRawCapture ASC, createdAt ASC")
    suspend fun getByGroupId(groupId: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE isRawCapture = 0 ORDER BY createdAt DESC")
    fun getResultItems(): Flow<List<MediaItemEntity>>
}

@Dao
interface PhotoTemplateDao {
    @Query("SELECT * FROM photo_templates ORDER BY rowid DESC")
    fun getAllTemplates(): Flow<List<PhotoTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: PhotoTemplateEntity)

    @Query("SELECT * FROM photo_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoTemplateEntity?

    @Query("DELETE FROM photo_templates WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface BoothSessionDao {
    @Query("SELECT * FROM booth_sessions ORDER BY rowid DESC")
    fun getAllSessions(): Flow<List<BoothSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: BoothSessionEntity)

    @Query("SELECT * FROM booth_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BoothSessionEntity?

    @Query("DELETE FROM booth_sessions WHERE id = :id")
    suspend fun delete(id: String)
}
