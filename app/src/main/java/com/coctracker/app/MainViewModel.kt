package com.coctracker.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val data = GameData.load(app)
    private val store = TagStore(app)

    val savedTags: StateFlow<List<SavedTag>> =
        store.tags.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _player = MutableStateFlow<UiState<PlayerUi>>(UiState.Idle)
    val player = _player.asStateFlow()

    private val _clan = MutableStateFlow<UiState<Clan>>(UiState.Idle)
    val clan = _clan.asStateFlow()

    fun loadPlayer(tag: String) {
        viewModelScope.launch {
            _player.value = UiState.Loading
            _player.value = try {
                val p = Net.api.player(apiTag(tag))
                UiState.Success(buildProgress(p, data))
            } catch (e: Exception) {
                UiState.Error(friendlyError(e))
            }
        }
    }

    fun loadClan(tag: String) {
        viewModelScope.launch {
            _clan.value = UiState.Loading
            _clan.value = try {
                UiState.Success(Net.api.clan(apiTag(tag)))
            } catch (e: Exception) {
                UiState.Error(friendlyError(e))
            }
        }
    }

    fun toggleSave(tag: String, name: String) {
        viewModelScope.launch {
            if (savedTags.value.any { it.tag == tag }) store.remove(tag)
            else store.save(SavedTag(tag, name))
        }
    }

    fun remove(tag: String) {
        viewModelScope.launch { store.remove(tag) }
    }
}
