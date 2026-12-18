/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */

package com.dot.gallery.app.presentation.albums

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dot.gallery.core.ui.generated.resources.arrange_albums
import org.jetbrains.compose.resources.stringResource
import com.dot.gallery.core.ui.generated.resources.Res as UiRes
import android.content.ContentUris
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dot.gallery.core.activeDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri
import com.dot.gallery.cloud.ui.descriptor.ProviderBrandIcon
import com.dot.gallery.core.LocalMediaHandler
import com.dot.gallery.core.LocalEventHandler
import com.dot.gallery.core.navigate
import com.dot.gallery.core.presentation.components.FilterOption
import com.dot.gallery.core.presentation.components.OptionItem
import com.dot.gallery.core.Settings.Album.rememberAlbumGridSize
import com.dot.gallery.core.startup.LocalStartupWorkGate
import com.dot.gallery.core.startup.StartupContentEffect
import com.dot.gallery.core.util.SdkCompat
import com.dot.gallery.domain.model.Album
import com.dot.gallery.domain.model.AlbumGroupWithAlbums
import com.dot.gallery.domain.model.AlbumSectionWithAlbums
import com.dot.gallery.domain.model.CollectionWithCount
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.feature.albums.ui.AlbumThumbnailActions
import com.dot.gallery.feature.albums.ui.AlbumsContent
import com.dot.gallery.feature.albums.ui.collections.CollectionThumbnailModel
import com.dot.gallery.feature.albums.ui.collections.AddToCollectionSheet
import com.dot.gallery.feature.albums.ui.collections.CollectionViewModel
import com.dot.gallery.feature.albums.ui.folders.FolderViewModel
import com.dot.gallery.feature.vault.utils.VaultPasswordManager
import com.dot.gallery.feature.vault.domain.model.VaultAuthType
import com.dot.gallery.feature.vault.domain.model.VerifyResult
import kotlin.uuid.Uuid
import com.dot.gallery.app.presentation.folders.AddToFolderSheet
import com.dot.gallery.app.presentation.profiles.ProfileViewModel
import com.dot.gallery.app.presentation.profiles.ProfileTargetSheet
import com.dot.gallery.app.presentation.profiles.ProfileTargetAction
import com.dot.gallery.injection.injectViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dot.gallery.app.presentation.picker.PickerActivityContract
import com.dot.gallery.app.presentation.main.MainScreenTopBar
import com.dot.gallery.core.presentation.util.Screen
import com.dot.gallery.core.ui.util.rememberActivityResult
import kotlinx.coroutines.launch
import com.dot.gallery.core.logging.printError
import com.dot.gallery.core.logging.printInfo
import com.dot.gallery.core.logging.printWarning
import com.dot.gallery.feature.albums.ui.AlbumsStartupGate

