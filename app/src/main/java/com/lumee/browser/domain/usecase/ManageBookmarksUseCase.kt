package com.lumee.browser.domain.usecase

import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity
import com.lumee.browser.data.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ManageBookmarksUseCase @Inject constructor(
    private val repository: BookmarkRepository
) {
    fun observeAll(): Flow<List<BookmarkEntity>> = repository.observeAllBookmarks()
    fun observeFolders(): Flow<List<BookmarkFolderEntity>> = repository.observeFolders()
    fun observeShortcuts(limit: Int = 8): Flow<List<BookmarkEntity>> = repository.observeShortcuts(limit)
    fun observeIsBookmarked(url: String): Flow<Boolean> = repository.observeIsBookmarked(url)
    fun search(query: String): Flow<List<BookmarkEntity>> = repository.searchBookmarks(query)

    suspend fun toggle(title: String, url: String): Boolean = repository.toggleBookmark(title, url)

    suspend fun save(title: String, url: String, folderId: Long?, existingId: Long? = null) {
        if (existingId != null) {
            repository.updateBookmark(
                BookmarkEntity(
                    id = existingId,
                    title = title.ifBlank { url },
                    url = url.trim(),
                    folderId = folderId
                )
            )
        } else {
            repository.addBookmark(title, url, folderId)
        }
    }

    suspend fun delete(id: Long) = repository.deleteBookmark(id)
    suspend fun createFolder(name: String): Long = repository.createFolder(name)
    suspend fun deleteFolder(folderId: Long) = repository.deleteFolder(folderId)
}
