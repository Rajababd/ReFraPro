/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.presentation.collection

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.dot.gallery.app.presentation.albumtimeline.components.SlideshowOptionsSheet
import com.dot.gallery.core.ui.util.rememberAppBottomSheetState
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import com.dot.gallery.core.presentation.components.SelectionBarColumn
import com.dot.gallery.app.presentation.folders.AddToFolderSheet
import com.dot.gallery.app.presentation.profiles.ProfileViewModel
import com.dot.gallery.injection.injectViewModel
import androidx.compose.ui.Modifier
import com.dot.gallery.core.LocalEventHandler
import com.dot.gallery.core.Settings.Misc.rememberGridSize
import com.dot.gallery.core.Settings.Misc.rememberMosaicGridSize
import com.dot.gallery.core.navigate
import com.dot.gallery.core.presentation.components.SelectionSheet
import com.dot.gallery.data.model.MediaMetadataState
import com.dot.gallery.feature.albums.ui.collections.CollectionViewContent
import com.dot.gallery.core.presentation.util.Screen

/**
 * App-side shell for the collection media grid: delegates to
 * `:feature:albums` [CollectionViewContent] and bridges the persisted grid
 * sizes, media-view navigation, the slideshow options sheet and the app-owned [SelectionSheet]
 * overlay.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CollectionViewScreen(
    collectionId: Long,
    collectionName: String,
    paddingValues: PaddingValues,
    isScrolling: MutableState<Boolean>,
    metadataState: State<MediaMetadataState>,
    onEditAlbums: (() -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
) {
    val eventHandler = LocalEventHandler.current
    val profileViewModel = injectViewModel<ProfileViewModel> { profileViewModel }
    val profileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    var showAddToFolderSheet by remember { mutableStateOf(false) }
    var pendingFolderMediaIds by remember { mutableStateOf(emptyList<Long>()) }
    val slideshowSheetState = rememberAppBottomSheetState()
    val scope = rememberCoroutineScope()
    var slideshowStartId by remember { mutableStateOf<Long?>(null) }
    CollectionViewContent(
        collectionId = collectionId,
        collectionName = collectionName,
        paddingValues = paddingValues,
        isScrolling = isScrolling,
        metadataState = metadataState,
        gridSizeIndex = rememberGridSize(),
        mosaicGridSizeIndex = rememberMosaicGridSize(),
        onMediaClick = { media ->
            eventHandler.navigate(Screen.MediaViewScreen.idAndCollection(media.id, collectionId))
        },
        onEditAlbums = onEditAlbums,
        onSlideshow = { startId ->
            slideshowStartId = startId
            scope.launch { slideshowSheetState.show() }
        },
        selectionSheet = { mediaState, selectedMedia ->
            SelectionSheet(
                modifier = Modifier.align(Alignment.BottomEnd),
                allMedia = mediaState,
                selectedMedia = selectedMedia,
                collectionId = collectionId,
                extraBottomActions = {
                    SelectionBarColumn(
                        imageVector = Icons.Outlined.Folder,
                        title = "Add to folder",
                        onItemClick = {
                            pendingFolderMediaIds = selectedMedia.map { it.id }.distinct()
                            showAddToFolderSheet = true
                        },
                    )
                }
            )
        },
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
    )
    AddToFolderSheet(
        visible = showAddToFolderSheet,
        profileId = profileId,
        mediaIds = pendingFolderMediaIds,
        onDismiss = {
            showAddToFolderSheet = false
            pendingFolderMediaIds = emptyList()
        }
    )
    SlideshowOptionsSheet(
        state = slideshowSheetState,
        canStart = slideshowStartId != null,
        onStart = {
            slideshowStartId?.let { startId ->
                eventHandler.navigate(Screen.MediaViewScreen.idAndCollectionSlideshow(startId, collectionId))
            }
        }
    )
}
