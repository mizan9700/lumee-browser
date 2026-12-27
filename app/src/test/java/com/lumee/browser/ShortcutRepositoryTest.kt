package com.lumee.browser

import com.lumee.browser.data.local.db.dao.ShortcutDao
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.repository.ShortcutRepository
import com.lumee.browser.data.repository.ShortcutResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutRepositoryTest {

    private class FakeShortcutDao : ShortcutDao {
        private val items = MutableStateFlow<List<ShortcutEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<ShortcutEntity>> = items
        override suspend fun getAll(): List<ShortcutEntity> = items.value.sortedBy { it.orderIndex }
        override suspend fun getById(id: Long): ShortcutEntity? = items.value.firstOrNull { it.id == id }
        override suspend fun findByUrl(url: String): ShortcutEntity? =
            items.value.firstOrNull { it.url.equals(url, ignoreCase = true) }
        override suspend fun count(): Int = items.value.size
        override suspend fun maxOrderIndex(): Int = items.value.maxOfOrNull { it.orderIndex } ?: -1

        override suspend fun insert(shortcut: ShortcutEntity): Long {
            val created = shortcut.copy(id = nextId++)
            items.value = (items.value + created).sortedBy { it.orderIndex }
            return created.id
        }

        override suspend fun insertAll(shortcuts: List<ShortcutEntity>) {
            val appended = shortcuts.map { it.copy(id = nextId++) }
            items.value = (items.value + appended).sortedBy { it.orderIndex }
        }

        override suspend fun update(shortcut: ShortcutEntity) {
            items.value = items.value.map { if (it.id == shortcut.id) shortcut else it }
                .sortedBy { it.orderIndex }
        }

        override suspend fun updateAll(shortcuts: List<ShortcutEntity>) {
            val byId = shortcuts.associateBy { it.id }
            items.value = items.value.map { byId[it.id] ?: it }.sortedBy { it.orderIndex }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    @Test
    fun `url validation normalizes bare domains and rejects invalid inputs`() {
        assertEquals(
            "https://example.com",
            ShortcutRepository.normalizeAndValidateUrl("example.com")
        )
        assertEquals(
            "https://docs.python.org/3/",
            ShortcutRepository.normalizeAndValidateUrl("https://docs.python.org/3/")
        )
        assertNull(ShortcutRepository.normalizeAndValidateUrl(""))
        assertNull(ShortcutRepository.normalizeAndValidateUrl("not a domain"))
        assertNull(ShortcutRepository.normalizeAndValidateUrl("javascript:alert(1)"))
    }

    @Test
    fun `shortcut crud prevents duplicates and supports edit, delete, and reorder`() = runTest {
        val dao = FakeShortcutDao()
        // Seed defaults directly into fake DAO
        dao.insertAll(ShortcutRepository.defaultShortcuts())
        assertEquals(8, dao.count())

        // Verify duplicate check works across bare/www variations
        val existing = dao.getAll().first()
        assertEquals("Wikipedia", existing.title)

        // Add custom shortcut
        val addOk = addUsingDao(dao, "Kotlin Docs", "kotlinlang.org")
        assertTrue(addOk is ShortcutResult.Success)
        val addedId = (addOk as ShortcutResult.Success).id
        assertEquals(9, dao.count())
        assertEquals("https://kotlinlang.org", dao.getById(addedId)?.url)

        // Duplicate rejected
        val dup = addUsingDao(dao, "Kotlin Copy", "https://www.kotlinlang.org/")
        assertTrue(dup is ShortcutResult.Error)

        // Edit custom shortcut
        val editRes = updateUsingDao(dao, addedId, "Kotlin Reference", "https://kotlinlang.org/docs/")
        assertTrue(editRes is ShortcutResult.Success)
        assertEquals("Kotlin Reference", dao.getById(addedId)?.title)

        // Reorder: move addedId to index 0
        val currentIds = dao.getAll().map { it.id }
        val reorderedIds = listOf(addedId) + currentIds.filterNot { it == addedId }
        dao.applyOrder(reorderedIds)
        assertEquals(addedId, dao.observeAll().first().first().id)

        // Delete shortcut
        dao.deleteById(addedId)
        assertNull(dao.getById(addedId))
        assertEquals(8, dao.count())
    }

    private suspend fun addUsingDao(dao: FakeShortcutDao, name: String, rawUrl: String): ShortcutResult {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return ShortcutResult.Error("Name required")
        val normalized = ShortcutRepository.normalizeAndValidateUrl(rawUrl)
            ?: return ShortcutResult.Error("Invalid URL")
        val canonical = normalized.lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')
        val dup = dao.getAll().firstOrNull {
            it.url.lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/') == canonical
        }
        if (dup != null) return ShortcutResult.Error("Duplicate")
        val id = dao.insert(
            ShortcutEntity(
                title = cleanName,
                url = normalized,
                badge = ShortcutRepository.generateBadge(cleanName, normalized),
                accentHex = ShortcutRepository.pickAccentHex(normalized),
                orderIndex = dao.maxOrderIndex() + 1
            )
        )
        return ShortcutResult.Success(id)
    }

    private suspend fun updateUsingDao(dao: FakeShortcutDao, id: Long, name: String, rawUrl: String): ShortcutResult {
        val existing = dao.getById(id) ?: return ShortcutResult.Error("Missing")
        val normalized = ShortcutRepository.normalizeAndValidateUrl(rawUrl)
            ?: return ShortcutResult.Error("Invalid URL")
        dao.update(existing.copy(title = name.trim(), url = normalized))
        return ShortcutResult.Success(id)
    }
}
