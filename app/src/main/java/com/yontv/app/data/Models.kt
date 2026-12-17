package com.yontv.app.data

enum class ContentKind(val label: String) {
    MOVIE("Película"),
    SERIES("Serie"),
    LIVE("En vivo"),
}

data class Episode(
    val id: String,
    val number: Int,
    val title: String,
    val description: String,
    val durationMin: Int?,
    val streamUrl: String,
    val thumbUrl: String? = null,
    val season: Int = 1,
)

data class Content(
    val id: String,
    val title: String,
    val kind: ContentKind,
    val description: String = "",
    val year: Int? = null,
    val genres: List<String> = emptyList(),
    val durationMin: Int? = null,
    val rating: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val streamUrl: String? = null,
    val episodes: List<Episode> = emptyList(),
    val category: String = genres.firstOrNull() ?: kind.label,
    val accent: Long = 0xFF0A84FF,
    val source: String = "Catálogo de demostración",
    val headers: Map<String, String> = emptyMap(),
    val featured: Boolean = false,
    /** Series de un servidor Xtream: los episodios se piden al abrir la ficha. */
    val seriesRef: String? = null,
    val playlistId: String? = null,
) {
    val metaLine: String
        get() = buildList {
            add(kind.label)
            year?.let { add(it.toString()) }
            genres.firstOrNull()?.let { add(it) }
            when {
                kind == ContentKind.SERIES && episodes.isNotEmpty() -> add("${episodes.size} episodios")
                durationMin != null -> add(formatDuration(durationMin))
            }
        }.joinToString("  ·  ")
}

enum class PlaylistType { M3U, XTREAM }

/**
 * Lista agregada por el usuario. Se guarda solo en el dispositivo.
 * En M3U, usuario y contraseña (opcionales) se envían como autenticación HTTP básica;
 * en XTREAM, [url] es la dirección del servidor.
 */
data class Playlist(
    val name: String,
    val url: String,
    val type: PlaylistType = PlaylistType.M3U,
    val username: String = "",
    val password: String = "",
) {
    val id: String get() = if (type == PlaylistType.XTREAM) "$url|$username" else url

    val displayUrl: String
        get() = if (username.isNotEmpty()) "$username @ ${url.substringAfter("://")}" else url
}

data class Progress(
    val key: String,
    val contentId: String,
    val episodeId: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val fraction: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

fun formatRemaining(progress: Progress): String {
    val remainingMin = ((progress.durationMs - progress.positionMs) / 60_000).coerceAtLeast(1)
    return "Quedan ${formatDuration(remainingMin.toInt())}"
}
