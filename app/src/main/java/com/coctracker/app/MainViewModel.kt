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

    val session: StateFlow<Session> =
        store.session.stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    val savedTags: StateFlow<List<SavedTag>> =
        store.tags.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- লগইন ----
    private val _login = MutableStateFlow<UiState<Player>>(UiState.Idle)
    val login = _login.asStateFlow()

    fun findAccount(tag: String) {
        viewModelScope.launch {
            _login.value = UiState.Loading
            _login.value = try {
                UiState.Success(Net.api.player(apiTag(tag)))
            } catch (e: Exception) {
                UiState.Error(friendlyError(e))
            }
        }
    }

    fun confirmLogin(p: Player) {
        viewModelScope.launch {
            store.addAccount(SavedTag(p.tag.removePrefix("#"), p.name, p.townHallLevel))
            _login.value = UiState.Idle
        }
    }

    fun resetLogin() { _login.value = UiState.Idle }

    fun switchAccount(tag: String) { viewModelScope.launch { store.setActive(tag) } }

    fun logout(tag: String) { viewModelScope.launch { store.removeAccount(tag) } }

    // ---- আমার প্রোফাইল (হোমের সারাংশ) ----
    private val _me = MutableStateFlow<UiState<PlayerUi>>(UiState.Idle)
    val me = _me.asStateFlow()

    fun loadMe(tag: String) {
        viewModelScope.launch {
            _me.value = UiState.Loading
            _me.value = try {
                val p = Net.api.player(apiTag(tag))
                store.updateAccount(SavedTag(tag, p.name, p.townHallLevel))
                UiState.Success(buildProgress(p, data))
            } catch (e: Exception) {
                UiState.Error(friendlyError(e))
            }
        }
    }

    // ---- যেকোনো প্লেয়ার / ক্ল্যান ----
    private val _player = MutableStateFlow<UiState<PlayerUi>>(UiState.Idle)
    val player = _player.asStateFlow()

    private val _clan = MutableStateFlow<UiState<Clan>>(UiState.Idle)
    val clan = _clan.asStateFlow()

    fun loadPlayer(tag: String) {
        viewModelScope.launch {
            _player.value = UiState.Loading
            _player.value = try {
                val p = Net.api.player(apiTag(tag))
                if (savedTags.value.any { it.tag == tag }) {
                    store.save(SavedTag(tag, p.name, p.townHallLevel)) // নাম ও TH হালনাগাদ
                }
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

    fun toggleSave(tag: String, name: String, th: Int) {
        viewModelScope.launch {
            if (savedTags.value.any { it.tag == tag }) store.remove(tag)
            else store.save(SavedTag(tag, name, th))
        }
    }

    fun remove(tag: String) {
        viewModelScope.launch { store.remove(tag) }
    }
}
