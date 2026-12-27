package com.lumee.browser.data.repository

import com.lumee.browser.data.local.db.dao.BookmarkDao
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(private val dao: BookmarkDao) {

    fun observeAllBookmarks(): Flow<List<BookmarkEntity>> = dao.observeAll()

    fun observeBookmarksByFolder(folderId: Long?): Flow<List<BookmarkEntity>> =
        dao.observeByFolder(folderId)

    fun observeFolders(): Flow<List<BookmarkFolderEntity>> = dao.observeFolders()

    fun observeShortcuts(limit: Int = 8): Flow<List<BookmarkEntity>> = dao.observeShortcuts(limit)

    fun observeIsBookmarked(url: String): Flow<Boolean> = dao.observeIsBookmarked(url)

    fun searchBookmarks(query: String): Flow<List<BookmarkEntity>> = dao.search(query)

    suspend fun findByUrl(url: String): BookmarkEntity? = dao.findByUrl(url)

    suspend fun toggleBookmark(title: String, url: String, folderId: Long? = null): Boolean {
        val existing = dao.findByUrl(url)
        return if (existing != null) {
            dao.deleteById(existing.id)
            false
        } else {
            dao.insert(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url,
                    folderId = folderId
                )
            )
            true
        }
    }

    suspend fun addBookmark(title: String, url: String, folderId: Long? = null): Long {
        val normalizedUrl = url.trim()
        val existing = dao.findByUrl(normalizedUrl)
        return if (existing != null) {
            val updated = existing.copy(
                title = title.ifBlank { normalizedUrl },
                folderId = folderId,
                updatedAt = System.currentTimeMillis()
            )
            dao.update(updated)
            existing.id
        } else {
            dao.insert(
                BookmarkEntity(
                    title = title.ifBlank { normalizedUrl },
                    url = normalizedUrl,
                    folderId = folderId
                )
            )
        }
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) {
        dao.update(bookmark.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteById(id)

    suspend fun createFolder(name: String): Long =
        dao.insertFolder(BookmarkFolderEntity(name = name.trim()))

    suspend fun renameFolder(folder: BookmarkFolderEntity, newName: String) =
        dao.updateFolder(folder.copy(name = newName.trim()))

    suspend fun deleteFolder(folderId: Long) = dao.deleteFolder(folderId)
}
