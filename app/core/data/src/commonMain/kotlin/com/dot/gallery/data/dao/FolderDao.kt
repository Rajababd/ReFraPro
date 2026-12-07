/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.dot.gallery.domain.model.Folder
import com.dot.gallery.domain.model.FolderAlbum
import com.dot.gallery.domain.model.FolderExcludedMedia
import com.dot.gallery.domain.model.FolderMedia
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFolder(folder: Folder): Long

    @Update
    suspend fun updateFolder(folder: Folder)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("SELECT * FROM folders WHERE id = :folderId")
    fun getFolder(folderId: Long): Flow<Folder?>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    suspend fun getFolderAsync(folderId: Long): Folder?

    @Query("SELECT * FROM folders WHERE profileId = :profileId AND parentFolderId IS :parentFolderId ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC")
    fun getFolders(profileId: Long, parentFolderId: Long?): Flow<List<Folder>>

    @Query("SELECT * FROM folders WHERE profileId = :profileId AND parentFolderId IS :parentFolderId ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC")
    suspend fun getFoldersAsync(profileId: Long, parentFolderId: Long?): List<Folder>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun addMediaPlacement(placement: FolderMedia): Long

    @Query("SELECT * FROM folder_media WHERE folderId = :folderId ORDER BY sortOrder ASC, addedAt DESC, id DESC")
    fun getMediaPlacements(folderId: Long): Flow<List<FolderMedia>>

    @Query("SELECT * FROM folder_media WHERE folderId = :folderId AND mediaId = :mediaId ORDER BY addedAt ASC, id ASC")
    suspend fun findMediaPlacements(folderId: Long, mediaId: Long): List<FolderMedia>

    @Query("DELETE FROM folder_media WHERE id = :placementId")
    suspend fun removeMediaPlacement(placementId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAlbum(album: FolderAlbum)

    @Query("DELETE FROM folder_albums WHERE folderId = :folderId AND albumId = :albumId")
    suspend fun removeAlbum(folderId: Long, albumId: Long)

    @Query("SELECT * FROM folder_albums WHERE folderId = :folderId ORDER BY sortOrder ASC, addedAt ASC")
    fun getAlbums(folderId: Long): Flow<List<FolderAlbum>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun excludeMedia(excluded: FolderExcludedMedia)

    @Query("DELETE FROM folder_excluded_media WHERE folderId = :folderId AND mediaId = :mediaId")
    suspend fun includeExcludedMediaAgain(folderId: Long, mediaId: Long)

    @Query("SELECT mediaId FROM folder_excluded_media WHERE folderId = :folderId")
    fun getExcludedMediaIds(folderId: Long): Flow<List<Long>>

    @Query("SELECT id FROM folders WHERE parentFolderId = :folderId AND profileId = :profileId")
    fun getChildFolderIds(folderId: Long, profileId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM folders WHERE id = :folderId AND profileId = :profileId)")
    suspend fun folderBelongsToProfile(folderId: Long, profileId: Long): Boolean

    @Transaction
    suspend fun addMediaPlacements(folderId: Long, mediaIds: List<Long>, addedAt: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()) {
        mediaIds.forEachIndexed { index, mediaId ->
            addMediaPlacement(FolderMedia(folderId = folderId, mediaId = mediaId, addedAt = addedAt, sortOrder = index))
        }
    }
}
