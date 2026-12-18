/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.feature.albums.ui.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dot.gallery.data.repository.CoreMediaRepository
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.domain.model.FolderMediaOccurrence
import com.dot.gallery.domain.model.FolderEntryType
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.util.IODispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

/**
 * Coordinates profile-scoped folder operations. Destructive calls are exposed
 * as explicit actions so the UI can require confirmation before invoking them.
 */
data class FolderDuplicateLocation(
    val path: String,
    val source: String,
    val entryId: Long,
    val occurrence: Int,
    val albumId: Long? = null
)

class FolderViewModel @Inject constructor(
    private val repository: CoreMediaRepository
) : ViewModel() {

    fun observeFolders(profileId: Long, parentFolderId: Long?): Flow<List<FolderEntry>> =
        repository.getFolders(profileId, parentFolderId)

    suspend fun getAllFolders(profileId: Long): List<FolderEntry> =
        repository.getAllFoldersForProfile(profileId)

    /**
     * Copies a complete folder tree into another profile. The returned id is the new root;
     * callers persist that id so the logical folder can later be removed from that profile.
     */
    suspend fun copyFolderTreeToProfile(
        folderId: Long,
        sourceProfileId: Long,
        targetProfileId: Long,
    ): Long? {
        val source = repository.getFolder(folderId, sourceProfileId).first() ?: return null
        var createdRootId: Long? = null

        suspend fun copyFolder(sourceFolder: FolderEntry, targetParentId: Long?): Long {
            val targetFolderId = repository.createFolder(
                name = sourceFolder.name.orEmpty(),
                profileId = targetProfileId,
                parentFolderId = targetParentId,
            )
            if (createdRootId == null) createdRootId = targetFolderId

            repository.setFolderRecursiveMedia(
                targetFolderId, targetProfileId, sourceFolder.includeDescendantMedia
            )
            repository.setFolderPinned(targetFolderId, targetProfileId, sourceFolder.isPinned)

            repository.getFolderMediaPlacements(sourceFolder.id, sourceProfileId).first()
                .mapNotNull { it.mediaId }
                .forEach { mediaId ->
                    check(repository.addMediaPlacementToFolder(targetFolderId, targetProfileId, mediaId) != null) {
                        "Could not copy folder media placement $mediaId"
                    }
                }
            repository.getFolderAlbumReferences(sourceFolder.id, sourceProfileId).first()
                .mapNotNull { it.albumId }
                .forEach { albumId ->
                    check(repository.addAlbumToFolder(targetFolderId, targetProfileId, albumId)) {
                        "Could not copy linked album $albumId"
                    }
                }
            repository.getFolderCollectionReferences(sourceFolder.id, sourceProfileId).first()
                .mapNotNull { it.mediaId }
                .forEach { collectionId ->
                    check(repository.addCollectionToFolder(targetFolderId, targetProfileId, collectionId)) {
                        "Could not copy linked collection $collectionId"
                    }
                }
            repository.getFolderGroupReferences(sourceFolder.id, sourceProfileId).first()
                .mapNotNull { it.albumId }
                .forEach { groupId ->
                    check(repository.addGroupToFolder(targetFolderId, targetProfileId, groupId)) {
                        "Could not copy linked group $groupId"
                    }
                }
            repository.getFolderExcludedMedia(sourceFolder.id, sourceProfileId).first()
                .mapNotNull { it.mediaId }
                .forEach { mediaId ->
                    repository.setFolderMediaExcluded(targetFolderId, targetProfileId, mediaId, true)
                }

            repository.getFolders(sourceProfileId, sourceFolder.id).first().forEach { child ->
                copyFolder(child, targetFolderId)
            }
            sourceFolder.coverMediaId?.let { coverId ->
                repository.setFolderCoverMedia(targetFolderId, targetProfileId, coverId)
            }
            return targetFolderId
        }

        return try {
            copyFolder(source, null)
        } catch (failure: Throwable) {
            createdRootId?.let { repository.deleteFolderTree(it, targetProfileId) }
            throw failure
        }
    }

    fun observeMediaPlacements(folderId: Long, profileId: Long): Flow<List<FolderEntry>> =
        repository.getFolderMediaPlacements(folderId, profileId)

    fun observeDirectMedia(folderId: Long, profileId: Long): Flow<List<UriMedia>> =
        repository.getDirectFolderMedia(folderId, profileId)

    fun observeRecursiveMedia(folderId: Long, profileId: Long): Flow<List<FolderMediaOccurrence>> =
        repository.getRecursiveFolderMedia(folderId, profileId).map { occurrences ->
            val pathCache = mutableMapOf<Long, String>()
            occurrences.map { occurrence ->
                val path = pathCache[occurrence.folderId] ?: repository
                    .getFolderPath(occurrence.folderId, profileId)
                    .joinToString(" > ")
                    .also { pathCache[occurrence.folderId] = it }
                occurrence.copy(folderPath = path)
            }
        }

    fun observeFolder(folderId: Long, profileId: Long): Flow<FolderEntry?> =
        repository.getFolder(folderId, profileId)

    /** Resolve a manually selected cover independently of the folder's own media placements. */
    fun observeCoverMedia(mediaId: Long?): Flow<UriMedia?> =
        if (mediaId == null) flowOf(null)
        else repository.getCategoryThumbnailMedia(listOf(mediaId)).map { it.firstOrNull() }

    fun setIncludeDescendantMedia(folderId: Long, profileId: Long, include: Boolean) {
        viewModelScope.launch(IODispatcher) {
            repository.setFolderRecursiveMedia(folderId, profileId, include)
        }
    }

    fun observeAlbumMediaRaw(albumId: Long): Flow<List<UriMedia>> =
        repository.getMediaByAlbumId(albumId).map { it.data.orEmpty() }

    fun observeAlbumMedia(folderId: Long, profileId: Long, albumId: Long): Flow<List<UriMedia>> =
        kotlinx.coroutines.flow.combine(
            repository.getMediaByAlbumId(albumId).map { it.data.orEmpty() },
            repository.getFolderExcludedMedia(folderId, profileId).map { rows -> rows.mapNotNull { it.mediaId }.toSet() },
            if (profileId == com.dot.gallery.domain.model.Profile.ALL_PHOTOS_ID) {
                kotlinx.coroutines.flow.flowOf(emptySet())
            } else {
                repository.getExcludedMediaIdsInProfile(profileId).map { it.toSet() }
            },
            if (profileId == com.dot.gallery.domain.model.Profile.ALL_PHOTOS_ID) {
                kotlinx.coroutines.flow.flowOf(emptySet())
            } else {
                repository.getAlbumIdsInProfile(profileId).map { it.toSet() }
            }
        ) { media, folderExcludedIds, profileExcludedIds, profileAlbumIds ->
            media.filter { item ->
                item.id !in folderExcludedIds &&
                    (profileId == com.dot.gallery.domain.model.Profile.ALL_PHOTOS_ID ||
                        (item.id !in profileExcludedIds && albumId in profileAlbumIds))
            }
        }

    fun excludeMediaFromFolder(folderId: Long, profileId: Long, mediaId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.setFolderMediaExcluded(folderId, profileId, mediaId, true)
        }
    }

    fun observeExcludedMedia(folderId: Long, profileId: Long): Flow<List<UriMedia>> =
        repository.getFolderExcludedMediaItems(folderId, profileId)

    fun includeMediaInFolder(folderId: Long, profileId: Long, mediaId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.setFolderMediaExcluded(folderId, profileId, mediaId, false)
        }
    }

    fun createFolder(
        name: String,
        profileId: Long,
        parentFolderId: Long? = null,
        onCreated: ((Long) -> Unit)? = null,
        onFailed: ((Throwable) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            runCatching {
                repository.createFolder(name, profileId, parentFolderId)
            }.onSuccess { id ->
                onCreated?.invoke(id)
            }.onFailure { error ->
                onFailed?.invoke(error)
            }
        }
    }

    fun setFolderPinned(folderId: Long, profileId: Long, isPinned: Boolean) {
        viewModelScope.launch(IODispatcher) {
            repository.setFolderPinned(folderId, profileId, isPinned)
        }
    }

    fun setFolderCoverMedia(
        folderId: Long,
        profileId: Long,
        mediaId: Long?,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            val updated = repository.setFolderCoverMedia(folderId, profileId, mediaId)
            onComplete?.invoke(updated)
        }
    }

    fun renameFolder(
        folderId: Long,
        profileId: Long,
        name: String,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            onComplete?.invoke(repository.renameFolder(folderId, profileId, name))
        }
    }

    fun moveFolder(
        folderId: Long,
        profileId: Long,
        parentFolderId: Long?,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            onComplete?.invoke(repository.moveFolder(folderId, profileId, parentFolderId))
        }
    }

    /**
     * Call only after the destructive-action confirmation has been accepted.
     */
    fun deleteFolderTree(
        folderId: Long,
        profileId: Long,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            onComplete?.invoke(repository.deleteFolderTree(folderId, profileId))
        }
    }

    suspend fun deleteFolderTreeNow(folderId: Long, profileId: Long): Boolean =
        withContext(IODispatcher) { repository.deleteFolderTree(folderId, profileId) }

    suspend fun getExistingPlacements(
        folderId: Long,
        profileId: Long,
        mediaId: Long
    ): List<FolderEntry> = repository.getFolderMediaPlacementsForMedia(folderId, profileId, mediaId)

    suspend fun getExistingLocations(
        folderId: Long,
        profileId: Long,
        mediaId: Long,
        visibleAlbumIds: Set<Long>? = null
    ): List<FolderDuplicateLocation> {
        val occurrenceCounts = mutableMapOf<Pair<Long, String>, Int>()
        return repository.getFolderMediaOccurrences(folderId, profileId, mediaId)
            .filter { entry ->
                entry.entryType != FolderEntryType.ALBUM ||
                    visibleAlbumIds == null || entry.albumId?.let { it in visibleAlbumIds } == true
            }
            .mapNotNull { entry ->
            val sourceFolderId = entry.folderId ?: return@mapNotNull null
            val path = repository.getFolderPath(sourceFolderId, profileId).joinToString(" > ")
            val key = sourceFolderId to entry.entryType
            val occurrence = (occurrenceCounts[key] ?: 0) + 1
            occurrenceCounts[key] = occurrence
            FolderDuplicateLocation(
                path = path,
                source = if (entry.entryType == FolderEntryType.ALBUM) "Linked album" else "Direct placement",
                entryId = entry.id,
                occurrence = occurrence,
                albumId = entry.albumId
            )
        }
    }

    fun addMediaPlacement(
        folderId: Long,
        profileId: Long,
        mediaId: Long,
        onComplete: ((Long?) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            onComplete?.invoke(repository.addMediaPlacementToFolder(folderId, profileId, mediaId))
        }
    }

    suspend fun addMediaPlacementNow(
        folderId: Long,
        profileId: Long,
        mediaId: Long
    ): Long? = repository.addMediaPlacementToFolder(folderId, profileId, mediaId)

    fun removeMediaPlacement(folderId: Long, profileId: Long, placementId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.removeMediaPlacementFromFolder(folderId, profileId, placementId)
        }
    }

    fun observeAlbumReferences(folderId: Long, profileId: Long): Flow<List<FolderEntry>> =
        repository.getFolderAlbumReferences(folderId, profileId)

    fun addAlbum(
        folderId: Long,
        profileId: Long,
        albumId: Long,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(IODispatcher) {
            onComplete?.invoke(repository.addAlbumToFolder(folderId, profileId, albumId))
        }
    }

    suspend fun addAlbumNow(
        folderId: Long,
        profileId: Long,
        albumId: Long
    ): Boolean = repository.addAlbumToFolder(folderId, profileId, albumId)

    fun observeCollectionReferences(folderId: Long, profileId: Long): Flow<List<FolderEntry>> =
        repository.getFolderCollectionReferences(folderId, profileId)

    fun observeGroupReferences(folderId: Long, profileId: Long): Flow<List<FolderEntry>> =
        repository.getFolderGroupReferences(folderId, profileId)

    suspend fun addCollectionNow(folderId: Long, profileId: Long, collectionId: Long): Boolean =
        repository.addCollectionToFolder(folderId, profileId, collectionId)

    suspend fun addGroupNow(folderId: Long, profileId: Long, groupId: Long): Boolean =
        repository.addGroupToFolder(folderId, profileId, groupId)

    fun removeCollection(folderId: Long, profileId: Long, entryId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.removeCollectionFromFolder(folderId, profileId, entryId)
        }
    }

    fun removeGroup(folderId: Long, profileId: Long, entryId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.removeGroupFromFolder(folderId, profileId, entryId)
        }
    }

    fun removeAlbum(folderId: Long, profileId: Long, entryId: Long) {
        viewModelScope.launch(IODispatcher) {
            repository.removeAlbumFromFolder(folderId, profileId, entryId)
        }
    }
}
