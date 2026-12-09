/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.domain.model

import androidx.compose.runtime.Immutable
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Unified storage row for the folder tree and its contents.
 *
 * FOLDER rows describe containers; MEDIA rows describe individual placements
 * (duplicates are intentionally allowed); ALBUM rows are live MediaStore album
 * references; EXCLUDED_MEDIA rows suppress an item contributed by an album.
 *
 * Keeping these records in one Room entity avoids generating a very large
 * schema-validation method for several new entities in InternalDatabase.
 */
object FolderEntryType {
    const val FOLDER = "FOLDER"
    const val MEDIA = "MEDIA"
    const val ALBUM = "ALBUM"
    const val EXCLUDED_MEDIA = "EXCLUDED_MEDIA"
    // References to native Collections and Groups; the owning folder supplies profile scope.
    const val COLLECTION = "COLLECTION"
    const val GROUP = "GROUP"
}

@Entity(
    tableName = "folder_entries",
    indices = [
        Index(value = ["entryType", "profileId", "parentFolderId"]),
        Index(value = ["folderId", "entryType"]),
        Index(value = ["folderId", "mediaId"]),
        Index(value = ["folderId", "albumId"]),
        Index(value = ["parentFolderId"]),
    ]
)
@Immutable
@Serializable
data class FolderEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val entryType: String,
    val folderId: Long? = null,
    val parentFolderId: Long? = null,
    val profileId: Long? = null,
    val name: String? = null,
    val mediaId: Long? = null,
    val albumId: Long? = null,
    val coverMediaId: Long? = null,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val mediaSortMode: String = "ADDED_DESC",
    val includeDescendantMedia: Boolean = true,
    val addedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val createdAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val updatedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
) {
    companion object {
        fun folder(
            name: String,
            profileId: Long,
            parentFolderId: Long? = null,
            sortOrder: Int = 0,
            now: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
        ) = FolderEntry(
            entryType = FolderEntryType.FOLDER,
            name = name,
            profileId = profileId,
            parentFolderId = parentFolderId,
            sortOrder = sortOrder,
            createdAt = now,
            updatedAt = now
        )

        fun mediaPlacement(
            folderId: Long,
            mediaId: Long,
            sortOrder: Int = 0,
            now: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
        ) = FolderEntry(
            entryType = FolderEntryType.MEDIA,
            folderId = folderId,
            mediaId = mediaId,
            sortOrder = sortOrder,
            addedAt = now
        )

        fun albumReference(
            folderId: Long,
            albumId: Long,
            sortOrder: Int = 0,
            now: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
        ) = FolderEntry(
            entryType = FolderEntryType.ALBUM,
            folderId = folderId,
            albumId = albumId,
            sortOrder = sortOrder,
            addedAt = now
        )

        fun excludedMedia(folderId: Long, mediaId: Long) = FolderEntry(
            entryType = FolderEntryType.EXCLUDED_MEDIA,
            folderId = folderId,
            mediaId = mediaId
        )

        fun collectionReference(folderId: Long, collectionId: Long, sortOrder: Int = 0) = FolderEntry(
            entryType = FolderEntryType.COLLECTION,
            folderId = folderId,
            mediaId = collectionId,
            sortOrder = sortOrder
        )

        fun groupReference(folderId: Long, groupId: Long, sortOrder: Int = 0) = FolderEntry(
            entryType = FolderEntryType.GROUP,
            folderId = folderId,
            albumId = groupId,
            sortOrder = sortOrder
        )
    }
}
