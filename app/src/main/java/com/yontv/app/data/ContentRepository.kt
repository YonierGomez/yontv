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
    private val box = SecureBox()

    private val xtream = XtreamClient(http)

    /**
     * Listas, favoritos y progreso viven juntos en un solo bloque cifrado (AES-256-GCM, clave en el Keystore).
     * En disco no queda nada legible: ni las URL, ni los usuarios, ni las contraseñas.
     */
    private val data: JSONObject = loadData()

    private fun loadData(): JSONObject {
        prefs.getString(KEY_SECURE, null)?.let { token ->
            // Si no se puede descifrar (clave perdida o dato dañado) se empieza vacío, nunca con texto plano.
            return box.decrypt(token)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
        }
        // Migración desde versiones anteriores que guardaban todo en texto plano.
        val legacy = JSONObject()
            .put(KEY_PLAYLISTS, runCatching { JSONArray(prefs.getString(KEY_PLAYLISTS, "[]")) }.getOrDefault(JSONArray()))
            .put(KEY_FAVORITES, JSONArray(prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toList()))
            .put(KEY_PROGRESS, runCatching { JSONObject(prefs.getString(KEY_PROGRESS, "{}")) }.getOrDefault(JSONObject()))
        if (persist(legacy)) {
            prefs.edit().remove(KEY_PLAYLISTS).remove(KEY_FAVORITES).remove(KEY_PROGRESS).apply()
        }
        return legacy
    }

    /** Cifra y guarda. Si el cifrado falla no escribe nada: es preferible perder el cambio que dejarlo en claro. */
    @Synchronized
    private fun persist(json: JSONObject = data): Boolean {
        val token = box.encrypt(json.toString()) ?: return false
        prefs.edit().putString(KEY_SECURE, token).apply()
        return true
    }

    @Synchronized
    fun playlists(): List<Playlist> {
        val json = data.optJSONArray(KEY_PLAYLISTS) ?: JSONArray()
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

    /** Las credenciales se guardan cifradas y nunca salen del dispositivo salvo hacia el proveedor. */
    @Synchronized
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
        data.put(KEY_PLAYLISTS, json)
        persist()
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

    @Synchronized
    fun favorites(): Set<String> {
        val json = data.optJSONArray(KEY_FAVORITES) ?: return emptySet()
        return (0 until json.length()).map { json.getString(it) }.toSet()
    }

    @Synchronized
    fun saveFavorites(ids: Set<String>) {
        data.put(KEY_FAVORITES, JSONArray(ids.toList()))
        persist()
    }

    @Synchronized
    fun progress(): Map<String, Progress> {
        val json = data.optJSONObject(KEY_PROGRESS) ?: JSONObject()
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

    @Synchronized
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
        data.put(KEY_PROGRESS, json)
        persist()
    }

    private companion object {
        const val KEY_SECURE = "secure"
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_FAVORITES = "favorites"
        const val KEY_PROGRESS = "progress"
    }
}
