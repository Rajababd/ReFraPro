/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.domain.model

import androidx.compose.runtime.Immutable
import androidx.room3.Embedded

/**
 * One appearance of media inside a folder tree.
 *
 * The same MediaStore item can produce multiple rows when it is placed more than
 * once or is contributed by different linked albums/folder paths.
 */
@Immutable
data class FolderMediaOccurrence(
    @Embedded val media: UriMedia,
    val folderId: Long,
    val entryId: Long,
    val sourceType: String,
    val sourceAlbumId: Long? = null,
    val folderPath: String = ""
)
