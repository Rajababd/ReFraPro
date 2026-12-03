package com.dot.gallery.data.entity

import androidx.room3.Entity
import androidx.room3.ColumnInfo
import androidx.room3.Index
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import com.dot.gallery.domain.model.Profile

/** A user-defined media tag. A null profileId makes the tag global. */
@Entity(
    tableName = "media_tags",
    indices = [
        Index(value = ["scopeId", "normalizedName"], unique = true),
        Index(value = ["profileId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = Profile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MediaTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val profileId: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val scopeId: Long = profileId ?: 0L,
    val createdAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
)

/** Associates a tag with a media item; scope is inherited from the tag. */
@Entity(
    tableName = "media_tag_assignments",
    primaryKeys = ["mediaId", "tagId"],
    indices = [Index(value = ["tagId"])],
    foreignKeys = [
        ForeignKey(
            entity = MediaTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MediaTagAssignmentEntity(
    val mediaId: Long,
    val tagId: Long
)