/**
 * App-side shell for the album grid of the Library tab, delegating
 * all content to `:feature:albums` ([AlbumsContent]). Platform seams bridged
 * here: the search-bar slot, the MediaStore trash launcher, the startup gate,
 * the custom-album-cover picker flow, provider brand icons and the
 * MediaStore-based collection thumbnail model.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumsScreen(
    paddingValues: PaddingValues,
    filterOptions: SnapshotStateList<FilterOption>,
    isScrolling: MutableState<Boolean>,
    onAlbumClick: (Album) -> Unit,
    onAlbumLongClick: (Album) -> Unit,
    onMoveAlbumToTrash: (ActivityResultLauncher<IntentSenderRequest>, Album) -> Unit,
    onIgnoreAlbum: (Album) -> Unit,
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
    onMoveToSection: ((Album) -> Unit)? = null,
    onToggleSectionExpanded: (AlbumSectionWithAlbums, Boolean) -> Unit = { _, _ -> },
    header: (@Composable () -> Unit)? = null,
    menuItems: List<OptionItem> = emptyList(),
    onContentDrawn: () -> Unit = {},
    minCellWidth: Dp? = null,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    onMultiSelectModeChange: (Boolean) -> Unit = {},
) {
    val trashResult = rememberActivityResult()
    val eventHandler = LocalEventHandler.current
    val startupGate = LocalStartupWorkGate.current
    val profileViewModel = injectViewModel<ProfileViewModel> { profileViewModel }
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val folderOnlyAlbumIds by remember(context, activeProfileId) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("folder_only_album_ids_$activeProfileId")]
                .orEmpty().mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    val folderViewModel = injectViewModel<FolderViewModel> { folderViewModel }
    val folders by remember(activeProfileId) { folderViewModel.observeFolders(activeProfileId, null) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val lockedFolderIds by remember(context) {
        context.activeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty().mapNotNull(String::toLongOrNull).toSet()
        }
    }.collectAsStateWithLifecycle(emptySet())
    var showCreateFolderDialog by rememberSaveable { mutableStateOf(false) }
    var newFolderName by rememberSaveable { mutableStateOf("") }
    var showAddToFolderSheet by rememberSaveable { mutableStateOf(false) }
    var pendingFolderAlbumIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var folderActionTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var folderProfileTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var showFolderProfileTargetSheet by rememberSaveable { mutableStateOf(false) }
    var folderProfileTargetAction by rememberSaveable { mutableStateOf(ProfileTargetAction.ADD) }
    var initiallySelectedFolderProfileIds by remember { mutableStateOf(emptySet<Long>()) }
    var folderLockTarget by remember { mutableStateOf<FolderEntry?>(null) }
    var folderLockMode by rememberSaveable { mutableStateOf("SET") }
    var folderLockPassword by rememberSaveable { mutableStateOf("") }
    var folderLockConfirm by rememberSaveable { mutableStateOf("") }
    var folderLockError by rememberSaveable { mutableStateOf("") }
    var pendingFolderCoverId by rememberSaveable { mutableStateOf<Long?>(null) }
    val folderCoverPicker = rememberLauncherForActivityResult(
        contract = PickerActivityContract(mediaType = "image/*", allowMultiple = false)
    ) { selectedUris ->
        val mediaId = selectedUris.firstOrNull()?.let { uri ->
            runCatching { android.net.Uri.parse(uri).lastPathSegment?.toLongOrNull() }.getOrNull()
        }
        if (mediaId != null) {
            pendingFolderCoverId?.let { folderId ->
                folderViewModel.setFolderCoverMedia(folderId, activeProfileId, mediaId)
            }
        }
        pendingFolderCoverId = null
    }
    val collectionViewModel = injectViewModel<CollectionViewModel> { collectionViewModel }
    val collections by collectionViewModel.collectionsWithCount.collectAsStateWithLifecycle()
    var showProfileTargetSheet by rememberSaveable { mutableStateOf(false) }
    var profileTargetAction by rememberSaveable { mutableStateOf(ProfileTargetAction.ADD) }
    var showAddToCollectionSheet by rememberSaveable { mutableStateOf(false) }
    var pendingAlbumIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var initiallySelectedProfileIds by remember { mutableStateOf(emptySet<Long>()) }

    LaunchedEffect(showProfileTargetSheet, pendingAlbumIds, profiles, profileTargetAction) {
        initiallySelectedProfileIds = if (showProfileTargetSheet) {
            if (profileTargetAction == ProfileTargetAction.ADD) {
                profileViewModel.profilesContainingAllAlbums(pendingAlbumIds)
            } else {
                profileViewModel.profilesContainingAlbums(pendingAlbumIds)
            }
        } else emptySet()
    }

    LaunchedEffect(showFolderProfileTargetSheet, folderProfileTarget, folderProfileTargetAction) {
        val target = folderProfileTarget
        initiallySelectedFolderProfileIds = if (showFolderProfileTargetSheet && target != null) {
            val key = stringSetPreferencesKey("folder_profile_copies_${activeProfileId}_${target.id}")
            val copies = context.activeDataStore.data.first()[key].orEmpty()
            val profileIds = copies.mapNotNull { it.substringBefore(':').toLongOrNull() }.toSet()
            if (folderProfileTargetAction == ProfileTargetAction.ADD) profileIds + activeProfileId else profileIds
        } else emptySet()
    }

    val requestFolderProfileAction: (FolderEntry, ProfileTargetAction) -> Unit = { folder, action ->
        folderProfileTarget = folder
        folderProfileTargetAction = action
        showFolderProfileTargetSheet = true
    }

    val requestFolderLock: (FolderEntry) -> Unit = { folder ->
        scope.launch {
            val credentialId = libraryFolderCredentialUuid(folder.id)
            folderLockMode = if (folder.id in lockedFolderIds &&
                VaultPasswordManager.hasCustomPassword(context, credentialId)
            ) "UNLOCK" else "SET"
            folderLockTarget = folder
            folderLockPassword = ""
            folderLockConfirm = ""
            folderLockError = ""
        }
    }
    val confirmFolderLock: () -> Unit = {
        val folder = folderLockTarget
        if (folder != null) scope.launch {
            val credentialId = libraryFolderCredentialUuid(folder.id)
            if (folderLockMode == "SET") {
                when {
                    folderLockPassword.length < 4 -> folderLockError = "Use at least 4 characters."
                    folderLockPassword != folderLockConfirm -> folderLockError = "Passwords do not match."
                    else -> {
                        VaultPasswordManager.setPassword(context, credentialId, folderLockPassword, VaultAuthType.PASSWORD)
                        context.activeDataStore.edit { prefs ->
                            prefs[stringSetPreferencesKey("locked_folder_ids")] =
                                prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() + folder.id.toString()
                        }
                        folderLockTarget = null
                    }
                }
            } else {
                when (val result = VaultPasswordManager.verifyPassword(context, credentialId, folderLockPassword)) {
                    VerifyResult.Success -> {
                        context.activeDataStore.edit { prefs ->
                            prefs[stringSetPreferencesKey("locked_folder_ids")] =
                                prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() - folder.id.toString()
                        }
                        VaultPasswordManager.clearVaultSecrets(context, credentialId)
                        folderLockTarget = null
                    }
                    is VerifyResult.Failed -> folderLockError = "Incorrect password. ${result.attemptsLeft} attempts remaining."
                    is VerifyResult.LockedOut -> folderLockError = "Try again in ${(result.cooldownMs / 1000L).coerceAtLeast(1L)} seconds."
                }
            }
        }
    }
    val confirmFolderProfileAction: (List<Long>) -> Unit = { targetProfileIds ->
        val sourceFolder = folderProfileTarget
        if (sourceFolder != null) scope.launch {
            val key = stringSetPreferencesKey("folder_profile_copies_${activeProfileId}_${sourceFolder.id}")
            val rawCopies = context.activeDataStore.data.first()[key].orEmpty()
            val copies = rawCopies.mapNotNull { value ->
                val parts = value.split(':', limit = 2)
                val targetId = parts.getOrNull(0)?.toLongOrNull()
                val copyId = parts.getOrNull(1)?.toLongOrNull()
                if (targetId != null && copyId != null) targetId to copyId else null
            }.toMap().toMutableMap()

            if (folderProfileTargetAction == ProfileTargetAction.ADD) {
                val allSourceFolders = folderViewModel.getAllFolders(activeProfileId)
                val sourceFolderIds = mutableSetOf(sourceFolder.id)
                var frontier = setOf(sourceFolder.id)
                while (frontier.isNotEmpty()) {
                    val next = allSourceFolders
                        .filter { it.parentFolderId != null && it.parentFolderId in frontier }
                        .map { it.id }.toSet() - sourceFolderIds
                    sourceFolderIds.addAll(next)
                    frontier = next
                }
                val mediaIds = folderViewModel.observeRecursiveMedia(sourceFolder.id, activeProfileId)
                    .first().map { it.media.id }.distinct()
                val albumIds = sourceFolderIds.flatMap { id ->
                    folderViewModel.observeAlbumReferences(id, activeProfileId).first().mapNotNull { it.albumId }
                }.distinct()
                targetProfileIds.filterNot { it == activeProfileId }.forEach { targetId ->
                    if (targetId !in copies) {
                        profileViewModel.addMediaListToProfileNow(targetId, mediaIds)
                        profileViewModel.addAlbumsToProfileNow(targetId, albumIds)
                        folderViewModel.copyFolderTreeToProfile(sourceFolder.id, activeProfileId, targetId)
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

    Box(Modifier.fillMaxSize()) {
    AlbumsContent(
        paddingValues = paddingValues,
        filterOptions = filterOptions,
        isScrolling = isScrolling,
        gridSizeIndex = rememberAlbumGridSize(),
        scrollToTopRoute = Screen.LibraryScreen.route,
        topBar = { onArrange ->
            MainScreenTopBar(
                isScrolling = isScrolling,
                menuItems = menuItems + (onArrange?.let { arrange ->
                    listOf(
                        OptionItem(
                            icon = Icons.Rounded.DragIndicator,
                            text = stringResource(UiRes.string.arrange_albums),
                            onClick = { arrange() },
                        ),
                    )
                } ?: emptyList()),
            )
        },
        header = header,
        minCellWidth = minCellWidth,
        onAlbumClick = onAlbumClick,
        onAlbumLongClick = onAlbumLongClick,
        onMoveAlbumToTrash = { album -> onMoveAlbumToTrash(trashResult, album) },
        onIgnoreAlbum = onIgnoreAlbum,
        onLockAlbum = onLockAlbum,
        onGroupClick = onGroupClick,
        onRenameGroup = onRenameGroup,
        onDeleteGroup = onDeleteGroup,
        onEditGroup = onEditGroup,
        lockedGroupIds = lockedGroupIds,
        onToggleGroupLock = onToggleGroupLock,
        onAddToGroup = onAddToGroup,
        onToggleMergeSubfolders = onToggleMergeSubfolders,
        onMergeParentSubfolders = onMergeParentSubfolders,
        onToggleMergedSubfolderDisplayMode = onToggleMergedSubfolderDisplayMode,
        onCollectionClick = onCollectionClick,
        onCollectionRename = onCollectionRename,
        onCollectionDelete = onCollectionDelete,
        onCollectionTogglePin = onCollectionTogglePin,
        onCollectionEditAlbums = onCollectionEditAlbums,
        lockedCollectionIds = lockedCollectionIds,
        onToggleCollectionLock = onToggleCollectionLock,
        onCreateCollection = onCreateCollection,
        onMoveToSection = onMoveToSection,
        onToggleSectionExpanded = onToggleSectionExpanded,
        startupGate = startupGate?.let { gate ->
            AlbumsStartupGate { gate.awaitFirstContent() }
        },
        startupReadyEffect = { ready ->
            StartupContentEffect(
                route = Screen.LibraryScreen(),
                ready = ready,
                onContentDrawn = onContentDrawn,
            )
        },
        supportsTrash = SdkCompat.supportsTrash,
        thumbnailActions = rememberAlbumThumbnailActions(),
        providerIcon = { providerType, tint, modifier ->
            ProviderBrandIcon(
                providerType = providerType,
                tint = tint,
                modifier = modifier
            )
        },
        collectionThumbnailModel = collectionThumbnailModel,
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        onAddAlbumToProfile = { album ->
            pendingAlbumIds = album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
            profileTargetAction = ProfileTargetAction.ADD
            showProfileTargetSheet = true
        },
        onRemoveAlbumFromProfile = { album ->
            pendingAlbumIds = album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
            profileTargetAction = ProfileTargetAction.REMOVE
            showProfileTargetSheet = true
        },
        onAddAlbumToFolder = { album ->
            pendingFolderAlbumIds = album.sourceAlbumIds.takeIf { it.isNotEmpty() } ?: listOf(album.id)
            showAddToFolderSheet = true
        },
        onAddAlbumsToFolder = { ids ->
            pendingFolderAlbumIds = ids
            showAddToFolderSheet = true
        },
        folderOnlyAlbumIds = folderOnlyAlbumIds,
        onAddAlbumsToProfiles = { ids ->
            pendingAlbumIds = ids
            profileTargetAction = ProfileTargetAction.ADD
            showProfileTargetSheet = true
        },
        onRemoveAlbumsFromProfiles = { ids ->
            pendingAlbumIds = ids
            profileTargetAction = ProfileTargetAction.REMOVE
            showProfileTargetSheet = true
        },
        onMultiSelectModeChange = onMultiSelectModeChange,
        onCreateFolder = { showCreateFolderDialog = true },
        folders = folders,
        collections = collections,
        folderViewModel = folderViewModel,
        folderProfileId = activeProfileId,
        onFolderClick = { folder ->
            eventHandler.navigate(Screen.FoldersScreen.folderId(folder.id))
        },
        onSetFolderCover = { folder ->
            pendingFolderCoverId = folder.id
            folderCoverPicker.launch(null)
        },
        onAddFolderToProfile = { folder -> requestFolderProfileAction(folder, ProfileTargetAction.ADD) },
        onRemoveFolderFromProfile = { folder -> requestFolderProfileAction(folder, ProfileTargetAction.REMOVE) },
        onDeleteFolders = { folderIds ->
            scope.launch {
                folderIds.distinct().forEach { folderId ->
                    val key = stringSetPreferencesKey("folder_profile_copies_${activeProfileId}_${folderId}")
                    val copies = context.activeDataStore.data.first()[key].orEmpty()
                    val copiedIds = mutableSetOf<Long>()
                    copies.forEach { value ->
                        val parts = value.split(':', limit = 2)
                        val targetId = parts.getOrNull(0)?.toLongOrNull()
                        val copiedId = parts.getOrNull(1)?.toLongOrNull()
                        if (targetId != null && copiedId != null) {
                            copiedIds += copiedId
                            folderViewModel.deleteFolderTree(copiedId, targetId)
                        }
                    }
                    folderViewModel.deleteFolderTree(folderId, activeProfileId)
                    context.activeDataStore.edit { prefs ->
                        prefs[key] = emptySet()
                        prefs[stringSetPreferencesKey("locked_folder_ids")] =
                            prefs[stringSetPreferencesKey("locked_folder_ids")].orEmpty() -
                                (copiedIds + folderId).map(Long::toString).toSet()
                    }
                }
            }
        },
        lockedFolderIds = lockedFolderIds,
        onToggleFolderLock = requestFolderLock,
        onAddAlbumsToCollection = { ids ->
            pendingAlbumIds = ids
            showAddToCollectionSheet = true
        },
    )
    ProfileTargetSheet(
        visible = showProfileTargetSheet,
        profiles = profiles,
        action = profileTargetAction,
        initiallySelectedProfileIds = initiallySelectedProfileIds,
        onDismiss = { showProfileTargetSheet = false },
        onConfirm = { profileIds ->
            if (profileTargetAction == ProfileTargetAction.ADD) {
                profileViewModel.addAlbumsToProfiles(profileIds, pendingAlbumIds)
            } else {
                profileViewModel.removeAlbumsFromProfiles(profileIds, pendingAlbumIds)
            }
            showProfileTargetSheet = false
        }
    )

    ProfileTargetSheet(
        visible = showFolderProfileTargetSheet,
        profiles = profiles,
        action = folderProfileTargetAction,
        initiallySelectedProfileIds = initiallySelectedFolderProfileIds,
        onDismiss = {
            showFolderProfileTargetSheet = false
            folderProfileTarget = null
        },
        onConfirm = confirmFolderProfileAction,
    )
    AddToCollectionSheet(
        visible = showAddToCollectionSheet,
        collections = collections,
        onDismiss = { showAddToCollectionSheet = false },
        onCollectionSelected = { collectionId ->
            collectionViewModel.addAlbumsToCollection(collectionId, pendingAlbumIds)
            showAddToCollectionSheet = false
        },
        onCreateAndAdd = { name ->
            collectionViewModel.createCollectionAndAddAlbums(name, pendingAlbumIds)
            showAddToCollectionSheet = false
        },
        collectionThumbnailModel = collectionThumbnailModel,
    )
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateFolderDialog = false
                newFolderName = ""
            },
            title = { Text("Create folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newFolderName.isNotBlank(),
                    onClick = {
                        folderViewModel.createFolder(
                            name = newFolderName.trim(),
                            profileId = activeProfileId,
                            parentFolderId = null
                        )
                        newFolderName = ""
                        showCreateFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateFolderDialog = false
                    newFolderName = ""
                }) { Text("Cancel") }
            }
        )
    }
    folderLockTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = {
                folderLockTarget = null
                folderLockPassword = ""
                folderLockConfirm = ""
                folderLockError = ""
            },
            title = { Text(if (folderLockMode == "SET") "Set folder password" else "Unlock folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(folder.name.orEmpty(), style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = folderLockPassword,
                        onValueChange = { folderLockPassword = it; folderLockError = "" },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (folderLockMode == "SET") {
                        OutlinedTextField(
                            value = folderLockConfirm,
                            onValueChange = { folderLockConfirm = it; folderLockError = "" },
                            label = { Text("Confirm password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                    }
                    if (folderLockError.isNotBlank()) Text(folderLockError, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = folderLockPassword.isNotEmpty() &&
                        (folderLockMode != "SET" || folderLockConfirm.isNotEmpty()),
                    onClick = confirmFolderLock
                ) { Text(if (folderLockMode == "SET") "Lock folder" else "Unlock") }
            },
            dismissButton = {
                TextButton(onClick = {
                    folderLockTarget = null
                    folderLockPassword = ""
                    folderLockConfirm = ""
                    folderLockError = ""
                }) { Text("Cancel") }
            }
        )
    }
    folderActionTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderActionTarget = null },
            title = { Text(folder.name.orEmpty()) },
            text = { Text("Manage this folder's cover image.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingFolderCoverId = folder.id
                    folderActionTarget = null
                    folderCoverPicker.launch(null)
                }) { Text("Set folder cover") }
            },
            dismissButton = {
                Row {
                    if (folder.coverMediaId != null) {
                        TextButton(onClick = {
                            folderViewModel.setFolderCoverMedia(folder.id, activeProfileId, null)
                            folderActionTarget = null
                        }) { Text("Remove cover") }
                    }
                    TextButton(onClick = { folderActionTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
    AddToFolderSheet(
        visible = showAddToFolderSheet,
        profileId = activeProfileId,
        albumIds = pendingFolderAlbumIds,
        onDismiss = {
            showAddToFolderSheet = false
            pendingFolderAlbumIds = emptyList()
        }
    )
    }
}

@Composable
private fun FolderEntriesHeader(
    folders: List<FolderEntry>,
    onFolderClick: (FolderEntry) -> Unit,
) {
    if (folders.isEmpty()) return
    Column(
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Folders",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = androidx.compose.ui.Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            folders.forEach { folder ->
                Card(
                    modifier = androidx.compose.ui.Modifier
                        .width(116.dp)
                        .height(116.dp)
                        .clickable { onFolderClick(folder) }
                ) {
                    Column(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = androidx.compose.ui.Modifier.size(30.dp)
                        )
                        Row(
                            modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = folder.name.orEmpty(),
                                modifier = androidx.compose.ui.Modifier.weight(1f),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Folder",
                                    modifier = androidx.compose.ui.Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun libraryFolderCredentialUuid(id: Long): Uuid {
    val suffix = id.toString(16).takeLast(12).padStart(12, '0')
    return Uuid.parse("00000005-0000-0000-0000-$suffix")
}

/** MediaStore files URI model for collection cover thumbnails. */
private val collectionThumbnailModel: CollectionThumbnailModel = { thumbnailMediaId ->
    ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), thumbnailMediaId)
}

