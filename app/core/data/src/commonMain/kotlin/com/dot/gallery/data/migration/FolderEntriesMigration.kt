/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.migration

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL

/**
 * Adds the unified folder-entry table. A single entity keeps Room's generated
 * schema validation compact while supporting folders, duplicate media
 * placements, live album references and per-folder exclusions.
 */
val MIGRATION_58_59 = object : Migration(58, 59) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `folder_entries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `entryType` TEXT NOT NULL,
                `folderId` INTEGER,
                `parentFolderId` INTEGER,
                `profileId` INTEGER,
                `name` TEXT,
                `mediaId` INTEGER,
                `albumId` INTEGER,
                `coverMediaId` INTEGER,
                `isPinned` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `mediaSortMode` TEXT NOT NULL,
                `includeDescendantMedia` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_entries_entryType_profileId_parentFolderId` ON `folder_entries` (`entryType`, `profileId`, `parentFolderId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_entries_folderId_entryType` ON `folder_entries` (`folderId`, `entryType`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_entries_folderId_mediaId` ON `folder_entries` (`folderId`, `mediaId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_entries_folderId_albumId` ON `folder_entries` (`folderId`, `albumId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_entries_parentFolderId` ON `folder_entries` (`parentFolderId`)")
        // Preserve the existing standalone Collections as top-level folders in All Photos.
        // Their media placements, live album references and exclusions are copied without
        // deleting or modifying any legacy rows.
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                id, entryType, folderId, parentFolderId, profileId, name, coverMediaId,
                isPinned, sortOrder, mediaSortMode, includeDescendantMedia,
                addedAt, createdAt, updatedAt
            )
            SELECT
                id, 'FOLDER', NULL, NULL, 0, label, coverMediaId,
                isPinned, sortOrder, 'ADDED_DESC', 1,
                createdAt, createdAt, updatedAt
            FROM collections
            """.trimIndent()
        )
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                entryType, folderId, mediaId, isPinned, sortOrder, mediaSortMode,
                includeDescendantMedia, addedAt, createdAt, updatedAt
            )
            SELECT
                'MEDIA', collectionId, mediaId, 0, 0, 'ADDED_DESC',
                1, addedAt, addedAt, addedAt
            FROM collection_media
            """.trimIndent()
        )
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                entryType, folderId, albumId, isPinned, sortOrder, mediaSortMode,
                includeDescendantMedia, addedAt, createdAt, updatedAt
            )
            SELECT
                'ALBUM', collectionId, albumId, 0, 0, 'ADDED_DESC',
                1, addedAt, addedAt, addedAt
            FROM collection_albums
            """.trimIndent()
        )
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                entryType, folderId, mediaId, isPinned, sortOrder, mediaSortMode,
                includeDescendantMedia, addedAt, createdAt, updatedAt
            )
            SELECT
                'EXCLUDED_MEDIA', collectionId, mediaId, 0, 0, 'ADDED_DESC',
                1, 0, 0, 0
            FROM collection_excluded_media
            """.trimIndent()
        )

        // Legacy Album Groups become top-level folders with live album links.
        // Offset IDs so migrated group folders cannot collide with collection folder IDs.
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                id, entryType, folderId, parentFolderId, profileId, name,
                isPinned, sortOrder, mediaSortMode, includeDescendantMedia,
                addedAt, createdAt, updatedAt
            )
            SELECT
                (SELECT COALESCE(MAX(id), 0) FROM collections) + id,
                'FOLDER', NULL, NULL, 0, label,
                0, 0, 'ADDED_DESC', 1,
                timestamp, timestamp, timestamp
            FROM album_groups
            """.trimIndent()
        )
        connection.executeSQL(
            """
            INSERT INTO folder_entries (
                entryType, folderId, albumId, isPinned, sortOrder, mediaSortMode,
                includeDescendantMedia, addedAt, createdAt, updatedAt
            )
            SELECT
                'ALBUM',
                (SELECT COALESCE(MAX(id), 0) FROM collections) + groupId,
                albumId, 0, 0, 'ADDED_DESC', 1,
                (SELECT timestamp FROM album_groups WHERE id = groupId),
                (SELECT timestamp FROM album_groups WHERE id = groupId),
                (SELECT timestamp FROM album_groups WHERE id = groupId)
            FROM album_group_members
            """.trimIndent()
        )
    }
}
