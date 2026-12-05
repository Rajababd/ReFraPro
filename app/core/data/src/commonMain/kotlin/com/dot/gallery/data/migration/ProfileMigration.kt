/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.migration

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL

/**
 * Creates the profile tables introduced in database version 57.
 *
 * Kept explicit so the 56 -> 57 upgrade does not depend on a generated
 * schema export that is not present in older published source snapshots.
 */
val MIGRATION_56_57 = object : Migration(56, 57) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `profiles` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `profile_media` (
                `profileId` INTEGER NOT NULL,
                `mediaId` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`profileId`, `mediaId`),
                FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_media_profileId` ON `profile_media` (`profileId`)"
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_media_mediaId` ON `profile_media` (`mediaId`)"
        )
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `profile_albums` (
                `profileId` INTEGER NOT NULL,
                `albumId` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`profileId`, `albumId`),
                FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_albums_profileId` ON `profile_albums` (`profileId`)"
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_albums_albumId` ON `profile_albums` (`albumId`)"
        )
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `profile_excluded_media` (
                `profileId` INTEGER NOT NULL,
                `mediaId` INTEGER NOT NULL,
                PRIMARY KEY(`profileId`, `mediaId`),
                FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_excluded_media_profileId` ON `profile_excluded_media` (`profileId`)"
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_profile_excluded_media_mediaId` ON `profile_excluded_media` (`mediaId`)"
        )
    }
}
