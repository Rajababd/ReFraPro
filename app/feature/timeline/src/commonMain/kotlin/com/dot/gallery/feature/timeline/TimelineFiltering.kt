package com.dot.gallery.feature.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.dot.gallery.core.ui.util.rememberedDerivedState
import com.dot.gallery.domain.date.epochSecToLocalDate
import com.dot.gallery.domain.model.Album
import com.dot.gallery.domain.model.MediaState
import com.dot.gallery.domain.model.MediaTypeFilter
import com.dot.gallery.domain.model.LastSort
import com.dot.gallery.domain.model.TimelineDateSource
import com.dot.gallery.domain.model.TimelineFilter
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.model.definedTimestamp
import com.dot.gallery.domain.model.timestampFor
import com.dot.gallery.core.presentation.components.FilterKind
import com.dot.gallery.domain.util.OrderType
import com.dot.gallery.domain.util.MediaGroupType
import com.dot.gallery.domain.util.isFavorite
import com.dot.gallery.domain.util.isImage
import com.dot.gallery.domain.util.isVideo
import com.dot.gallery.domain.util.mapMediaToItem

fun resolveTimelineAlbumSourceIds(
    selectedAlbumIds: Set<Long>,
    sourceIdsByAlbumId: Map<Long, Set<Long>>,
): Set<Long> = selectedAlbumIds.flatMapTo(hashSetOf()) { albumId ->
    sourceIdsByAlbumId[albumId].orEmpty()
}

/**
 * Applies the main timeline's sort locally as well as in the media distributor.
 *
 * The distributor observes the persisted sort through a separate DataStore flow. Keeping
 * this deterministic presentation-layer sort prevents a transient stale distributor emission
 * from leaving the grid in the previous order while that flow catches up.
 */
fun <T> sortTimelineItems(
    items: List<T>,
    sort: LastSort,
    captureTimestamp: (T) -> Long,
    modifiedTimestamp: (T) -> Long,
    label: (T) -> String,
    id: (T) -> Long,
): List<T> {
    val comparator: Comparator<T> = when (sort.kind) {
        FilterKind.DATE -> compareBy<T> { captureTimestamp(it) }.thenBy { id(it) }
        FilterKind.DATE_MODIFIED -> compareBy<T> { modifiedTimestamp(it) }.thenBy { id(it) }
        FilterKind.NAME -> compareBy { label(it).lowercase() }
        FilterKind.CUSTOM -> return items
    }
    return when (sort.orderType) {
        OrderType.Ascending -> items.sortedWith(comparator)
        OrderType.Descending -> items.sortedWith(comparator.reversed())
    }
}

fun <T> filterTimelineItems(
    items: List<T>,
    filter: TimelineFilter,
    selectedAlbumSourceIds: Set<Long>,
    isImage: (T) -> Boolean,
    isVideo: (T) -> Boolean,
    isFavorite: (T) -> Boolean,
    timestampSeconds: (T) -> Long,
    albumId: (T) -> Long,
): List<T> = items.filter { item ->
    val typeMatch = when (filter.mediaType) {
        MediaTypeFilter.ALL -> true
        MediaTypeFilter.PHOTOS -> isImage(item)
        MediaTypeFilter.VIDEOS -> isVideo(item)
    }
    val favoriteMatch = !filter.favoritesOnly || isFavorite(item)
    val yearMatch = filter.selectedYears.isEmpty() ||
        timestampSeconds(item).epochSecToLocalDate().year in filter.selectedYears
    val albumMatch = filter.selectedAlbumIds.isEmpty() ||
        selectedAlbumSourceIds.isEmpty() || albumId(item) in selectedAlbumSourceIds
    typeMatch && favoriteMatch && yearMatch && albumMatch
}

/**
 * Keeps media carrying at least one of the selected tags. The repository supplies the union
 * of matching media IDs, so multiple selected tags have OR semantics.
 */
fun <T> filterMediaByAnySelectedTag(
    items: List<T>,
    selectedTagIds: Set<Long>,
    mediaIdsMatchingAnyTag: Set<Long>,
    mediaId: (T) -> Long,
): List<T> = if (selectedTagIds.isEmpty()) items
else items.filter { mediaId(it) in mediaIdsMatchingAnyTag }

fun List<Album>.filterableOnTimeline(): List<Album> = filterNot { album ->
    album.isLocked || album.relativePath.startsWith("cloud/")
}

/** Sorted distinct capture years for the media set — feeds the filter sheet's year chips. */
@Composable
fun rememberAvailableTimelineYears(
    mediaState: State<MediaState<UriMedia>>,
    dateSource: TimelineDateSource = mediaState.value.dateSource,
): List<Int> {
    val years by rememberedDerivedState(mediaState.value, dateSource) {
        mediaState.value.media.mapTo(mutableSetOf()) { media ->
            media.timestampFor(dateSource).epochSecToLocalDate().year
        }.sortedDescending()
    }
    return years
}

