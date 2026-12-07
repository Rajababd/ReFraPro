/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.migration

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL

/**
 * Creates the unified folder model and copies both legacy organization systems into it.
 *
 * Existing Collections and Groups are retained as legacy tables during this transition;
 * their records are copied, not moved or deleted. Legacy folders are assigned to the
 * synthetic All Photos profile (id 0), because older collections/groups were global and
 * had no profile ownership. New folders are explicitly scoped to the active profile.
 */
val MIGRATION_58_59 = object : Migration(58, 59) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `folders` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `parentFolderId` INTEGER,
                `profileId` INTEGER NOT NULL DEFAULT 0,
                `coverMediaId` INTEGER,
                `isPinned` INTEGER NOT NULL DEFAULT 0,
                `sortOrder` INTEGER NOT NULL DEFAULT 0,
                `mediaSortMode` TEXT NOT NULL DEFAULT 'ADDED_DESC',
                `includeDescendantMedia` INTEGER NOT NULL DEFAULT 1,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`parentFolderId`) REFERENCES `folders`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folders_parentFolderId` ON `folders` (`parentFolderId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folders_profileId` ON `folders` (`profileId`)")

        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `folder_media` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `folderId` INTEGER NOT NULL,
                `mediaId` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_media_folderId` ON `folder_media` (`folderId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_media_mediaId` ON `folder_media` (`mediaId`)")

        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `folder_albums` (
                `folderId` INTEGER NOT NULL,
                `albumId` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`folderId`, `albumId`),
                FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_albums_folderId` ON `folder_albums` (`folderId`)")
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_albums_albumId` ON `folder_albums` (`albumId`)")

        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `folder_excluded_media` (
                `folderId` INTEGER NOT NULL,
                `mediaId` INTEGER NOT NULL,
                PRIMARY KEY(`folderId`, `mediaId`),
                FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL("CREATE INDEX IF NOT EXISTS `index_folder_excluded_media_folderId` ON `folder_excluded_media` (`folderId`)")

        // Preserve Collection ids so their media, album and exclusion links map directly.
        connection.executeSQL(
            """
            INSERT INTO `folders`
                (`id`, `name`, `parentFolderId`, `profileId`, `coverMediaId`, `isPinned`,
                 `sortOrder`, `mediaSortMode`, `includeDescendantMedia`, `createdAt`, `updatedAt`)
            SELECT `id`, `label`, NULL, 0, `coverMediaId`, `isPinned`,
                   `sortOrder`, 'ADDED_DESC', 1, `createdAt`, `updatedAt`
            FROM `collections`
            """
        )
        connection.executeSQL(
            """
            INSERT INTO `folder_media` (`folderId`, `mediaId`, `addedAt`, `sortOrder`)
            SELECT `collectionId`, `mediaId`, `addedAt`, 0
            FROM `collection_media`
            """
        )
        connection.executeSQL(
            """
            INSERT INTO `folder_albums` (`folderId`, `albumId`, `addedAt`, `sortOrder`)
            SELECT `collectionId`, `albumId`, `addedAt`, 0
            FROM `collection_albums`
            """
        )
        connection.executeSQL(
            """
            INSERT INTO `folder_excluded_media` (`folderId`, `mediaId`)
            SELECT `collectionId`, `mediaId`
            FROM `collection_excluded_media`
            """
        )

        // Allocate Group ids after the maximum Collection id to avoid collisions.
        connection.executeSQL(
            """
            INSERT INTO `folders`
                (`id`, `name`, `parentFolderId`, `profileId`, `coverMediaId`, `isPinned`,
                 `sortOrder`, `mediaSortMode`, `includeDescendantMedia`, `createdAt`, `updatedAt`)
            SELECT
                (SELECT COALESCE(MAX(`id`), 0) FROM `collections`) + g.`id`,
                g.`label`, NULL, 0, NULL, 0, 0, 'ADDED_DESC', 1, g.`timestamp`, g.`timestamp`
            FROM `album_groups` g
            """
        )
        connection.executeSQL(
            """
            INSERT INTO `folder_albums` (`folderId`, `albumId`, `addedAt`, `sortOrder`)
            SELECT
                (SELECT COALESCE(MAX(`id`), 0) FROM `collections`) + gm.`groupId`,
                gm.`albumId`, 0, 0
            FROM `album_group_members` gm
            """
        )
    }
}
