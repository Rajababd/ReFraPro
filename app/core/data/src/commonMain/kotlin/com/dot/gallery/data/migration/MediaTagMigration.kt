/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.migration

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL

/** Creates profile-aware user media tags without depending on an unavailable v57 export file. */
val MIGRATION_57_58 = object : Migration(57, 58) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `media_tags` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `normalizedName` TEXT NOT NULL,
                `profileId` INTEGER,
                `scopeId` INTEGER NOT NULL DEFAULT 0,
                `createdAt` INTEGER NOT NULL,
                FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_media_tags_scopeId_normalizedName` " +
                "ON `media_tags` (`scopeId`, `normalizedName`)"
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_media_tags_profileId` " +
                "ON `media_tags` (`profileId`)"
        )
        connection.executeSQL(
            """
            CREATE TABLE IF NOT EXISTS `media_tag_assignments` (
                `mediaId` INTEGER NOT NULL,
                `tagId` INTEGER NOT NULL,
                PRIMARY KEY(`mediaId`, `tagId`),
                FOREIGN KEY(`tagId`) REFERENCES `media_tags`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.executeSQL(
            "CREATE INDEX IF NOT EXISTS `index_media_tag_assignments_tagId` " +
                "ON `media_tag_assignments` (`tagId`)"
        )
    }
}
