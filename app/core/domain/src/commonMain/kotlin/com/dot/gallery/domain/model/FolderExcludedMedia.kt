/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.domain.model

import androidx.compose.runtime.Immutable
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import kotlinx.serialization.Serializable

/** Keeps a media item excluded from the live contents contributed by an attached album. */
@Entity(
    tableName = "folder_excluded_media",
    primaryKeys = ["folderId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["folderId"])]
)
@Immutable
@Serializable
data class FolderExcludedMedia(
    val folderId: Long,
    val mediaId: Long
)
