/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */

package com.dot.gallery.feature.albums.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dot.gallery.core.Constants.Animation.enterAnimation
import com.dot.gallery.core.Constants.Animation.exitAnimation
import com.dot.gallery.core.Constants.albumCellsList
import com.dot.gallery.core.LocalMediaDistributor
import com.dot.gallery.core.ScrollToTopHandler
import com.dot.gallery.core.animateOrJumpToTop
import com.dot.gallery.core.image.thumbnail.LocalThumbnailMotion
import com.dot.gallery.core.image.thumbnail.rememberThumbnailMotionState
import com.dot.gallery.core.presentation.components.EmptyAlbum
import com.dot.gallery.core.presentation.components.Error
import com.dot.gallery.core.presentation.components.FilterButton
import com.dot.gallery.core.presentation.components.FilterKind
import com.dot.gallery.core.presentation.components.FilterOption
import com.dot.gallery.core.presentation.components.OptionItem
import com.dot.gallery.core.presentation.components.OptionLayoutStyle
import com.dot.gallery.core.presentation.components.OptionSheet
import com.dot.gallery.core.presentation.components.FloatingTopBarScrim
import com.dot.gallery.core.presentation.components.TopBarScrimScrollFade
import com.dot.gallery.core.presentation.components.topScrimVisibility
import com.dot.gallery.core.presentation.components.GridPinchZoomLayout
import com.dot.gallery.core.presentation.components.LoadingAlbumContent
import com.dot.gallery.core.presentation.components.LocalGalleryPaneChrome
import com.dot.gallery.core.presentation.components.MediaContentState
import com.dot.gallery.core.presentation.components.MediaTypeAlbum
import com.dot.gallery.core.presentation.components.mediaContentState
import com.dot.gallery.core.presentation.components.rememberGridPinchZoomState
import com.dot.gallery.core.presentation.util.LocalHazeState
import com.dot.gallery.core.presentation.util.mediaSharedElement
import com.dot.gallery.core.ui.settings.rememberPreference
import com.dot.gallery.core.ui.util.supportsLoadingShimmer
import com.dot.gallery.core.ui.util.rememberAppBottomSheetState
import com.dot.gallery.domain.model.Album
import com.dot.gallery.domain.model.AlbumGroupWithAlbums
import com.dot.gallery.domain.model.AlbumSectionWithAlbums
import com.dot.gallery.domain.model.AlbumViewType
import com.dot.gallery.domain.model.CollectionWithCount
import com.dot.gallery.domain.model.MediaState
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.domain.model.MergedSubfolderAlbum
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.util.OrderType
import com.dot.gallery.domain.settings.SettingsKeys
import com.dot.gallery.domain.util.MediaOrder
import com.dot.gallery.domain.util.getUri
import com.dot.gallery.feature.albums.ui.collections.CollectionComponent
import com.dot.gallery.feature.albums.ui.collections.CollectionRowComponent
import com.dot.gallery.feature.albums.ui.collections.CollectionThumbnailModel
import com.dot.gallery.feature.albums.ui.components.AlbumComponent
import com.dot.gallery.feature.albums.ui.components.AlbumImage
import com.dot.gallery.feature.albums.ui.components.AlbumGroupComponent
import com.dot.gallery.feature.albums.ui.components.AlbumGroupRowComponent
import com.dot.gallery.feature.albums.ui.components.AlbumRowComponent
import com.dot.gallery.feature.albums.ui.components.AlbumSectionHeader
import com.dot.gallery.feature.albums.ui.components.CarouselPinnedAlbums
import com.dot.gallery.feature.albums.ui.components.CloudAlbumSectionHeader
import com.dot.gallery.feature.albums.ui.components.ProviderIconSlot
import com.dot.gallery.feature.albums.ui.util.AlbumArrangement
import com.dot.gallery.feature.albums.ui.folders.FolderViewModel
import com.dot.gallery.feature.albums.ui.util.AlbumsFilter
import com.dot.gallery.feature.albums.ui.util.AlbumsFilterKind
import com.dot.gallery.feature.albums.ui.util.KEY_ALBUMS_HEADING
import com.dot.gallery.feature.albums.ui.util.KEY_FILTER_BAR
import com.dot.gallery.feature.albums.ui.util.KEY_LIBRARY_HEADER
import com.dot.gallery.feature.albums.ui.util.KEY_PINNED_ALBUMS
import com.dot.gallery.feature.albums.ui.util.albumsFilterBarPinned
import com.dot.gallery.feature.albums.ui.util.bleedHorizontally
import com.dot.gallery.feature.albums.ui.util.availableAlbumFilters
import com.dot.gallery.feature.albums.ui.util.resolveAlbumFilter
import com.dot.gallery.feature.albums.ui.util.albumScreenHorizontalInsets
import com.dot.gallery.feature.albums.ui.util.rememberBottomBarInset
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import com.dot.gallery.feature.albums.generated.resources.Res
import com.dot.gallery.feature.albums.generated.resources.album_filter_all
import com.dot.gallery.feature.albums.generated.resources.album_filter_cloud
import com.dot.gallery.feature.albums.generated.resources.album_filter_collections
import com.dot.gallery.feature.albums.generated.resources.album_filter_device
import com.dot.gallery.feature.albums.generated.resources.albums_heading
import com.dot.gallery.feature.albums.generated.resources.albums_others_section
import com.dot.gallery.feature.albums.generated.resources.album_selection_count
import com.dot.gallery.feature.albums.generated.resources.album_selection_delete
import com.dot.gallery.feature.albums.generated.resources.album_selection_ignore
import com.dot.gallery.feature.albums.generated.resources.album_selection_add_collection
import com.dot.gallery.feature.albums.generated.resources.album_selection_add_profile
import com.dot.gallery.feature.albums.generated.resources.album_selection_remove_profile
import com.dot.gallery.feature.albums.generated.resources.album_selection_cancel
import com.dot.gallery.feature.albums.generated.resources.new_collection
import com.dot.gallery.feature.albums.generated.resources.images_videos
import com.dot.gallery.feature.albums.generated.resources.media_type_albums_section

internal sealed interface LibraryAlbumFolderItem {
    val key: String

    data class AlbumEntry(val album: Album) : LibraryAlbumFolderItem {
        override val key: String = "album_${album.id}"
    }

    data class FolderEntryItem(val folder: FolderEntry) : LibraryAlbumFolderItem {
        override val key: String = "folder_${folder.id}"
    }
}

