/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.presentation.folders

import android.net.Uri
import android.content.ContentUris
import android.provider.MediaStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.dot.gallery.core.activeDataStore
import com.dot.gallery.core.logging.printInfo
import com.dot.gallery.core.logging.printWarning
import com.dot.gallery.data.mediastore.queries.MediaUriFlow
import com.dot.gallery.feature.vault.utils.VaultPasswordManager
import com.dot.gallery.feature.vault.utils.rememberBiometricState
import com.dot.gallery.feature.vault.domain.model.VerifyResult
import com.dot.gallery.feature.vault.domain.model.VaultAuthType
import kotlin.uuid.Uuid
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.dot.gallery.core.ui.util.rememberActivityResult
import com.dot.gallery.core.util.SdkCompat
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.rememberCoroutineScope
import com.dot.gallery.app.presentation.picker.FolderPickerActivityContract
import com.dot.gallery.app.presentation.picker.PickerActivityContract
import com.dot.gallery.app.presentation.albumtimeline.components.SlideshowOptionsSheet
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.dot.gallery.core.Settings.Misc.rememberGridSize
import com.dot.gallery.core.Settings.Misc.rememberMosaicGridSize
import com.dot.gallery.core.ui.settings.rememberPreference
import com.dot.gallery.core.presentation.components.FilterKind
import com.dot.gallery.domain.model.LastSort
import com.dot.gallery.domain.settings.SettingsKeys
import com.dot.gallery.domain.util.OrderType
import com.dot.gallery.ui.theme.GalleryChrome
import com.dot.gallery.core.LocalEventHandler
import com.dot.gallery.core.LocalMediaDistributor
import com.dot.gallery.core.LocalMediaSelector
import com.dot.gallery.core.ui.util.rememberAppBottomSheetState
import com.dot.gallery.feature.albums.AlbumsViewModel
import com.dot.gallery.feature.albums.ui.FolderAlbumsViewContent
import com.dot.gallery.feature.albums.ui.collections.CollectionViewContent
import com.dot.gallery.feature.albums.ui.collections.CollectionComponent
import com.dot.gallery.feature.albums.ui.collections.CollectionRowComponent
import com.dot.gallery.feature.albums.ui.collections.CollectionSheet
import com.dot.gallery.feature.albums.ui.collections.DeleteCollectionSheet
import com.dot.gallery.feature.albums.ui.collections.CollectionThumbnailModel
import com.dot.gallery.feature.albums.ui.collections.CollectionViewModel
import com.dot.gallery.feature.albums.ui.components.AlbumGroupComponent
import com.dot.gallery.feature.albums.ui.components.AlbumGroupRowComponent
import com.dot.gallery.feature.albums.ui.components.AlbumGroupSheet
import com.dot.gallery.feature.albums.ui.components.DeleteGroupSheet
import com.dot.gallery.domain.model.CollectionWithCount
import com.dot.gallery.domain.model.AlbumGroupWithAlbums
import com.dot.gallery.core.navigate
import com.dot.gallery.core.presentation.util.Screen
import com.dot.gallery.core.presentation.components.MediaImage
import com.dot.gallery.core.presentation.components.OptionItem
import com.dot.gallery.core.presentation.components.OptionLayoutStyle
import com.dot.gallery.core.presentation.components.OptionSheet
import com.dot.gallery.core.presentation.components.SelectionSheet
import com.dot.gallery.core.presentation.components.SelectionBarColumn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Delete
import com.dot.gallery.data.model.MediaMetadataState
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.model.Media
import com.dot.gallery.domain.model.MediaState
import com.dot.gallery.domain.model.MediaItem
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dot.gallery.app.presentation.profiles.ProfileViewModel
import com.dot.gallery.app.presentation.profiles.ProfileTargetAction
import com.dot.gallery.app.presentation.profiles.ProfileTargetSheet
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.domain.model.Album
import com.dot.gallery.feature.albums.ui.folders.FolderDuplicateLocation
import com.dot.gallery.feature.albums.ui.folders.FolderViewModel
import com.dot.gallery.injection.injectViewModel
import com.dot.gallery.feature.albums.ui.collections.isSelectableCollectionAlbumId
import com.dot.gallery.feature.albums.ui.components.AlbumOptionThumbnail

