/*
 * SPDX-FileCopyrightText: 2023-2026 IacobIacob01
 * SPDX-License-Identifier: Apache-2.0
 */

package com.dot.gallery.app.presentation.timeline

import com.dot.gallery.feature.timeline.resolveTimelineAlbumSourceIds
import com.dot.gallery.feature.timeline.filterTimelineItems
import com.dot.gallery.feature.timeline.filterMediaByAnySelectedTag
import com.dot.gallery.feature.timeline.sortTimelineItems
import com.dot.gallery.domain.model.LastSort
import com.dot.gallery.domain.model.MediaTypeFilter
import com.dot.gallery.domain.model.TimelineFilter
import org.junit.Assert.assertEquals
import org.junit.Test
import com.dot.gallery.domain.util.isFavorite
import com.dot.gallery.domain.util.isImage
import com.dot.gallery.domain.util.isVideo
import com.dot.gallery.core.presentation.components.FilterKind
import com.dot.gallery.domain.util.OrderType


class TimelineFilterTest {
    @Test
    fun mergedAlbumSelectionExpandsToSourceAlbumIds() {
        assertEquals(
            setOf(10L, 11L),
            resolveTimelineAlbumSourceIds(
                selectedAlbumIds = setOf(99L),
                sourceIdsByAlbumId = mapOf(99L to setOf(10L, 11L)),
            )
        )
    }

    @Test
    fun unsupportedAlbumSelectionDoesNotHideAllMedia() {
        val items = listOf(TestMedia(1L, albumId = 10L), TestMedia(2L, albumId = 11L))
        val filter = TimelineFilter(selectedAlbumIds = setOf(-500L))

        assertEquals(
            items,
            filter(items, filter, selectedAlbumSourceIds = emptySet()),
        )
    }

    @Test
    fun selectingTagsActivatesTheTimelineFilter() {
        assertEquals(
            true,
            TimelineFilter(selectedTagIds = setOf(12L)).isActive
        )
        assertEquals(
            false,
            TimelineFilter().isActive
        )
    }

    @Test
    fun selectedTagsUseAnyMatchAndEmptySelectionLeavesMediaUnfiltered() {
        val items = listOf(TestMedia(1L, 10L), TestMedia(2L, 10L), TestMedia(3L, 10L))
        assertEquals(
            listOf(items[0], items[2]),
            filterMediaByAnySelectedTag(
                items = items,
                selectedTagIds = setOf(7L, 8L),
                mediaIdsMatchingAnyTag = setOf(1L, 3L),
                mediaId = TestMedia::id,
            )
        )
        assertEquals(
            items,
            filterMediaByAnySelectedTag(
                items = items,
                selectedTagIds = emptySet(),
                mediaIdsMatchingAnyTag = emptySet(),
                mediaId = TestMedia::id,
            )
        )
    }

    @Test
    fun activeFiltersApplyTogether() {
        val matching = TestMedia(
            id = 1L,
            albumId = 10L,
            image = true,
            favorite = true,
            timestampSeconds = 1_704_067_200L,
        )
        val items = listOf(
            matching,
            matching.copy(id = 2L, favorite = false),
            matching.copy(id = 3L, image = false, video = true),
            matching.copy(id = 4L, albumId = 12L),
        )
        val filter = TimelineFilter(
            mediaType = MediaTypeFilter.PHOTOS,
            favoritesOnly = true,
            selectedYears = setOf(2024),
            selectedAlbumIds = setOf(99L),
        )

        assertEquals(listOf(matching), filter(items, filter, setOf(10L, 11L)))
    }

    @Test
    fun timelineSortUsesCaptureModifiedAndNameKeysAndKeepsCustomOrder() {
        val newestCapture = TestMedia(
            id = 1L, albumId = 10L, timestampSeconds = 300L,
            modifiedTimestamp = 100L, label = "Bravo"
        )
        val newestModified = TestMedia(
            id = 2L, albumId = 10L, timestampSeconds = 100L,
            modifiedTimestamp = 300L, label = "Alpha"
        )
        val middle = TestMedia(
            id = 3L, albumId = 10L, timestampSeconds = 200L,
            modifiedTimestamp = 200L, label = "Charlie"
        )
        val source = listOf(middle, newestCapture, newestModified)
        fun sort(kind: FilterKind, order: OrderType) = sortTimelineItems(
            items = source,
            sort = LastSort(order, kind),
            captureTimestamp = TestMedia::timestampSeconds,
            modifiedTimestamp = TestMedia::modifiedTimestamp,
            label = TestMedia::label,
            id = TestMedia::id,
        )

        assertEquals(
            listOf(newestModified, middle, newestCapture),
            sort(FilterKind.DATE, OrderType.Ascending)
        )
        assertEquals(
            listOf(newestModified, middle, newestCapture),
            sort(FilterKind.DATE_MODIFIED, OrderType.Descending)
        )
        assertEquals(
            listOf(newestModified, newestCapture, middle),
            sort(FilterKind.NAME, OrderType.Ascending)
        )
        assertEquals(source, sort(FilterKind.CUSTOM, OrderType.Descending))
    }

    @Test
    fun switchingFromCustomOrderToDateSortRebuildsTheTimelineOrder() {
        val newestCapture = TestMedia(
            id = 1L, albumId = 10L, timestampSeconds = 300L,
            modifiedTimestamp = 100L, label = "Bravo"
        )
        val newestModified = TestMedia(
            id = 2L, albumId = 10L, timestampSeconds = 100L,
            modifiedTimestamp = 300L, label = "Alpha"
        )
        val middle = TestMedia(
            id = 3L, albumId = 10L, timestampSeconds = 200L,
            modifiedTimestamp = 200L, label = "Charlie"
        )
        val customOrder = listOf(middle, newestModified, newestCapture)

        val dateOrder = sortTimelineItems(
            items = customOrder,
            sort = LastSort(OrderType.Descending, FilterKind.DATE),
            captureTimestamp = TestMedia::timestampSeconds,
            modifiedTimestamp = TestMedia::modifiedTimestamp,
            label = TestMedia::label,
            id = TestMedia::id,
        )

        assertEquals(listOf(newestCapture, middle, newestModified), dateOrder)
    }

    private fun filter(
        items: List<TestMedia>,
        filter: TimelineFilter,
        selectedAlbumSourceIds: Set<Long>,
    ) = filterTimelineItems(
        items = items,
        filter = filter,
        selectedAlbumSourceIds = selectedAlbumSourceIds,
        isImage = TestMedia::image,
        isVideo = TestMedia::video,
        isFavorite = TestMedia::favorite,
        timestampSeconds = TestMedia::timestampSeconds,
        albumId = TestMedia::albumId,
    )

    private data class TestMedia(
        val id: Long,
        val albumId: Long,
        val image: Boolean = true,
        val video: Boolean = false,
        val favorite: Boolean = false,
        val timestampSeconds: Long = 0L,
        val modifiedTimestamp: Long = timestampSeconds,
        val label: String = "",
    )
}
