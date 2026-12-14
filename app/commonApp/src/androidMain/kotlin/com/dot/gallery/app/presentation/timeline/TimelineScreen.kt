/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */

package com.dot.gallery.app.presentation.timeline

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dot.gallery.core.activeDataStore
import com.dot.gallery.domain.model.MediaItem
import kotlinx.coroutines.flow.map
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dot.gallery.core.work.WorkSignals
import dev.brewkits.kmpworkmanager.background.domain.TaskState
import com.dot.gallery.core.LocalEventHandler
import com.dot.gallery.core.LocalMediaDistributor
import com.dot.gallery.core.Settings.Misc.rememberGridSize
import com.dot.gallery.core.Settings.Misc.rememberMosaicGridSize
import com.dot.gallery.core.navigate
import com.dot.gallery.core.presentation.components.SelectionSheet
import com.dot.gallery.core.presentation.components.SelectionBarColumn
import com.dot.gallery.core.startup.LocalStartupWorkGate
import com.dot.gallery.core.startup.StartupContentEffect
import com.dot.gallery.data.model.MediaMetadataState
import com.dot.gallery.domain.model.MediaState
import com.dot.gallery.domain.model.MediaTypeFilter
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.feature.timeline.TimelineContent
import com.dot.gallery.feature.timeline.storycards.StoryCardsViewModel
import com.dot.gallery.app.presentation.storycards.components.StoryCardsRow
import com.dot.gallery.app.presentation.main.MainScreenTopBar
import com.dot.gallery.app.presentation.profiles.ProfileViewModel
import com.dot.gallery.app.presentation.mediatags.MediaTagViewModel
import com.dot.gallery.app.presentation.mediatags.MediaTagEditorDialog
import com.dot.gallery.app.presentation.folders.AddToFolderSheet
import com.dot.gallery.injection.injectViewModel
import com.dot.gallery.core.presentation.util.Screen
import com.dot.gallery.core.presentation.util.rememberBottomBarInset
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import com.dot.gallery.core.workers.CAPTURE_TIME_INDEX_PROGRESS
import com.dot.gallery.core.workers.CAPTURE_TIME_INDEX_WORK
import com.dot.gallery.core.workers.CaptureTimeIndexWorker

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    paddingValues: PaddingValues,
    isScrolling: MutableState<Boolean>,
    mediaState: State<MediaState<UriMedia>>,
    metadataState: State<MediaMetadataState>,
    storyCardsViewModel: StoryCardsViewModel? = null,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    fixedMediaTypeFilter: MediaTypeFilter? = null,
    screenRoute: String = Screen.TimelineScreen.route,
) {
    val eventHandler = LocalEventHandler.current
    val distributor = LocalMediaDistributor.current
    val isRefreshing by distributor.isRefreshing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val captureTimeWork = remember {
        WorkSignals.observe(CAPTURE_TIME_INDEX_WORK, CaptureTimeIndexWorker.WORKER_NAME)
    }.collectAsStateWithLifecycle(initialValue = null)
    val captureTimeIndexProgress = captureTimeWork.value
        ?.takeIf { it.state is TaskState.Enqueued || it.state is TaskState.Running }
        ?.progress?.getInt(CAPTURE_TIME_INDEX_PROGRESS, 0)

    val startupGate = LocalStartupWorkGate.current
    val filterAlbumsFlow = remember(startupGate, distributor) {
        if (startupGate == null) distributor.albumsFlow
        else flow {
            startupGate.awaitFirstContent()
            emitAll(distributor.albumsFlow)
        }
    }
    val albumsState = filterAlbumsFlow.collectAsStateWithLifecycle(initialValue = com.dot.gallery.domain.model.AlbumState())
    val dateFormats by distributor.dateFormatsFlow.collectAsStateWithLifecycle()
    val timelineSettings by distributor.settingsFlow.collectAsStateWithLifecycle()
    val groupSimilarMedia by distributor.groupSimilarMedia.collectAsStateWithLifecycle()
    val enabledGroupTypes by distributor.enabledGroupTypes.collectAsStateWithLifecycle()

    StartupContentEffect(
        route = screenRoute,
        ready = !mediaState.value.isLoading
    )
    val storyCards = if (storyCardsViewModel != null) {
        storyCardsViewModel.allCards.collectAsStateWithLifecycle().value
    } else {
        emptyList()
    }

    val aboveGridContent: @Composable (() -> Unit)? = if (storyCards == null || storyCards.isNotEmpty()) {
        {
            StoryCardsRow(
                cards = storyCards,
                onCardClick = { card -> storyCardsViewModel?.prepareViewer(card.id) },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedContentScope,
                modifier = Modifier.padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
        }
    } else null

    var showMediaTagDialog by remember { mutableStateOf(false) }
    var showAddToFolderSheet by remember { mutableStateOf(false) }
    var pendingFolderMediaIds by remember { mutableStateOf(emptyList<Long>()) }
    val profileViewModel = injectViewModel<ProfileViewModel> { profileViewModel }
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val folderOnlyMediaIds by remember(context, activeProfileId) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("folder_only_media_ids_$activeProfileId")]
                .orEmpty().mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    val visibleTimelineMediaState = remember(mediaState.value, folderOnlyMediaIds) {
        val source = mediaState.value
        source.copy(
            media = source.media.filterNot { it.id in folderOnlyMediaIds },
            pagerMedia = source.pagerMedia.filterNot { it.id in folderOnlyMediaIds },
            mediaGroups = source.mediaGroups.mapValues { (_, members) ->
                members.filterNot { it.id in folderOnlyMediaIds }
            }.filterValues { it.isNotEmpty() },
            mappedMedia = source.mappedMedia.mapNotNull { item ->
                when (item) {
                    is MediaItem.Header -> item.copy(data = item.data - folderOnlyMediaIds)
                        .takeIf { it.data.isNotEmpty() }
                    is MediaItem.MediaViewItem -> item.takeIf { it.media.id !in folderOnlyMediaIds }
                }
            },
            mappedMediaWithMonthly = source.mappedMediaWithMonthly.mapNotNull { item ->
                when (item) {
                    is MediaItem.Header -> item.copy(data = item.data - folderOnlyMediaIds)
                        .takeIf { it.data.isNotEmpty() }
                    is MediaItem.MediaViewItem -> item.takeIf { it.media.id !in folderOnlyMediaIds }
                }
            },
            mappedMediaWithYearly = source.mappedMediaWithYearly.mapNotNull { item ->
                when (item) {
                    is MediaItem.Header -> item.copy(data = item.data - folderOnlyMediaIds)
                        .takeIf { it.data.isNotEmpty() }
                    is MediaItem.MediaViewItem -> item.takeIf { it.media.id !in folderOnlyMediaIds }
                }
            },
            headers = source.headers.mapNotNull { header ->
                val remaining = header.data - folderOnlyMediaIds
                if (remaining.isEmpty()) null else header.copy(data = remaining)
            },
            cloudBackups = source.cloudBackups.filterKeys { it !in folderOnlyMediaIds }
        )
    }
    val mediaTagViewModel = injectViewModel<MediaTagViewModel> { mediaTagViewModel }
    val tagFlow = remember(activeProfileId) { mediaTagViewModel.tags(activeProfileId) }
    val availableTags by tagFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedTagIds by remember(activeProfileId) { mutableStateOf(emptySet<Long>()) }
    var taggedMediaIds by remember(activeProfileId) { mutableStateOf(emptySet<Long>()) }

    LaunchedEffect(selectedTagIds, activeProfileId) {
        taggedMediaIds = emptySet()
        if (selectedTagIds.isNotEmpty()) {
            taggedMediaIds = mediaTagViewModel.mediaIdsWithAnyTag(selectedTagIds, activeProfileId)
        }
    }

    val refreshScope = rememberCoroutineScope()
    val lastCellIndex = rememberGridSize()
    val lastMosaicCellIndex = rememberMosaicGridSize()

    TimelineContent(
        paddingValues = paddingValues,
        isScrolling = isScrolling,
        mediaState = rememberUpdatedState(visibleTimelineMediaState),
        metadataState = metadataState,
        albums = albumsState.value.albums,
        dateFormats = dateFormats,
        groupByMonth = timelineSettings?.groupTimelineByMonth == true,
        groupByYear = timelineSettings?.groupTimelineByYear == true,
        groupSimilarMedia = groupSimilarMedia,
        enabledGroupTypes = enabledGroupTypes,
        isRefreshing = isRefreshing,
        onRefresh = { refreshScope.launch { distributor.invalidate() } },
        aboveGridContent = aboveGridContent,
        bottomBarInset = rememberBottomBarInset(paddingValues),
        lastCellIndex = lastCellIndex,
        lastMosaicCellIndex = lastMosaicCellIndex,
        indexProgress = captureTimeIndexProgress,
        scrollToTopRoute = screenRoute,
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        onMediaClick = {
            eventHandler.navigate(Screen.MediaViewScreen.idAndAlbum(it.id, -1L))
        },
        onOpenPlace = { place ->
            eventHandler.navigate(
                Screen.LocationTimelineScreen.location(
                    gpsLocationNameCity = place.city,
                    gpsLocationNameCountry = place.country,
                )
            )
        },
        onPlayMonth = { month ->
            eventHandler.navigate(Screen.MediaViewScreen.idAndAlbumSlideshow(month.firstMediaId, -1L))
        },
        fixedMediaTypeFilter = fixedMediaTypeFilter,
        availableTags = availableTags,
        taggedMediaIds = taggedMediaIds,
        onTagFilterChanged = { selectedTagIds = it },
        filterProfileId = activeProfileId,
        selectionOverlay = { allMedia, selectedMediaList ->
            SelectionSheet(
                modifier = Modifier.align(Alignment.BottomEnd),
                allMedia = allMedia,
                selectedMedia = selectedMediaList,
                extraBottomActions = {
                    SelectionBarColumn(
                        imageVector = Icons.Outlined.LocalOffer,
                        title = "Tags",
                        onItemClick = { showMediaTagDialog = true },
                    )
                    SelectionBarColumn(
                        imageVector = Icons.Outlined.Folder,
                        title = "Add to folder",
                        onItemClick = {
                            pendingFolderMediaIds = selectedMediaList.map { it.id }.distinct()
                            showAddToFolderSheet = true
                        },
                    )
                }
            )
            MediaTagEditorDialog(
                visible = showMediaTagDialog,
                mediaIds = selectedMediaList.map { it.id },
                profileId = activeProfileId,
                viewModel = mediaTagViewModel,
                onDismiss = { showMediaTagDialog = false },
            )
            AddToFolderSheet(
                visible = showAddToFolderSheet,
                profileId = activeProfileId,
                mediaIds = pendingFolderMediaIds,
                onDismiss = {
                    showAddToFolderSheet = false
                    pendingFolderMediaIds = emptyList()
                }
            )
        },
        topBar = { trailingIcon ->
            MainScreenTopBar(
                isScrolling = isScrolling,
                filter = trailingIcon,
            )
        },
    )
}
