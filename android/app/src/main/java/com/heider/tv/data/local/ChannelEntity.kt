package com.heider.tv.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val streamUrl: String,
    val name: String,
    val logoUrl: String = "",
    val country: String = "Otros países",
    val category: String = "Entretenimiento",
    val epgId: String = "",
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val isOnline: Boolean = true
)
