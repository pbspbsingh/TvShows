package com.pbs.tvshows.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shows",
    foreignKeys = [
        ForeignKey(
            entity = Channel::class,
            parentColumns = ["slug"],
            childColumns = ["channelSlug"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("channelSlug")],
)
data class Show(
    @PrimaryKey val slug: String,
    val channelSlug: String,
    val title: String,
    val thumbnailUrl: String?,
    val latestAirDate: String?,
)
