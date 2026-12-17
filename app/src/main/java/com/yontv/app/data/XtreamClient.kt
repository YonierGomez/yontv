package com.yontv.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Cliente de la API "Xtream Codes" (player_api.php) que usan muchos proveedores IPTV. */
class XtreamClient(private val http: OkHttpClient) {

    data class LoadResult(val items: List<Content>, val info: String?)

    private val palette = listOf(
        0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF453A, 0xFFBF5AF2, 0xFF64D2FF, 0xFF5E5CE6, 0xFFFF375F,
    )

    suspend fun load(playlist: Playlist): LoadResult = withContext(Dispatchers.IO) {
        val server = serverBase(playlist.url)
        val account = getJson(apiUrl(server, playlist, null)) as? JSONObject
            ?: throw IOException("El servidor no respondió como un servidor Xtream")
        val user = account.optJSONObject("user_info") ?: throw IOException("Respuesta del servidor no válida")
        if (user.optInt("auth", 0) != 1) throw IOException("Usuario o contraseña incorrectos")
        val status = user.optString("status", "Active")
        if (!status.equals("Active", ignoreCase = true)) throw IOException("La cuenta está «$status»")

        val formats = user.optJSONArray("allowed_output_formats")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
        val liveExt = if (formats.isEmpty() || "m3u8" in formats) "m3u8" else "ts"
        val creds = "${playlist.username}/${playlist.password}"
        val items = mutableListOf<Content>()

        // Cada sección por separado: algunos proveedores no ofrecen películas o series.
        runCatching {
            val cats = categories(server, playlist, "get_live_categories")
            forEachObject(getJson(apiUrl(server, playlist, "get_live_streams"))) { o ->
                val id = o.optString("stream_id").ifEmpty { return@forEachObject }
                val name = o.optString("name").trim().ifEmpty { "Canal $id" }
                val category = cats[o.optString("category_id")] ?: playlist.name
                items += Content(
                    id = "xt:${playlist.id.hashCode().toUInt().toString(16)}:live:$id",
                    title = name,
                    kind = ContentKind.LIVE,
                    description = "Canal de «${playlist.name}».",
                    genres = listOf(category),
                    category = category,
                    logoUrl = o.optString("stream_icon").takeIf { it.startsWith("http") },
                    streamUrl = "$server/live/$creds/$id.$liveExt",
                    accent = accentFor(name),
                    source = playlist.name,
                    playlistId = playlist.id,
                )
            }
        }

        runCatching {
            val cats = categories(server, playlist, "get_vod_categories")
            forEachObject(getJson(apiUrl(server, playlist, "get_vod_streams"))) { o ->
                val id = o.optString("stream_id").ifEmpty { return@forEachObject }
                val name = o.optString("name").trim().ifEmpty { "Película $id" }
                val category = cats[o.optString("category_id")] ?: "Películas"
                val ext = o.optString("container_extension").ifEmpty { "mp4" }
                items += Content(
                    id = "xt:${playlist.id.hashCode().toUInt().toString(16)}:vod:$id",
                    title = name,
                    kind = ContentKind.MOVIE,
                    description = o.optString("plot").ifEmpty { "Película de «${playlist.name}»." },
                    year = o.optString("year").toIntOrNull() ?: yearFrom(o.optString("releaseDate")),
                    genres = listOf(category),
                    category = category,
                    rating = o.optString("rating").takeIf { it.isNotBlank() && it != "0" }?.let { "★ $it" },
                    posterUrl = o.optString("stream_icon").takeIf { it.startsWith("http") },
                    streamUrl = "$server/movie/$creds/$id.$ext",
                    accent = accentFor(name),
                    source = playlist.name,
                    playlistId = playlist.id,
                )
            }
        }

        runCatching {
            val cats = categories(server, playlist, "get_series_categories")
            forEachObject(getJson(apiUrl(server, playlist, "get_series"))) { o ->
                val id = o.optString("series_id").ifEmpty { return@forEachObject }
                val name = o.optString("name").trim().ifEmpty { "Serie $id" }
                val category = cats[o.optString("category_id")] ?: "Series"
                val backdrop = o.optJSONArray("backdrop_path")?.optString(0)?.takeIf { it.startsWith("http") }
                items += Content(
                    id = "xt:${playlist.id.hashCode().toUInt().toString(16)}:series:$id",
                    title = name,
                    kind = ContentKind.SERIES,
                    description = o.optString("plot").ifEmpty { "Serie de «${playlist.name}»." },
                    year = yearFrom(o.optString("releaseDate")),
                    genres = listOfNotNull(category, o.optString("genre").takeIf { it.isNotBlank() }),
                    category = category,
                    rating = o.optString("rating").takeIf { it.isNotBlank() && it != "0" }?.let { "★ $it" },
                    posterUrl = o.optString("cover").takeIf { it.startsWith("http") },
                    backdropUrl = backdrop,
                    accent = accentFor(name),
                    source = playlist.name,
                    seriesRef = id,
                    playlistId = playlist.id,
                )
            }
        }

        if (items.isEmpty()) throw IOException("La cuenta es válida pero no tiene contenido disponible")
        LoadResult(items, accountInfo(user))
    }