/** Folder media, active covers, and linked albums use the gallery's native detail presentation. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
// [run-refrapro-check] Compile folder-only visibility, profile actions, and media viewer fixes.
@Composable
fun FoldersScreen(
    initialFolderId: Long? = null,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
) {
    val folderViewModel = injectViewModel<FolderViewModel> { folderViewModel }
    val collectionViewModel = injectViewModel<CollectionViewModel> { collectionViewModel }
    val albumsViewModel = injectViewModel<AlbumsViewModel> { albumsViewModel }
    val mediaDistributor = LocalMediaDistributor.current
    val mediaSelector = LocalMediaSelector.current
    val selectedMediaIds by mediaSelector.selectedMedia.collectAsStateWithLifecycle()
    val allCollections by collectionViewModel.collectionsWithCount.collectAsStateWithLifecycle()
    val albumsState by mediaDistributor.albumsFlow.collectAsStateWithLifecycle()
    val eventHandler = LocalEventHandler.current
    val context = LocalContext.current
    val emptyMetadataState = remember { mutableStateOf(MediaMetadataState()) }
    val profileViewModel = injectViewModel<ProfileViewModel> { profileViewModel }
    val profileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    suspend fun deleteFolderAndProfileCopies(rootFolderId: Long, sourceProfileId: Long): Boolean {
        suspend fun collectSubtree(profile: Long, rootId: Long): Set<Long> {
            val all = folderViewModel.getAllFolders(profile)
            val found = mutableSetOf(rootId)
            var frontier = setOf(rootId)
            while (frontier.isNotEmpty()) {
                val next = all.filter { it.parentFolderId != null && it.parentFolderId in frontier }
                    .map { it.id }.toSet() - found
                found.addAll(next)
                frontier = next
            }
            return found
        }

        val sourceFolderIds = collectSubtree(sourceProfileId, rootFolderId)
        val preferenceKeys = sourceFolderIds.map { sourceId ->
            stringSetPreferencesKey("folder_profile_copies_${sourceProfileId}_${sourceId}")
        }
        val storedPreferences = context.activeDataStore.data.first()
        val copyRoots = mutableSetOf<Pair<Long, Long>>()
        preferenceKeys.forEach { key ->
            storedPreferences[key].orEmpty().forEach { value ->
                val parts = value.split(':', limit = 2)
                val targetId = parts.getOrNull(0)?.toLongOrNull()
                val copiedId = parts.getOrNull(1)?.toLongOrNull()
                if (targetId != null && copiedId != null) copyRoots += targetId to copiedId
            }
        }

        val copiedFolderIds = mutableSetOf<Long>()
        copyRoots.forEach { (targetProfileId, copiedRootId) ->
            copiedFolderIds += collectSubtree(targetProfileId, copiedRootId)
            val exists = folderViewModel.observeFolder(copiedRootId, targetProfileId).first() != null
            if (exists && !folderViewModel.deleteFolderTreeNow(copiedRootId, targetProfileId)) {
                printWarning("FOLDER_DELETE_PROFILE_COPY_FAILED sourceFolderId=$rootFolderId targetProfileId=$targetProfileId copiedFolderId=$copiedRootId")
                return false
            }
        }

        val sourceExists = folderViewModel.observeFolder(rootFolderId, sourceProfileId).first() != null
        if (sourceExists && !folderViewModel.deleteFolderTreeNow(rootFolderId, sourceProfileId)) {
            printWarning("FOLDER_DELETE_FAILED folderId=$rootFolderId profileId=$sourceProfileId")
            return false
        }
        context.activeDataStore.edit { prefs ->
            preferenceKeys.forEach { key -> prefs[key] = emptySet() }
            val removedIds = sourceFolderIds + copiedFolderIds
            prefs[stringSetPreferencesKey("locked_folder_ids")] =
                prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() -
                    removedIds.map(Long::toString).toSet()
        }
        printInfo("FOLDER_DELETE_COMPLETE folderId=$rootFolderId profileId=$sourceProfileId descendants=${sourceFolderIds.size - 1} profileCopies=${copyRoots.size}")
        return true
    }
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    var showAlbumProfileTargetSheet by rememberSaveable { mutableStateOf(false) }
    var albumProfileTargetAction by rememberSaveable { mutableStateOf(ProfileTargetAction.ADD) }
    var pendingProfileAlbumIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var initiallySelectedAlbumProfileIds by remember { mutableStateOf(emptySet<Long>()) }
    var folderProfileTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var showFolderProfileTargetSheet by rememberSaveable { mutableStateOf(false) }
    var folderProfileTargetAction by rememberSaveable { mutableStateOf(ProfileTargetAction.ADD) }
    var initiallySelectedFolderProfileIds by remember { mutableStateOf(emptySet<Long>()) }
    var folderSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedFolderIds by remember { mutableStateOf(emptySet<Long>()) }
    var showDeleteSelectedFoldersDialog by rememberSaveable { mutableStateOf(false) }
    var selectedFolderDeleteError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showFolderProfileTargetSheet, folderProfileTarget, folderProfileTargetAction) {
        val target = folderProfileTarget
        initiallySelectedFolderProfileIds = if (showFolderProfileTargetSheet && target != null) {
            val key = stringSetPreferencesKey("folder_profile_copies_${profileId}_${target.id}")
            val copies = context.activeDataStore.data.first()[key].orEmpty()
            val profileIds = copies.mapNotNull { it.substringBefore(':').toLongOrNull() }.toSet()
            if (folderProfileTargetAction == ProfileTargetAction.ADD &&
                profileId == com.dot.gallery.domain.model.Profile.ALL_PHOTOS_ID
            ) profileIds + profileId else profileIds
        } else emptySet()
    }

    LaunchedEffect(showAlbumProfileTargetSheet, pendingProfileAlbumIds, profiles, albumProfileTargetAction) {
        initiallySelectedAlbumProfileIds = if (showAlbumProfileTargetSheet) {
            if (albumProfileTargetAction == ProfileTargetAction.ADD) {
                profileViewModel.profilesContainingAllAlbums(pendingProfileAlbumIds)
            } else {
                profileViewModel.profilesContainingAlbums(pendingProfileAlbumIds)
            }
        } else emptySet()
    }
    val visibleAlbums by remember(profileId) { profileViewModel.albumsInProfile(profileId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val visibleMediaIds by remember(profileId) { profileViewModel.mediaIdsInProfile(profileId) }
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val visibleAlbumIds = remember(visibleAlbums) { visibleAlbums.map { it.id }.toSet() }
    // [run-refrapro-check] Exercise the inverse album visibility action and persistence.
    // Carry decrypted capture timestamps through UriMedia before Timeline indexing.
    val folderOnlyAlbumIds by remember(profileId) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("folder_only_album_ids_$profileId")]
                .orEmpty().mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    var parentFolderId by rememberSaveable { mutableStateOf<Long?>(initialFolderId) }
    var parentFolderName by rememberSaveable { mutableStateOf<String?>(null) }
    // [run-refrapro-check] Preserve the parent folder's active tab across nested navigation.
    var folderNavigationStack by remember { mutableStateOf<List<Pair<FolderEntry, Int>>>(emptyList()) }
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showContentsSortMenu by remember { mutableStateOf(false) }
    var showContentAddMenu by remember { mutableStateOf(false) }
    var folderSortMode by rememberSaveable { mutableStateOf("NAME") }
    var folderSortAscending by rememberSaveable { mutableStateOf(true) }
    var folderMediaSort by rememberPreference(SettingsKeys.albumMediaSort)
    val folderGridScrolling = remember { mutableStateOf(false) }
    var folderDisplayMode by rememberSaveable { mutableStateOf("GRID") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<FolderEntry?>(null) }
    var folderDeleteError by remember { mutableStateOf(false) }
    var pendingFolderCoverId by rememberSaveable { mutableStateOf<Long?>(null) }
    var folderOnlyMediaTarget by remember { mutableStateOf<UriMedia?>(null) }
    // Long-press on folder media uses this same scoped-only visibility action in grid and album views.
    val folderOnlyMediaSheetState = rememberAppBottomSheetState()
    val scope = rememberCoroutineScope()
    val folderCoverPicker = rememberLauncherForActivityResult(
        contract = PickerActivityContract(mediaType = "image/*", allowMultiple = false)
    ) { selectedUris ->
        val selectedUriText = selectedUris.firstOrNull()
        val selectedUri = selectedUriText?.let(Uri::parse)
        val targetFolderId = pendingFolderCoverId
        // MediaStore lookup is a Flow operation; resolve it asynchronously from the picker callback.
        scope.launch {
            val selectedMediaId = selectedUri?.let { uri ->
                runCatching {
                    MediaUriFlow(
                        contentResolver = context.contentResolver,
                        uris = listOf(uri),
                        onlyMatchingUris = true
                    ).flowData().firstOrNull()?.firstOrNull()?.id
                }.getOrNull() ?: runCatching {
                    // The in-app picker returns MediaStore item URIs. Keep a direct ID
                    // fallback for providers whose query flow omits an otherwise valid row.
                    ContentUris.parseId(uri)
                }.getOrNull()
            }
            if (targetFolderId != null && selectedMediaId != null) {
                folderViewModel.setFolderCoverMedia(targetFolderId, profileId, selectedMediaId) { updated ->
                    if (updated) {
                        printInfo("FOLDER_COVER_UPDATE_SUCCESS folderId=$targetFolderId profileId=$profileId mediaId=$selectedMediaId")
                    } else {
                        printWarning("FOLDER_COVER_UPDATE_REJECTED folderId=$targetFolderId profileId=$profileId mediaId=$selectedMediaId")
                    }
                }
            } else {
                printWarning(
                    "FOLDER_COVER_PICK_FAILED folderId=$targetFolderId profileId=$profileId " +
                        "uri=$selectedUriText resolvedMediaId=$selectedMediaId"
                )
            }
            pendingFolderCoverId = null
        }
    }
    var showAlbumDialog by remember { mutableStateOf(false) }
    var selectedFolderAlbumIds by remember { mutableStateOf(emptySet<Long>()) }
    var selectedFolderMediaIds by remember { mutableStateOf(emptySet<Long>()) }
    var showAddToFolderSheet by rememberSaveable { mutableStateOf(false) }
    var pendingFolderTargetMediaIds by remember { mutableStateOf(emptyList<Long>()) }
    var albumToBrowse by remember { mutableStateOf<Album?>(null) }
    var pendingMediaIds by remember { mutableStateOf(emptyList<Long>()) }
    var folderName by rememberSaveable { mutableStateOf("") }
    var renameFolderTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var renameFolderName by rememberSaveable { mutableStateOf("") }
    var moveFolderTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var moveDestinations by remember { mutableStateOf(emptyList<FolderEntry>()) }
    var moveFailed by remember { mutableStateOf(false) }
    var duplicateMediaId by remember { mutableStateOf<Long?>(null) }
    var duplicatePlacements by remember { mutableStateOf(emptyList<FolderDuplicateLocation>()) }
    var showMediaProfileError by remember { mutableStateOf(false) }
    var showLinkCollectionsDialog by remember { mutableStateOf(false) }
    var showLinkGroupsDialog by remember { mutableStateOf(false) }
    var albumToAddToFolder by remember { mutableStateOf<Album?>(null) }
    var albumFolderDestinations by remember { mutableStateOf(emptyList<FolderEntry>()) }
    var showAlbumFolderDestinationDialog by rememberSaveable { mutableStateOf(false) }
    var selectedCollectionIds by remember { mutableStateOf(emptySet<Long>()) }
    var selectedGroupIds by remember { mutableStateOf(emptySet<Long>()) }
    var collectionSheetMode by remember { mutableStateOf("create") }
    var renameCollectionTarget by remember { mutableStateOf<CollectionWithCount?>(null) }
    var deleteCollectionTarget by remember { mutableStateOf<CollectionWithCount?>(null) }
    var groupSheetMode by remember { mutableStateOf("create") }
    var renameGroupTarget by remember { mutableStateOf<AlbumGroupWithAlbums?>(null) }
    var deleteGroupTarget by remember { mutableStateOf<AlbumGroupWithAlbums?>(null) }
    val collectionSheetState = rememberAppBottomSheetState()
    val deleteCollectionSheetState = rememberAppBottomSheetState()
    val groupSheetState = rememberAppBottomSheetState()
    val deleteGroupSheetState = rememberAppBottomSheetState()
    // Persist each folder's active tab so returning from a nested album restores the Albums tab.
    val folderTabKey = remember(profileId, parentFolderId) {
        intPreferencesKey("folder_selected_tab_${profileId}_${parentFolderId ?: 0L}")
    }
    LaunchedEffect(profileId, parentFolderId) {
        selectedTab = context.activeDataStore.data.first()[folderTabKey]?.coerceIn(0, 1) ?: 0
    }
    val setFolderTab: (Int) -> Unit = { tab ->
        selectedTab = tab.coerceIn(0, 1)
        scope.launch {
            context.activeDataStore.edit { prefs -> prefs[folderTabKey] = selectedTab }
        }
    }
    val albumTrashResult = rememberActivityResult()
    val startFolderMultiSelect: (FolderEntry) -> Unit = { folder ->
        folderSelectionMode = true
        selectedFolderIds = setOf(folder.id)
    }
    val toggleFolderSelection: (FolderEntry) -> Unit = { folder ->
        selectedFolderIds = if (folder.id in selectedFolderIds) {
            selectedFolderIds - folder.id
        } else {
            selectedFolderIds + folder.id
        }
        if (selectedFolderIds.isEmpty()) folderSelectionMode = false
    }
    val requestFolderProfileAction: (FolderEntry, ProfileTargetAction) -> Unit = { folder, action ->
        folderProfileTarget = folder
        folderProfileTargetAction = action
        showFolderProfileTargetSheet = true
    }
    val confirmFolderProfileAction: (List<Long>) -> Unit = { targetProfileIds ->
        val sourceFolder = folderProfileTarget
        if (sourceFolder != null) scope.launch {
            val key = stringSetPreferencesKey("folder_profile_copies_${profileId}_${sourceFolder.id}")
            val rawCopies = context.activeDataStore.data.first()[key].orEmpty()
            val copies = rawCopies.mapNotNull { value ->
                val parts = value.split(':', limit = 2)
                val targetId = parts.getOrNull(0)?.toLongOrNull()
                val copyId = parts.getOrNull(1)?.toLongOrNull()
                if (targetId != null && copyId != null) targetId to copyId else null
            }.toMap().toMutableMap()

            if (folderProfileTargetAction == ProfileTargetAction.ADD) {
                val allSourceFolders = folderViewModel.getAllFolders(profileId)
                val sourceFolderIds = mutableSetOf(sourceFolder.id)
                var frontier = setOf(sourceFolder.id)
                while (frontier.isNotEmpty()) {
                    val next = allSourceFolders
                        .filter { it.parentFolderId != null && it.parentFolderId in frontier }
                        .map { it.id }
                        .toSet() - sourceFolderIds
                    sourceFolderIds.addAll(next)
                    frontier = next
                }
                val mediaIds = folderViewModel.observeRecursiveMedia(sourceFolder.id, profileId)
                    .first().map { it.media.id }.distinct()
                val albumIds = sourceFolderIds.flatMap { id ->
                    folderViewModel.observeAlbumReferences(id, profileId).first().mapNotNull { it.albumId }
                }.distinct()

                targetProfileIds.filterNot { it == profileId }.forEach { targetId ->
                    if (targetId !in copies) {
                        profileViewModel.addMediaListToProfileNow(targetId, mediaIds)
                        profileViewModel.addAlbumsToProfileNow(targetId, albumIds)
                        folderViewModel.copyFolderTreeToProfile(sourceFolder.id, profileId, targetId)
                            ?.let { copies[targetId] = it }
                    }
                }
            } else {
                val removedCopyIds = mutableSetOf<Long>()
                targetProfileIds.forEach { targetId ->
                    copies.remove(targetId)?.let { copiedFolderId ->
                        removedCopyIds += copiedFolderId
                        folderViewModel.deleteFolderTree(copiedFolderId, targetId)
                    }
                }
                context.activeDataStore.edit { prefs ->
                    prefs[stringSetPreferencesKey("locked_folder_ids")] =
                        prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() -
                            removedCopyIds.map(Long::toString).toSet()
                }
            }

            context.activeDataStore.edit { prefs ->
                prefs[key] = copies.map { (targetId, copyId) -> "$targetId:$copyId" }.toSet()
            }
            showFolderProfileTargetSheet = false
            folderProfileTarget = null
        }
    }
    val slideshowSheetState = rememberAppBottomSheetState()
    var slideshowStartId by remember { mutableStateOf<Long?>(null) }
    val mediaPicker = rememberLauncherForActivityResult(
        contract = FolderPickerActivityContract()
    ) { result ->
        scope.launch {
            val folderId = parentFolderId ?: return@launch
            val albumIds = result.albumIds.distinct()
            albumIds.forEach { albumId ->
                folderViewModel.addAlbumNow(folderId, profileId, albumId)
            }
            val mediaAlreadyInSelectedAlbums = albumIds.flatMap { albumId ->
                runCatching {
                    folderViewModel.observeAlbumMediaRaw(albumId).first().map { it.id }
                }.getOrDefault(emptyList())
            }.toSet()
            val selectedMediaIds = result.mediaUris.mapNotNull { rawUri ->
                val uri = Uri.parse(rawUri)
                val queriedId = runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(MediaStore.MediaColumns._ID),
                        null,
                        null,
                        null
                    )?.use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
                }.getOrNull()
                queriedId
                    ?: runCatching { ContentUris.parseId(uri) }.getOrNull()
                    ?: uri.lastPathSegment?.toLongOrNull()
            }.distinct()
            if (result.mediaUris.isNotEmpty() && selectedMediaIds.isEmpty()) {
                showMediaProfileError = true
            }
            pendingMediaIds = selectedMediaIds.filterNot { it in mediaAlreadyInSelectedAlbums }
        }
    }

    val folders by remember(profileId, parentFolderId) {
        folderViewModel.observeFolders(profileId, parentFolderId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentFolder by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeFolder(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)
    val recursiveMedia by remember(parentFolderId, profileId) {
        if (parentFolderId != null) folderViewModel.observeRecursiveMedia(parentFolderId!!, profileId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val directMedia by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeDirectMedia(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val placements by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeMediaPlacements(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val albumReferences by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeAlbumReferences(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val collectionReferences by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeCollectionReferences(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val groupReferences by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeGroupReferences(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val lockedCollectionIds by remember(context) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("locked_collection_ids")].orEmpty()
                .mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    val lockedGroupIds by remember(context) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("locked_group_ids")].orEmpty()
                .mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    // [run-refrapro-check] Validate persistent folder locking and gated folder navigation.
    // Folder options and nested navigation regression build.
    // [run-refrapro-check] Verify locked-folder indicator and context-menu integration.
    val lockedFolderIds by remember(context) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty()
                .mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    var pendingContentLock by remember { mutableStateOf<PendingFolderContentLock?>(null) }
    var pendingBiometricOpen by remember { mutableStateOf<(() -> Unit)?>(null) }
    var contentLockPassword by rememberSaveable { mutableStateOf("") }
    var contentLockPasswordConfirm by rememberSaveable { mutableStateOf("") }
    var contentLockError by rememberSaveable { mutableStateOf("") }
    val contentBiometricState = rememberBiometricState(
        title = "Biometric authentication",
        subtitle = "Unlock this protected collection or group",
        onSuccess = {
            pendingContentLock?.onAuthorized()
            pendingBiometricOpen?.invoke()
            pendingContentLock = null
            pendingBiometricOpen = null
            contentLockPassword = ""
            contentLockPasswordConfirm = ""
            contentLockError = ""
        },
        onFailed = {
            pendingBiometricOpen = null
            contentLockError = "Authentication failed. Try again."
        }
    )
    val openCollection: (CollectionWithCount) -> Unit = { item ->
        val navigate = { eventHandler.navigate(Screen.CollectionViewScreen.collectionId(item.collection.id)) }
        if (item.collection.id !in lockedCollectionIds) {
            navigate()
        } else {
            scope.launch {
                val credentialId = folderContentCredentialUuid("collection", item.collection.id)
                contentLockPassword = ""
                contentLockPasswordConfirm = ""
                contentLockError = ""
                if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId = credentialId,
                        title = item.collection.label,
                        isSetting = false,
                        onAuthorized = navigate
                    )
                } else if (contentBiometricState.isSupported) {
                    pendingBiometricOpen = navigate
                    contentBiometricState.authenticate()
                } else {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId = credentialId,
                        title = item.collection.label,
                        isSetting = true,
                        onAuthorized = navigate
                    )
                }
            }
        }
    }
    val openGroup: (AlbumGroupWithAlbums) -> Unit = { item ->
        val navigate = { eventHandler.navigate(Screen.AlbumGroupViewScreen.groupId(item.group.id)) }
        if (item.group.id !in lockedGroupIds) {
            navigate()
        } else {
            scope.launch {
                val credentialId = folderContentCredentialUuid("group", item.group.id)
                contentLockPassword = ""
                contentLockPasswordConfirm = ""
                contentLockError = ""
                if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId = credentialId,
                        title = item.group.label,
                        isSetting = false,
                        onAuthorized = navigate
                    )
                } else if (contentBiometricState.isSupported) {
                    pendingBiometricOpen = navigate
                    contentBiometricState.authenticate()
                } else {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId = credentialId,
                        title = item.group.label,
                        isSetting = true,
                        onAuthorized = navigate
                    )
                }
            }
        }
    }
    val toggleCollectionLock: (CollectionWithCount) -> Unit = { item ->
        val id = item.collection.id
        val credentialId = folderContentCredentialUuid("collection", id)
        val unlock: () -> Unit = {
            scope.launch {
                context.activeDataStore.edit { prefs ->
                    prefs[stringSetPreferencesKey("locked_collection_ids")] =
                        prefs[stringSetPreferencesKey("locked_collection_ids")].orEmpty() - id.toString()
                }
                VaultPasswordManager.clearVaultSecrets(context, credentialId)
            }
        }
        if (id in lockedCollectionIds) {
            scope.launch {
                if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId, item.collection.label, isSetting = false, onAuthorized = unlock
                    )
                } else if (contentBiometricState.isSupported) {
                    pendingBiometricOpen = unlock
                    contentBiometricState.authenticate()
                } else {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId, item.collection.label, isSetting = true, onAuthorized = unlock
                    )
                }
            }
        } else {
            pendingContentLock = PendingFolderContentLock(
                credentialId, item.collection.label, isSetting = true
            ) {
                scope.launch {
                    context.activeDataStore.edit { prefs ->
                        prefs[stringSetPreferencesKey("locked_collection_ids")] =
                            prefs[stringSetPreferencesKey("locked_collection_ids")].orEmpty() + id.toString()
                    }
                }
            }
        }
        contentLockPassword = ""
        contentLockPasswordConfirm = ""
        contentLockError = ""
    }
    val toggleGroupLock: (AlbumGroupWithAlbums) -> Unit = { item ->
        val id = item.group.id
        val credentialId = folderContentCredentialUuid("group", id)
        val unlock: () -> Unit = {
            scope.launch {
                context.activeDataStore.edit { prefs ->
                    prefs[stringSetPreferencesKey("locked_group_ids")] =
                        prefs[stringSetPreferencesKey("locked_group_ids")].orEmpty() - id.toString()
                }
                VaultPasswordManager.clearVaultSecrets(context, credentialId)
            }
        }
        if (id in lockedGroupIds) {
            scope.launch {
                if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId, item.group.label, isSetting = false, onAuthorized = unlock
                    )
                } else if (contentBiometricState.isSupported) {
                    pendingBiometricOpen = unlock
                    contentBiometricState.authenticate()
                } else {
                    pendingContentLock = PendingFolderContentLock(
                        credentialId, item.group.label, isSetting = true, onAuthorized = unlock
                    )
                }
            }
        } else {
            pendingContentLock = PendingFolderContentLock(
                credentialId, item.group.label, isSetting = true
            ) {
                scope.launch {
                    context.activeDataStore.edit { prefs ->
                        prefs[stringSetPreferencesKey("locked_group_ids")] =
                            prefs[stringSetPreferencesKey("locked_group_ids")].orEmpty() + id.toString()
                    }
                }
            }
        }
        contentLockPassword = ""
        contentLockPasswordConfirm = ""
        contentLockError = ""
    }
        val toggleFolderLock: (FolderEntry) -> Unit = { item ->
        val id = item.id
        val credentialId = folderContentCredentialUuid("folder", id)
        val unlock: () -> Unit = {
            scope.launch {
                context.activeDataStore.edit { prefs ->
                    prefs[stringSetPreferencesKey("locked_folder_ids")] =
                        prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() - id.toString()
                }
                VaultPasswordManager.clearVaultSecrets(context, credentialId)
            }
        }
        if (id in lockedFolderIds) {
            scope.launch {
                if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                    pendingContentLock = PendingFolderContentLock(credentialId, item.name.orEmpty(), isSetting = false, onAuthorized = unlock)
                } else if (contentBiometricState.isSupported) {
                    pendingBiometricOpen = unlock
                    contentBiometricState.authenticate()
                } else {
                    pendingContentLock = PendingFolderContentLock(credentialId, item.name.orEmpty(), isSetting = true, onAuthorized = unlock)
                }
            }
        } else {
            pendingContentLock = PendingFolderContentLock(credentialId, item.name.orEmpty(), isSetting = true) {
                scope.launch {
                    context.activeDataStore.edit { prefs ->
                        prefs[stringSetPreferencesKey("locked_folder_ids")] =
                            prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() + id.toString()
                    }
                }
            }
        }
        contentLockPassword = ""
        contentLockPasswordConfirm = ""
        contentLockError = ""
    }
    val openFolder: (FolderEntry) -> Unit = { item ->
        val navigate = {
            if (parentFolderId == null) folderNavigationStack = emptyList()
            else currentFolder?.let { folderNavigationStack = folderNavigationStack + (it to selectedTab) }
            parentFolderId = item.id
            parentFolderName = item.name
        }
        if (item.id !in lockedFolderIds) navigate()
        else scope.launch {
            val credentialId = folderContentCredentialUuid("folder", item.id)
            contentLockPassword = ""
            contentLockPasswordConfirm = ""
            contentLockError = ""
            if (VaultPasswordManager.hasCustomPassword(context, credentialId)) {
                pendingContentLock = PendingFolderContentLock(credentialId, item.name.orEmpty(), isSetting = false, onAuthorized = navigate)
            } else if (contentBiometricState.isSupported) {
                pendingBiometricOpen = navigate
                contentBiometricState.authenticate()
            } else {
                pendingContentLock = PendingFolderContentLock(credentialId, item.name.orEmpty(), isSetting = true, onAuthorized = navigate)
            }
        }
    }
val linkedCollectionIds = remember(collectionReferences) {
        collectionReferences.mapNotNull { it.mediaId }.toSet()
    }
    val linkedGroupIds = remember(groupReferences) {
        groupReferences.mapNotNull { it.albumId }.toSet()
    }
    val folderCollections = remember(
        allCollections, linkedCollectionIds, folderSortMode, folderSortAscending
    ) {
        val linked = allCollections.filter { it.collection.id in linkedCollectionIds }
        val sorted = if (folderSortMode == "DATE") {
            linked.sortedBy { it.collection.updatedAt }
        } else {
            linked.sortedBy { it.collection.label.lowercase() }
        }
        (if (folderSortAscending) sorted else sorted.reversed())
            .sortedByDescending { it.collection.isPinned }
    }
    val folderGroups = remember(
        albumsState.albumGroups, linkedGroupIds, visibleAlbumIds, lockedGroupIds, folderSortMode, folderSortAscending
    ) {
        val linked = albumsState.albumGroups
            .filter { it.group.id in linkedGroupIds }
            .map { group ->
                group.copy(
                    albums = if (group.group.id in lockedGroupIds) emptyList()
                    else group.albums.filter { it.id in visibleAlbumIds }
                )
            }
        val sorted = if (folderSortMode == "DATE") linked.sortedBy { it.group.timestamp }
        else linked.sortedBy { it.group.label.lowercase() }
        if (folderSortAscending) sorted else sorted.reversed()
    }
    val availableCollections = remember(allCollections, linkedCollectionIds) {
        allCollections.filterNot { it.collection.id in linkedCollectionIds }
    }
    val availableGroups = remember(albumsState.albumGroups, linkedGroupIds) {
        albumsState.albumGroups.filterNot { it.group.id in linkedGroupIds }
    }
    val albumBrowseMedia by remember(albumToBrowse?.id) {
        albumToBrowse?.let { folderViewModel.observeAlbumMediaRaw(it.id) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val visibleAlbumBrowseMedia = albumBrowseMedia.filter { it.id in visibleMediaIds }

    val excludedMedia by remember(parentFolderId, profileId) {
        parentFolderId?.let { folderViewModel.observeExcludedMedia(it, profileId) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val childFolders by remember(profileId, parentFolderId) {
        parentFolderId?.let { folderViewModel.observeFolders(profileId, it) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val visibleRecursiveMedia = remember(recursiveMedia, visibleMediaIds, visibleAlbumIds) {
        recursiveMedia.filter { occurrence ->
            occurrence.media.id in visibleMediaIds &&
                (occurrence.sourceAlbumId == null || occurrence.sourceAlbumId in visibleAlbumIds)
        }
    }
    val visibleAlbumReferences = albumReferences.filter { it.albumId?.let { albumId -> albumId in visibleAlbumIds } == true }
    val linkedFolderAlbums = remember(visibleAlbumReferences, visibleAlbums, folderSortMode, folderSortAscending) {
        val linked = visibleAlbumReferences.mapNotNull { reference ->
            visibleAlbums.firstOrNull { it.id == reference.albumId }
        }
        val sorted = if (folderSortMode == "DATE") linked.sortedBy { it.timestamp }
        else linked.sortedBy { it.label.lowercase() }
        if (folderSortAscending) sorted else sorted.reversed()
    }
    val visibleExcludedMedia = remember(excludedMedia, visibleMediaIds, folderSortMode, folderSortAscending) {
        val filtered = excludedMedia.filter { it.id in visibleMediaIds }
        val sorted = if (folderSortMode == "DATE") filtered.sortedBy { it.timestamp }
        else filtered.sortedBy { it.label.lowercase() }
        if (folderSortAscending) sorted else sorted.reversed()
    }
    val visibleDirectPlacements = remember(
        placements, directMedia, visibleMediaIds, folderSortMode, folderSortAscending
    ) {
        val filtered = placements.zip(directMedia).filter { (_, media) -> media.id in visibleMediaIds }
        val sorted = if (folderSortMode == "DATE") {
            filtered.sortedBy { it.second.timestamp }
        } else filtered.sortedBy { it.second.label.lowercase() }
        if (folderSortAscending) sorted else sorted.reversed()
    }
    val folderSelectionMedia = remember(
        visibleRecursiveMedia, visibleExcludedMedia, folderMediaSort,
        currentFolder?.includeDescendantMedia, parentFolderId
    ) {
        val scopedOccurrences = visibleRecursiveMedia.filter { occurrence ->
            currentFolder?.includeDescendantMedia == true || occurrence.folderId == parentFolderId
        }
        val combined = (scopedOccurrences.map { it.media } + visibleExcludedMedia)
            .distinctBy { it.id }
        val sorted = when (folderMediaSort.kind) {
            FilterKind.DATE, FilterKind.DATE_MODIFIED -> combined.sortedBy { it.timestamp }
            FilterKind.NAME -> combined.sortedBy { it.label.lowercase() }
            FilterKind.CUSTOM -> combined
        }
        if (folderMediaSort.orderType == OrderType.Descending) sorted.reversed() else sorted
    }
    // CollectionViewContent renders MediaItem lists, not the raw media list alone.
    // Supplying only media/pagerMedia leaves its mapped grid empty, so direct folder
    // placements were stored successfully but never appeared in the Photos tab.
    val folderMappedMedia = remember(folderSelectionMedia) {
        folderSelectionMedia.map { media ->
            MediaItem.MediaViewItem(
                key = "folder_media_${media.id}",
                media = media,
            )
        }
    }
    val folderSelectionMediaState = remember(folderSelectionMedia, folderMappedMedia) {
        MediaState(
            media = folderSelectionMedia,
            pagerMedia = folderSelectionMedia,
            mappedMedia = folderMappedMedia,
            mappedMediaWithMonthly = folderMappedMedia,
            mappedMediaWithYearly = folderMappedMedia,
            isLoading = false,
        )
    }
    val folderGridMediaState = rememberUpdatedState(folderSelectionMediaState)
    val selectedFolderMedia = remember(folderSelectionMediaState, selectedMediaIds) {
        folderSelectionMediaState.media.filter { it.id in selectedMediaIds }.toMutableStateList()
    }
    val sortedFolders = remember(folders, folderSortMode, folderSortAscending) {
        val sorted = when (folderSortMode) {
            "DATE" -> folders.sortedBy { it.createdAt }
            else -> folders.sortedBy { it.name.orEmpty().lowercase() }
        }
        (if (folderSortAscending) sorted else sorted.reversed()).sortedByDescending { it.isPinned }
    }
    val sortedChildFolders = remember(childFolders, folderSortMode, folderSortAscending) {
        val sorted = when (folderSortMode) {
            "DATE" -> childFolders.sortedBy { it.createdAt }
            else -> childFolders.sortedBy { it.name.orEmpty().lowercase() }
        }
        (if (folderSortAscending) sorted else sorted.reversed()).sortedByDescending { it.isPinned }
    }

    LaunchedEffect(parentFolderId) {
        mediaSelector.clearSelection()
    }

    LaunchedEffect(profileId) {
        mediaSelector.clearSelection()
        parentFolderId = initialFolderId
        parentFolderName = null
        folderNavigationStack = emptyList()
        showCreateDialog = false
        folderName = ""
        renameFolderName = ""
        duplicateMediaId = null
        duplicatePlacements = emptyList()
        showMediaProfileError = false
        showDeleteDialog = null
        renameFolderTarget = null
        showAlbumDialog = false
        selectedFolderAlbumIds = emptySet()
        selectedFolderMediaIds = emptySet()
        albumToBrowse = null
        pendingMediaIds = emptyList()
        moveFolderTarget = null
        moveDestinations = emptyList()
        moveFailed = false
        showLinkCollectionsDialog = false
        showLinkGroupsDialog = false
        selectedCollectionIds = emptySet()
        selectedGroupIds = emptySet()
        renameCollectionTarget = null
        deleteCollectionTarget = null
        renameGroupTarget = null
        deleteGroupTarget = null
        pendingContentLock = null
        pendingBiometricOpen = null
        contentLockPassword = ""
        contentLockPasswordConfirm = ""
        contentLockError = ""
    }

    LaunchedEffect(currentFolder, parentFolderId) {
        if (parentFolderId != null && currentFolder != null && parentFolderName == null) {
            parentFolderName = currentFolder?.name
        }
    }

    LaunchedEffect(pendingMediaIds, duplicateMediaId, parentFolderId, profileId) {
        if (pendingMediaIds.isNotEmpty() && duplicateMediaId == null && parentFolderId != null) {
            val mediaId = pendingMediaIds.first()
            if (mediaId !in visibleMediaIds) {
                showMediaProfileError = true
                pendingMediaIds = pendingMediaIds.drop(1)
            } else {
                val existing = folderViewModel.getExistingLocations(
                    parentFolderId!!, profileId, mediaId, visibleAlbumIds
                )
                if (existing.isNotEmpty()) {
                    duplicateMediaId = mediaId
                    duplicatePlacements = existing
                } else {
                    val addedId = folderViewModel.addMediaPlacementNow(parentFolderId!!, profileId, mediaId)
                    if (addedId == null) showMediaProfileError = true
                    pendingMediaIds = pendingMediaIds.drop(1)
                }
            }
        }
    }

    // Only the resumed folder destination may consume Back; nested album/viewer routes own their own back action.
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()

    BackHandler(
        enabled = lifecycleState == Lifecycle.State.RESUMED && (folderSelectionMode || parentFolderId != null)
    ) {
        if (folderSelectionMode) {
            folderSelectionMode = false
            selectedFolderIds = emptySet()
        } else {
            val previousFolderState = folderNavigationStack.lastOrNull()
            if (previousFolderState == null && initialFolderId != null) {
                eventHandler.navigateUpAction()
            } else {
                folderNavigationStack = folderNavigationStack.dropLast(1)
                parentFolderId = previousFolderState?.first?.id
                parentFolderName = previousFolderState?.first?.name
                selectedTab = previousFolderState?.second ?: 0
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (parentFolderId == null) {
                        Text("Folders")
                    } else {
                        Column {
                            Text(
                                parentFolderName.orEmpty(),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    "Folder",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (parentFolderId != null) {
                        IconButton(onClick = {
                            val previousFolderState = folderNavigationStack.lastOrNull()
                            if (previousFolderState == null && initialFolderId != null) {
                                eventHandler.navigateUpAction()
                            } else {
                                folderNavigationStack = folderNavigationStack.dropLast(1)
                                parentFolderId = previousFolderState?.first?.id
                                parentFolderName = previousFolderState?.first?.name
                                selectedTab = previousFolderState?.second ?: 0
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showContentsSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort folders")
                        }
                        DropdownMenu(
                            expanded = showContentsSortMenu,
                            onDismissRequest = { showContentsSortMenu = false }
                        ) {
                            DropdownMenuItem(text = { Text("Sort by name") }, onClick = {
                                folderSortMode = "NAME"
                                showContentsSortMenu = false
                            })
                            DropdownMenuItem(text = { Text("Sort by date") }, onClick = {
                                folderSortMode = "DATE"
                                showContentsSortMenu = false
                            })
                            DropdownMenuItem(text = {
                                Text(if (folderSortAscending) "Ascending" else "Descending")
                            }, onClick = {
                                folderSortAscending = !folderSortAscending
                                showContentsSortMenu = false
                            })
                            DropdownMenuItem(text = { Text("Grid view") }, onClick = {
                                folderDisplayMode = "GRID"
                                showContentsSortMenu = false
                            })
                            DropdownMenuItem(text = { Text("List view") }, onClick = {
                                folderDisplayMode = "LIST"
                                showContentsSortMenu = false
                            })
                            if (parentFolderId != null) {
                                androidx.compose.material3.HorizontalDivider()
                                DropdownMenuItem(text = { Text("Direct contents") }, onClick = {
                                    parentFolderId?.let { folderViewModel.setIncludeDescendantMedia(it, profileId, false) }
                                    showContentsSortMenu = false
                                })
                                DropdownMenuItem(text = { Text("Recursive contents") }, onClick = {
                                    parentFolderId?.let { folderViewModel.setIncludeDescendantMedia(it, profileId, true) }
                                    showContentsSortMenu = false
                                })
                            }
                        }
                    }
                    if (parentFolderId != null && selectedTab == 0) {
                        IconButton(
                            enabled = folderSelectionMedia.isNotEmpty(),
                            onClick = {
                                folderSelectionMedia.firstOrNull()?.id?.let { startId ->
                                    slideshowStartId = startId
                                    scope.launch { slideshowSheetState.show() }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Slideshow, contentDescription = "Slideshow")
                        }
                    }
                    Surface(
                        modifier = Modifier.size(GalleryChrome.ToolbarButtonSize),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(GalleryChrome.ToolbarCornerRadius),
                    ) {
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New folder")
                        }
                    }
                    if (parentFolderId != null && selectedTab == 1) {
                        Box {
                            IconButton(onClick = { showContentAddMenu = true }) {
                                Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Add collection or group")
                            }
                            DropdownMenu(
                                expanded = showContentAddMenu,
                                onDismissRequest = { showContentAddMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Create collection") },
                                    leadingIcon = { Icon(Icons.Outlined.Collections, contentDescription = null) },
                                    onClick = {
                                        showContentAddMenu = false
                                        collectionSheetMode = "create"
                                        scope.launch { collectionSheetState.show() }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add existing collections") },
                                    leadingIcon = { Icon(Icons.Outlined.Collections, contentDescription = null) },
                                    onClick = { showContentAddMenu = false; showLinkCollectionsDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create group") },
                                    leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                                    onClick = {
                                        showContentAddMenu = false
                                        groupSheetMode = "create"
                                        scope.launch { groupSheetState.show() }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add existing groups") },
                                    leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                                    onClick = { showContentAddMenu = false; showLinkGroupsDialog = true }
                                )
                            }
                        }
                    }
                    if (parentFolderId != null) {
                        IconButton(onClick = { mediaPicker.launch(null) }) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Add media or albums to folder")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (folderSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("${selectedFolderIds.size} folders selected", modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        folderSelectionMode = false
                        selectedFolderIds = emptySet()
                    }) { Text("Cancel") }
                    TextButton(
                        enabled = selectedFolderIds.isNotEmpty(),
                        onClick = { showDeleteSelectedFoldersDialog = true }
                    ) { Text("Delete") }
                }
            }
            if (parentFolderId == null) {
                Text(
                    "Folders are separated by the active profile.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { setFolderTab(0) }, text = { Text("Photos") })
                    Tab(selected = selectedTab == 1, onClick = { setFolderTab(1) }, text = { Text("Albums") })
                }
                if (selectedTab == 0) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        // [run-refrapro-check] Reuse the collection grid with this folder's profile-scoped media source.
                        CollectionViewContent(
                            collectionId = -1L,
                            collectionName = parentFolderName.orEmpty(),
                            paddingValues = PaddingValues(0.dp),
                            mediaStateOverride = folderGridMediaState,
                            detailLabel = "Folder",
                            mediaSortOverride = folderMediaSort,
                            onMediaSortChange = { folderMediaSort = it },
                            showDetailTopBar = false,
                            isScrolling = folderGridScrolling,
                            metadataState = emptyMetadataState,
                            gridSizeIndex = rememberGridSize(),
                            mosaicGridSizeIndex = rememberMosaicGridSize(),
                            // [run-refrapro-check] Final validation: folder cover scope, media ordering, viewer navigation, and album selection.
                            // Route taps with the current folder id; NavigationComp retains a stable viewer state while folder flows emit.
                            onMediaClick = { media ->
                                val folderId = parentFolderId
                                if (folderId != null && folderId > 0L) {
                                    eventHandler.navigate(
                                        Screen.MediaViewScreen.idAndFolder(media.id, folderId)
                                    )
                                }
                            },
                            onMediaLongClick = { media ->
                                folderOnlyMediaTarget = media
                                scope.launch { folderOnlyMediaSheetState.show() }
                            },
                            onSlideshow = { startId ->
                                slideshowStartId = startId
                                scope.launch { slideshowSheetState.show() }
                            },
                            // Keep folder selection actions identical to the native collection grid.
                            sharedTransitionScope = sharedTransitionScope,
                            animatedContentScope = animatedContentScope,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (folderCollections.isNotEmpty()) {
                            Text("Collections", style = MaterialTheme.typography.titleSmall)
                            folderCollections.forEach { item ->
                                FolderCollectionCard(
                                    collectionWithCount = item,
                                    displayMode = folderDisplayMode,
                                    onOpen = { openCollection(item) },
                                    onRename = {
                                        renameCollectionTarget = it
                                        collectionSheetMode = "rename"
                                        scope.launch { collectionSheetState.show() }
                                    },
                                    onDelete = {
                                        deleteCollectionTarget = it
                                        scope.launch { deleteCollectionSheetState.show() }
                                    },
                                    onTogglePin = { collectionViewModel.togglePin(it.collection.id, !it.collection.isPinned) },
                                    onEditAlbums = { openCollection(item) },
                                    onRemoveFromFolder = {
                                        collectionReferences.firstOrNull { it.mediaId == item.collection.id }?.let { reference ->
                                            folderViewModel.removeCollection(parentFolderId!!, profileId, reference.id)
                                        }
                                    },
                                    thumbnailModel = folderCollectionThumbnailModel,
                                    isLocked = item.collection.id in lockedCollectionIds,
                                    onToggleLock = toggleCollectionLock,
                                )
                            }
                        }
                        if (folderGroups.isNotEmpty()) {
                            Text("Groups", style = MaterialTheme.typography.titleSmall)
                            folderGroups.forEach { item ->
                                FolderGroupCard(
                                    group = item,
                                    displayMode = folderDisplayMode,
                                    onOpen = openGroup,
                                    onRename = {
                                        renameGroupTarget = it
                                        groupSheetMode = "rename"
                                        scope.launch { groupSheetState.show() }
                                    },
                                    onDelete = {
                                        deleteGroupTarget = it
                                        scope.launch { deleteGroupSheetState.show() }
                                    },
                                    onEdit = { openGroup(it) },
                                    onRemoveFromFolder = {
                                        groupReferences.firstOrNull { it.albumId == item.group.id }?.let { reference ->
                                            folderViewModel.removeGroup(parentFolderId!!, profileId, reference.id)
                                        }
                                    },
                                    isLocked = item.group.id in lockedGroupIds,
                                    onToggleLock = toggleGroupLock,
                                )
                            }
                        }
                        FolderAlbumsViewContent(
                            title = parentFolderName.orEmpty(),
                            albums = linkedFolderAlbums,
                            onAlbumClick = { album -> albumsViewModel.onAlbumClick(eventHandler::navigate)(album) },
                            onAlbumLongClick = albumsViewModel.onAlbumLongClick,
                            onMoveAlbumToTrash = { album -> albumsViewModel.moveAlbumToTrash(albumTrashResult, album) },
                            onIgnoreAlbum = albumsViewModel::addAlbumToIgnored,
                            onRemoveFromFolder = { album ->
                                visibleAlbumReferences.firstOrNull { it.albumId == album.id }?.let { reference ->
                                    folderViewModel.removeAlbum(parentFolderId!!, profileId, reference.id)
                                }
                            },
                            onAddToProfile = { album ->
                                pendingProfileAlbumIds = album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
                                albumProfileTargetAction = ProfileTargetAction.ADD
                                showAlbumProfileTargetSheet = true
                            },
                            onRemoveFromProfile = { album ->
                                pendingProfileAlbumIds = album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
                                albumProfileTargetAction = ProfileTargetAction.REMOVE
                                showAlbumProfileTargetSheet = true
                            },
                            onAddToFolder = { album ->
                                albumToAddToFolder = album
                                scope.launch {
                                    albumFolderDestinations = folderViewModel.getAllFolders(profileId)
                                        .filterNot { it.id == parentFolderId }
                                    showAlbumFolderDestinationDialog = true
                                }
                            },
                            onShowOnlyInFolder = { album ->
                                if (album.id !in folderOnlyAlbumIds) {
                                    scope.launch {
                                        context.activeDataStore.edit { prefs ->
                                            val key = stringSetPreferencesKey("folder_only_album_ids_$profileId")
                                            prefs[key] = prefs[key].orEmpty() + album.id.toString()
                                        }
                                    }
                                }
                            },
                            onShowInAlbums = { album ->
                                if (album.id in folderOnlyAlbumIds) {
                                    scope.launch {
                                        context.activeDataStore.edit { prefs ->
                                            val key = stringSetPreferencesKey("folder_only_album_ids_$profileId")
                                            prefs[key] = prefs[key].orEmpty() - album.id.toString()
                                        }
                                    }
                                }
                            },
                            supportsTrash = SdkCompat.supportsTrash,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedContentScope = animatedContentScope,
                            folders = sortedChildFolders,
                            folderViewModel = folderViewModel,
                            profileId = profileId,
                            sortMode = folderSortMode,
                            ascending = folderSortAscending,
                            onFolderClick = { child -> openFolder(child) },
                            lockedFolderIds = lockedFolderIds,
                            onToggleFolderLock = toggleFolderLock,
                            onSelectMultipleFolder = startFolderMultiSelect,
                            onAddFolderToProfile = { child ->
                                requestFolderProfileAction(child, ProfileTargetAction.ADD)
                            },
                            onRemoveFolderFromProfile = { child ->
                                requestFolderProfileAction(child, ProfileTargetAction.REMOVE)
                            },
                            folderSelectionMode = folderSelectionMode,
                            selectedFolderIds = selectedFolderIds,
                            onToggleFolderSelection = toggleFolderSelection,
                            onSetFolderCover = { child ->
                                pendingFolderCoverId = child.id
                                folderCoverPicker.launch(null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            showDetailTopBar = false,
                        )
                    }
                }
            }

            if (parentFolderId == null) {
                Text("Your folders", style = MaterialTheme.typography.titleMedium)
                if (folders.isEmpty()) {
                    Text(
                        "No folders yet. Create one to organize photos, videos, albums, and subfolders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FolderEntriesGridOrList(
                        folders = sortedFolders,
                        displayMode = folderDisplayMode,
                        mediaSort = folderMediaSort,
                        onOpen = { folder -> openFolder(folder) },
                        onDelete = { folderDeleteError = false; showDeleteDialog = it },
                        onRename = {
                            renameFolderTarget = it
                            renameFolderName = it.name.orEmpty()
                        },
                        onMove = { folder ->
                            moveFolderTarget = folder
                            scope.launch {
                                val all = folderViewModel.getAllFolders(profileId)
                                val descendants = mutableSetOf<Long>()
                                var frontier = setOf(folder.id)
                                while (frontier.isNotEmpty()) {
                                    val next = all.filter { it.parentFolderId != null && it.parentFolderId in frontier }
                                        .map { it.id }.toSet() - descendants
                                    descendants.addAll(next)
                                    frontier = next
                                }
                                moveDestinations = all.filter { it.id != folder.id && it.id !in descendants }
                            }
                        },
                        onSetCover = { folder ->
                            pendingFolderCoverId = folder.id
                            folderCoverPicker.launch(null)
                        },
                        onToggleLock = toggleFolderLock,
                        onSelectMultiple = startFolderMultiSelect,
                        onAddToProfile = { folder ->
                            requestFolderProfileAction(folder, ProfileTargetAction.ADD)
                        },
                        onRemoveFromProfile = { folder ->
                            requestFolderProfileAction(folder, ProfileTargetAction.REMOVE)
                        },
                        selectionMode = folderSelectionMode,
                        selectedFolderIds = selectedFolderIds,
                        onToggleSelection = toggleFolderSelection,
                        lockedFolderIds = lockedFolderIds,
                        profileId = profileId,
                        folderViewModel = folderViewModel,
                        metadataState = emptyMetadataState,
                        eventHandler = eventHandler,
                    )
                }
            }
        }
        if (showDeleteSelectedFoldersDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteSelectedFoldersDialog = false; selectedFolderDeleteError = false },
                title = { Text("Delete selected folders?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("The selected folders, their subfolders, and linked contents will be removed from this profile.")
                        if (selectedFolderDeleteError) {
                            Text("Some folders or profile copies could not be deleted. Retry to finish.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            val allFolders = folderViewModel.getAllFolders(profileId)
                            val selectedRoots = allFolders.filter { folder ->
                                folder.id in selectedFolderIds &&
                                    (folder.parentFolderId == null || folder.parentFolderId !in selectedFolderIds)
                            }.map { it.id }
                            var allDeleted = true
                            selectedRoots.forEach { folderId ->
                                if (!deleteFolderAndProfileCopies(folderId, profileId)) allDeleted = false
                            }
                            if (allDeleted) {
                                showDeleteSelectedFoldersDialog = false
                                selectedFolderDeleteError = false
                                folderSelectionMode = false
                                selectedFolderIds = emptySet()
                            } else {
                                selectedFolderDeleteError = true
                            }
                        }
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteSelectedFoldersDialog = false; selectedFolderDeleteError = false }) { Text("Cancel") }
                }
            )
        }
        SlideshowOptionsSheet(
            state = slideshowSheetState,
            canStart = slideshowStartId != null,
            onStart = {
                val folderId = parentFolderId
                slideshowStartId?.let { startId ->
                    folderId?.let { id ->
                        eventHandler.navigate(Screen.MediaViewScreen.idAndFolderSlideshow(startId, id))
                    }
                }
            }
        )
        SelectionSheet(
            modifier = Modifier.align(Alignment.BottomEnd),
            allMedia = folderSelectionMediaState,
            selectedMedia = selectedFolderMedia,
            extraBottomActions = {
                if (selectedFolderMedia.isNotEmpty()) {
                    SelectionBarColumn(
                        imageVector = Icons.Outlined.Folder,
                        title = "Add to folder",
                        onItemClick = {
                            pendingFolderTargetMediaIds = selectedFolderMedia.map { it.id }.distinct()
                            showAddToFolderSheet = true
                        },
                    )
                    TextButton(onClick = {
                        scope.launch {
                            context.activeDataStore.edit { prefs ->
                                val key = stringSetPreferencesKey("folder_only_media_ids_$profileId")
                                prefs[key] = prefs[key].orEmpty() + selectedFolderMedia.map { it.id.toString() }
                            }
                        }
                        mediaSelector.clearSelection()
                    }) { Text("Show only in folder") }
                    TextButton(onClick = {
                        val folderId = parentFolderId
                        if (folderId != null) {
                            selectedFolderMedia.forEach { selected ->
                                if (visibleExcludedMedia.any { it.id == selected.id }) {
                                    folderViewModel.includeMediaInFolder(folderId, profileId, selected.id)
                                } else {
                                    visibleRecursiveMedia.filter { it.media.id == selected.id }.forEach { occurrence ->
                                        if (occurrence.sourceAlbumId == null) {
                                            folderViewModel.removeMediaPlacement(
                                                occurrence.folderId, profileId, occurrence.entryId
                                            )
                                        } else {
                                            folderViewModel.excludeMediaFromFolder(
                                                occurrence.folderId, profileId, occurrence.media.id
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        mediaSelector.clearSelection()
                    }) {
                        Text("Remove from folder")
                    }
                }
            }
        )
        if (showAlbumFolderDestinationDialog) {
            AlertDialog(
                onDismissRequest = {
                    showAlbumFolderDestinationDialog = false
                    albumToAddToFolder = null
                },
                title = { Text("Add album to folder") },
                text = {
                    if (albumFolderDestinations.isEmpty()) {
                        Text("There are no other folders in this profile.")
                    } else {
                        LazyColumn {
                            items(albumFolderDestinations, key = { it.id }) { destination ->
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            albumToAddToFolder?.let { album ->
                                                folderViewModel.addAlbumNow(destination.id, profileId, album.id)
                                            }
                                        }
                                        showAlbumFolderDestinationDialog = false
                                        albumToAddToFolder = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(destination.name.orEmpty()) }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showAlbumFolderDestinationDialog = false
                        albumToAddToFolder = null
                    }) { Text("Close") }
                }
            )
        }
        ProfileTargetSheet(
            visible = showAlbumProfileTargetSheet,
            profiles = profiles,
            action = albumProfileTargetAction,
            initiallySelectedProfileIds = initiallySelectedAlbumProfileIds,
            onDismiss = { showAlbumProfileTargetSheet = false },
            onConfirm = { targetProfileIds ->
                if (albumProfileTargetAction == ProfileTargetAction.ADD) {
                    profileViewModel.addAlbumsToProfiles(targetProfileIds, pendingProfileAlbumIds)
                } else {
                    profileViewModel.removeAlbumsFromProfiles(targetProfileIds, pendingProfileAlbumIds)
                }
                showAlbumProfileTargetSheet = false
            }
        )
        ProfileTargetSheet(
            visible = showFolderProfileTargetSheet,
            profiles = profiles.filterNot { it.id == profileId },
            action = folderProfileTargetAction,
            initiallySelectedProfileIds = initiallySelectedFolderProfileIds,
            onDismiss = {
                showFolderProfileTargetSheet = false
                folderProfileTarget = null
            },
            onConfirm = confirmFolderProfileAction,
        )
        AddToFolderSheet(
            visible = showAddToFolderSheet,
            profileId = profileId,
            mediaIds = pendingFolderTargetMediaIds,
            onDismiss = {
                showAddToFolderSheet = false
                pendingFolderTargetMediaIds = emptyList()
            }
        )
        }
    }


    pendingContentLock?.let { prompt ->
        AlertDialog(
            onDismissRequest = {
                pendingContentLock = null
                contentLockPassword = ""
                contentLockPasswordConfirm = ""
                contentLockError = ""
            },
            title = { Text(if (prompt.isSetting) "Set content password" else prompt.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contentLockPassword,
                        onValueChange = { contentLockPassword = it; contentLockError = "" },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (prompt.isSetting) {
                        OutlinedTextField(
                            value = contentLockPasswordConfirm,
                            onValueChange = { contentLockPasswordConfirm = it; contentLockError = "" },
                            label = { Text("Confirm password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    if (contentLockError.isNotBlank()) {
                        Text(contentLockError, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = contentLockPassword.isNotEmpty() &&
                        (!prompt.isSetting || contentLockPasswordConfirm.isNotEmpty()),
                    onClick = {
                        scope.launch {
                            if (prompt.isSetting) {
                                if (contentLockPassword.length < 4) {
                                    contentLockError = "Use at least 4 characters."
                                } else if (contentLockPassword != contentLockPasswordConfirm) {
                                    contentLockError = "Passwords do not match."
                                } else {
                                    VaultPasswordManager.setPassword(
                                        context,
                                        prompt.credentialId,
                                        contentLockPassword,
                                        VaultAuthType.PASSWORD
                                    )
                                    prompt.onAuthorized()
                                    pendingContentLock = null
                                    contentLockPassword = ""
                                    contentLockPasswordConfirm = ""
                                    contentLockError = ""
                                }
                            } else {
                                when (val result = VaultPasswordManager.verifyPassword(
                                    context, prompt.credentialId, contentLockPassword
                                )) {
                                    VerifyResult.Success -> {
                                        prompt.onAuthorized()
                                        pendingContentLock = null
                                        contentLockPassword = ""
                                        contentLockError = ""
                                    }
                                    is VerifyResult.Failed ->
                                        contentLockError = "Incorrect password. ${result.attemptsLeft} attempts left."
                                    is VerifyResult.LockedOut ->
                                        contentLockError = "Try again in ${result.cooldownMs / 1000} seconds."
                                }
                            }
                        }
                    }
                ) { Text(if (prompt.isSetting) "Set password" else "Unlock") }
            },
            dismissButton = {
                Row {
                    if (!prompt.isSetting && contentBiometricState.isSupported) {
                        TextButton(onClick = { contentBiometricState.authenticate() }) {
                            Text("Use fingerprint")
                        }
                    }
                    TextButton(onClick = {
                        pendingContentLock = null
                        contentLockPassword = ""
                        contentLockPasswordConfirm = ""
                        contentLockError = ""
                    }) { Text("Cancel") }
                }
            }
        )
    }

    CollectionSheet(
        sheetState = collectionSheetState,
        mode = collectionSheetMode,
        initialName = renameCollectionTarget?.collection?.label.orEmpty(),
        onCreateCollection = { name ->
            val folderId = parentFolderId
            if (folderId != null) {
                collectionViewModel.createCollection(name) { collectionId ->
                    scope.launch { folderViewModel.addCollectionNow(folderId, profileId, collectionId) }
                }
            }
        },
        onRenameCollection = { name ->
            renameCollectionTarget?.let { collectionViewModel.renameCollection(it.collection.id, name) }
            renameCollectionTarget = null
        }
    )
    DeleteCollectionSheet(
        sheetState = deleteCollectionSheetState,
        onConfirmDelete = {
            deleteCollectionTarget?.let { target ->
                collectionViewModel.deleteCollection(target.collection.id)
                collectionReferences.firstOrNull { it.mediaId == target.collection.id }?.let { reference ->
                    parentFolderId?.let { folderViewModel.removeCollection(it, profileId, reference.id) }
                }
            }
            deleteCollectionTarget = null
        }
    )
    AlbumGroupSheet(
        sheetState = groupSheetState,
        mode = groupSheetMode,
        initialName = renameGroupTarget?.group?.label.orEmpty(),
        onCreateGroup = { name ->
            val folderId = parentFolderId
            if (folderId != null) {
                albumsViewModel.createGroup(name, emptyList()) { groupId ->
                    scope.launch { folderViewModel.addGroupNow(folderId, profileId, groupId) }
                }
            }
        },
        onRenameGroup = { name ->
            renameGroupTarget?.let { albumsViewModel.renameGroup(it.group.id, name) }
            renameGroupTarget = null
        }
    )
    DeleteGroupSheet(
        sheetState = deleteGroupSheetState,
        onConfirmDelete = {
            deleteGroupTarget?.let { target ->
                albumsViewModel.deleteGroup(target.group.id)
                groupReferences.firstOrNull { it.albumId == target.group.id }?.let { reference ->
                    parentFolderId?.let { folderViewModel.removeGroup(it, profileId, reference.id) }
                }
            }
            deleteGroupTarget = null
        }
    )

    if (showLinkCollectionsDialog) {
        AlertDialog(
            onDismissRequest = {
                showLinkCollectionsDialog = false
                selectedCollectionIds = emptySet()
            },
            title = { Text("Add existing collections") },
            text = {
                if (availableCollections.isEmpty()) {
                    Text("There are no other collections available.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(availableCollections, key = { it.collection.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedCollectionIds = if (item.collection.id in selectedCollectionIds) {
                                        selectedCollectionIds - item.collection.id
                                    } else selectedCollectionIds + item.collection.id
                                },
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.collection.id in selectedCollectionIds,
                                    onCheckedChange = { checked ->
                                        selectedCollectionIds = if (checked) {
                                            selectedCollectionIds + item.collection.id
                                        } else selectedCollectionIds - item.collection.id
                                    }
                                )
                                Text(item.collection.label, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedCollectionIds.isNotEmpty(),
                    onClick = {
                        val folderId = parentFolderId
                        if (folderId != null) scope.launch {
                            selectedCollectionIds.forEach { id ->
                                folderViewModel.addCollectionNow(folderId, profileId, id)
                            }
                        }
                        showLinkCollectionsDialog = false
                        selectedCollectionIds = emptySet()
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLinkCollectionsDialog = false
                    selectedCollectionIds = emptySet()
                }) { Text("Cancel") }
            }
        )
    }

    if (showLinkGroupsDialog) {
        AlertDialog(
            onDismissRequest = {
                showLinkGroupsDialog = false
                selectedGroupIds = emptySet()
            },
            title = { Text("Add existing groups") },
            text = {
                if (availableGroups.isEmpty()) {
                    Text("There are no other groups available.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(availableGroups, key = { it.group.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedGroupIds = if (item.group.id in selectedGroupIds) {
                                        selectedGroupIds - item.group.id
                                    } else selectedGroupIds + item.group.id
                                },
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.group.id in selectedGroupIds,
                                    onCheckedChange = { checked ->
                                        selectedGroupIds = if (checked) {
                                            selectedGroupIds + item.group.id
                                        } else selectedGroupIds - item.group.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.group.label)
                                    Text(
                                        if (item.group.id in lockedGroupIds) "Locked" else "${item.albums.size} albums",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedGroupIds.isNotEmpty(),
                    onClick = {
                        val folderId = parentFolderId
                        if (folderId != null) scope.launch {
                            selectedGroupIds.forEach { id ->
                                folderViewModel.addGroupNow(folderId, profileId, id)
                            }
                        }
                        showLinkGroupsDialog = false
                        selectedGroupIds = emptySet()
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLinkGroupsDialog = false
                    selectedGroupIds = emptySet()
                }) { Text("Cancel") }
            }
        )
    }

    duplicateMediaId?.let { mediaId ->
        AlertDialog(
            onDismissRequest = {
                duplicateMediaId = null
                duplicatePlacements = emptyList()
            },
            title = { Text("Media already in this folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This photo or video is already present here. You can still add another occurrence.")
                    duplicatePlacements.forEach { placement ->
                        val albumName = placement.albumId?.let { id ->
                            visibleAlbums.firstOrNull { it.id == id }?.label ?: "Album $id"
                        }
                        val sourceLabel = if (albumName != null) {
                            "$albumName · occurrence ${placement.occurrence}"
                        } else {
                            "Direct placement · occurrence ${placement.occurrence}"
                        }
                        Text("Existing location: ${placement.path} · $sourceLabel")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        parentFolderId?.let { folderId ->
                            val addedId = folderViewModel.addMediaPlacementNow(folderId, profileId, mediaId)
                            if (addedId == null) showMediaProfileError = true
                        }
                        pendingMediaIds = pendingMediaIds.drop(1)
                        duplicateMediaId = null
                        duplicatePlacements = emptyList()
                    }
                }) { Text("Add again") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingMediaIds = pendingMediaIds.drop(1)
                    duplicateMediaId = null
                    duplicatePlacements = emptyList()
                }) { Text("Cancel") }
            }
        )
    }

    if (showMediaProfileError) {
        AlertDialog(
            onDismissRequest = { showMediaProfileError = false },
            title = { Text("Media unavailable in this profile") },
            text = { Text("This photo or video is not included in the active profile, so it was not added to the folder.") },
            confirmButton = {
                TextButton(onClick = { showMediaProfileError = false }) { Text("OK") }
            }
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = folderName.isNotBlank(),
                    onClick = {
                        folderViewModel.createFolder(
                            name = folderName,
                            profileId = profileId,
                            parentFolderId = parentFolderId
                        )
                        folderName = ""
                        showCreateDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    moveFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { moveFolderTarget = null },
            title = { Text("Move “${folder.name}”") },
            text = {
                LazyColumn {
                    item {
                        TextButton(
                            onClick = {
                                folderViewModel.moveFolder(folder.id, profileId, null) { success ->
                                    moveFailed = !success
                                }
                                moveFolderTarget = null
                            }
                        ) { Text("Move to top level") }
                    }
                    items(moveDestinations, key = { it.id }) { destination ->
                        TextButton(
                            onClick = {
                                folderViewModel.moveFolder(folder.id, profileId, destination.id) { success ->
                                    moveFailed = !success
                                }
                                moveFolderTarget = null
                            }
                        ) { Text(destination.name.orEmpty()) }
                    }
                    if (moveDestinations.isEmpty()) {
                        item { Text("No other folders are available.") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveFolderTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (moveFailed) {
        AlertDialog(
            onDismissRequest = { moveFailed = false },
            title = { Text("Folder could not be moved") },
            text = { Text("The selected destination is no longer valid. No folder data was changed.") },
            confirmButton = { TextButton(onClick = { moveFailed = false }) { Text("OK") } }
        )
    }

    renameFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("Rename folder") },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameFolderName.isNotBlank(),
                    onClick = {
                        folderViewModel.renameFolder(folder.id, profileId, renameFolderName.trim())
                        renameFolderTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameFolderTarget = null }) { Text("Cancel") }
            }
        )
    }

    showDeleteDialog?.let { folder ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null; folderDeleteError = false },
            title = { Text("Delete folder and its contents?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This will permanently remove “${folder.name}”, all its subfolders, " +
                            "and every media placement and album link inside them from the folder system. " +
                            "The original photos, videos, and device albums will not be deleted."
                    )
                    if (folderDeleteError) {
                        Text(
                            "Some copies may already have been removed. Retry to finish deleting the remaining copies and folder.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (deleteFolderAndProfileCopies(folder.id, profileId)) {
                                folderDeleteError = false
                                showDeleteDialog = null
                            } else {
                                folderDeleteError = true
                            }
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null; folderDeleteError = false }) { Text("Cancel") }
            }
        )
    }

    OptionSheet(
        state = folderOnlyMediaSheetState,
        optionList = arrayOf(
            remember(folderOnlyMediaTarget, profileId) {
                mutableListOf(
                    OptionItem(
                        icon = Icons.Outlined.Folder,
                        text = "Show only in folder",
                        onClick = {
                            val target = folderOnlyMediaTarget
                            if (target != null) scope.launch {
                                context.activeDataStore.edit { prefs ->
                                    val key = stringSetPreferencesKey("folder_only_media_ids_${profileId}")
                                    prefs[key] = prefs[key].orEmpty() + target.id.toString()
                                }
                                folderOnlyMediaTarget = null
                                folderOnlyMediaSheetState.hide()
                            }
                        }
                    ),
                    OptionItem(
                        icon = Icons.Outlined.Add,
                        text = "Select multiple",
                        onClick = {
                            folderOnlyMediaTarget?.let { mediaSelector.addToSelection(listOf(it.id)) }
                            folderOnlyMediaTarget = null
                            scope.launch { folderOnlyMediaSheetState.hide() }
                        }
                    )
                ).toMutableStateList()
            }
        ),
        style = OptionLayoutStyle.Grid,
        headerContent = {
            folderOnlyMediaTarget?.let { target ->
                Text(target.label, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    )

    if (showAlbumDialog && parentFolderId != null) {
        val linkedIds = albumReferences.mapNotNull { it.albumId }.toSet()
        val availableAlbums = visibleAlbums.filter { isSelectableCollectionAlbumId(it.id) && it.id !in linkedIds }
        AlertDialog(
            onDismissRequest = {
                showAlbumDialog = false
                selectedFolderAlbumIds = emptySet()
                selectedFolderMediaIds = emptySet()
                albumToBrowse = null
            },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        albumToBrowse?.label ?: "Select albums",
                        modifier = Modifier.weight(1f),
                    )
                    val hasSelection = selectedFolderAlbumIds.isNotEmpty() ||
                        selectedFolderMediaIds.isNotEmpty()
                    if (hasSelection) {
                        IconButton(
                            onClick = {
                                val albumIds = selectedFolderAlbumIds.toList()
                                val mediaIds = selectedFolderMediaIds.toList()
                                parentFolderId?.let { folderId ->
                                    if (albumIds.isNotEmpty()) {
                                        scope.launch {
                                            albumIds.forEach { albumId ->
                                                folderViewModel.addAlbumNow(folderId, profileId, albumId)
                                            }
                                        }
                                    }
                                }
                                if (mediaIds.isNotEmpty()) pendingMediaIds = mediaIds
                                showAlbumDialog = false
                                selectedFolderAlbumIds = emptySet()
                                selectedFolderMediaIds = emptySet()
                                albumToBrowse = null
                            }
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Add selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            },
            text = {
                if (albumToBrowse == null) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(144.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(availableAlbums, key = { it.id }) { album ->
                            val isSelected = album.id in selectedFolderAlbumIds
                            Card {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {
                                                    albumToBrowse = album
                                                    selectedFolderMediaIds = emptySet()
                                                },
                                                onLongClick = {
                                                    selectedFolderAlbumIds = if (isSelected) {
                                                        selectedFolderAlbumIds - album.id
                                                    } else selectedFolderAlbumIds + album.id
                                                }
                                            )
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AlbumOptionThumbnail(album = album, size = 104.dp)
                                        Text(album.label, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                                        Text("${album.count} items", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedFolderAlbumIds = if (isSelected) {
                                                selectedFolderAlbumIds - album.id
                                            } else selectedFolderAlbumIds + album.id
                                        },
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.AddCircleOutline,
                                            contentDescription = if (isSelected) "Selected" else "Add album",
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (availableAlbums.isEmpty()) {
                            item { Text("All available albums are already linked.") }
                        }
                    }
                } else {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                albumToBrowse = null
                                selectedFolderMediaIds = emptySet()
                            }) { Text("Back to albums") }
                            TextButton(onClick = {
                                albumToBrowse?.let { album ->
                                    selectedFolderAlbumIds = selectedFolderAlbumIds + album.id
                                }
                                albumToBrowse = null
                                selectedFolderMediaIds = emptySet()
                            }) { Text("Select whole album") }
                        }
                        LazyColumn {
                            items(visibleAlbumBrowseMedia, key = { it.id }) { media ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    FolderMediaThumbnail(
                                        media, emptyMetadataState, eventHandler, parentFolderId ?: 0L
                                    )
                                    Text(
                                        media.label,
                                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                                        maxLines = 1
                                    )
                                    Checkbox(
                                        checked = media.id in selectedFolderMediaIds,
                                        onCheckedChange = { checked ->
                                            selectedFolderMediaIds = if (checked) {
                                                selectedFolderMediaIds + media.id
                                            } else selectedFolderMediaIds - media.id
                                        }
                                    )
                                }
                            }
                            if (visibleAlbumBrowseMedia.isEmpty()) {
                                item { Text("No media is available in this album for the active profile.") }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showAlbumDialog = false
                    selectedFolderAlbumIds = emptySet()
                    selectedFolderMediaIds = emptySet()
                    albumToBrowse = null
                }) { Text("Cancel") }
            }
        )
    }
}


@Composable
private fun FolderEntriesGridOrList(
    folders: List<FolderEntry>,
    displayMode: String,
    mediaSort: LastSort,
    onOpen: (FolderEntry) -> Unit,
    onDelete: (FolderEntry) -> Unit,
    onRename: (FolderEntry) -> Unit,
    onMove: (FolderEntry) -> Unit,
    onSetCover: (FolderEntry) -> Unit,
    onToggleLock: (FolderEntry) -> Unit,
    onSelectMultiple: (FolderEntry) -> Unit,
    onAddToProfile: (FolderEntry) -> Unit,
    onRemoveFromProfile: (FolderEntry) -> Unit,
    selectionMode: Boolean,
    selectedFolderIds: Set<Long>,
    onToggleSelection: (FolderEntry) -> Unit,
    lockedFolderIds: Set<Long>,
    profileId: Long,
    folderViewModel: FolderViewModel,
    metadataState: androidx.compose.runtime.State<MediaMetadataState>,
    eventHandler: com.dot.gallery.domain.util.EventHandler,
) {
    if (displayMode == "GRID") {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(156.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(folders, key = { it.id }) { folder ->
                FolderRow(
                    folder = folder,
                    profileId = profileId,
                    folderViewModel = folderViewModel,
                    metadataState = metadataState,
                    eventHandler = eventHandler,
                    mediaSort = mediaSort,
                    onOpen = { onOpen(folder) },
                    onDelete = { onDelete(folder) },
                    onRename = { onRename(folder) },
                    onMove = { onMove(folder) },
                    onSetCover = { onSetCover(folder) },
                    onToggleLock = { onToggleLock(folder) },
                    isLocked = folder.id in lockedFolderIds,
                    onSelectMultiple = { onSelectMultiple(folder) },
                    onAddToProfile = { onAddToProfile(folder) },
                    onRemoveFromProfile = { onRemoveFromProfile(folder) },
                    selectionMode = selectionMode,
                    isSelected = folder.id in selectedFolderIds,
                    onToggleSelection = { onToggleSelection(folder) },
                    grid = true
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(folders, key = { it.id }) { folder ->
                FolderRow(
                    folder = folder,
                    profileId = profileId,
                    folderViewModel = folderViewModel,
                    metadataState = metadataState,
                    eventHandler = eventHandler,
                    mediaSort = mediaSort,
                    onOpen = { onOpen(folder) },
                    onDelete = { onDelete(folder) },
                    onRename = { onRename(folder) },
                    onMove = { onMove(folder) },
                    onSetCover = { onSetCover(folder) },
                    onToggleLock = { onToggleLock(folder) },
                    isLocked = folder.id in lockedFolderIds,
                    onSelectMultiple = { onSelectMultiple(folder) },
                    onAddToProfile = { onAddToProfile(folder) },
                    onRemoveFromProfile = { onRemoveFromProfile(folder) },
                    selectionMode = selectionMode,
                    isSelected = folder.id in selectedFolderIds,
                    onToggleSelection = { onToggleSelection(folder) },
                    grid = false
                )
            }
        }
    }
}

@Composable
private fun FolderAlbumReferencesGridOrList(
    references: List<FolderEntry>,
    albums: List<Album>,
    displayMode: String,
    onRemove: (FolderEntry) -> Unit,
) {
    if (displayMode == "GRID") {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(156.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(references, key = { it.id }) { reference ->
                val album = albums.firstOrNull { it.id == reference.albumId }
                if (album != null) Card {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AlbumOptionThumbnail(album = album, size = 88.dp)
                        Text(album.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        TextButton(onClick = { onRemove(reference) }) { Text("Remove") }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(references, key = { it.id }) { reference ->
                val album = albums.firstOrNull { it.id == reference.albumId }
                if (album != null) Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    AlbumOptionThumbnail(album = album, size = 64.dp)
                    Text(album.label, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), maxLines = 1)
                    TextButton(onClick = { onRemove(reference) }) { Text("Remove") }
                }
            }
        }
    }
}

/** Native collection cover resolver, matching the original Albums screen. */
private val folderCollectionThumbnailModel: CollectionThumbnailModel = { thumbnailMediaId ->
    ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), thumbnailMediaId)
}