/**
 * Pure-Compose port of the Albums tab.
 *
 * Platform seams:
 * - [topBar] supplies the app search bar slot (MainSearchBar + nav actions). It receives the
 *   callback that opens album arranging, or null while arranging is unavailable.
 * - [scrollToTopRoute] keys [ScrollToTopHandler] against the app's route name.
 * - [startupGate] defers the media-type card data flow until first content.
 * - [startupReadyEffect] lets the app hook its `StartupContentEffect` tracker.
 * - [supportsTrash] gates recoverable-trash wording (`SdkCompat.supportsTrash`).
 * - [thumbnailActions] wires the "custom album cover" picker/handler flow.
 * - [providerIcon] renders provider brand logos for the cloud album section.
 * - [onMoveAlbumToTrash] receives an album to delete; the app owns the
 *   ActivityResult launcher used for the MediaStore delete/trash request.
 * - [gridSizeIndex] is the persisted album grid size index (the app keeps the
 *   orientation-aware SharedPreferences-backed state).
 * - [header] carries the Library content: Albums and Library are one tab, and this page owns the
 *   scroller because the album grid is the only unbounded part.
 * - [collectionThumbnailModel] maps a collection's thumbnail media id to an
 *   image-loadable model (the app resolves it to a MediaStore content URI).
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AlbumsContent(
    paddingValues: PaddingValues,
    filterOptions: SnapshotStateList<FilterOption>,
    isScrolling: MutableState<Boolean>,
    gridSizeIndex: MutableState<Int>,
    scrollToTopRoute: String,
    topBar: @Composable (onArrange: (() -> Unit)?) -> Unit,
    /** Library shortcuts and sections, scrolled above the albums. Null when they sit in a side pane. */
    header: (@Composable () -> Unit)? = null,
    /** Keeps cards readable where the page is narrower than the window its saved column count suits. */
    minCellWidth: Dp? = null,
    onAlbumClick: (Album) -> Unit,
    onAlbumLongClick: (Album) -> Unit,
    onMoveAlbumToTrash: (Album) -> Unit,
    onIgnoreAlbum: (Album) -> Unit,
    onAddAlbumToProfile: (Album) -> Unit = {},
    onRemoveAlbumFromProfile: (Album) -> Unit = {},
    onAddAlbumToFolder: ((Album) -> Unit)? = null,
    onAddAlbumsToProfiles: (List<Long>) -> Unit = {},
    onRemoveAlbumsFromProfiles: (List<Long>) -> Unit = {},
    onMultiSelectModeChange: (Boolean) -> Unit = {},
    onAddAlbumsToCollection: ((List<Long>) -> Unit)? = null,
    onAddAlbumsToFolder: ((List<Long>) -> Unit)? = null,
    folderOnlyAlbumIds: Set<Long> = emptySet(),
    onLockAlbum: (Album) -> Unit,
    onGroupClick: (AlbumGroupWithAlbums) -> Unit = {},
    onRenameGroup: (AlbumGroupWithAlbums) -> Unit = {},
    onDeleteGroup: (AlbumGroupWithAlbums) -> Unit = {},
    onEditGroup: (AlbumGroupWithAlbums) -> Unit = {},
    lockedGroupIds: Set<Long> = emptySet(),
    onToggleGroupLock: ((AlbumGroupWithAlbums) -> Unit)? = null,
    onAddToGroup: ((Album) -> Unit)? = null,
    onToggleMergeSubfolders: ((Album) -> Unit)? = null,
    onMergeParentSubfolders: ((Album) -> Unit)? = null,
    onToggleMergedSubfolderDisplayMode: ((Album) -> Unit)? = null,
    onCollectionClick: (CollectionWithCount) -> Unit = {},
    onCollectionRename: (CollectionWithCount) -> Unit = {},
    onCollectionDelete: (CollectionWithCount) -> Unit = {},
    onCollectionTogglePin: (CollectionWithCount) -> Unit = {},
    onCollectionEditAlbums: (CollectionWithCount) -> Unit = {},
    lockedCollectionIds: Set<Long> = emptySet(),
    onToggleCollectionLock: ((CollectionWithCount) -> Unit)? = null,
    onCreateCollection: () -> Unit = {},
    onCreateFolder: () -> Unit = {},
    folders: List<FolderEntry> = emptyList(),
    collections: List<CollectionWithCount> = emptyList(),
    folderViewModel: FolderViewModel? = null,
    folderProfileId: Long = 0L,
    onFolderClick: (FolderEntry) -> Unit = {},
    onFolderLongClick: (FolderEntry) -> Unit = {},
    onSetFolderCover: ((FolderEntry) -> Unit)? = null,
    onAddFolderToProfile: ((FolderEntry) -> Unit)? = null,
    onRemoveFolderFromProfile: ((FolderEntry) -> Unit)? = null,
    onDeleteFolders: ((List<Long>) -> Unit)? = null,
    lockedFolderIds: Set<Long> = emptySet(),
    onToggleFolderLock: ((FolderEntry) -> Unit)? = null,
    onMoveToSection: ((Album) -> Unit)? = null,
    onToggleSectionExpanded: (AlbumSectionWithAlbums, Boolean) -> Unit = { _, _ -> },
    startupGate: AlbumsStartupGate? = null,
    startupReadyEffect: @Composable (ready: Boolean) -> Unit = {},
    supportsTrash: Boolean = true,
    thumbnailActions: AlbumThumbnailActions? = null,
    providerIcon: ProviderIconSlot? = null,
    collectionThumbnailModel: CollectionThumbnailModel = { null },
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
) {
    val distributor = LocalMediaDistributor.current
    val mergedSubfolderAlbums by distributor.mergedSubfolderAlbumsFlow.collectAsState()
    val mergedSubfolderIds = remember(mergedSubfolderAlbums) {
        mergedSubfolderAlbums.mapTo(HashSet()) { it.id }
    }
    val subGalleryIds = remember(mergedSubfolderAlbums) {
        mergedSubfolderAlbums.filter {
            it.displayMode == MergedSubfolderAlbum.DISPLAY_MODE_SUB_GALLERY
        }.mapTo(HashSet()) { it.id }
    }
    val timelineForTypeCards = remember(startupGate, distributor) {
        if (startupGate == null) distributor.timelineMediaFlow
        else flow {
            startupGate.awaitFirstContent()
            emitAll(distributor.timelineMediaFlow)
        }
    }
    val mediaState = timelineForTypeCards.collectAsState(
        context = Dispatchers.Default,
        initial = MediaState<UriMedia>()
    )
    val sourceAlbumsState = distributor.albumsFlow.collectAsState()
    val albumsState = remember(sourceAlbumsState.value, folderOnlyAlbumIds) {
        mutableStateOf(
            sourceAlbumsState.value.copy(
                albums = sourceAlbumsState.value.albums.filterNot { it.id in folderOnlyAlbumIds },
                albumsWithBlacklisted = sourceAlbumsState.value.albumsWithBlacklisted.filterNot { it.id in folderOnlyAlbumIds },
                albumsUnpinned = sourceAlbumsState.value.albumsUnpinned.filterNot { it.id in folderOnlyAlbumIds },
                albumsCloud = sourceAlbumsState.value.albumsCloud.filterNot { it.id in folderOnlyAlbumIds },
                albumsPinned = sourceAlbumsState.value.albumsPinned.filterNot { it.id in folderOnlyAlbumIds },
                albumGroups = sourceAlbumsState.value.albumGroups.mapNotNull { group ->
                    val members = group.albums.filterNot { it.id in folderOnlyAlbumIds }
                    if (members.isEmpty()) null else group.copy(albums = members)
                },
                albumSections = sourceAlbumsState.value.albumSections.mapNotNull { section ->
                    val members = section.albums.filterNot { it.id in folderOnlyAlbumIds }
                    if (members.isEmpty()) null else section.copy(albums = members)
                }
            )
        )
    }
    var multiSelectAlbums by rememberSaveable { mutableStateOf(false) }
    var multiSelectFolders by rememberSaveable { mutableStateOf(false) }
    var selectedFolderIds by remember { mutableStateOf(emptySet<Long>()) }
    var showDeleteFoldersConfirm by rememberSaveable { mutableStateOf(false) }
    var selectedAlbumIds by remember { mutableStateOf(emptySet<Long>()) }
    val selectedAlbums = remember(selectedAlbumIds, albumsState.value.albums) {
        albumsState.value.albums.filter { it.id in selectedAlbumIds }
    }
    val selectedAlbumIdsForAction = remember(selectedAlbums) {
        selectedAlbums.flatMap { album ->
            album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
        }.distinct()
    }
    val toggleAlbumSelection: (Album) -> Unit = { album ->
        selectedAlbumIds = if (album.id in selectedAlbumIds) {
            selectedAlbumIds - album.id
        } else {
            selectedAlbumIds + album.id
        }
        if (selectedAlbumIds.isEmpty()) multiSelectAlbums = false
    }
    val startAlbumSelection: (Album) -> Unit = { album ->
        selectedFolderIds = emptySet()
        multiSelectFolders = false
        selectedAlbumIds = setOf(album.id)
        multiSelectAlbums = true
    }
    val handleAlbumClick: (Album) -> Unit = { album ->
        if (multiSelectAlbums) toggleAlbumSelection(album) else onAlbumClick(album)
    }
    val clearAlbumSelection: () -> Unit = {
        selectedAlbumIds = emptySet()
        multiSelectAlbums = false
    }

    val clearFolderSelection: () -> Unit = {
        selectedFolderIds = emptySet()
        multiSelectFolders = false
    }
    val toggleFolderSelection: (FolderEntry) -> Unit = { folder ->
        selectedFolderIds = if (folder.id in selectedFolderIds) {
            selectedFolderIds - folder.id
        } else {
            selectedFolderIds + folder.id
        }
        if (selectedFolderIds.isEmpty()) multiSelectFolders = false
    }
    val startFolderSelection: (FolderEntry) -> Unit = { folder ->
        selectedAlbumIds = emptySet()
        multiSelectAlbums = false
        selectedFolderIds = setOf(folder.id)
        multiSelectFolders = true
    }
    LaunchedEffect(multiSelectAlbums, multiSelectFolders) {
        onMultiSelectModeChange(multiSelectAlbums || multiSelectFolders)
    }
    DisposableEffect(Unit) {
        onDispose { onMultiSelectModeChange(false) }
    }
    startupReadyEffect(!albumsState.value.isLoading)

    // Cloud albums grouped by provider (e.g. SMB, IMMICH) for their dedicated section.
    val cloudProviderGroups = remember(albumsState.value.albumsCloud) {
        albumsState.value.albumsCloud
            .groupBy { it.relativePath.removePrefix("cloud/").substringBefore("/") }
            .toList()
    }

    // Virtual "albums" grouping the whole library by media type (Videos/Photos/GIFs/Raw).
    // Derived from the already-collected timeline media; empty types are dropped.
    val mediaTypeLabels = MediaTypeAlbum.entries.associateWith { stringResource(it.labelRes) }
    val showMediaTypeAlbums by rememberPreference(SettingsKeys.showMediaTypeAlbums)
    val timelineMedia = mediaState.value.media
    // Scans the whole timeline, so it stays off the main thread.
    val mediaTypeAlbums by produceState(emptyList<Album>(), timelineMedia, showMediaTypeAlbums, mediaTypeLabels) {
        value = withContext(Dispatchers.Default) {
        if (!showMediaTypeAlbums) emptyList()
        else MediaTypeAlbum.entries.mapNotNull { type ->
            val matches = timelineMedia.filter { type.matches(it) }
            if (matches.isEmpty()) return@mapNotNull null
            Album(
                id = type.albumId,
                label = mediaTypeLabels.getValue(type),
                uri = matches.first().getUri(),
                pathToThumbnail = "",
                relativePath = "",
                timestamp = 0,
                count = matches.size.toLong()
            )
        }
        }
    }

    val showPinnedAlbums by rememberPreference(SettingsKeys.showPinnedAlbums)
    val visiblePinned = if (showPinnedAlbums) albumsState.value.albumsPinned else emptyList()

    val availableFilters = remember(albumsState.value, cloudProviderGroups, mediaTypeAlbums, collections) {
        availableAlbumFilters(
            hasDevice = albumsState.value.albumsUnpinned.isNotEmpty(),
            sectionIds = albumsState.value.albumSections.map { it.section.id },
            hasCollections = collections.isNotEmpty(),
            hasCloud = cloudProviderGroups.isNotEmpty(),
            hasMediaTypes = mediaTypeAlbums.isNotEmpty(),
        )
    }
    var selectedFilter by rememberSaveable(stateSaver = AlbumsFilter.Saver) { mutableStateOf(AlbumsFilter.All) }
    val activeFilter = resolveAlbumFilter(selectedFilter, availableFilters)
    val activeKind = activeFilter.kind
    val showAll = activeKind == AlbumsFilterKind.ALL
    val showDevice = showAll || activeKind == AlbumsFilterKind.DEVICE
    val showCloud = showAll || activeKind == AlbumsFilterKind.CLOUD
    val showMediaTypes = showAll || activeKind == AlbumsFilterKind.MEDIA_TYPES
    val visibleGroups = if (showDevice) albumsState.value.albumGroups else emptyList()
    // A chip already names its section, so that view drops the header and ignores collapsing.
    val showSectionHeaders = activeKind != AlbumsFilterKind.SECTION
    val visibleSections = remember(activeFilter, albumsState.value.albumSections) {
        when {
            showDevice -> albumsState.value.albumSections
            activeKind == AlbumsFilterKind.SECTION -> albumsState.value.albumSections
                .filter { it.section.id == activeFilter.sectionId }
                .map { it.copy(section = it.section.copy(isExpanded = true)) }
            else -> emptyList()
        }
    }
    val visibleCollections = if (showDevice || activeKind == AlbumsFilterKind.COLLECTIONS) collections else emptyList()
    val visibleCloudGroups = if (showCloud) cloudProviderGroups else emptyList()
    val visibleMediaTypes = if (showMediaTypes) mediaTypeAlbums else emptyList()
    val filterChips: (@Composable (bleed: Dp) -> Unit)? = remember(
        availableFilters, activeFilter, albumsState.value.albumSections
    ) {
        if (availableFilters.isEmpty()) null else {
            { bleed ->
                AlbumsFilterChips(
                    bleed = bleed,
                    filters = availableFilters,
                    sections = albumsState.value.albumSections,
                    selected = activeFilter,
                    onSelect = { selectedFilter = it },
                )
            }
        }
    }

    var lastCellIndex by gridSizeIndex

    val pinchState = rememberGridPinchZoomState(
        cellsList = albumCellsList,
        initialCellsIndex = lastCellIndex
    )
    val listState = rememberLazyListState()
    var viewType by rememberPreference(SettingsKeys.albumViewType)
    // album covers render through the shared RenderImage, so publishing the
    // active view's debounced scroll-motion makes them use the cheap MOTION tier while scrolling.
    val thumbnailMotion = rememberThumbnailMotionState({
        when (viewType) {
            AlbumViewType.LIST -> listState.isScrollInProgress
            else -> pinchState.gridState.isScrollInProgress
        }
    })

    LaunchedEffect(pinchState.isZooming) {
        lastCellIndex = albumCellsList.indexOf(pinchState.currentCells)
    }
    // Folding or unfolding keeps this composition, but each window size stores its own column count.
    LaunchedEffect(lastCellIndex) {
        if (!pinchState.isZooming) pinchState.updateCellsIndex(lastCellIndex)
    }
    val lastSort by rememberPreference(SettingsKeys.albumLastSort)
    LaunchedEffect(lastSort) {
        // Custom ordering applies to media inside an album, not to the albums list.
        // If that value is persisted here, fall back to the date filter rather than
        // failing to find a matching album-list filter.
        val selectedFilter = filterOptions.firstOrNull { it.filterKind == lastSort.kind }
            ?: filterOptions.firstOrNull { it.filterKind == FilterKind.DATE }
        selectedFilter?.onClick(
            when (lastSort.kind) {
                FilterKind.DATE -> MediaOrder.Date(lastSort.orderType)
                FilterKind.DATE_MODIFIED -> MediaOrder.DateModified(lastSort.orderType)
                FilterKind.NAME -> MediaOrder.Label(lastSort.orderType)
                FilterKind.CUSTOM -> MediaOrder.Date(lastSort.orderType)
            }
        )
    }

    // Manual arrangement: arranged albums keep the stored order, the rest fall under
    // "Others" and follow the active sort.
    var customOrder by rememberPreference(SettingsKeys.albumCustomOrder)
    val arrangement = remember(albumsState.value.albumsUnpinned, customOrder) {
        AlbumArrangement.split(albumsState.value.albumsUnpinned, customOrder)
    }
    val visibleArranged = if (showDevice) arrangement.arranged else emptyList()
    val visibleOthers = if (showDevice) arrangement.others else emptyList()
    val showOthersHeader = arrangement.hasArrangement && visibleOthers.isNotEmpty()
    val visibleFolders = if (showDevice) folders.filter { it.parentFolderId == null } else emptyList()
    val unifiedAlbumFolderItems = remember(visibleArranged, visibleOthers, visibleFolders, lastSort, customOrder) {
        val albums = visibleArranged + visibleOthers
        val mixed = albums.map { LibraryAlbumFolderItem.AlbumEntry(it) } +
            visibleFolders.map { LibraryAlbumFolderItem.FolderEntryItem(it) }
        when (lastSort.kind) {
            FilterKind.NAME -> {
                val sorted = mixed.sortedBy {
                    when (it) {
                        is LibraryAlbumFolderItem.AlbumEntry -> it.album.label.lowercase()
                        is LibraryAlbumFolderItem.FolderEntryItem -> it.folder.name.orEmpty().lowercase()
                    }
                }
                if (lastSort.orderType == com.dot.gallery.domain.util.OrderType.Descending) sorted.reversed() else sorted
            }
            FilterKind.DATE, FilterKind.DATE_MODIFIED -> {
                val sorted = mixed.sortedBy {
                    when (it) {
                        is LibraryAlbumFolderItem.AlbumEntry -> it.album.timestamp
                        is LibraryAlbumFolderItem.FolderEntryItem -> it.folder.createdAt / 1000L
                    }
                }
                if (lastSort.orderType == com.dot.gallery.domain.util.OrderType.Descending) sorted.reversed() else sorted
            }
            FilterKind.CUSTOM -> {
                val customSplit = AlbumArrangement.split(
                    sortedAlbums = mixed,
                    order = customOrder,
                    idOf = { entry ->
                        when (entry) {
                            is LibraryAlbumFolderItem.AlbumEntry -> entry.album.id
                            is LibraryAlbumFolderItem.FolderEntryItem -> -entry.folder.id
                        }
                    },
                    sourceIdsOf = { entry ->
                        when (entry) {
                            is LibraryAlbumFolderItem.AlbumEntry -> entry.album.sourceAlbumIds
                            is LibraryAlbumFolderItem.FolderEntryItem -> emptyList()
                        }
                    },
                )
                customSplit.arranged + customSplit.others
            }
        }
    }
    val canArrange = albumsState.value.albumSections.isEmpty() && unifiedAlbumFolderItems.size > 1
    var arranging by rememberSaveable { mutableStateOf(false) }
    if (arranging && !canArrange) arranging = false

    // Re-tapping the Albums tab scrolls the active view back to the top.
    ScrollToTopHandler(scrollToTopRoute) {
        when (viewType) {
            AlbumViewType.GRID -> pinchState.gridState.animateOrJumpToTop()
            AlbumViewType.LIST -> listState.animateOrJumpToTop()
        }
    }

    val horizontalInsets = albumScreenHorizontalInsets(
        paddingValues = paddingValues,
        layoutDirection = LocalLayoutDirection.current,
    )
    // In a rail or split layout the page sits in a tinted pane and must not paint over it.
    val pageColor = if (LocalGalleryPaneChrome.current) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else MaterialTheme.colorScheme.background
    Scaffold(
        modifier = Modifier
            .padding(horizontalInsets)
            .consumeWindowInsets(horizontalInsets),
        containerColor = pageColor,
        topBar = {
            if (!multiSelectAlbums && !multiSelectFolders) {
                topBar(if (canArrange && !arranging) ({ arranging = true }) else null)
            }
        }
    ) { innerPaddingValues ->
        // hazeSource stays attached in every content state so the search bar keeps its
        // frosted effect when the grid is empty/loading/error (#areas.isEmpty = no draw).
        Box(modifier = Modifier.fillMaxSize().hazeSource(LocalHazeState.current)) {
        when (mediaContentState(
            isLoading = albumsState.value.isLoading,
            error = albumsState.value.error,
            isEmpty = albumsState.value.albums.isEmpty() && folders.isEmpty() && collections.isEmpty() && albumsState.value.albumGroups.isEmpty(),
        )) {
            MediaContentState.ERROR -> HeaderAbove(header, innerPaddingValues) {
                Error(
                    modifier = if (header == null) Modifier.padding(innerPaddingValues) else Modifier,
                    errorMessage = albumsState.value.error,
                )
            }
            MediaContentState.LOADING -> HeaderAbove(header, innerPaddingValues) {
                LoadingAlbum(grid = albumCellsList.size - lastCellIndex)
            }
            MediaContentState.EMPTY -> HeaderAbove(header, innerPaddingValues) { EmptyAlbum() }
            MediaContentState.CONTENT -> CompositionLocalProvider(LocalThumbnailMotion provides thumbnailMotion) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (arranging) {
            AlbumsArrangeContent(
                items = unifiedAlbumFolderItems,
                viewType = viewType,
                gridCells = pinchState.currentCells,
                contentPadding = PaddingValues(
                    top = innerPaddingValues.calculateTopPadding(),
                    bottom = rememberBottomBarInset(innerPaddingValues) + 16.dp + 64.dp
                ),
                hasArrangement = customOrder.isNotEmpty(),
                mergedSubfolderIds = mergedSubfolderIds,
                subGalleryIds = subGalleryIds,
                providerIcon = providerIcon,
                folderViewModel = folderViewModel,
                folderProfileId = folderProfileId,
                onCancel = { arranging = false },
                onReset = {
                    customOrder = emptyList()
                    arranging = false
                },
                onDone = { draft, changed ->
                    if (changed) {
                        customOrder = AlbumArrangement.mergeOrder(
                            customOrder,
                            draft,
                            idOf = { entry ->
                                when (entry) {
                                    is LibraryAlbumFolderItem.AlbumEntry -> entry.album.id
                                    is LibraryAlbumFolderItem.FolderEntryItem -> -entry.folder.id
                                }
                            },
                            sourceIdsOf = { entry ->
                                when (entry) {
                                    is LibraryAlbumFolderItem.AlbumEntry -> entry.album.sourceAlbumIds
                                    is LibraryAlbumFolderItem.FolderEntryItem -> emptyList()
                                }
                            },
                        )
                    }
                    arranging = false
                },
            )
        } else when (viewType) {
            AlbumViewType.GRID -> {
                with(sharedTransitionScope) {
                    GridPinchZoomLayout(
                        state = pinchState,
                        indicatorTopPadding = innerPaddingValues.calculateTopPadding() + 16.dp,
                    ) {
                        LaunchedEffect(gridState) {
                            snapshotFlow { gridState.isScrollInProgress }.collect { isScrolling.value = it }
                        }
                        val bottomBarInset = rememberBottomBarInset(innerPaddingValues)
                        LazyVerticalGrid(
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            columns = minCellWidth?.let { minWidth ->
                                ReadableGridCells(albumCellsList.size - albumCellsList.indexOf(gridCells), minWidth)
                            } ?: gridCells,
                            contentPadding = PaddingValues(
                                start = PageSidePadding,
                                end = PageSidePadding,
                                top = innerPaddingValues.calculateTopPadding(),
                                bottom = bottomBarInset + 16.dp + if (multiSelectAlbums) 224.dp else 64.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (header != null) {
                                item(
                                    span = { GridItemSpan(maxLineSpan) },
                                    key = KEY_LIBRARY_HEADER
                                ) {
                                    Box(Modifier.pinchItem(key = KEY_LIBRARY_HEADER)) { header() }
                                }
                            }
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = KEY_ALBUMS_HEADING
                            ) {
                                if (!multiSelectAlbums) {
                                    AlbumsHeading(
                                        modifier = Modifier.pinchItem(key = KEY_ALBUMS_HEADING),
                                        albumCount = albumsState.value.albums.size + folders.size,
                                        filterOptions = filterOptions,
                                        viewType = viewType,
                                        onViewTypeChange = { viewType = it },
                                        onCreateCollection = onCreateCollection,
                                        onCreateFolder = onCreateFolder,
                                    )
                                }
                            }
                            if (visiblePinned.isNotEmpty()) item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = KEY_PINNED_ALBUMS
                            ) {
                                AnimatedVisibility(
                                    visible = visiblePinned.isNotEmpty(),
                                    enter = enterAnimation,
                                    exit = exitAnimation
                                ) {
                                    CarouselPinnedAlbums(
                                        bleed = PageSidePadding,
                                        albumList = visiblePinned,
                                        onAlbumClick = onAlbumClick,
                                        onAlbumLongClick = onAlbumLongClick,
                                        mergedSubfolderIds = mergedSubfolderIds,
                                        subGalleryIds = subGalleryIds,
                                        onToggleMergeSubfolders = onToggleMergeSubfolders,
                                        onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode
                                    )
                                }
                            }
                            if (filterChips != null && !multiSelectAlbums) {
                                item(
                                    span = { GridItemSpan(maxLineSpan) },
                                    key = KEY_FILTER_BAR
                                ) {
                                    Box(Modifier.pinchItem(key = KEY_FILTER_BAR)) { filterChips(PageSidePadding) }
                                }
                            }
                            items(
                                items = visibleGroups,
                                key = { group -> "group_${group.group.id}" }
                            ) { group ->
                                AlbumGroupComponent(
                                    modifier = Modifier
                                        .pinchItem(key = "group_${group.group.id}")
                                        .animateItem(),
                                    groupWithAlbums = group,
                                    onGroupClick = onGroupClick,
                                    onRenameGroup = onRenameGroup,
                                    onDeleteGroup = onDeleteGroup,
                                    onEditGroup = onEditGroup,
                                    isLocked = group.group.id in lockedGroupIds,
                                    onToggleLock = onToggleGroupLock
                                )
                            }
                            // Album Sections (when enabled)
                            visibleSections.forEach { sectionWithAlbums ->
                                if (showSectionHeaders) item(
                                    span = { GridItemSpan(maxLineSpan) },
                                    key = "section_header_${sectionWithAlbums.section.id}"
                                ) {
                                    AlbumSectionHeader(
                                        modifier = Modifier.animateItem(),
                                        sectionWithAlbums = sectionWithAlbums,
                                        onToggleExpanded = { expanded ->
                                            onToggleSectionExpanded(sectionWithAlbums, expanded)
                                        }
                                    )
                                }
                                if (sectionWithAlbums.section.isExpanded) {
                                    items(
                                        items = sectionWithAlbums.albums,
                                        key = { item -> "section_${sectionWithAlbums.section.id}_${item.id}" }
                                    ) { item ->
                                        AlbumComponent(
                                            modifier = Modifier
                                                .pinchItem(key = "section_${sectionWithAlbums.section.id}_${item.id}")
                                                .animateItem(),
                                            thumbnailModifier = Modifier
                                                .mediaSharedElement(
                                                    album = item,
                                                    animatedVisibilityScope = animatedContentScope
                                                ),
                                            album = item,
                                            onItemClick = handleAlbumClick,
                                            onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                            isSelected = item.id in selectedAlbumIds,
                                            onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                            onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                            onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                            onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                            onMoveAlbumToTrash = onMoveAlbumToTrash,
                                            onToggleIgnoreClick = onIgnoreAlbum,
                                            onToggleLockClick = onLockAlbum,
                                            onAddToGroup = onAddToGroup,
                                            onMoveToSection = onMoveToSection,
                                            onToggleMergeSubfolders = onToggleMergeSubfolders,
                                            onMergeParentSubfolders = onMergeParentSubfolders,
                                            onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode,
                                            isMergedSubfolder = item.id in mergedSubfolderIds,
                                            isSubGallery = item.id in subGalleryIds,
                                            supportsTrash = supportsTrash,
                                            thumbnailActions = thumbnailActions,
                                            providerIcon = providerIcon,
                                        )
                                    }
                                }
                            }
                            // Albums and top-level folders share one sortable library sequence.
                            items(
                                items = unifiedAlbumFolderItems,
                                key = { it.key }
                            ) { entry ->
                                when (entry) {
                                    is LibraryAlbumFolderItem.AlbumEntry -> {
                                        val item = entry.album
                                        AlbumComponent(
                                            modifier = Modifier
                                                .pinchItem(key = entry.key)
                                                .animateItem(),
                                            thumbnailModifier = Modifier.mediaSharedElement(
                                                album = item,
                                                animatedVisibilityScope = animatedContentScope
                                            ),
                                            album = item,
                                            onItemClick = handleAlbumClick,
                                            onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                            isSelected = item.id in selectedAlbumIds,
                                            onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                            onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                            onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                            onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                            onMoveAlbumToTrash = onMoveAlbumToTrash,
                                            onToggleIgnoreClick = onIgnoreAlbum,
                                            onToggleLockClick = onLockAlbum,
                                            onAddToGroup = onAddToGroup,
                                            onMoveToSection = onMoveToSection,
                                            onToggleMergeSubfolders = onToggleMergeSubfolders,
                                            onMergeParentSubfolders = onMergeParentSubfolders,
                                            onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode,
                                            isMergedSubfolder = item.id in mergedSubfolderIds,
                                            isSubGallery = item.id in subGalleryIds,
                                            supportsTrash = supportsTrash,
                                            thumbnailActions = thumbnailActions,
                                            providerIcon = providerIcon,
                                        )
                                    }
                                    is LibraryAlbumFolderItem.FolderEntryItem -> {
                                        val folder = entry.folder
                                        FolderLibraryComponent(
                                            modifier = Modifier.pinchItem(key = entry.key).animateItem(),
                                            folder = folder,
                                            grid = true,
                                            folderViewModel = folderViewModel,
                                            profileId = folderProfileId,
                                            onClick = { if (multiSelectFolders) toggleFolderSelection(folder) else onFolderClick(folder) },

                                            onSetCover = onSetFolderCover?.let { callback -> { callback(folder) } },

                                            onAddToProfile = onAddFolderToProfile?.let { callback -> { callback(folder) } },

                                            onRemoveFromProfile = onRemoveFolderFromProfile?.let { callback -> { callback(folder) } },
                                             isLocked = folder.id in lockedFolderIds,
                                             onToggleLock = onToggleFolderLock?.let { callback -> { callback(folder) } },
                                             onSelectMultiple = { startFolderSelection(folder) },
                                             selectionMode = multiSelectFolders,
                                             isSelected = folder.id in selectedFolderIds,
                                        )
                                    }
                                }
                            }
                            items(
                                items = visibleCollections,
                                key = { "collection_${it.collection.id}" }
                            ) { collectionWithCount ->
                                CollectionComponent(
                                    modifier = Modifier
                                        .pinchItem(key = "collection_${collectionWithCount.collection.id}")
                                        .animateItem(),
                                    collectionWithCount = collectionWithCount,
                                    onItemClick = onCollectionClick,
                                    onRename = onCollectionRename,
                                    onDelete = onCollectionDelete,
                                    onTogglePin = onCollectionTogglePin,
                                    onEditAlbums = onCollectionEditAlbums,
                                    collectionThumbnailModel = collectionThumbnailModel,
                                    isLocked = collectionWithCount.collection.id in lockedCollectionIds,
                                    onToggleLock = onToggleCollectionLock
                                )
                            }
                            // Dedicated cloud section, grouped per provider with its logo.
                            visibleCloudGroups.forEach { (providerName, cloudAlbums) ->
                                item(
                                    span = { GridItemSpan(maxLineSpan) },
                                    key = "cloud_header_$providerName"
                                ) {
                                    CloudAlbumSectionHeader(
                                        modifier = Modifier.animateItem(),
                                        providerName = providerName,
                                        count = cloudAlbums.size,
                                        providerIcon = providerIcon,
                                    )
                                }
                                items(
                                    items = cloudAlbums,
                                    key = { "cloud_${it.id}" }
                                ) { item ->
                                    AlbumComponent(
                                        modifier = Modifier
                                            .pinchItem(key = "cloud_${item.id}")
                                            .animateItem(),
                                        thumbnailModifier = Modifier
                                            .mediaSharedElement(
                                                album = item,
                                                animatedVisibilityScope = animatedContentScope
                                            ),
                                        album = item,
                                        onItemClick = handleAlbumClick,
                                        onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                        isSelected = item.id in selectedAlbumIds,
                                        onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                        onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                            onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                        onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                        onMoveAlbumToTrash = onMoveAlbumToTrash,
                                        onToggleIgnoreClick = onIgnoreAlbum,
                                        isMergedSubfolder = false,
                                        supportsTrash = supportsTrash,
                                        thumbnailActions = thumbnailActions,
                                        providerIcon = providerIcon,
                                    )
                                }
                            }
                            // Media type albums (Videos/Photos/GIFs/Raw) sit at the very
                            // bottom, below every real and cloud album.
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "mediaTypesHeader"
                            ) {
                                AnimatedVisibility(
                                    visible = visibleMediaTypes.isNotEmpty(),
                                    enter = enterAnimation,
                                    exit = exitAnimation
                                ) {
                                    Text(
                                        modifier = Modifier
                                            .pinchItem(key = "mediaTypesHeader")
                                            .padding(horizontal = 8.dp)
                                            .padding(vertical = 24.dp),
                                        text = stringResource(Res.string.media_type_albums_section),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            items(
                                items = visibleMediaTypes,
                                key = { item -> "mediatype_${item.id}" }
                            ) { item ->
                                AlbumComponent(
                                    modifier = Modifier
                                        .pinchItem(key = "mediatype_${item.id}")
                                        .animateItem(),
                                    album = item,
                                    onItemClick = onAlbumClick,
                                    isMergedSubfolder = false,
                                    supportsTrash = supportsTrash,
                                    thumbnailActions = thumbnailActions,
                                    providerIcon = providerIcon,
                                )
                            }

                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "albumDetails"
                            ) {
                                AnimatedVisibility(
                                    visible = mediaState.value.media.isNotEmpty() && albumsState.value.albums.isNotEmpty(),
                                    enter = enterAnimation,
                                    exit = exitAnimation
                                ) {
                                    Text(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pinchItem(key = "albumDetails")
                                            .padding(horizontal = 8.dp)
                                            .padding(vertical = 24.dp),
                                        text = stringResource(
                                            Res.string.images_videos,
                                            mediaState.value.media.size
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "emptyAlbums"
                            ) {
                                AnimatedVisibility(
                                    visible = albumsState.value.albums.isEmpty() && albumsState.value.error.isEmpty() && !albumsState.value.isLoading,
                                    enter = enterAnimation,
                                    exit = exitAnimation
                                ) {
                                    EmptyAlbum()
                                }
                            }

                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "loadingAlbums"
                            ) {
                                AnimatedVisibility(
                                    visible = albumsState.value.isLoading,
                                    enter = enterAnimation,
                                    exit = exitAnimation
                                ) {
                                    LoadingAlbum(grid = albumCellsList.size - lastCellIndex)
                                }
                            }
                        }
                    }
                }
            }

            AlbumViewType.LIST -> {
                with(sharedTransitionScope) {
                    LaunchedEffect(listState) {
                        snapshotFlow { listState.isScrollInProgress }.collect { isScrolling.value = it }
                    }
                    val bottomBarInset = rememberBottomBarInset(innerPaddingValues)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = PageSidePadding,
                            end = PageSidePadding,
                            top = innerPaddingValues.calculateTopPadding(),
                            bottom = bottomBarInset + 16.dp + if (multiSelectAlbums) 224.dp else 64.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (header != null) {
                            item(KEY_LIBRARY_HEADER) { header() }
                        }
                        item(KEY_ALBUMS_HEADING) {
                            if (!multiSelectAlbums) {
                                AlbumsHeading(
                                    albumCount = albumsState.value.albums.size,
                                    filterOptions = filterOptions,
                                    viewType = viewType,
                                    onViewTypeChange = { viewType = it },
                                    onCreateCollection = onCreateCollection,
                                    onCreateFolder = onCreateFolder,
                                )
                            }
                        }
                        if (visiblePinned.isNotEmpty()) item(KEY_PINNED_ALBUMS) {
                            AnimatedVisibility(
                                visible = visiblePinned.isNotEmpty(),
                                enter = enterAnimation,
                                exit = exitAnimation
                            ) {
                                CarouselPinnedAlbums(
                                    bleed = PageSidePadding,
                                    albumList = visiblePinned,
                                    onAlbumClick = onAlbumClick,
                                    onAlbumLongClick = onAlbumLongClick,
                                    mergedSubfolderIds = mergedSubfolderIds,
                                    subGalleryIds = subGalleryIds,
                                    onToggleMergeSubfolders = onToggleMergeSubfolders,
                                    onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode
                                )
                            }
                        }


                        if (filterChips != null) {
                            item(KEY_FILTER_BAR) { filterChips(PageSidePadding) }
                        }

                        items(
                            items = visibleGroups,
                            key = { group -> "group_${group.group.id}" }
                        ) { group ->
                            AlbumGroupRowComponent(
                                modifier = Modifier.animateItem(),
                                groupWithAlbums = group,
                                onGroupClick = onGroupClick,
                                onRenameGroup = onRenameGroup,
                                onDeleteGroup = onDeleteGroup,
                                onEditGroup = onEditGroup,
                                isLocked = group.group.id in lockedGroupIds,
                                onToggleLock = onToggleGroupLock
                            )
                        }

                        // Album Sections (when enabled) - LIST view
                        visibleSections.forEach { sectionWithAlbums ->
                            if (showSectionHeaders) item(key = "section_header_${sectionWithAlbums.section.id}") {
                                AlbumSectionHeader(
                                    modifier = Modifier.animateItem(),
                                    sectionWithAlbums = sectionWithAlbums,
                                    onToggleExpanded = { expanded ->
                                        onToggleSectionExpanded(sectionWithAlbums, expanded)
                                    }
                                )
                            }
                            if (sectionWithAlbums.section.isExpanded) {
                                items(
                                    items = sectionWithAlbums.albums,
                                    key = { item -> "section_${sectionWithAlbums.section.id}_${item.id}" }
                                ) { item ->
                                    AlbumRowComponent(
                                        modifier = Modifier.animateItem(),
                                        thumbnailModifier = Modifier
                                            .mediaSharedElement(
                                                album = item,
                                                animatedVisibilityScope = animatedContentScope
                                            ),
                                        album = item,
                                        onItemClick = handleAlbumClick,
                                        onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                        isSelected = item.id in selectedAlbumIds,
                                        onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                        onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                            onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                        onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                        onMoveAlbumToTrash = onMoveAlbumToTrash,
                                        onToggleIgnoreClick = onIgnoreAlbum,
                                        onToggleLockClick = onLockAlbum,
                                        onAddToGroup = onAddToGroup,
                                        onMoveToSection = onMoveToSection,
                                        onToggleMergeSubfolders = onToggleMergeSubfolders,
                                        onMergeParentSubfolders = onMergeParentSubfolders,
                                        onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode,
                                        isMergedSubfolder = item.id in mergedSubfolderIds,
                                        isSubGallery = item.id in subGalleryIds,
                                        supportsTrash = supportsTrash,
                                        thumbnailActions = thumbnailActions,
                                        providerIcon = providerIcon,
                                    )
                                }
                            }
                        }

                        // Albums and top-level folders share one sortable library sequence.
                        items(
                            items = unifiedAlbumFolderItems,
                            key = { "list_${it.key}" }
                        ) { entry ->
                            when (entry) {
                                is LibraryAlbumFolderItem.AlbumEntry -> {
                                    val item = entry.album
                                    AlbumRowComponent(
                                        modifier = Modifier.animateItem(),
                                        thumbnailModifier = Modifier.mediaSharedElement(
                                            album = item,
                                            animatedVisibilityScope = animatedContentScope
                                        ),
                                        album = item,
                                        onItemClick = handleAlbumClick,
                                        onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                        isSelected = item.id in selectedAlbumIds,
                                        onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                        onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                        onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                        onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                        onMoveAlbumToTrash = onMoveAlbumToTrash,
                                        onToggleIgnoreClick = onIgnoreAlbum,
                                        onToggleLockClick = onLockAlbum,
                                        onAddToGroup = onAddToGroup,
                                        onMoveToSection = onMoveToSection,
                                        onToggleMergeSubfolders = onToggleMergeSubfolders,
                                        onMergeParentSubfolders = onMergeParentSubfolders,
                                        onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode,
                                        isMergedSubfolder = item.id in mergedSubfolderIds,
                                        isSubGallery = item.id in subGalleryIds,
                                        supportsTrash = supportsTrash,
                                        thumbnailActions = thumbnailActions,
                                        providerIcon = providerIcon,
                                    )
                                }
                                is LibraryAlbumFolderItem.FolderEntryItem -> {
                                    val folder = entry.folder
                                    FolderLibraryComponent(
                                        modifier = Modifier.animateItem(),
                                        folder = folder,
                                        grid = false,
                                        folderViewModel = folderViewModel,
                                        profileId = folderProfileId,
                                        onClick = { if (multiSelectFolders) toggleFolderSelection(folder) else onFolderClick(folder) },

                                        onSetCover = onSetFolderCover?.let { callback -> { callback(folder) } },

                                        onAddToProfile = onAddFolderToProfile?.let { callback -> { callback(folder) } },

                                        onRemoveFromProfile = onRemoveFolderFromProfile?.let { callback -> { callback(folder) } },
                                             isLocked = folder.id in lockedFolderIds,
                                             onToggleLock = onToggleFolderLock?.let { callback -> { callback(folder) } },
                                             onSelectMultiple = { startFolderSelection(folder) },
                                             selectionMode = multiSelectFolders,
                                             isSelected = folder.id in selectedFolderIds,
                                    )
                                }
                            }
                        }

                        items(
                            items = visibleCollections,
                            key = { "collection_list_${it.collection.id}" }
                        ) { collectionWithCount ->
                            CollectionRowComponent(
                                modifier = Modifier.animateItem(),
                                collectionWithCount = collectionWithCount,
                                onItemClick = onCollectionClick,
                                onRename = onCollectionRename,
                                onDelete = onCollectionDelete,
                                onTogglePin = onCollectionTogglePin,
                                onEditAlbums = onCollectionEditAlbums,
                                collectionThumbnailModel = collectionThumbnailModel,
                                isLocked = collectionWithCount.collection.id in lockedCollectionIds,
                                onToggleLock = onToggleCollectionLock
                            )
                        }
                        // Dedicated cloud section, grouped per provider with its logo.
                        visibleCloudGroups.forEach { (providerName, cloudAlbums) ->
                            item(key = "cloud_header_list_$providerName") {
                                CloudAlbumSectionHeader(
                                    modifier = Modifier.animateItem(),
                                    providerName = providerName,
                                    count = cloudAlbums.size,
                                    providerIcon = providerIcon,
                                )
                            }
                            items(
                                items = cloudAlbums,
                                key = { "cloud_list_${it.id}" }
                            ) { item ->
                                AlbumRowComponent(
                                    modifier = Modifier.animateItem(),
                                    thumbnailModifier = Modifier
                                        .mediaSharedElement(
                                            album = item,
                                            animatedVisibilityScope = animatedContentScope
                                        ),
                                    album = item,
                                    onItemClick = handleAlbumClick,
                                    onSelectMultiple = if (item.relativePath.startsWith("cloud/")) null else startAlbumSelection,
                                    isSelected = item.id in selectedAlbumIds,
                                    onAddToProfile = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToProfile,
                                    onRemoveFromProfile = if (item.relativePath.startsWith("cloud/")) null else onRemoveAlbumFromProfile,
                                            onAddToFolder = if (item.relativePath.startsWith("cloud/")) null else onAddAlbumToFolder,
                                    onTogglePinClick = if (multiSelectAlbums) null else onAlbumLongClick,
                                    onMoveAlbumToTrash = onMoveAlbumToTrash,
                                    onToggleIgnoreClick = onIgnoreAlbum,
                                    isMergedSubfolder = false,
                                    supportsTrash = supportsTrash,
                                    thumbnailActions = thumbnailActions,
                                    providerIcon = providerIcon,
                                )
                            }
                        }
                        // Media type albums (Videos/Photos/GIFs/Raw) sit at the very
                        // bottom, below every real and cloud album.
                        item("mediaTypesHeader") {
                            AnimatedVisibility(
                                visible = visibleMediaTypes.isNotEmpty(),
                                enter = enterAnimation,
                                exit = exitAnimation
                            ) {
                                Text(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .padding(vertical = 24.dp),
                                    text = stringResource(Res.string.media_type_albums_section),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        items(
                            items = visibleMediaTypes,
                            key = { item -> "mediatype_list_${item.id}" }
                        ) { item ->
                            AlbumRowComponent(
                                modifier = Modifier.animateItem(),
                                album = item,
                                onItemClick = onAlbumClick,
                                isMergedSubfolder = false,
                                supportsTrash = supportsTrash,
                                thumbnailActions = thumbnailActions,
                                providerIcon = providerIcon,
                            )
                        }

                        item(key = "albumDetails") {
                            AnimatedVisibility(
                                visible = mediaState.value.media.isNotEmpty() && albumsState.value.albums.isNotEmpty(),
                                enter = enterAnimation,
                                exit = exitAnimation
                            ) {
                                Text(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .padding(vertical = 24.dp),
                                    text = stringResource(
                                        Res.string.images_videos,
                                        mediaState.value.media.size
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        item(key = "emptyAlbums") {
                            AnimatedVisibility(
                                visible = albumsState.value.albums.isEmpty() && albumsState.value.error.isEmpty() && !albumsState.value.isLoading,
                                enter = enterAnimation,
                                exit = exitAnimation
                            ) {
                                EmptyAlbum()
                            }
                        }

                        item(key = "loadingAlbums") {
                            AnimatedVisibility(
                                visible = albumsState.value.isLoading,
                                enter = enterAnimation,
                                exit = exitAnimation
                            ) {
                                LoadingAlbum(grid = albumCellsList.size - lastCellIndex)
                            }
                        }
                    }
                }
            }
        }
        if (multiSelectAlbums) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.album_selection_count, selectedAlbumIds.size),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onAddAlbumsToProfiles(selectedAlbumIdsForAction)
                            clearAlbumSelection()
                        }
                    ) { Text(stringResource(Res.string.album_selection_add_profile), textAlign = TextAlign.Center) }
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onRemoveAlbumsFromProfiles(selectedAlbumIdsForAction)
                            clearAlbumSelection()
                        }
                    ) { Text(stringResource(Res.string.album_selection_remove_profile), textAlign = TextAlign.Center) }
                    if (onAddAlbumsToFolder != null) {
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onAddAlbumsToFolder(selectedAlbumIdsForAction)
                                clearAlbumSelection()
                            }
                        ) { Text("Add to folder", textAlign = TextAlign.Center) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onAddAlbumsToCollection != null) {
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onAddAlbumsToCollection(selectedAlbumIdsForAction)
                                clearAlbumSelection()
                            }
                        ) { Text(stringResource(Res.string.album_selection_add_collection), textAlign = TextAlign.Center) }
                    }
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedAlbums.forEach(onMoveAlbumToTrash)
                            clearAlbumSelection()
                        }
                    ) { Text(stringResource(Res.string.album_selection_delete), textAlign = TextAlign.Center) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedAlbums.forEach(onIgnoreAlbum)
                            clearAlbumSelection()
                        }
                    ) { Text(stringResource(Res.string.album_selection_ignore), textAlign = TextAlign.Center) }
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = clearAlbumSelection
                    ) { Text(stringResource(Res.string.album_selection_cancel), textAlign = TextAlign.Center) }
                }
            }
        }
        if (multiSelectFolders) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${selectedFolderIds.size} folders selected",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        enabled = selectedFolderIds.isNotEmpty() && onDeleteFolders != null,
                        onClick = { showDeleteFoldersConfirm = true }
                    ) { Text("Delete selected") }
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = clearFolderSelection
                    ) { Text("Cancel") }
                }
            }
        }
        if (showDeleteFoldersConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteFoldersConfirm = false },
                title = { Text("Delete selected folders?") },
                text = { Text("The selected folders and their subfolders will be removed from this profile. Original photos, videos, and device albums will not be deleted.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteFolders?.invoke(selectedFolderIds.toList())
                            showDeleteFoldersConfirm = false
                            clearFolderSelection()
                        }
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteFoldersConfirm = false }) { Text("Cancel") }
                }
            )
        }
        AlbumsTopChrome(
            isScrolling = isScrolling,
            isGrid = viewType == AlbumViewType.GRID,
            gridState = pinchState.gridState,
            listState = listState,
            screenTopPadding = paddingValues.calculateTopPadding(),
            contentTopPadding = innerPaddingValues.calculateTopPadding(),
            pageColor = pageColor,
            filterChips = if (arranging || multiSelectAlbums || multiSelectFolders) null else filterChips,
        )
        }
    }
        }
    }
}
}

