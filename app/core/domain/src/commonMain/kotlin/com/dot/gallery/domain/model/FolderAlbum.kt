/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.domain.model

import androidx.compose.runtime.Immutable
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import kotlinx.serialization.Serializable

/** A live reference to a device album; its current MediaStore contents are resolved on demand. */
@Entity(
    tableName = "folder_albums",
    primaryKeys = ["folderId", "albumId"],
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
        Index(value = ["albumId"]),
    ]
)
@Immutable
@Serializable
data class FolderAlbum(
    val folderId: Long,
    val albumId: Long,
    val addedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val sortOrder: Int = 0
)