private data class PendingFolderContentLock(
    val credentialId: Uuid,
    val title: String,
    val isSetting: Boolean,
    val onAuthorized: () -> Unit,
)

private fun folderContentCredentialUuid(kind: String, id: Long): Uuid {
    val prefix = when (kind) {
        "album" -> "00000002"
        "group" -> "00000003"
        "folder" -> "00000005"
        else -> "00000004"
    }
    val suffix = id.toString(16).takeLast(12).padStart(12, '0')
    return Uuid.parse("$prefix-0000-0000-0000-$suffix")
}

@Composable
private fun FolderCollectionCard(
    collectionWithCount: CollectionWithCount,
    displayMode: String,
    onOpen: (Long) -> Unit,
    onRename: (CollectionWithCount) -> Unit,
    onDelete: (CollectionWithCount) -> Unit,
    onTogglePin: (CollectionWithCount) -> Unit,
    onEditAlbums: (CollectionWithCount) -> Unit,
    onRemoveFromFolder: () -> Unit,
    thumbnailModel: CollectionThumbnailModel,
    isLocked: Boolean = false,
    onToggleLock: ((CollectionWithCount) -> Unit)? = null,
) {
    val distributor = LocalMediaDistributor.current
    val collectionMediaFlow = remember(distributor, collectionWithCount.collection.id) {
        distributor.collectionMediaFlow(collectionWithCount.collection.id)
    }
    val profileCollectionMedia by collectionMediaFlow.collectAsStateWithLifecycle()
    val profileScopedCollection = remember(collectionWithCount, profileCollectionMedia.media, isLocked) {
        val visibleIds = profileCollectionMedia.media.mapTo(hashSetOf()) { it.id }
        val visibleCover = collectionWithCount.collection.coverMediaId
            ?.takeIf { it in visibleIds }
            ?: profileCollectionMedia.media.firstOrNull()?.id
        collectionWithCount.copy(
            mediaCount = if (isLocked) 0 else profileCollectionMedia.media.size,
            thumbnailMediaId = if (isLocked) null else visibleCover,
            totalSize = if (isLocked) 0L else profileCollectionMedia.media.sumOf { it.size }
        )
    }
    Column {
        if (displayMode == "LIST") {
            CollectionRowComponent(
                collectionWithCount = profileScopedCollection,
                onItemClick = { onOpen(it.collection.id) },
                onRename = onRename,
                onDelete = onDelete,
                onTogglePin = onTogglePin,
                onEditAlbums = onEditAlbums,
                onRemoveFromFolder = { onRemoveFromFolder() },
                collectionThumbnailModel = thumbnailModel,
                isLocked = isLocked,
                onToggleLock = onToggleLock,
            )
        } else {
            CollectionComponent(
                collectionWithCount = profileScopedCollection,
                onItemClick = { onOpen(it.collection.id) },
                onRename = onRename,
                onDelete = onDelete,
                onTogglePin = onTogglePin,
                onEditAlbums = onEditAlbums,
                onRemoveFromFolder = { onRemoveFromFolder() },
                collectionThumbnailModel = thumbnailModel,
                isLocked = isLocked,
                onToggleLock = onToggleLock,
            )
        }
    }
}

