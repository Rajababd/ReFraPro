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
 * Unified profile-scoped container replacing the separate Collections and Album Groups concepts.
 * A null parentFolderId denotes a top-level folder. All Photos is represented by profileId = 0.
 */
@Entity(
    tableName = "folders",
    foreignKeys = [
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["parentFolderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["parentFolderId"]),
        Index(value = ["profileId"]),
    ]
)
@Immutable
@Serializable
data class Folder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val parentFolderId: Long? = null,
    val profileId: Long = 0L,
    val coverMediaId: Long? = null,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    /** ADDED_DESC, CAPTURE_DESC, MODIFIED_DESC, NAME_ASC, or CUSTOM. */
    val mediaSortMode: String = "ADDED_DESC",
    /** Includes descendants in Collections view when true. */
    val includeDescendantMedia: Boolean = true,
    val createdAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
    val updatedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
)
