/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.domain.model

import androidx.compose.runtime.Immutable
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * One explicit placement of a media item in a folder.
 *
 * The generated id is intentional: the same mediaId may be placed in the same folder
 * more than once, and every placement remains independently addressable/removable.
 * This table stores references only; it never copies the underlying media file.
 */
@Entity(
    tableName = "folder_media",
    foreignKeys = [
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["mediaId"]),
    ]
)
@Immutable
@Serializable
data class FolderMedia(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val folderId: Long,
    val mediaId: Long,
    val addedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val sortOrder: Int = 0
)
