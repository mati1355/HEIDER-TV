package com.heider.tv.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("SELECT * FROM channels ORDER BY name ASC")
    fun getAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE country = :country ORDER BY name ASC")
    fun getByCountry(country: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE category = :category ORDER BY name ASC")
    fun getByCategory(category: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY name ASC")
    fun search(query: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavorites(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT 50")
    fun getHistory(): Flow<List<ChannelEntity>>

    @Query("UPDATE channels SET isFavorite = :fav WHERE streamUrl = :url")
    suspend fun setFavorite(url: String, fav: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :timestamp WHERE streamUrl = :url")
    suspend fun markWatched(url: String, timestamp: Long)
}
