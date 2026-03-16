package com.diversi.ntvapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.diversi.ntvapp.model.Channel
import com.diversi.ntvapp.model.Group
import com.diversi.ntvapp.model.Playlist
import com.diversi.ntvapp.repository.PlaylistRepository
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val repository = PlaylistRepository(application)

    private val _groups = MutableLiveData<List<Group>>()
    val groups: LiveData<List<Group>> = _groups

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _allChannels = MutableLiveData<List<Channel>>()
    val allChannels: LiveData<List<Channel>> = _allChannels

    private var searchQuery = ""
    private var selectedGroupFilter = ""

    fun loadPlaylists() {
        val playlists = repository.getPlaylists().filter { it.isActive }
        if (playlists.isEmpty()) {
            _groups.value = emptyList()
            _allChannels.value = emptyList()
            return
        }
        _loading.value = true
        viewModelScope.launch {
            val allChannels = mutableListOf<Channel>()
            playlists.forEach { playlist ->
                val result = repository.fetchChannels(playlist)
                result.onSuccess { channels ->
                    allChannels.addAll(channels)
                }.onFailure { e ->
                    _error.value = "Error cargando '${playlist.name}': ${e.message}"
                }
            }
            _allChannels.value = allChannels
            updateGroups(allChannels)
            _loading.value = false
        }
    }

    private fun updateGroups(channels: List<Channel>) {
        val filtered = channels.filter { ch ->
            (searchQuery.isEmpty() || ch.name.contains(searchQuery, ignoreCase = true)) &&
                    (selectedGroupFilter.isEmpty() || ch.group == selectedGroupFilter)
        }
        val groupMap = filtered.groupBy { it.group }
        val groups = groupMap.entries
            .sortedWith(compareBy({ it.key.lowercase() }))
            .map { (groupName, channelList) ->
                Group(
                    name = groupName,
                    channels = channelList.sortedBy { it.name.lowercase() }
                )
            }
        _groups.value = groups
    }

    fun search(query: String) {
        searchQuery = query
        _allChannels.value?.let { updateGroups(it) }
    }

    fun filterByGroup(group: String) {
        selectedGroupFilter = group
        _allChannels.value?.let { updateGroups(it) }
    }

    fun getGroupNames(): List<String> {
        return _allChannels.value
            ?.map { it.group }
            ?.distinct()
            ?.sorted()
            ?: emptyList()
    }

    fun toggleFavorite(channel: Channel) {
        repository.toggleFavorite(channel)
        loadPlaylists()
    }

    fun clearError() {
        _error.value = null
    }
}