@Composable
private fun FolderGroupCard(
    group: AlbumGroupWithAlbums,
    displayMode: String,
    onOpen: (AlbumGroupWithAlbums) -> Unit,
    onRename: (AlbumGroupWithAlbums) -> Unit,
    onDelete: (AlbumGroupWithAlbums) -> Unit,
    onEdit: (AlbumGroupWithAlbums) -> Unit,
    onRemoveFromFolder: () -> Unit,
    isLocked: Boolean = false,
    onToggleLock: ((AlbumGroupWithAlbums) -> Unit)? = null,
) {
    Column {
        if (displayMode == "LIST") {
            AlbumGroupRowComponent(
                groupWithAlbums = group,
                onGroupClick = onOpen,
                onRenameGroup = onRename,
                onDeleteGroup = onDelete,
                onEditGroup = onEdit,
                onRemoveFromFolder = { onRemoveFromFolder() },
                isLocked = isLocked,
                onToggleLock = onToggleLock,
            )
        } else {
            AlbumGroupComponent(
                groupWithAlbums = group,
                onGroupClick = onOpen,
                onRenameGroup = onRename,
                onDeleteGroup = onDelete,
                onEditGroup = onEdit,
                onRemoveFromFolder = { onRemoveFromFolder() },
                isLocked = isLocked,
                onToggleLock = onToggleLock,
            )
        }
    }
}