    suspend fun seriesEpisodes(playlist: Playlist, seriesId: String): List<Episode> = withContext(Dispatchers.IO) {
        val server = serverBase(playlist.url)
        val url = apiUrl(server, playlist, "get_series_info").newBuilder().addQueryParameter("series_id", seriesId).build()
        val root = getJson(url) as? JSONObject ?: return@withContext emptyList()
        val creds = "${playlist.username}/${playlist.password}"
        val result = mutableListOf<Episode>()
        // "episodes" llega como objeto { "1": [...], "2": [...] } o, en algunos servidores, como arreglo.
        when (val seasons = root.opt("episodes")) {
            is JSONObject -> seasons.keys().forEach { key -> parseEpisodes(seasons.optJSONArray(key), key.toIntOrNull() ?: 1, server, creds, result) }
            is JSONArray -> for (i in 0 until seasons.length()) parseEpisodes(seasons.optJSONArray(i), i + 1, server, creds, result)
        }
        result.sortedWith(compareBy({ it.season }, { it.number }))
    }

    private fun parseEpisodes(list: JSONArray?, season: Int, server: String, creds: String, out: MutableList<Episode>) {
        if (list == null) return
        for (i in 0 until list.length()) {
            val e = list.optJSONObject(i) ?: continue
            val id = e.optString("id").ifEmpty { continue }
            val info = e.optJSONObject("info")
            val number = e.optString("episode_num").toIntOrNull() ?: (i + 1)
            out += Episode(
                id = "xtep:$id",
                number = number,
                title = e.optString("title").ifEmpty { "Episodio $number" },
                description = info?.optString("plot").orEmpty(),
                durationMin = info?.optInt("duration_secs", 0)?.takeIf { it > 0 }?.let { (it + 59) / 60 },
                streamUrl = "$server/series/$creds/$id.${e.optString("container_extension").ifEmpty { "mp4" }}",
                thumbUrl = info?.optString("movie_image")?.takeIf { it.startsWith("http") },
                season = e.optInt("season", season),
            )
        }
    }

    private fun categories(server: String, playlist: Playlist, action: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        runCatching {
            forEachObject(getJson(apiUrl(server, playlist, action))) { o ->
                map[o.optString("category_id")] = o.optString("category_name").trim()
            }
        }
        return map
    }

    private fun apiUrl(server: String, playlist: Playlist, action: String?): HttpUrl {
        val builder = ("$server/player_api.php").toHttpUrlOrNull()?.newBuilder()
            ?: throw IOException("La dirección del servidor no es válida")
        builder.addQueryParameter("username", playlist.username).addQueryParameter("password", playlist.password)
        if (action != null) builder.addQueryParameter("action", action)
        return builder.build()
    }

    private fun getJson(url: HttpUrl): Any {
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (response.code == 401 || response.code == 403) throw IOException("Usuario o contraseña incorrectos")
            if (!response.isSuccessful) throw IOException("El servidor respondió ${response.code}")
            val body = response.body?.string().orEmpty()
            return JSONTokener(body).nextValue() ?: throw IOException("Respuesta vacía del servidor")
        }
    }

    private inline fun forEachObject(json: Any, block: (JSONObject) -> Unit) {
        val array = json as? JSONArray ?: return
        for (i in 0 until array.length()) array.optJSONObject(i)?.let(block)
    }

    private fun accentFor(name: String) = palette[(name.hashCode() and 0x7fffffff) % palette.size]

    private fun yearFrom(date: String) = date.take(4).toIntOrNull()?.takeIf { it in 1900..2100 }

    private fun accountInfo(user: JSONObject): String {
        val exp = user.optString("exp_date").toLongOrNull()
        val connections = user.optString("max_connections").takeIf { it.isNotBlank() && it != "null" }
        return buildList {
            add("Cuenta activa")
            if (exp != null && exp > 0) add("vence ${SimpleDateFormat("d MMM yyyy", Locale("es")).format(Date(exp * 1000))}")
            connections?.let { add("$it conexiones") }
        }.joinToString(" · ")
    }

    companion object {
        /** Acepta "servidor:8080", "http://servidor:8080/" o la URL completa de player_api.php. */
        fun serverBase(input: String): String {
            var s = input.trim().substringBefore("/player_api.php").substringBefore("/get.php").trimEnd('/')
            if (!s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
            return s
        }
    }
}
