/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.data

import androidx.room3.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dot.gallery.data.InternalDatabase
import com.dot.gallery.domain.model.FolderEntry
import com.dot.gallery.domain.model.FolderEntryType
import com.dot.gallery.domain.model.Profile
import com.dot.gallery.domain.model.ProfileAlbum
import com.dot.gallery.domain.model.ProfileExcludedMedia
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.uri.parseUri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolderEntryDaoTest {
    private lateinit var db: InternalDatabase
    private val profileId = 11L
    private val firstMediaId = 501L
    private val secondMediaId = 502L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, InternalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun duplicatePlacementsRemainDistinctAndAlbumReferencesStayLive() = runBlocking {
        seedProfile()
        db.getMediaDao().addMediaList(listOf(testMedia(firstMediaId, 10L)))
        val dao = db.getFolderEntryDao()
        val folderId = dao.insert(FolderEntry.folder("Trips", profileId))
        dao.insert(FolderEntry.mediaPlacement(folderId, firstMediaId))
        dao.insert(FolderEntry.mediaPlacement(folderId, firstMediaId))

        assertEquals(
            listOf(firstMediaId, firstMediaId),
            dao.observeDirectFolderMedia(folderId, profileId).first().map { it.id }
        )

        assertTrue(dao.addAlbumReference(folderId, 10L))
        assertFalse(dao.addAlbumReference(folderId, 10L))
        db.getMediaDao().addMediaList(listOf(testMedia(secondMediaId, 10L)))

        val recursiveIds = dao.observeRecursiveFolderMedia(folderId, profileId)
            .first()
            .map { it.media.id }
        assertEquals(4, recursiveIds.size)
        assertEquals(3, recursiveIds.count { it == firstMediaId })
        assertEquals(1, recursiveIds.count { it == secondMediaId })
    }

    @Test
    fun nativeCollectionAndGroupReferencesStayInsideTheirOwningProfileFolder() = runBlocking {
        seedProfile()
        db.getProfileDao().insertProfile(Profile(id = 22L, name = "Other"))
        val dao = db.getFolderEntryDao()
        val folderId = dao.insert(FolderEntry.folder("Native resources", profileId))

        assertTrue(dao.addCollectionReference(folderId, profileId, 701L))
        assertTrue(dao.addGroupReference(folderId, profileId, 801L))
        assertFalse(dao.addCollectionReference(folderId, profileId, 701L))
        assertFalse(dao.addGroupReference(folderId, profileId, 801L))

        assertEquals(
            listOf(701L),
            dao.observeFolderReferences(folderId, profileId, FolderEntryType.COLLECTION)
                .first().mapNotNull { it.mediaId }
        )
        assertEquals(
            listOf(801L),
            dao.observeFolderReferences(folderId, profileId, FolderEntryType.GROUP)
                .first().mapNotNull { it.albumId }
        )
        assertTrue(
            dao.observeFolderReferences(folderId, 22L, FolderEntryType.COLLECTION)
                .first().isEmpty()
        )
        assertTrue(
            dao.observeFolderReferences(folderId, 22L, FolderEntryType.GROUP)
                .first().isEmpty()
        )

        val collectionReference = dao.observeFolderReferences(
            folderId, profileId, FolderEntryType.COLLECTION
        ).first().single()
        dao.removeFolderReference(folderId, profileId, collectionReference.id, FolderEntryType.COLLECTION)
        assertTrue(
            dao.observeFolderReferences(folderId, profileId, FolderEntryType.COLLECTION)
                .first().isEmpty()
        )
    }

    @Test
    fun recursiveContentsIncludeNestedFoldersButDirectContentsDoNot() = runBlocking {
        seedProfile()
        db.getMediaDao().addMediaList(
            listOf(testMedia(firstMediaId, 10L), testMedia(secondMediaId, 10L))
        )
        val dao = db.getFolderEntryDao()
        val parentId = dao.insert(FolderEntry.folder("Parent", profileId))
        val childId = dao.insert(FolderEntry.folder("Child", profileId, parentId))
        dao.insert(FolderEntry.mediaPlacement(parentId, firstMediaId))
        dao.insert(FolderEntry.mediaPlacement(childId, secondMediaId))

        assertEquals(
            listOf(firstMediaId),
            dao.observeDirectFolderMedia(parentId, profileId).first().map { it.id }
        )
        assertEquals(
            setOf(firstMediaId, secondMediaId),
            dao.observeRecursiveFolderMedia(parentId, profileId).first()
                .map { it.media.id }.toSet()
        )
    }

    @Test
    fun folderTreeDeletionRemovesOnlyOrganizationalEntries() = runBlocking {
        seedProfile()
        db.getMediaDao().addMediaList(
            listOf(testMedia(firstMediaId, 10L), testMedia(secondMediaId, 10L))
        )
        val dao = db.getFolderEntryDao()
        val parentId = dao.insert(FolderEntry.folder("Parent", profileId))
        val childId = dao.insert(FolderEntry.folder("Child", profileId, parentId))
        dao.insert(FolderEntry.mediaPlacement(parentId, firstMediaId))
        dao.insert(FolderEntry.mediaPlacement(childId, secondMediaId))
        dao.addAlbumReference(childId, 10L)

        assertTrue(dao.deleteFolderTree(parentId, profileId))
        assertTrue(dao.getFolderTreeIds(parentId, profileId).isEmpty())
        assertEquals(2, db.getMediaDao().getMedia().size)
    }

    @Test
    fun folderMoveCycleCheckAllowsAncestorsAndRejectsDescendants() = runBlocking {
        seedProfile()
        val dao = db.getFolderEntryDao()
        val parentId = dao.insert(FolderEntry.folder("Parent", profileId))
        val childId = dao.insert(FolderEntry.folder("Child", profileId, parentId))
        val grandchildId = dao.insert(FolderEntry.folder("Grandchild", profileId, childId))

        assertTrue(dao.wouldCreateCycle(parentId, profileId, grandchildId))
        assertFalse(dao.wouldCreateCycle(childId, profileId, parentId))
        assertFalse(dao.wouldCreateCycle(parentId, profileId, 999L))
    }

    @Test
    fun folderQueriesDoNotExposeMediaOutsideTheActiveProfile() = runBlocking {
        seedProfile()
        db.getProfileDao().insertProfile(Profile(id = 22L, name = "Other"))
        db.getMediaDao().addMediaList(listOf(testMedia(firstMediaId, 10L)))
        val dao = db.getFolderEntryDao()
        assertTrue(dao.isMediaAvailableToProfile(profileId, firstMediaId))
        assertFalse(dao.isMediaAvailableToProfile(22L, firstMediaId))
        db.getProfileDao().excludeMedia(ProfileExcludedMedia(profileId, firstMediaId))
        assertFalse(dao.isMediaAvailableToProfile(profileId, firstMediaId))
        val otherFolderId = dao.insert(FolderEntry.folder("Other profile", 22L))
        dao.insert(FolderEntry.mediaPlacement(otherFolderId, firstMediaId))

        assertTrue(dao.observeDirectFolderMedia(otherFolderId, 22L).first().isEmpty())
        assertTrue(dao.observeRecursiveFolderMedia(otherFolderId, profileId).first().isEmpty())
    }

    private suspend fun seedProfile() {
        db.getProfileDao().insertProfile(Profile(id = profileId, name = "Trips"))
        db.getProfileDao().addAlbum(ProfileAlbum(profileId, 10L))
    }

    private fun testMedia(id: Long, albumId: Long) = UriMedia(
        id = id,
        label = "folder-$id.jpg",
        uri = parseUri("content://media/external/images/media/$id"),
        path = "/storage/emulated/0/Pictures/folder-$id.jpg",
        relativePath = "Pictures/",
        albumID = albumId,
        albumLabel = "Pictures",
        timestamp = 1_700_000_000L,
        fullDate = "2023-11-14",
        mimeType = "image/jpeg",
        favorite = 0,
        trashed = 0,
        size = 1024L,
    )
}