@Composable
private fun FolderMediaThumbnail(
    media: UriMedia,
    metadataState: androidx.compose.runtime.State<MediaMetadataState>,
    eventHandler: com.dot.gallery.domain.util.EventHandler,
    folderId: Long,
    onItemSelect: (() -> Unit)? = null,
    onMediaLongClick: (() -> Unit)? = null,
) {
    MediaImage(
        modifier = Modifier.size(88.dp),
        media = media,
        metadataState = metadataState,
        aspectRatio = 1f,
        canClick = { true },
        onMediaClick = { eventHandler.navigate(Screen.MediaViewScreen.idAndFolder(it.id, folderId)) },
        onItemSelect = { onItemSelect?.invoke() },
        onMediaLongClick = onMediaLongClick
    )
}

@Composable
// [run-refrapro-check] Compile folder viewer loading, profile-copy workflows, multi-select menus, and cover/navigation fixes.
private fun FolderMediaItems(
    folderId: Long,
    profileId: Long,
    media: List<UriMedia>,
    displayMode: String,
    metadataState: androidx.compose.runtime.State<MediaMetadataState>,
    eventHandler: com.dot.gallery.domain.util.EventHandler,
    actionLabel: String = "Remove from folder",
    detailLabel: ((Int, UriMedia) -> String?)? = null,
    onLongPressAction: (Int, UriMedia) -> Unit,
) {
    val selector = LocalMediaSelector.current
    val context = LocalContext.current
    val mediaState = remember(media) {
        MediaState(media = media, pagerMedia = media, isLoading = false)
    }
    val scope = rememberCoroutineScope()
    val actionSheetState = rememberAppBottomSheetState()
    var actionTarget by remember { mutableStateOf<Pair<Int, UriMedia>?>(null) }
    val actionOptions = remember(actionLabel, profileId) {
        mutableListOf(
            OptionItem(
                icon = Icons.Outlined.Folder,
                text = actionLabel,
                onClick = {
                    actionTarget?.let { (index, item) -> onLongPressAction(index, item) }
                    scope.launch { actionSheetState.hide() }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Folder,
                text = "Show only in folder",
                onClick = {
                    val target = actionTarget?.second
                    if (target != null) scope.launch {
                        context.activeDataStore.edit { prefs ->
                            val key = stringSetPreferencesKey("folder_only_media_ids_$profileId")
                            prefs[key] = prefs[key].orEmpty() + target.id.toString()
                        }
                        actionSheetState.hide()
                    }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Add,
                text = "Select multiple",
                onClick = {
                    actionTarget?.second?.let { selector.addToSelection(listOf(it.id)) }
                    actionTarget = null
                    scope.launch { actionSheetState.hide() }
                }
            )
        ).toMutableStateList()
    }
    if (displayMode == "GRID") {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(media, key = { index, item -> "${index}-${item.id}" }) { index, item ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FolderMediaThumbnail(
                        item, metadataState, eventHandler, folderId,
                        onItemSelect = { selector.toggleSelectionById(mediaState, item.id) },
                        onMediaLongClick = {
                            actionTarget = index to item
                            scope.launch { actionSheetState.show() }
                        },
                    )
                    Text(item.label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    detailLabel?.invoke(index, item)?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(media, key = { index, item -> "${index}-${item.id}" }) { index, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FolderMediaThumbnail(
                        item, metadataState, eventHandler, folderId,
                        onItemSelect = { selector.toggleSelectionById(mediaState, item.id) },
                        onMediaLongClick = {
                            actionTarget = index to item
                            scope.launch { actionSheetState.show() }
                        },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        detailLabel?.invoke(index, item)?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
    OptionSheet(
        state = actionSheetState,
        optionList = arrayOf(actionOptions),
        style = OptionLayoutStyle.Grid,
        headerContent = {
            actionTarget?.second?.let { item ->
                Text(item.label, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    )
}

@Composable
private fun FolderLiveAlbumMedia(
    folderId: Long,
    profileId: Long,
    albumId: Long,
    visibleMediaIds: Set<Long>,
    folderViewModel: FolderViewModel,
    metadataState: androidx.compose.runtime.State<MediaMetadataState>,
    eventHandler: com.dot.gallery.domain.util.EventHandler,
    displayMode: String,
) {
    val media by remember(folderId, profileId, albumId, visibleMediaIds) {
        folderViewModel.observeAlbumMedia(folderId, profileId, albumId)
            .map { items -> items.filter { it.id in visibleMediaIds } }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    Text("Live contents: ${media.size} items", style = MaterialTheme.typography.bodySmall)
    if (media.isNotEmpty()) {
        FolderMediaItems(
            folderId = folderId,
            profileId = profileId,
            media = media,
            displayMode = displayMode,
            metadataState = metadataState,
            eventHandler = eventHandler,
            actionLabel = "Hide from linked album",
            onLongPressAction = { _, item ->
                folderViewModel.excludeMediaFromFolder(folderId, profileId, item.id)
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRow(
    folder: FolderEntry,
    profileId: Long,
    folderViewModel: FolderViewModel,
    metadataState: androidx.compose.runtime.State<MediaMetadataState>,
    eventHandler: com.dot.gallery.domain.util.EventHandler,
    mediaSort: LastSort,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onSetCover: () -> Unit,
    onToggleLock: () -> Unit,
    isLocked: Boolean,
    onSelectMultiple: () -> Unit,
    onAddToProfile: () -> Unit,
    onRemoveFromProfile: () -> Unit,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelection: () -> Unit = {},
    grid: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberAppBottomSheetState()
    val folderMedia by remember(folder.id, profileId) {
        folderViewModel.observeRecursiveMedia(folder.id, profileId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    // Covers are selected only from active folder contents. Media explicitly excluded
    // from a linked album may remain visible for restoration, but is not a folder cover.
    val orderedMedia = remember(folderMedia, mediaSort, folder.includeDescendantMedia) {
        val scopedOccurrences = if (folder.includeDescendantMedia) folderMedia
        else folderMedia.filter { it.folderId == folder.id }
        val media = scopedOccurrences.map { it.media }.distinctBy { it.id }
        val sorted = when (mediaSort.kind) {
            FilterKind.DATE, FilterKind.DATE_MODIFIED -> media.sortedBy { it.timestamp }
            FilterKind.NAME -> media.sortedBy { it.label.lowercase() }
            FilterKind.CUSTOM -> media
        }
        if (mediaSort.orderType == OrderType.Descending) sorted.reversed() else sorted
    }
    val persistedCover by remember(folder.coverMediaId) {
        folderViewModel.observeCoverMedia(folder.coverMediaId)
    }.collectAsStateWithLifecycle(initialValue = null)
    val cover = orderedMedia.firstOrNull { it.id == folder.coverMediaId }
        ?: persistedCover
        ?: orderedMedia.firstOrNull()


    val errorContainer = MaterialTheme.colorScheme.errorContainer
    val onErrorContainer = MaterialTheme.colorScheme.onErrorContainer
    val optionList = remember(
        folder.id, folder.isPinned, folder.coverMediaId, isLocked, onToggleLock, onOpen, onSetCover, onRename, onMove, onDelete,
        onSelectMultiple, onAddToProfile, onRemoveFromProfile, errorContainer, onErrorContainer
    ) {
        mutableListOf(
            OptionItem(
                icon = Icons.Outlined.Wallpaper,
                text = "Change cover image",
                onClick = {
                    scope.launch { sheetState.hide(); onSetCover() }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Edit,
                text = "Rename",
                onClick = {
                    scope.launch { sheetState.hide(); onRename() }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Lock,
                text = if (isLocked) "Unlock folder" else "Lock folder",
                onClick = {
                    scope.launch { sheetState.hide(); onToggleLock() }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.PushPin,
                text = if (folder.isPinned) "Unpin from top" else "Pin to top",
                onClick = {
                    scope.launch {
                        sheetState.hide()
                        folderViewModel.setFolderPinned(folder.id, profileId, !folder.isPinned)
                    }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Restore,
                text = "Use automatic cover",
                enabled = folder.coverMediaId != null,
                onClick = {
                    scope.launch {
                        sheetState.hide()
                        folderViewModel.setFolderCoverMedia(folder.id, profileId, null)
                    }
                }
            ),
            OptionItem(
                icon = Icons.Outlined.Add,
                text = "Select multiple",
                onClick = { scope.launch { sheetState.hide(); onSelectMultiple() } }
            ),
            OptionItem(
                icon = Icons.Outlined.Folder,
                text = "Add to profile",
                onClick = { scope.launch { sheetState.hide(); onAddToProfile() } }
            ),
            OptionItem(
                icon = Icons.Outlined.Folder,
                text = "Remove from profile",
                onClick = { scope.launch { sheetState.hide(); onRemoveFromProfile() } }
            ),
        ).toMutableStateList().apply {
            // Keep the destructive action at the top so it remains reachable on
            // short screens where the bottom-sheet option grid can be clipped.
            add(
                0,
                OptionItem(
                    icon = Icons.Outlined.Delete,
                    text = "Delete folder",
                    containerColor = errorContainer,
                    contentColor = onErrorContainer,
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDelete()
                        }
                    }
                )
            )
        }
    }
    OptionSheet(
        state = sheetState,
        optionList = arrayOf(optionList),
        style = OptionLayoutStyle.Grid,
        headerContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (cover != null) {
                    MediaImage(
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)),
                        media = cover,
                        metadataState = metadataState,
                        aspectRatio = 1f,
                        canClick = { false },
                        onMediaClick = {},
                        onItemSelect = {},
                    )
                } else {
                    Icon(
                        Icons.Outlined.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        folder.name.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                    Text(
                        "Folder · ${orderedMedia.size} items",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        val contentModifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelection() else onOpen() },
                onLongClick = {
                    scope.launch { sheetState.show() }
                }
            )
            .padding(10.dp)
        if (grid) {
            Column(
                modifier = contentModifier,
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (cover != null) {
                    MediaImage(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp, max = 156.dp),
                        media = cover,
                        metadataState = metadataState,
                        aspectRatio = 1f,
                        canClick = { true },
                        onMediaClick = { if (selectionMode) onToggleSelection() else onOpen() },
                        onItemSelect = {},
                        onMediaLongClick = { scope.launch { sheetState.show() } }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(folder.name.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 2)
                    if (selectionMode) Checkbox(checked = isSelected, onCheckedChange = { onToggleSelection() })
                    if (isLocked) Icon(Icons.Outlined.Lock, contentDescription = "Locked folder", tint = MaterialTheme.colorScheme.primary)
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text("Folder", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            Row(
                modifier = contentModifier,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                if (cover != null) {
                    MediaImage(
                        modifier = Modifier.size(64.dp),
                        media = cover,
                        metadataState = metadataState,
                        aspectRatio = 1f,
                        canClick = { true },
                        onMediaClick = { if (selectionMode) onToggleSelection() else onOpen() },
                        onItemSelect = {},
                        onMediaLongClick = { scope.launch { sheetState.show() } }
                    )
                } else {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(folder.name.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        if (selectionMode) Checkbox(checked = isSelected, onCheckedChange = { onToggleSelection() })
                        if (isLocked) Icon(Icons.Outlined.Lock, contentDescription = "Locked folder", tint = MaterialTheme.colorScheme.primary)
                    }
                    Text("Folder · ${orderedMedia.size} items", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AddToFolderSheet(
    visible: Boolean,
    profileId: Long,
    mediaIds: List<Long> = emptyList(),
    albumIds: List<Long> = emptyList(),
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val folderViewModel = injectViewModel<FolderViewModel> { folderViewModel }
    val scope = rememberCoroutineScope()
    var folders by remember(profileId) { mutableStateOf(emptyList<FolderEntry>()) }
    var isAdding by remember { mutableStateOf(false) }

    LaunchedEffect(visible, profileId) {
        if (visible) folders = folderViewModel.getAllFolders(profileId)
    }

    AlertDialog(
        onDismissRequest = { if (!isAdding) onDismiss() },
        title = { Text("Add to folder") },
        text = {
            if (folders.isEmpty()) {
                Text("Create a folder first to organize this selection.")
            } else {
                LazyColumn {
                    items(folders, key = { it.id }) { folder ->
                        val ancestors = remember(folder, folders) {
                            val byId = folders.associateBy { it.id }
                            val names = mutableListOf<String>()
                            var parentId = folder.parentFolderId
                            while (parentId != null && names.size <= folders.size) {
                                val parent = byId[parentId] ?: break
                                names += parent.name.orEmpty()
                                parentId = parent.parentFolderId
                            }
                            names.asReversed().joinToString(" / ")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !isAdding) {
                                isAdding = true
                                scope.launch {
                                    mediaIds.distinct().forEach { mediaId ->
                                        val existing = folderViewModel.getExistingLocations(
                                            folder.id, profileId, mediaId
                                        )
                                        if (existing.isEmpty()) {
                                            folderViewModel.addMediaPlacementNow(folder.id, profileId, mediaId)
                                        }
                                    }
                                    albumIds.distinct().forEach { albumId ->
                                        folderViewModel.addAlbumNow(folder.id, profileId, albumId)
                                    }
                                    isAdding = false
                                    onDismiss()
                                }
                            }.padding(vertical = 10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = null)
                            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(folder.name.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                                if (ancestors.isNotBlank()) {
                                    Text(ancestors, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                if (folder.parentFolderId == null) "Folder" else "Subfolder",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isAdding) { Text("Cancel") }
        }
    )
}
