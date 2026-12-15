package com.zachvlat.lootify.data

import android.content.Context
import android.content.SharedPreferences
import com.zachvlat.lootify.network.DealService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GameRepository(context: Context) {

    private companion object {
        const val MIN_REFRESH_INTERVAL_MS = 60_000L
    }

    private val dealService = DealService()
    private val prefs: SharedPreferences = context.getSharedPreferences("lootify_prefs", Context.MODE_PRIVATE)
    private val cacheFile = File(context.filesDir, "games.json")
    private var lastFetchAt: Long = prefs.getLong("last_fetch_at", 0L)

    private val _games = MutableStateFlow<List<FreeGame>>(emptyList())
    val games: StateFlow<List<FreeGame>> = _games.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    suspend fun fetchGames() {
        val now = System.currentTimeMillis()
        if (_games.value.isNotEmpty() && now - lastFetchAt < MIN_REFRESH_INTERVAL_MS) return

        lastFetchAt = now
        prefs.edit().putLong("last_fetch_at", lastFetchAt).apply()

        _isLoading.value = true
        _error.value = null

        if (_games.value.isEmpty()) {
            _games.value = withContext(Dispatchers.IO) { loadCache() }
        }

        val result = dealService.fetchFreeGames()
        val newGames = result.getOrNull()

        if (newGames != null) {
            _games.value = newGames
            withContext(Dispatchers.IO) { saveCache(newGames) }
        } else {
            _error.value = result.exceptionOrNull()?.message ?: "Unknown error"
        }

        _isLoading.value = false
    }

    fun getKnownGameIds(): Set<String> {
        val idsString = prefs.getString("known_deal_ids", "") ?: ""
        return if (idsString.isEmpty()) {
            emptySet()
        } else {
            idsString.split(",").toSet()
        }
    }

    private fun saveKnownGameIds(ids: Set<String>) {
        prefs.edit().putString("known_deal_ids", ids.joinToString(",")).apply()
    }

    fun getNewGamesForNotification(currentGames: List<FreeGame>): List<FreeGame> {
        val knownIds = getKnownGameIds()
        return currentGames.filter { it.id !in knownIds }
    }

    fun markGamesAsKnown(games: List<FreeGame>) {
        if (games.isNotEmpty()) {
            saveKnownGameIds(games.mapTo(mutableSetOf()) { it.id })
        }
    }

    private fun saveCache(games: List<FreeGame>) {
        runCatching {
            val array = JSONArray()
            games.forEach { game ->
                array.put(JSONObject().apply {
                    put("id", game.id)
                    put("title", game.title)
                    put("gameLink", game.gameLink)
                    put("postLink", game.postLink)
                    put("author", game.author)
                    put("publishedDate", game.publishedDate)
                    put("source", game.source.name)
                })
            }
            cacheFile.writeText(array.toString())
        }
    }

    private fun loadCache(): List<FreeGame> = runCatching {
        val array = JSONArray(cacheFile.readText())
        List(array.length()) { index ->
            val json = array.getJSONObject(index)
            FreeGame(
                id = json.getString("id"),
                title = json.getString("title"),
                gameLink = json.getString("gameLink"),
                postLink = json.getString("postLink"),
                author = json.getString("author"),
                publishedDate = json.getString("publishedDate"),
                source = Store.valueOf(json.getString("source"))
            )
        }
    }.getOrDefault(emptyList())
}
