package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickVideoDao {
    @Query("SELECT * FROM stick_videos ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<StickVideoEntity>>

    @Query("SELECT * FROM stick_videos WHERE isFavorite = 1 ORDER BY createdAtMillis DESC")
    fun observeFavorites(): Flow<List<StickVideoEntity>>

    @Query("SELECT * FROM stick_videos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StickVideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: StickVideoEntity): Long

    @Update
    suspend fun update(entity: StickVideoEntity)

    @Query("UPDATE stick_videos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE stick_videos SET exportedUri = :uri WHERE id = :id")
    suspend fun setExportedUri(id: Long, uri: String)

    @Query("DELETE FROM stick_videos WHERE id = :id")
    suspend fun deleteById(id: Long)
}
