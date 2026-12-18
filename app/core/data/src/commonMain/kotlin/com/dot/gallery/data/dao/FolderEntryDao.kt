/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.data.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.domain.model.FolderMediaOccurrence
import com.dot.gallery.domain.model.UriMedia
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderEntryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: FolderEntry): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entries: List<FolderEntry>): List<Long>

    @Update
    suspend fun update(entry: FolderEntry)

    @Query("""
        UPDATE folder_entries
        SET name = :name, updatedAt = :updatedAt
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun renameFolder(folderId: Long, profileId: Long, name: String, updatedAt: Long): Int

    @Query("""
        UPDATE folder_entries
        SET parentFolderId = :parentFolderId, updatedAt = :updatedAt
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun updateFolderParent(folderId: Long, profileId: Long, parentFolderId: Long?, updatedAt: Long): Int

    @Query("""
        UPDATE folder_entries
        SET coverMediaId = :mediaId, updatedAt = :updatedAt
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun updateFolderCover(folderId: Long, profileId: Long, mediaId: Long?, updatedAt: Long): Int

    @Query("""
        UPDATE folder_entries
        SET isPinned = :isPinned, updatedAt = :updatedAt
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun updateFolderPinned(folderId: Long, profileId: Long, isPinned: Boolean, updatedAt: Long): Int

    @Query("""
        DELETE FROM folder_entries
        WHERE id = :entryId AND folderId = :folderId AND entryType = 'ALBUM'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
    """)
    suspend fun removeAlbumReference(folderId: Long, profileId: Long, entryId: Long)

    @Query("""
        SELECT * FROM folder_entries
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    fun observeFolder(folderId: Long, profileId: Long): Flow<FolderEntry?>

    @Query("""
        UPDATE folder_entries
        SET includeDescendantMedia = :include, updatedAt = :updatedAt
        WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun setIncludeDescendantMedia(
        folderId: Long,
        profileId: Long,
        include: Boolean,
        updatedAt: Long
    ): Int

    @Query("SELECT * FROM folder_entries WHERE id = :folderId AND entryType = 'FOLDER'")
    fun observeFolder(folderId: Long): Flow<FolderEntry?>

    @Query("SELECT * FROM folder_entries WHERE id = :folderId AND entryType = 'FOLDER'")
    suspend fun getFolder(folderId: Long): FolderEntry?

    @Query("""
        SELECT * FROM folder_entries
        WHERE entryType = 'FOLDER'
          AND profileId = :profileId
          AND parentFolderId IS :parentFolderId
        ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC, id DESC
    """)
    fun observeFolders(profileId: Long, parentFolderId: Long?): Flow<List<FolderEntry>>

    @Query("""
        SELECT * FROM folder_entries
        WHERE entryType = 'FOLDER'
          AND profileId = :profileId
          AND parentFolderId IS :parentFolderId
        ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC, id DESC
    """)
    suspend fun getFolders(profileId: Long, parentFolderId: Long?): List<FolderEntry>

    @Query("""
        SELECT * FROM folder_entries
        WHERE entryType = 'FOLDER' AND profileId = :profileId
        ORDER BY parentFolderId ASC, sortOrder ASC, name COLLATE NOCASE ASC, id ASC
    """)
    suspend fun getAllFoldersForProfile(profileId: Long): List<FolderEntry>

    @Query("""
        SELECT * FROM folder_entries
        WHERE folderId = :folderId AND entryType = 'MEDIA'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
        ORDER BY sortOrder ASC, addedAt DESC, id DESC
    """)
    fun observeMediaPlacements(folderId: Long, profileId: Long): Flow<List<FolderEntry>>

    /**
     * Joins each placement to the current MediaStore mirror. The join deliberately
     * preserves duplicate placements: one media row may be returned once per occurrence.
     */
    @Query("""
        WITH profile_media_ids(id) AS (
            SELECT mediaId FROM profile_media WHERE profileId = :profileId
            UNION
            SELECT m.id FROM media m
            INNER JOIN profile_albums pa
                ON pa.profileId = :profileId AND m.albumID = pa.albumId
        )
        SELECT media.* FROM media
        INNER JOIN folder_entries placement ON placement.mediaId = media.id
        WHERE placement.folderId = :folderId
          AND placement.entryType = 'MEDIA'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
          AND (
              :profileId = 0 OR media.id IN (SELECT id FROM profile_media_ids)
          )
          AND (
              :profileId = 0 OR NOT EXISTS (
                  SELECT 1 FROM profile_excluded_media excluded
                  WHERE excluded.profileId = :profileId AND excluded.mediaId = media.id
              )
          )
        ORDER BY placement.sortOrder ASC, placement.addedAt DESC, placement.id DESC
    """)
    fun observeDirectFolderMedia(folderId: Long, profileId: Long): Flow<List<UriMedia>>

    /**
     * Recursive Collections View. UNION ALL intentionally preserves separate
     * occurrences from direct placements and from album references on each path.
     */
    @Query("""
        WITH RECURSIVE folder_tree(id) AS (
            SELECT id FROM folder_entries
            WHERE id = :folderId
              AND entryType = 'FOLDER'
              AND profileId = :profileId
            UNION ALL
            SELECT child.id FROM folder_entries child
            INNER JOIN folder_tree parent ON child.parentFolderId = parent.id
            WHERE child.entryType = 'FOLDER'
              AND child.profileId = :profileId
        ),
        profile_media_ids(id) AS (
            SELECT mediaId FROM profile_media WHERE profileId = :profileId
            UNION
            SELECT m.id FROM media m
            INNER JOIN profile_albums pa
                ON pa.profileId = :profileId AND m.albumID = pa.albumId
        )
        SELECT media.*,
               placement.folderId AS folderId,
               placement.id AS entryId,
               'DIRECT' AS sourceType,
               CAST(NULL AS INTEGER) AS sourceAlbumId
        FROM media
        INNER JOIN folder_entries placement
            ON placement.mediaId = media.id AND placement.entryType = 'MEDIA'
        WHERE placement.folderId IN (SELECT id FROM folder_tree)
          AND (:profileId = 0 OR media.id IN (SELECT id FROM profile_media_ids))
          AND (
              :profileId = 0 OR NOT EXISTS (
                  SELECT 1 FROM profile_excluded_media excluded
                  WHERE excluded.profileId = :profileId AND excluded.mediaId = media.id
              )
          )
        UNION ALL
        SELECT media.*,
               album_ref.folderId AS folderId,
               album_ref.id AS entryId,
               'ALBUM' AS sourceType,
               album_ref.albumId AS sourceAlbumId
        FROM media
        INNER JOIN folder_entries album_ref
            ON album_ref.albumId = media.albumID AND album_ref.entryType = 'ALBUM'
        WHERE album_ref.folderId IN (SELECT id FROM folder_tree)
          AND (
              :profileId = 0 OR EXISTS (
                  SELECT 1 FROM profile_albums
                  WHERE profileId = :profileId AND albumId = album_ref.albumId
              )
          )
          AND (:profileId = 0 OR media.id IN (SELECT id FROM profile_media_ids))
          AND (
              :profileId = 0 OR NOT EXISTS (
                  SELECT 1 FROM profile_excluded_media excluded
                  WHERE excluded.profileId = :profileId AND excluded.mediaId = media.id
              )
          )
          AND NOT EXISTS (
              SELECT 1 FROM folder_entries excluded
              WHERE excluded.folderId = album_ref.folderId
                AND excluded.mediaId = media.id
                AND excluded.entryType = 'EXCLUDED_MEDIA'
          )
        ORDER BY folderId ASC, sourceType ASC, entryId ASC
    """)
    fun observeRecursiveFolderMedia(
        folderId: Long,
        profileId: Long
    ): Flow<List<FolderMediaOccurrence>>

    @Query("""
        SELECT * FROM folder_entries
        WHERE folderId = :folderId AND mediaId = :mediaId AND entryType = 'MEDIA'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
        ORDER BY addedAt ASC, id ASC
    """)
    suspend fun findMediaPlacements(
        folderId: Long,
        profileId: Long,
        mediaId: Long
    ): List<FolderEntry>

    /**
     * Finds every existing occurrence in the current folder tree, including
     * direct placements and live album contributions. Album exclusions are honored.
     */
    @Query("""
        WITH RECURSIVE folder_tree(id) AS (
            SELECT id FROM folder_entries
            WHERE id = :folderId
              AND entryType = 'FOLDER'
              AND profileId = :profileId
            UNION ALL
            SELECT child.id FROM folder_entries child
            INNER JOIN folder_tree parent ON child.parentFolderId = parent.id
            WHERE child.entryType = 'FOLDER'
              AND child.profileId = :profileId
        ),
        profile_media_ids(id) AS (
            SELECT mediaId FROM profile_media WHERE profileId = :profileId
            UNION
            SELECT m.id FROM media m
            INNER JOIN profile_albums pa
                ON pa.profileId = :profileId AND m.albumID = pa.albumId
        )
        SELECT placement.* FROM folder_entries placement
        WHERE placement.entryType = 'MEDIA'
          AND placement.mediaId = :mediaId
          AND placement.folderId IN (SELECT id FROM folder_tree)
          AND (:profileId = 0 OR :mediaId IN (SELECT id FROM profile_media_ids))
          AND (
              :profileId = 0 OR NOT EXISTS (
                  SELECT 1 FROM profile_excluded_media excluded
                  WHERE excluded.profileId = :profileId AND excluded.mediaId = :mediaId
              )
          )
        UNION ALL
        SELECT album_ref.* FROM folder_entries album_ref
        INNER JOIN media ON media.id = :mediaId AND media.albumID = album_ref.albumId
        WHERE album_ref.entryType = 'ALBUM'
          AND album_ref.folderId IN (SELECT id FROM folder_tree)
          AND (
              :profileId = 0 OR EXISTS (
                  SELECT 1 FROM profile_albums
                  WHERE profileId = :profileId AND albumId = album_ref.albumId
              )
          )
          AND (:profileId = 0 OR :mediaId IN (SELECT id FROM profile_media_ids))
          AND (
              :profileId = 0 OR NOT EXISTS (
                  SELECT 1 FROM profile_excluded_media excluded
                  WHERE excluded.profileId = :profileId AND excluded.mediaId = :mediaId
              )
          )
          AND NOT EXISTS (
              SELECT 1 FROM folder_entries excluded
              WHERE excluded.folderId = album_ref.folderId
                AND excluded.mediaId = :mediaId
                AND excluded.entryType = 'EXCLUDED_MEDIA'
          )
        ORDER BY folderId ASC, entryType ASC, id ASC
    """)
    suspend fun findFolderMediaOccurrences(
        folderId: Long,
        profileId: Long,
        mediaId: Long
    ): List<FolderEntry>

    @Query("""
        WITH RECURSIVE ancestors(id, parentFolderId, name, depth) AS (
            SELECT id, parentFolderId, name, 0
            FROM folder_entries
            WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
            UNION ALL
            SELECT parent.id, parent.parentFolderId, parent.name, ancestors.depth + 1
            FROM folder_entries parent
            INNER JOIN ancestors ON parent.id = ancestors.parentFolderId
            WHERE parent.entryType = 'FOLDER' AND parent.profileId = :profileId
        )
        SELECT name FROM ancestors ORDER BY depth DESC
    """)
    suspend fun getFolderPath(folderId: Long, profileId: Long): List<String>

    @Query("""
        DELETE FROM folder_entries
        WHERE id = :placementId AND folderId = :folderId AND entryType = 'MEDIA'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
    """)
    suspend fun removeMediaPlacement(folderId: Long, profileId: Long, placementId: Long)

    @Query("""
        SELECT * FROM folder_entries
        WHERE folderId = :folderId AND entryType = 'ALBUM'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
          AND (
              :profileId = 0 OR EXISTS (
                  SELECT 1 FROM profile_albums
                  WHERE profileId = :profileId AND albumId = folder_entries.albumId
              )
          )
        ORDER BY sortOrder ASC, addedAt ASC, id ASC
    """)
    fun observeAlbumReferences(folderId: Long, profileId: Long): Flow<List<FolderEntry>>

    @Query("UPDATE folder_entries SET mediaId = :newMediaId WHERE mediaId = :oldMediaId AND entryType IN ('MEDIA', 'EXCLUDED_MEDIA')")
    suspend fun relinkMediaReferences(oldMediaId: Long, newMediaId: Long): Int
    @Query("UPDATE folder_entries SET coverMediaId = :newMediaId WHERE coverMediaId = :oldMediaId AND entryType = 'FOLDER'")
    suspend fun relinkFolderCovers(oldMediaId: Long, newMediaId: Long): Int

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM folder_entries
            WHERE folderId = :folderId AND albumId = :albumId AND entryType = 'ALBUM'
        )
    """)
    suspend fun hasAlbumReference(folderId: Long, albumId: Long): Boolean

    /** Native Collections/Groups are referenced by id and remain owned by their original tables. */
    @Query("""
        SELECT * FROM folder_entries
        WHERE folderId = :folderId AND entryType = :entryType
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
        ORDER BY sortOrder ASC, addedAt ASC, id ASC
    """)
    fun observeFolderReferences(folderId: Long, profileId: Long, entryType: String): Flow<List<FolderEntry>>

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM folder_entries
            WHERE folderId = :folderId AND entryType = :entryType
              AND mediaId IS :mediaId AND albumId IS :albumId
        )
    """)
    suspend fun hasFolderReference(folderId: Long, entryType: String, mediaId: Long?, albumId: Long?): Boolean

    @Query("""
        DELETE FROM folder_entries
        WHERE id = :entryId AND folderId = :folderId AND entryType = :entryType
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
    """)
    suspend fun removeFolderReference(folderId: Long, profileId: Long, entryId: Long, entryType: String)

    @Transaction
    suspend fun addCollectionReference(folderId: Long, profileId: Long, collectionId: Long): Boolean {
        if (!belongsToProfile(folderId, profileId)) return false
        if (hasFolderReference(folderId, "COLLECTION", collectionId, null)) return false
        insert(FolderEntry.collectionReference(folderId, collectionId))
        return true
    }

    @Transaction
    suspend fun addGroupReference(folderId: Long, profileId: Long, groupId: Long): Boolean {
        if (!belongsToProfile(folderId, profileId)) return false
        if (hasFolderReference(folderId, "GROUP", null, groupId)) return false
        insert(FolderEntry.groupReference(folderId, groupId))
        return true
    }

    @Query("""
        SELECT * FROM folder_entries
        WHERE folderId = :folderId AND entryType = 'EXCLUDED_MEDIA'
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
    """)
    fun observeExcludedMedia(folderId: Long, profileId: Long): Flow<List<FolderEntry>>

    @Query("""
        SELECT media.* FROM media
        INNER JOIN folder_entries excluded
            ON excluded.mediaId = media.id AND excluded.entryType = 'EXCLUDED_MEDIA'
        WHERE excluded.folderId = :folderId
          AND EXISTS (
              SELECT 1 FROM folder_entries owner
              WHERE owner.id = :folderId AND owner.entryType = 'FOLDER' AND owner.profileId = :profileId
          )
          AND (
              :profileId = 0 OR (
                  media.id IN (
                      SELECT pm.mediaId FROM profile_media pm WHERE pm.profileId = :profileId
                      UNION
                      SELECT m.id FROM media m
                      INNER JOIN profile_albums pa
                          ON pa.profileId = :profileId AND m.albumID = pa.albumId
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM profile_excluded_media profile_excluded
                      WHERE profile_excluded.profileId = :profileId
                        AND profile_excluded.mediaId = media.id
                  )
              )
          )
        ORDER BY excluded.addedAt DESC, excluded.id DESC
    """)
    fun observeExcludedFolderMedia(folderId: Long, profileId: Long): Flow<List<UriMedia>>

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM folder_entries
            WHERE folderId = :folderId AND mediaId = :mediaId AND entryType = 'EXCLUDED_MEDIA'
        )
    """)
    suspend fun isMediaExcluded(folderId: Long, mediaId: Long): Boolean

    @Query("""
        SELECT id FROM folder_entries
        WHERE entryType = 'FOLDER' AND parentFolderId = :folderId AND profileId = :profileId
        ORDER BY sortOrder ASC, id ASC
    """)
    fun observeChildFolderIds(folderId: Long, profileId: Long): Flow<List<Long>>

    @Query("""
        SELECT COUNT(*) FROM folder_entries
        WHERE entryType = 'FOLDER' AND parentFolderId = :folderId AND profileId = :profileId
    """)
    suspend fun countChildFolders(folderId: Long, profileId: Long): Int

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM folder_entries
            WHERE id = :folderId AND entryType = 'FOLDER' AND profileId = :profileId
        )
    """)
    suspend fun belongsToProfile(folderId: Long, profileId: Long): Boolean

    @Query("""
        SELECT (
            EXISTS(
                SELECT 1 FROM profile_media
                WHERE profileId = :profileId AND mediaId = :mediaId
            ) OR EXISTS(
                SELECT 1 FROM media
                INNER JOIN profile_albums
                    ON profile_albums.profileId = :profileId
                   AND profile_albums.albumId = media.albumID
                WHERE media.id = :mediaId
            )
        ) AND NOT EXISTS(
            SELECT 1 FROM profile_excluded_media
            WHERE profileId = :profileId AND mediaId = :mediaId
        )
    """)
    suspend fun isMediaAvailableToProfile(profileId: Long, mediaId: Long): Boolean

    /**
     * Returns the requested folder and every descendant in the same profile.
     * Profile scoping at every recursion step prevents crossing profile trees.
     */
    @Query("""
        WITH RECURSIVE folder_tree(id) AS (
            SELECT id FROM folder_entries
            WHERE id = :folderId
              AND entryType = 'FOLDER'
              AND profileId = :profileId
            UNION ALL
            SELECT child.id FROM folder_entries child
            INNER JOIN folder_tree parent ON child.parentFolderId = parent.id
            WHERE child.entryType = 'FOLDER'
              AND child.profileId = :profileId
        )
        SELECT id FROM folder_tree
    """)
    suspend fun getFolderTreeIds(folderId: Long, profileId: Long): List<Long>

    @Query("DELETE FROM folder_entries WHERE folderId IN (:folderIds)")
    suspend fun deleteContentsForFolders(folderIds: List<Long>)

    @Query("""
        SELECT id FROM folder_entries
        WHERE entryType = 'FOLDER' AND profileId = :profileId
    """)
    suspend fun getAllFolderIdsForProfile(profileId: Long): List<Long>

    @Query("""
        DELETE FROM folder_entries
        WHERE id IN (:folderIds) OR folderId IN (:folderIds)
    """)
    suspend fun deleteAllEntriesForFolders(folderIds: List<Long>)

    @Query("""
        DELETE FROM folder_entries
        WHERE id IN (:folderIds)
          AND entryType = 'FOLDER'
          AND profileId = :profileId
    """)
    suspend fun deleteFolderRows(folderIds: List<Long>, profileId: Long): Int

    @Query("""
        WITH RECURSIVE descendants(id) AS (
            SELECT id FROM folder_entries
            WHERE entryType = 'FOLDER'
              AND parentFolderId = :folderId
              AND profileId = :profileId
            UNION ALL
            SELECT child.id FROM folder_entries child
            INNER JOIN descendants parent ON child.parentFolderId = parent.id
            WHERE child.entryType = 'FOLDER'
              AND child.profileId = :profileId
        )
        SELECT EXISTS(SELECT 1 FROM descendants WHERE id = :candidateParentId)
    """)
    suspend fun wouldCreateCycle(
        folderId: Long,
        profileId: Long,
        candidateParentId: Long
    ): Boolean

    @Query("DELETE FROM folder_entries WHERE folderId = :folderId AND entryType != 'FOLDER'")
    suspend fun deleteFolderContents(folderId: Long)

    @Query("DELETE FROM folder_entries WHERE id = :folderId AND entryType = 'FOLDER'")
    suspend fun deleteFolderRow(folderId: Long)

    /**
     * Deletes a folder subtree from the organizational model only.
     *
     * MediaStore files and source albums are never modified. All folder-owned
     * placements, album links and exclusions are removed for the root and its
     * descendants in one database transaction.
     */
    @Transaction
    suspend fun deleteFolderTree(folderId: Long, profileId: Long): Boolean {
        val folderIds = getFolderTreeIds(folderId, profileId)
        if (folderIds.isEmpty()) return false
        deleteContentsForFolders(folderIds)
        return deleteFolderRows(folderIds, profileId) == folderIds.size
    }

    @Transaction
    suspend fun addAlbumReference(folderId: Long, albumId: Long, sortOrder: Int = 0): Boolean {
        if (hasAlbumReference(folderId, albumId)) return false
        insert(FolderEntry.albumReference(folderId, albumId, sortOrder))
        return true
    }

    @Transaction
    suspend fun addMediaPlacements(folderId: Long, mediaIds: List<Long>, addedAt: Long): List<Long> =
        insertAll(mediaIds.mapIndexed { index, mediaId ->
            FolderEntry.mediaPlacement(folderId, mediaId, index, addedAt)
        })

    @Transaction
    suspend fun setMediaExcluded(folderId: Long, profileId: Long, mediaId: Long, excluded: Boolean) {
        if (!belongsToProfile(folderId, profileId)) return
        if (excluded) {
            if (!isMediaExcluded(folderId, mediaId)) insert(FolderEntry.excludedMedia(folderId, mediaId))
        } else {
            removeExcludedMedia(folderId, mediaId)
        }
    }

    @Query("""
        DELETE FROM folder_entries
        WHERE folderId = :folderId AND mediaId = :mediaId AND entryType = 'EXCLUDED_MEDIA'
    """)
    suspend fun removeExcludedMedia(folderId: Long, mediaId: Long)

    @Query("DELETE FROM folder_entries WHERE entryType = 'COLLECTION' AND mediaId = :collectionId")
    suspend fun deleteCollectionReferences(collectionId: Long)

    @Query("DELETE FROM folder_entries WHERE entryType = 'GROUP' AND albumId = :groupId")
    suspend fun deleteGroupReferences(groupId: Long)
}
