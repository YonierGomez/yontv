package com.yontv.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class ContentRepository(context: Context, private val http: OkHttpClient) {

    private val prefs = context.getSharedPreferences("yontv", Context.MODE_PRIVATE)

    private val xtream = XtreamClient(http)

    fun playlists(): List<Playlist> {
        val json = JSONArray(prefs.getString(KEY_PLAYLISTS, "[]"))
        return (0 until json.length()).map {
            val o = json.getJSONObject(it)
            Playlist(
                name = o.getString("name"),
                url = o.getString("url"),
                type = runCatching { PlaylistType.valueOf(o.optString("type")) }.getOrDefault(PlaylistType.M3U),
                username = o.optString("username"),
                password = o.optString("password"),
            )
        }
    }

    /** Las credenciales quedan en el almacenamiento privado de la app; nunca salen del dispositivo salvo hacia el proveedor. */
    fun savePlaylists(list: List<Playlist>) {
        val json = JSONArray()
        list.forEach {
            json.put(
                JSONObject()
                    .put("name", it.name)
                    .put("url", it.url)
                    .put("type", it.type.name)
                    .put("username", it.username)
                    .put("password", it.password),
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, json.toString()).apply()
    }

    suspend fun fetchPlaylist(playlist: Playlist): XtreamClient.LoadResult {
        if (playlist.type == PlaylistType.XTREAM) return xtream.load(playlist)
        return withContext(Dispatchers.IO) {
            val request = Request.Builder().url(playlist.url).apply {
                if (playlist.username.isNotEmpty()) header("Authorization", Credentials.basic(playlist.username, playlist.password))
            }.build()
            http.newCall(request).execute().use { response ->
                if (response.code == 401 || response.code == 403) throw IOException("Usuario o contraseña incorrectos")
                if (!response.isSuccessful) throw IOException("El servidor respondió ${response.code}")
                val body = response.body?.string().orEmpty()
                if (!body.contains("#EXTINF", ignoreCase = true)) throw IOException("No parece una lista M3U válida")
                XtreamClient.LoadResult(M3uParser.parse(body, playlist), null)
            }
        }
    }

    suspend fun seriesEpisodes(playlist: Playlist, seriesId: String): List<Episode> = xtream.seriesEpisodes(playlist, seriesId)

    fun favorites(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toSet()

    fun saveFavorites(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids).apply()
    }

    fun progress(): Map<String, Progress> {
        val json = JSONObject(prefs.getString(KEY_PROGRESS, "{}"))
        return json.keys().asSequence().filterNotNull().associateWith { key ->
            val o = json.getJSONObject(key)
            Progress(
                key = key,
                contentId = o.getString("contentId"),
                episodeId = o.optString("episodeId").ifEmpty { null },
                positionMs = o.getLong("pos"),
                durationMs = o.getLong("dur"),
                updatedAt = o.getLong("ts"),
            )
        }
    }

    fun saveProgress(all: Map<String, Progress>) {
        val json = JSONObject()
        all.values.sortedByDescending { it.updatedAt }.take(50).forEach { p ->
            json.put(
                p.key,
                JSONObject()
                    .put("contentId", p.contentId)
                    .put("episodeId", p.episodeId ?: "")
                    .put("pos", p.positionMs)
                    .put("dur", p.durationMs)
                    .put("ts", p.updatedAt),
            )
        }
        prefs.edit().putString(KEY_PROGRESS, json.toString()).apply()
    }

    private companion object {
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_FAVORITES = "favorites"
        const val KEY_PROGRESS = "progress"
    }
}
