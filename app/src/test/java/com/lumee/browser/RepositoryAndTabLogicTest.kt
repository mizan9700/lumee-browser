package com.lumee.browser

import com.lumee.browser.data.local.db.dao.BookmarkDao
import com.lumee.browser.data.local.db.dao.SitePermissionDao
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity
import com.lumee.browser.data.local.db.entities.SitePermissionEntity
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.repository.BookmarkRepository
import com.lumee.browser.data.repository.PermissionRepository
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryAndTabLogicTest {

    private class FakeBookmarkDao : BookmarkDao {
        private val items = MutableStateFlow<List<BookmarkEntity>>(emptyList())
        private val folders = MutableStateFlow<List<BookmarkFolderEntity>>(emptyList())
        private var nextId = 1L
        private var nextFolderId = 1L

        override fun observeAll(): Flow<List<BookmarkEntity>> = items
        override fun observeByFolder(folderId: Long?): Flow<List<BookmarkEntity>> =
            items.map { list -> list.filter { it.folderId == folderId } }
        override fun search(query: String): Flow<List<BookmarkEntity>> =
            items.map { list ->
                list.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.url.contains(query, ignoreCase = true)
                }
            }
        override suspend fun findByUrl(url: String): BookmarkEntity? =
            items.value.firstOrNull { it.url == url }
        override fun observeIsBookmarked(url: String): Flow<Boolean> =
            items.map { list -> list.any { it.url == url } }
        override fun observeShortcuts(limit: Int): Flow<List<BookmarkEntity>> =
            items.map { it.take(limit) }
        override suspend fun insert(bookmark: BookmarkEntity): Long {
            val id = if (bookmark.id == 0L) nextId++ else bookmark.id
            val created = bookmark.copy(id = id)
            items.value = items.value.filterNot { it.url == created.url } + created
            return id
        }
        override suspend fun update(bookmark: BookmarkEntity) {
            items.value = items.value.map { if (it.id == bookmark.id) bookmark else it }
        }
        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun deleteByUrl(url: String) {
            items.value = items.value.filterNot { it.url == url }
        }
        override fun observeFolders(): Flow<List<BookmarkFolderEntity>> = folders
        override suspend fun insertFolder(folder: BookmarkFolderEntity): Long {
            val id = nextFolderId++
            folders.value = folders.value + folder.copy(id = id)
            return id
        }
        override suspend fun updateFolder(folder: BookmarkFolderEntity) {
            folders.value = folders.value.map { if (it.id == folder.id) folder else it }
        }
        override suspend fun deleteFolder(folderId: Long) {
            folders.value = folders.value.filterNot { it.id == folderId }
            items.value = items.value.map {
                if (it.folderId == folderId) it.copy(folderId = null) else it
            }
        }
    }

    private class FakeTabDao : TabDao {
        private var stored = emptyList<TabEntity>()
        override suspend fun getAllTabs(): List<TabEntity> = stored
        override suspend fun upsertAll(tabs: List<TabEntity>) {
            stored = tabs
        }
        override suspend fun upsert(tab: TabEntity) {
            stored = stored.filterNot { it.id == tab.id } + tab
        }
        override suspend fun deleteById(id: String) {
            stored = stored.filterNot { it.id == id }
        }
        override suspend fun clearAll() {
            stored = emptyList()
        }
    }

    private class FakePermissionDao : SitePermissionDao {
        private val list = MutableStateFlow<List<SitePermissionEntity>>(emptyList())
        private var nextId = 1L
        override fun observeAll(): Flow<List<SitePermissionEntity>> = list
        override suspend fun find(origin: String, type: String): SitePermissionEntity? =
            list.value.firstOrNull { it.origin == origin && it.permissionType == type }
        override suspend fun upsert(permission: SitePermissionEntity) {
            val existing = find(permission.origin, permission.permissionType)
            val entity = if (existing != null) {
                permission.copy(id = existing.id)
            } else {
                permission.copy(id = nextId++)
            }
            list.value = list.value.filterNot {
                it.origin == entity.origin && it.permissionType == entity.permissionType
            } + entity
        }
        override suspend fun deleteById(id: Long) {
            list.value = list.value.filterNot { it.id == id }
        }
        override suspend fun clearAll() {
            list.value = emptyList()
        }
    }

    @Test
    fun `bookmarks support add, folder assignment, edit, search, and delete`() = runTest {
        val repo = BookmarkRepository(FakeBookmarkDao())
        val folderId = repo.createFolder("Docs")
        val id = repo.addBookmark("Mozilla MDN", "https://developer.mozilla.org", folderId)

        assertTrue(repo.observeIsBookmarked("https://developer.mozilla.org").first())
        val saved = repo.findByUrl("https://developer.mozilla.org")
        assertNotNull(saved)
        assertEquals(folderId, saved?.folderId)

        repo.updateBookmark(saved!!.copy(title = "MDN Reference"))
        val searched = repo.searchBookmarks("Reference").first()
        assertEquals(1, searched.size)
        assertEquals("MDN Reference", searched.first().title)

        repo.deleteBookmark(id)
        assertFalse(repo.observeIsBookmarked("https://developer.mozilla.org").first())
    }

    @Test
    fun `normal tabs persist and restore cleanly across restart`() = runTest {
        val repo = TabRepository(FakeTabDao())
        val tabs = listOf(
            TabEntity(id = "t1", url = "https://wikipedia.org", title = "Wikipedia", isHomePage = false, orderIndex = 0, isActive = false),
            TabEntity(id = "t2", url = "https://github.com", title = "GitHub", isHomePage = false, orderIndex = 1, isActive = true)
        )
        repo.saveAllNormalTabs(tabs)
        val restored = repo.loadSavedTabs()
        assertEquals(2, restored.size)
        assertTrue(restored.last().isActive)
    }

    @Test
    fun `website permissions store and revoke decisions by origin`() = runTest {
        val repo = PermissionRepository(FakePermissionDao())
        repo.saveDecision("maps.example.com", "content_1", granted = true)
        val found = repo.find("maps.example.com", "content_1")
        assertNotNull(found)
        assertTrue(found!!.granted)

        repo.delete(found.id)
        assertNull(repo.find("maps.example.com", "content_1"))
    }
}
