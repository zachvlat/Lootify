package com.zachvlat.lootify.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zachvlat.lootify.data.FreeGame
import com.zachvlat.lootify.data.GameRepository
import com.zachvlat.lootify.data.Store
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)

    private val _selectedFilters = MutableStateFlow<Set<Store>>(emptySet())
    val selectedFilters: StateFlow<Set<Store>> = _selectedFilters.asStateFlow()

    val games: StateFlow<List<FreeGame>> = repository.games
    val isLoading: StateFlow<Boolean> = repository.isLoading
    val error: StateFlow<String?> = repository.error

    fun toggleFilter(source: Store) {
        val current = _selectedFilters.value.toMutableSet()
        if (source in current) {
            current.remove(source)
        } else {
            current.add(source)
        }
        _selectedFilters.value = current
    }

    fun clearFilters() {
        _selectedFilters.value = emptySet()
    }

    init {
        refreshGames()
    }

    fun refreshGames() {
        if (repository.isLoading.value) return
        viewModelScope.launch {
            repository.fetchGames()
            repository.markGamesAsKnown(repository.games.value)
        }
    }
}
