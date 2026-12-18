package com.dot.gallery.data.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.dot.gallery.data.entity.MediaTagAssignmentEntity
import com.dot.gallery.data.entity.MediaTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaTagDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTag(tag: MediaTagEntity): Long

    @Update
    suspend fun updateTag(tag: MediaTagEntity)

    @Query("DELETE FROM media_tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    @Query("SELECT * FROM media_tags WHERE profileId IS NULL OR profileId = :profileId ORDER BY normalizedName ASC")
    fun observeTags(profileId: Long): Flow<List<MediaTagEntity>>

    @Query("SELECT * FROM media_tags WHERE profileId IS NULL ORDER BY normalizedName ASC")
    fun observeGlobalTags(): Flow<List<MediaTagEntity>>

    @Query("SELECT * FROM media_tags WHERE id = :tagId LIMIT 1")
    suspend fun getTag(tagId: Long): MediaTagEntity?

    @Query("SELECT * FROM media_tags WHERE scopeId = :scopeId AND normalizedName = :normalizedName LIMIT 1")
    suspend fun findTag(scopeId: Long, normalizedName: String): MediaTagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAssignments(assignments: List<MediaTagAssignmentEntity>)

    @Query("DELETE FROM media_tag_assignments WHERE mediaId = :mediaId AND tagId = :tagId")
    suspend fun removeAssignment(mediaId: Long, tagId: Long)
    @Query("UPDATE OR IGNORE media_tag_assignments SET mediaId = :newMediaId WHERE mediaId = :oldMediaId")
    suspend fun relinkMediaAssignments(oldMediaId: Long, newMediaId: Long)
    @Query("DELETE FROM media_tag_assignments WHERE mediaId = :oldMediaId")
    suspend fun deleteOldMediaAssignments(oldMediaId: Long)

    @Query("DELETE FROM media_tag_assignments WHERE mediaId IN (:mediaIds) AND tagId IN (:tagIds)")
    suspend fun removeAssignments(mediaIds: List<Long>, tagIds: List<Long>)

    @Query("DELETE FROM media_tag_assignments WHERE mediaId = :mediaId")
    suspend fun clearMediaAssignments(mediaId: Long)

    @Query("SELECT t.* FROM media_tags t INNER JOIN media_tag_assignments a ON a.tagId = t.id WHERE a.mediaId = :mediaId AND (t.profileId IS NULL OR t.profileId = :profileId) ORDER BY t.normalizedName")
    fun observeTagsForMedia(mediaId: Long, profileId: Long): Flow<List<MediaTagEntity>>

    @Query("SELECT DISTINCT a.mediaId FROM media_tag_assignments a INNER JOIN media_tags t ON t.id = a.tagId WHERE a.tagId IN (:tagIds) AND (t.profileId IS NULL OR t.profileId = :profileId)")
    suspend fun getMediaIdsWithAnyTag(tagIds: List<Long>, profileId: Long): List<Long>

    @Transaction
    suspend fun replaceAssignments(mediaId: Long, tagIds: List<Long>) {
        clearMediaAssignments(mediaId)
        if (tagIds.isNotEmpty()) addAssignments(tagIds.distinct().map { MediaTagAssignmentEntity(mediaId, it) })
    }

    @Query("DELETE FROM media_tag_assignments WHERE tagId = :tagId")
    suspend fun deleteAssignmentsForTag(tagId: Long)

    @Query("SELECT id FROM media_tags WHERE profileId = :profileId")
    suspend fun getTagIdsForProfile(profileId: Long): List<Long>
}