/**
 * The pinned chips and the fade under the top bar. Its own restart scope: these follow every scroll
 * start, stop and pin change, which must not recompose the page and rebuild the grid's content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumsTopChrome(
    isScrolling: MutableState<Boolean>,
    isGrid: Boolean,
    gridState: LazyGridState,
    listState: LazyListState,
    screenTopPadding: Dp,
    contentTopPadding: Dp,
    pageColor: Color,
    filterChips: (@Composable (bleed: Dp) -> Unit)?,
) {
    val hideSearchBarSetting by rememberPreference(SettingsKeys.autoHideSearchBar)
    val barVisible = !isScrolling.value || !hideSearchBarSetting
    if (filterChips != null) {
        val barPinned by remember(isGrid, gridState, listState) {
            derivedStateOf {
                if (isGrid) {
                    val items = gridState.layoutInfo.visibleItemsInfo
                    albumsFilterBarPinned(
                        barOffset = items.firstOrNull { it.key == KEY_FILTER_BAR }?.offset?.y,
                        firstVisibleKey = items.firstOrNull()?.key,
                    )
                } else {
                    val items = listState.layoutInfo.visibleItemsInfo
                    albumsFilterBarPinned(
                        barOffset = items.firstOrNull { it.key == KEY_FILTER_BAR }?.offset,
                        firstVisibleKey = items.firstOrNull()?.key,
                    )
                }
            }
        }
        // Swaps in exactly where the in-list bar leaves, so it must not fade.
        if (barPinned) {
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val pinnedBarTop by animateDpAsState(
                targetValue = if (barVisible) contentTopPadding else statusBarTop,
                label = "albumsFilterBarTop"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pageColor)
                    .padding(top = pinnedBarTop)
            ) {
                filterChips(0.dp)
            }
        }
    }
    val topBarScrimZone by animateDpAsState(
        targetValue = if (barVisible) {
            SearchBarDefaults.InputFieldHeight + screenTopPadding + 8.dp
        } else screenTopPadding,
        label = "topBarScrimZone"
    )
    FloatingTopBarScrim(
        barZoneHeight = topBarScrimZone,
        visibility = {
            topScrimVisibility(
                if (isGrid) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex,
                if (isGrid) gridState.firstVisibleItemScrollOffset else listState.firstVisibleItemScrollOffset,
                TopBarScrimScrollFade.toPx(),
            )
        },
    )
}

/** Lives in the lists' content padding, not on the lists, so scrolling reaches the screen edge. */
private val PageSidePadding = 8.dp