/**
 * App-side [AlbumThumbnailActions]: wires the "custom album cover" flow to
 * [com.dot.gallery.core.MediaHandler] and the in-app image picker. One picker
 * launcher is shared per call site; the target album is tracked until the
 * picker result arrives.
 */
@Composable
internal fun rememberAlbumThumbnailActions(): AlbumThumbnailActions {
    val handler = LocalMediaHandler.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pendingThumbnailAlbum = remember { mutableStateOf<Album?>(null) }
    val pickerLauncher = rememberLauncherForActivityResult(
        PickerActivityContract(
            allowMultiple = false,
            mediaType = "image/*"
        )
    ) { uriList ->
        val album = pendingThumbnailAlbum.value
        pendingThumbnailAlbum.value = null
        scope.launch {
            val newThumbnailUri = uriList.firstOrNull()?.toUri()
            if (album != null && newThumbnailUri != null) {
                printInfo("ALBUM_COVER_PICKED albumId=${album.id} uri=$newThumbnailUri")
                // The picker may return a temporary content grant. Keep read access so the
                // custom cover remains renderable after the picker activity has closed/restarted.
                val permissionPersisted = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        newThumbnailUri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }.onFailure { error ->
                    printWarning("ALBUM_COVER_PERMISSION_FAILED albumId=${album.id} error=${error.javaClass.simpleName}: ${error.message}")
                }.isSuccess
                runCatching {
                    handler.updateAlbumThumbnail(album.id, newThumbnailUri)
                    val storedUri = handler.getAlbumThumbnailUri(album.id)
                    if (storedUri == newThumbnailUri) {
                        printInfo("ALBUM_COVER_UPDATE_SUCCESS albumId=${album.id} permissionPersisted=$permissionPersisted uri=$storedUri")
                    } else {
                        printWarning("ALBUM_COVER_UPDATE_NOT_VISIBLE albumId=${album.id} permissionPersisted=$permissionPersisted requested=$newThumbnailUri stored=$storedUri")
                    }
                }.onFailure { error ->
                    printError("AlbumsScreen", "ALBUM_COVER_UPDATE_FAILED albumId=${album.id} uri=$newThumbnailUri", error)
                }
            } else if (album != null) {
                printError("ALBUM_COVER_PICK_FAILED albumId=${album.id}: no thumbnail selected")
            }
        }
    }
    return remember(handler) {
        AlbumThumbnailActions(
            hasThumbnail = { albumId -> handler.hasAlbumThumbnail(albumId) },
            getThumbnailUri = { albumId -> handler.getAlbumThumbnailUri(albumId) },
            onPickThumbnail = { album ->
                pendingThumbnailAlbum.value = album
                pickerLauncher.launch(Unit)
            },
            onDeleteThumbnail = { albumId ->
                scope.launch { handler.deleteAlbumThumbnail(albumId) }
            },
        )
    }
}
