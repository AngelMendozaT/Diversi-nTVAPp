package com.diversi.ntvapp.repository

import android.content.Context
import android.content.SharedPreferences
import com.diversi.ntvapp.model.Channel
import com.diversi.ntvapp.model.Playlist
import com.diversi.ntvapp.parser.M3UParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class PlaylistRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ntvapp_prefs", Context.MODE_PRIVATE)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val favoritesPrefs: SharedPreferences =
        context.getSharedPreferences("ntvapp_favorites", Context.MODE_PRIVATE)

    // --- Playlists ---

    fun getPlaylists(): List<Playlist> {
        val json = prefs.getString(KEY_PLAYLISTS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                Playlist(
                    id = obj.getLong("id"),
                    name = obj.getString("name"),
                    url = obj.getString("url"),
                    isActive = obj.optBoolean("isActive", true),
                    lastUpdated = obj.optLong("lastUpdated", 0L)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("url", p.url)
                put("isActive", p.isActive)
                put("lastUpdated", p.lastUpdated)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun addPlaylist(playlist: Playlist): Playlist {
        val list = getPlaylists().toMutableList()
        val id = System.currentTimeMillis()
        val newPlaylist = playlist.copy(id = id)
        list.add(newPlaylist)
        savePlaylists(list)
        return newPlaylist
    }

    fun removePlaylist(id: Long) {
        val list = getPlaylists().filter { it.id != id }
        savePlaylists(list)
    }

    fun updatePlaylist(playlist: Playlist) {
        val list = getPlaylists().map { if (it.id == playlist.id) playlist else it }
        savePlaylists(list)
    }

    // --- Channels ---

    suspend fun fetchChannels(playlist: Playlist): Result<List<Channel>> =
        withContext(Dispatchers.IO) {
            try {
                val content = when {
                    playlist.url.startsWith("http://") || playlist.url.startsWith("https://") -> {
                        downloadPlaylist(playlist.url)
                    }
                    else -> return@withContext Result.failure(Exception("URL inválida"))
                }
                val channels = M3UParser.parse(content)
                // Mark favorites
                val favorites = getFavoriteIds()
                val markedChannels = channels.map { ch ->
                    ch.copy(isFavorite = favorites.contains(ch.tvgId.ifEmpty { ch.name }))
                }
                Result.success(markedChannels)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun downloadPlaylist(url: String): String {
        val request = Request.Builder().url(url).build()
        val response = httpClient.newCall(request).execute()
        if (!response.isSuccessful) throw Exception("Error HTTP: ${response.code}")
        return response.body?.string() ?: throw Exception("Respuesta vacía")
    }

    // --- Favorites ---

    fun getFavoriteIds(): Set<String> =
        favoritesPrefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    fun toggleFavorite(channel: Channel): Boolean {
        val key = channel.tvgId.ifEmpty { channel.name }
        val favorites = getFavoriteIds().toMutableSet()
        val isFav = favorites.contains(key)
        if (isFav) favorites.remove(key) else favorites.add(key)
        favoritesPrefs.edit().putStringSet(KEY_FAVORITES, favorites).apply()
        return !isFav
    }

    companion object {
        private const val KEY_PLAYLISTS = "playlists"
        private const val KEY_FAVORITES = "favorites"
    }
}
