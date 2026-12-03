/*
 * SPDX-FileCopyrightText: 2026 ReFraPro contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.presentation.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dot.gallery.data.entity.MediaTagEntity
import com.dot.gallery.data.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

/**
 * Profile-aware facade for user media tags. UI surfaces can observe the tag
 * catalogue for the active profile and perform scoped bulk assignments.
 */
class MediaTagViewModel @Inject constructor(
    private val repository: MediaRepository
) : ViewModel() {

    fun tags(profileId: Long): Flow<List<MediaTagEntity>> =
        repository.getMediaTags(profileId)

    fun tagsForMedia(mediaId: Long, profileId: Long): Flow<List<MediaTagEntity>> =
        repository.getTagsForMedia(mediaId, profileId)

    suspend fun mediaIdsWithAnyTag(tagIds: Set<Long>, profileId: Long): Set<Long> =
        repository.getMediaIdsWithAnyTag(tagIds.toList(), profileId).toSet()

    fun createTag(name: String, profileId: Long?) {
        viewModelScope.launch {
            repository.createMediaTag(name, profileId)
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            repository.deleteMediaTag(tagId)
        }
    }

    fun addTags(mediaIds: List<Long>, tagIds: List<Long>, profileId: Long) {
        viewModelScope.launch {
            repository.addTagsToMedia(mediaIds, tagIds, profileId)
        }
    }

    fun removeTags(mediaIds: List<Long>, tagIds: List<Long>, profileId: Long) {
        viewModelScope.launch {
            repository.removeTagsFromMedia(mediaIds, tagIds, profileId)
        }
    }
}
