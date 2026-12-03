/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.dot.gallery.app.data

import androidx.room3.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dot.gallery.data.InternalDatabase
import com.dot.gallery.data.entity.MediaTagAssignmentEntity
import com.dot.gallery.data.entity.MediaTagEntity
import com.dot.gallery.domain.model.UriMedia
import com.dot.gallery.domain.uri.parseUri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaTagDaoTest {
    private lateinit var db: InternalDatabase
    private val mediaId = 501L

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
    fun tagVisibilityAndAssignmentsRespectProfileScope() = runBlocking {
        db.getMediaDao().addMediaList(listOf(testMedia()))
        db.getProfileDao().insertProfile(com.dot.gallery.domain.model.Profile(id = 11L, name = "First"))
        db.getProfileDao().insertProfile(com.dot.gallery.domain.model.Profile(id = 22L, name = "Second"))
        val dao = db.getMediaTagDao()
        val global = dao.insertTag(MediaTagEntity(name = "Travel", normalizedName = "travel"))
        val firstProfile = dao.insertTag(
            MediaTagEntity(name = "Family", normalizedName = "family", profileId = 11L)
        )
        val secondProfile = dao.insertTag(
            MediaTagEntity(name = "Work", normalizedName = "work", profileId = 22L)
        )
        dao.addAssignments(
            listOf(
                MediaTagAssignmentEntity(mediaId, global),
                MediaTagAssignmentEntity(mediaId, firstProfile),
                MediaTagAssignmentEntity(mediaId, secondProfile),
            )
        )

        assertEquals(setOf(global), dao.observeGlobalTags().first().map { it.id }.toSet())
        assertEquals(
            setOf(global, firstProfile),
            dao.observeTags(11L).first().map { it.id }.toSet()
        )
        assertEquals(
            setOf(global, secondProfile),
            dao.observeTags(22L).first().map { it.id }.toSet()
        )
        assertEquals(
            setOf(global),
            dao.observeTags(0L).first().map { it.id }.toSet()
        )
        assertEquals(
            setOf(global, firstProfile),
            dao.observeTagsForMedia(mediaId, 11L).first().map { it.id }.toSet()
        )
        assertEquals(
            setOf(global, secondProfile),
            dao.observeTagsForMedia(mediaId, 22L).first().map { it.id }.toSet()
        )
        assertEquals(listOf(mediaId), dao.getMediaIdsWithAnyTag(listOf(firstProfile), 11L))
        assertEquals(emptyList<Long>(), dao.getMediaIdsWithAnyTag(listOf(firstProfile), 22L))
        assertEquals(listOf(mediaId), dao.getMediaIdsWithAnyTag(listOf(global), 0L))
    }

    @Test
    fun deletingProfileCascadesItsPrivateTagsAndAssignments() = runBlocking {
        db.getMediaDao().addMediaList(listOf(testMedia()))
        db.getProfileDao().insertProfile(
            com.dot.gallery.domain.model.Profile(id = 33L, name = "Temporary")
        )
        val dao = db.getMediaTagDao()
        val tagId = dao.insertTag(
            MediaTagEntity(name = "Private", normalizedName = "private", profileId = 33L)
        )
        dao.addAssignments(listOf(MediaTagAssignmentEntity(mediaId, tagId)))

        db.getProfileDao().deleteProfile(33L)

        assertEquals(emptyList<Long>(), dao.getMediaIdsWithAnyTag(listOf(tagId), 33L))
    }

    @Test
    fun deletingTagCascadesItsAssignments() = runBlocking {
        db.getMediaDao().addMediaList(listOf(testMedia()))
        val dao = db.getMediaTagDao()
        val tagId = dao.insertTag(MediaTagEntity(name = "Keep", normalizedName = "keep"))
        dao.addAssignments(listOf(MediaTagAssignmentEntity(mediaId, tagId)))

        dao.deleteTag(tagId)

        assertEquals(emptyList<Long>(), dao.getMediaIdsWithAnyTag(listOf(tagId), 0L))
    }

    private fun testMedia() = UriMedia(
        id = mediaId,
        label = "tag-test.jpg",
        uri = parseUri("content://media/external/images/media/$mediaId"),
        path = "/storage/emulated/0/Pictures/tag-test.jpg",
        relativePath = "Pictures/",
        albumID = 1L,
        albumLabel = "Pictures",
        timestamp = 1_700_000_000L,
        fullDate = "2023-11-14",
        mimeType = "image/jpeg",
        favorite = 0,
        trashed = 0,
        size = 1024L,
    )
}
