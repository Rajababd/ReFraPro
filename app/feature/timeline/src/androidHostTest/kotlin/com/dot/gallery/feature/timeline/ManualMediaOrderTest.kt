package com.dot.gallery.feature.timeline

import org.junit.Assert.assertEquals
import org.junit.Test

class ManualMediaOrderTest {
    @Test
    fun newItemsStayFirstAndStaleOrDuplicateUrisAreIgnored() {
        val source = listOf("new", "a", "b", "c")

        assertEquals(
            listOf("new", "c", "a", "b"),
            applyManualMediaOrder(
                source = source,
                savedUris = listOf("c", "missing", "a", "c", "b"),
                uriOf = { it },
            ),
        )
    }

    @Test
    fun noMatchingSavedUrisKeepsTheSourceOrder() {
        val source = listOf("a", "b")

        assertEquals(
            source,
            applyManualMediaOrder(source, listOf("stale"), uriOf = { it }),
        )
    }

    @Test
    fun emptySavedOrderKeepsTheSourceOrder() {
        val source = listOf("a", "b")

        assertEquals(
            source,
            applyManualMediaOrder(source, emptyList(), uriOf = { it }),
        )
    }
}
