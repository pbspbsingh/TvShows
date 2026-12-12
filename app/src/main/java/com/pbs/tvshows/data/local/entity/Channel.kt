package com.pbs.tvshows.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey val slug: String,
    val name: String,
    val logoUrl: String?,
)