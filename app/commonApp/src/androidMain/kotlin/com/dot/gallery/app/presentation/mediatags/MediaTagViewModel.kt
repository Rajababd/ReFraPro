/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.presentation.mediatags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dot.gallery.data.entity.MediaTagEntity
import com.dot.gallery.data.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

/** Coordinates profile-scoped user tags; repository validation remains authoritative. */
class MediaTagViewModel @Inject constructor(
    private val repository: MediaRepository
) : ViewModel() {
    fun tags(profileId: Long): Flow<List<MediaTagEntity>> = repository.getMediaTags(profileId)

    suspend fun mediaIdsWithAnyTag(tagIds: Set<Long>, profileId: Long): Set<Long> =
        repository.getMediaIdsWithAnyTag(tagIds.toList(), profileId).toSet()

    suspend fun createTag(name: String, profileId: Long?): Long =
        repository.createMediaTag(name, profileId)

    suspend fun renameTag(tagId: Long, name: String): Boolean =
        repository.renameMediaTag(tagId, name)

    fun addTags(mediaIds: List<Long>, tagIds: List<Long>, profileId: Long) {
        viewModelScope.launch { repository.addTagsToMedia(mediaIds, tagIds, profileId) }
    }

    fun removeTag(mediaId: Long, tagId: Long, profileId: Long) {
        viewModelScope.launch { repository.removeTagFromMedia(mediaId, tagId, profileId) }
    }

    fun removeTags(mediaIds: List<Long>, tagIds: List<Long>, profileId: Long) {
        viewModelScope.launch { repository.removeTagsFromMedia(mediaIds, tagIds, profileId) }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch { repository.deleteMediaTag(tagId) }
    }

    fun tagsForMedia(mediaId: Long, profileId: Long): Flow<List<MediaTagEntity>> =
        repository.getTagsForMedia(mediaId, profileId)

    /** Number of selected media items carrying each tag, including partial assignments. */
    fun tagAssignmentCountsForMedia(mediaIds: List<Long>, profileId: Long): Flow<Map<Long, Int>> {
        val ids = mediaIds.distinct()
        if (ids.isEmpty()) return flowOf(emptyMap())
        return combine(ids.map { repository.getTagsForMedia(it, profileId) }) { assignments ->
            assignments.asSequence()
                .flatten()
                .groupingBy { it.id }
                .eachCount()
        }
    }
}
