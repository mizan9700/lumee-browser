package com.lumee.browser.ui.shortcuts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.repository.ShortcutRepository
import com.lumee.browser.data.repository.ShortcutResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShortcutEditorState(
    val isAddOpen: Boolean = false,
    val editingShortcut: ShortcutEntity? = null,
    val deletingShortcut: ShortcutEntity? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ShortcutViewModel @Inject constructor(
    private val repository: ShortcutRepository
) : ViewModel() {

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.observeShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editorState = MutableStateFlow(ShortcutEditorState())
    val editorState: StateFlow<ShortcutEditorState> = _editorState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfNeeded()
        }
    }

    fun openAddDialog() {
        _editorState.value = ShortcutEditorState(isAddOpen = true)
    }

    fun openEditDialog(shortcut: ShortcutEntity) {
        _editorState.value = ShortcutEditorState(editingShortcut = shortcut)
    }

    fun requestDelete(shortcut: ShortcutEntity) {
        _editorState.value = ShortcutEditorState(deletingShortcut = shortcut)
    }

    fun dismissDialogs() {
        _editorState.value = ShortcutEditorState()
    }

    fun clearError() {
        _editorState.value = _editorState.value.copy(errorMessage = null)
    }

    fun saveNewShortcut(name: String, url: String) {
        viewModelScope.launch {
            when (val res = repository.addShortcut(name, url)) {
                is ShortcutResult.Success -> dismissDialogs()
                is ShortcutResult.Error -> {
                    _editorState.value = _editorState.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun saveEditedShortcut(id: Long, name: String, url: String) {
        viewModelScope.launch {
            when (val res = repository.updateShortcut(id, name, url)) {
                is ShortcutResult.Success -> dismissDialogs()
                is ShortcutResult.Error -> {
                    _editorState.value = _editorState.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun confirmDeleteShortcut() {
        val target = _editorState.value.deletingShortcut ?: return
        viewModelScope.launch {
            repository.deleteShortcut(target.id)
            dismissDialogs()
        }
    }

    fun moveShortcut(fromIndex: Int, toIndex: Int) {
        val current = shortcuts.value
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
            return
        }
        val mutable = current.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            repository.reorderShortcuts(mutable.map { it.id })
        }
    }

    fun reorderShortcuts(orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderShortcuts(orderedIds)
        }
    }
}