/** [count] columns, or as many as fit at [minWidth] when that is fewer. */
private class ReadableGridCells(private val count: Int, private val minWidth: Dp) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val fitting = (availableSize + spacing) / (minWidth.roundToPx() + spacing)
        return with(GridCells.Fixed(count.coerceAtMost(fitting).coerceAtLeast(1))) {
            calculateCrossAxisCellSizes(availableSize, spacing)
        }
    }
}

/** The state screens keep the Library [header] reachable: shortcuts like Trash work without albums. */
@Composable
private fun HeaderAbove(
    header: (@Composable () -> Unit)?,
    contentPadding: PaddingValues,
    content: @Composable () -> Unit,
) {
    if (header == null) {
        content()
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
                .padding(horizontal = 8.dp)
        ) {
            header()
            Box(modifier = Modifier.weight(1f)) { content() }
        }
    }
}

/** Title with the page's actions, so the filter row below can give its whole width to chips. */
@Composable
private fun AlbumsHeading(
    albumCount: Int,
    filterOptions: SnapshotStateList<FilterOption>,
    viewType: AlbumViewType,
    onViewTypeChange: (AlbumViewType) -> Unit,
    onCreateCollection: () -> Unit,
    onCreateFolder: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    FilterButton(
        modifier = modifier,
        filterOptions = filterOptions.toTypedArray(),
        viewType = viewType,
        onViewTypeChange = onViewTypeChange,
        title = {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.albums_heading),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = albumCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        actions = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = onCreateCollection,
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create collection")
                }
                Box(
                    modifier = Modifier.height(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = onCreateFolder),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Create folder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp).size(20.dp))
                }
            }
        },
    )
}

