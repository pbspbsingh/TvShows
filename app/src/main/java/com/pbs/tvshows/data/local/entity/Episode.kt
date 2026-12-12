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
            parentColumns = ["slug"],
            childColumns = ["showSlug"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("showSlug")],
)
data class Episode(
    /** Canonical episode URL on the provider site; also its stable identity. */
    @PrimaryKey val episodeUrl: String,
    val showSlug: String,
    val airDate: String?,
    val thumbnailUrl: String?,
    /** >1 when the episode is split into sequential parts. */
    val partCount: Int,
)