/**
 * Applies the active [TimelineFilter] and regroups the media list into [MediaState] items.
 * When no filter is active the source state passes through untouched.
 */
@Composable
fun rememberFilteredTimelineState(
    mediaState: State<MediaState<UriMedia>>,
    timelineFilter: TimelineFilter,
    timelineSort: LastSort,
    albumSourceIdsById: Map<Long, Set<Long>>,
    dateFormats: Triple<String, String, String>,
    groupByMonth: Boolean,
    groupByYear: Boolean,
    groupSimilarMedia: Boolean,
    enabledGroupTypes: Set<MediaGroupType>,
    taggedMediaIds: Set<Long> = emptySet(),
): State<MediaState<UriMedia>> = produceState(
    initialValue = if (timelineFilter.isActive) {
        MediaState(
            error = mediaState.value.error,
            isLoading = mediaState.value.error.isEmpty(),
        )
    } else mediaState.value,
    mediaState.value,
    timelineFilter,
    timelineSort,
    albumSourceIdsById,
    dateFormats,
    groupByMonth,
    groupByYear,
    groupSimilarMedia,
    enabledGroupTypes,
    taggedMediaIds,
) {
    val source = mediaState.value
    val dateSource = when (timelineSort.kind) {
        FilterKind.DATE_MODIFIED -> TimelineDateSource.MODIFIED_TIME
        else -> TimelineDateSource.CAPTURE_TIME
    }
    val sortedMedia = sortTimelineItems(
        items = source.media,
        sort = timelineSort,
        captureTimestamp = { it.definedTimestamp },
        modifiedTimestamp = { it.timestamp },
        label = { it.label },
        id = { it.id },
    )
    val selectedAlbumSourceIds = resolveTimelineAlbumSourceIds(
        selectedAlbumIds = timelineFilter.selectedAlbumIds,
        sourceIdsByAlbumId = albumSourceIdsById,
    )
    val tagFilteredMedia = filterMediaByAnySelectedTag(
        items = sortedMedia,
        selectedTagIds = timelineFilter.selectedTagIds,
        mediaIdsMatchingAnyTag = taggedMediaIds,
        mediaId = { it.id },
    )
    val filtered = if (timelineFilter.isActive) {
        filterTimelineItems(
            items = tagFilteredMedia,
            filter = timelineFilter,
            selectedAlbumSourceIds = selectedAlbumSourceIds,
            isImage = { it.isImage },
            isVideo = { it.isVideo },
            isFavorite = { it.isFavorite },
            timestampSeconds = { it.timestampFor(dateSource) },
            albumId = { it.albumID },
        )
    } else tagFilteredMedia
    val filteredIds = filtered.mapTo(HashSet(filtered.size)) { it.id }
    value = mapMediaToItem(
        data = filtered,
        error = source.error,
        albumId = -1L,
        groupByMonth = groupByMonth && timelineSort.kind != FilterKind.CUSTOM,
        groupByYear = groupByYear && timelineSort.kind != FilterKind.CUSTOM,
        groupSimilarMedia = groupSimilarMedia && timelineSort.kind != FilterKind.CUSTOM,
        enabledGroupTypes = if (timelineSort.kind == FilterKind.CUSTOM) emptySet() else enabledGroupTypes,
        cloudBackups = source.cloudBackups.filterKeys { it in filteredIds },
        defaultDateFormat = dateFormats.first,
        extendedDateFormat = dateFormats.second,
        weeklyDateFormat = dateFormats.third,
        dateSource = dateSource,
    ).copy(isLoading = source.isLoading, isPartial = source.isPartial)
}


/**
 * Applies a persisted manual URI order to the currently visible media. New or newly
 * visible items stay at the front in source order; stale and duplicate saved URIs are
 * ignored. The function is pure so ordering transitions can be regression-tested.
 */
fun <T> applyManualMediaOrder(
    source: List<T>,
    savedUris: List<String>,
    uriOf: (T) -> String,
): List<T> {
    if (source.isEmpty() || savedUris.isEmpty()) return source
    val byUri = source.associateBy(uriOf)
    val orderedUris = savedUris.asSequence()
        .filter { it in byUri }
        .distinct()
        .toList()
    if (orderedUris.isEmpty()) return source
    val orderedSet = orderedUris.toHashSet()
    val newlyVisible = source.filterNot { uriOf(it) in orderedSet }
    return newlyVisible + orderedUris.mapNotNull(byUri::get)
}
