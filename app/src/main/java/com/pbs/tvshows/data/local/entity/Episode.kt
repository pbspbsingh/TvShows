package com.pbs.tvshows.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "episodes",
    foreignKeys = [
        ForeignKey(
            entity = Show::class,
            parentColumns = ["id"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("showId")],
)
data class Episode(
    @PrimaryKey val id: Long,
    val showId: Long,
    val season: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String,
    val streamUrl: String,
    val durationMs: Long,
)