/**
 * Tonal chips whose shape answers selection: a pill at rest, a tighter rounded square when picked.
 * [bleed] lets the row scroll to the screen edge from inside the page's side padding.
 */
@Composable
private fun AlbumsFilterChips(
    bleed: Dp,
    filters: List<AlbumsFilter>,
    sections: List<AlbumSectionWithAlbums>,
    selected: AlbumsFilter,
    onSelect: (AlbumsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bleedHorizontally(bleed)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filters.forEach { filter ->
            val isSelected = filter == selected
            val corner by animateDpAsState(if (isSelected) 12.dp else 20.dp, label = "albumsChipCorner")
            val container by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "albumsChipContainer"
            )
            val content by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "albumsChipContent"
            )
            Surface(
                selected = isSelected,
                onClick = { onSelect(filter) },
                shape = RoundedCornerShape(corner),
                color = container,
                contentColor = content,
            ) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        text =
                        when (filter.kind) {
                            AlbumsFilterKind.ALL -> stringResource(Res.string.album_filter_all)
                            AlbumsFilterKind.DEVICE -> stringResource(Res.string.album_filter_device)
                            AlbumsFilterKind.SECTION -> sections
                                .firstOrNull { it.section.id == filter.sectionId }
                                ?.section?.label.orEmpty()
                            AlbumsFilterKind.COLLECTIONS -> stringResource(Res.string.album_filter_collections)
                            AlbumsFilterKind.CLOUD -> stringResource(Res.string.album_filter_cloud)
                            AlbumsFilterKind.MEDIA_TYPES -> stringResource(Res.string.media_type_albums_section)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
// [run-refrapro-check] Rebuild after correcting conditional folder lock option list compilation.
@Composable
internal fun FolderLibraryComponent(
    modifier: Modifier = Modifier,
    folder: FolderEntry,
    grid: Boolean,
    folderViewModel: FolderViewModel?,
    profileId: Long,
    onClick: () -> Unit,
    onSetCover: (() -> Unit)? = null,
    isLocked: Boolean = false,
    onToggleLock: (() -> Unit)? = null,
    onSelectMultiple: (() -> Unit)? = null,
    onAddToProfile: (() -> Unit)? = null,
    onRemoveFromProfile: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberAppBottomSheetState()
    var renameDialog by remember { mutableStateOf(false) }
    var renameValue by remember(folder.id) { mutableStateOf(folder.name.orEmpty()) }
    var coverDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var moveDialog by remember { mutableStateOf(false) }
    var moveDestinations by remember { mutableStateOf<List<FolderEntry>>(emptyList()) }
    val folderOccurrences by remember(folder.id, profileId, folderViewModel) {
        folderViewModel?.observeRecursiveMedia(folder.id, profileId)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    val mediaSort by rememberPreference(SettingsKeys.albumMediaSort)
    val scopedMedia = remember(folderOccurrences, folder.includeDescendantMedia, folder.id, mediaSort) {
        val scoped = if (folder.includeDescendantMedia) folderOccurrences else folderOccurrences.filter { it.folderId == folder.id }
        val media = scoped.map { it.media }.distinctBy { it.id }
        val sorted = when (mediaSort.kind) {
            FilterKind.DATE, FilterKind.DATE_MODIFIED -> media.sortedBy { it.timestamp }
            FilterKind.NAME -> media.sortedBy { it.label.lowercase() }
            FilterKind.CUSTOM -> media
        }
        if (mediaSort.orderType == OrderType.Descending) sorted.reversed() else sorted
    }
    val cover = folder.coverMediaId?.let { id -> scopedMedia.firstOrNull { it.id == id } } ?: scopedMedia.firstOrNull()
    val errorContainer = MaterialTheme.colorScheme.errorContainer
    val onErrorContainer = MaterialTheme.colorScheme.onErrorContainer
    val coverAlbum = remember(folder, cover, scopedMedia.size) {
        cover?.let { media ->
            Album(id = folder.id, label = folder.name.orEmpty(), uri = media.uri,
                pathToThumbnail = media.path, relativePath = media.relativePath,
                timestamp = media.timestamp, count = scopedMedia.size.toLong())
        }
    }
    val optionList = remember(folder.id, folder.isPinned, folder.coverMediaId, isLocked, onToggleLock, onSelectMultiple, onAddToProfile, onRemoveFromProfile, onSetCover) {
        mutableStateListOf(
            OptionItem(icon = Icons.Outlined.Wallpaper, text = "Change cover image",
                onClick = {
                    scope.launch {
                        sheetState.hide()
                        if (onSetCover != null) onSetCover() else coverDialog = true
                    }
                }),
            OptionItem(icon = Icons.Outlined.Edit, text = "Rename",
                onClick = { scope.launch { sheetState.hide(); renameDialog = true } }),
            OptionItem(icon = Icons.Outlined.PushPin, text = if (folder.isPinned) "Unpin from top" else "Pin to top",
                onClick = { scope.launch { sheetState.hide(); folderViewModel?.setFolderPinned(folder.id, profileId, !folder.isPinned) } }),
            OptionItem(icon = Icons.Outlined.Restore, text = "Use automatic cover",
                enabled = folder.coverMediaId != null,
                onClick = { scope.launch { sheetState.hide(); folderViewModel?.setFolderCoverMedia(folder.id, profileId, null) } }),
        ).apply {
            if (onToggleLock != null) add(
                OptionItem(
                    icon = Icons.Outlined.Lock,
                    text = if (isLocked) "Unlock folder" else "Lock folder",
                    onClick = { scope.launch { sheetState.hide(); onToggleLock() } }
                )
            )
            if (onSelectMultiple != null) add(
                OptionItem(
                    icon = Icons.Outlined.Add,
                    text = "Select multiple",
                    onClick = { scope.launch { sheetState.hide(); onSelectMultiple() } }
                )
            )
            if (onAddToProfile != null) add(
                OptionItem(
                    icon = Icons.Outlined.Folder,
                    text = "Add to profile",
                    onClick = { scope.launch { sheetState.hide(); onAddToProfile() } }
                )
            )
            if (onRemoveFromProfile != null) add(
                OptionItem(
                    icon = Icons.Outlined.Folder,
                    text = "Remove from profile",
                    onClick = { scope.launch { sheetState.hide(); onRemoveFromProfile() } }
                )
            )
        }
    }
    OptionSheet(
        state = sheetState, optionList = arrayOf(optionList), style = OptionLayoutStyle.Grid,
        headerContent = {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (coverAlbum != null) {
                    AlbumImage(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)), coverAlbum, isEnabled = false, onItemClick = {}, onItemLongClick = null)
                } else Icon(Icons.Outlined.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(folder.name.orEmpty(), style = MaterialTheme.typography.titleLarge, maxLines = 2)
                    Text("Folder · ${scopedMedia.size} items", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.Add,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
    )
    if (coverDialog) AlertDialog(
        onDismissRequest = { coverDialog = false }, title = { Text("Choose folder cover") },
        text = {
            if (scopedMedia.isEmpty()) Text("This folder has no media to use as a cover.")
            else LazyColumn { items(scopedMedia, key = { it.id }) { media ->
                val candidateAlbum = Album(
                    id = folder.id,
                    label = folder.name.orEmpty(),
                    uri = media.uri,
                    pathToThumbnail = media.path,
                    relativePath = media.relativePath,
                    timestamp = media.timestamp,
                    count = 1L
                )
                Row(Modifier.fillMaxWidth().clickable {
                    folderViewModel?.setFolderCoverMedia(folder.id, profileId, media.id); coverDialog = false
                }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AlbumImage(
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                        album = candidateAlbum,
                        isEnabled = false,
                        onItemClick = {},
                        onItemLongClick = null
                    )
                    Text(media.label, Modifier.weight(1f), maxLines = 2)
                    if (folder.coverMediaId == media.id) Text("✓")
                }
            } }
        },
        confirmButton = { TextButton(onClick = { folderViewModel?.setFolderCoverMedia(folder.id, profileId, null); coverDialog = false }) { Text("Use automatic cover") } },
        dismissButton = { TextButton(onClick = { coverDialog = false }) { Text("Cancel") } },
    )
    if (renameDialog) AlertDialog(
        onDismissRequest = { renameDialog = false }, title = { Text("Rename folder") },
        text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text("Folder name") }) },
        confirmButton = { TextButton(enabled = renameValue.isNotBlank(), onClick = { folderViewModel?.renameFolder(folder.id, profileId, renameValue); renameDialog = false }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { renameDialog = false }) { Text("Cancel") } },
    )
    if (moveDialog) AlertDialog(
        onDismissRequest = { moveDialog = false }, title = { Text("Move folder") },
        text = {
            LazyColumn {
                item { TextButton(onClick = { folderViewModel?.moveFolder(folder.id, profileId, null); moveDialog = false }) { Text("Root folder") } }
                items(moveDestinations, key = { it.id }) { destination ->
                    TextButton(onClick = { folderViewModel?.moveFolder(folder.id, profileId, destination.id); moveDialog = false }) { Text(destination.name.orEmpty()) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { moveDialog = false }) { Text("Cancel") } },
    )
    if (deleteDialog) AlertDialog(
        onDismissRequest = { deleteDialog = false }, title = { Text("Delete folder?") },
        text = { Text("This deletes the folder, all its subfolders, and their organizational contents.") },
        confirmButton = { TextButton(onClick = { folderViewModel?.deleteFolderTree(folder.id, profileId); deleteDialog = false }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("Cancel") } },
    )

    val thumbnailShape = RoundedCornerShape(16.dp)
    val openOptions: () -> Unit = { scope.launch { sheetState.show() } }
    if (grid) {
        Column(modifier = modifier.padding(horizontal = 8.dp).combinedClickable(onClick = onClick, onLongClick = openOptions)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                if (coverAlbum != null) AlbumImage(
                    modifier = Modifier.fillMaxSize(), album = coverAlbum, isEnabled = true,
                    onItemClick = { onClick() }, onItemLongClick = { openOptions() },
                ) else Box(
                    Modifier.fillMaxSize().clip(thumbnailShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .combinedClickable(onClick = onClick, onLongClick = openOptions),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) }
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.Add,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp),
                    )
                }
            }
            Text(folder.name.orEmpty(), Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    } else Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).combinedClickable(onClick = onClick, onLongClick = openOptions),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(72.dp)) {
            if (coverAlbum != null) AlbumImage(Modifier.fillMaxSize(), coverAlbum, isEnabled = true,
                onItemClick = { onClick() }, onItemLongClick = { openOptions() })
            else Box(Modifier.fillMaxSize().clip(thumbnailShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(folder.name.orEmpty(), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${scopedMedia.size} items", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.Add,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun LoadingAlbum(
    grid: Int,
    modifier: Modifier = Modifier,
) = LoadingAlbumContent(
    grid = grid,
    canShimmer = supportsLoadingShimmer,
    modifier = modifier,
)
