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
    }
}
