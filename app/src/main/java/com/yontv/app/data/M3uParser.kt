package com.yontv.app.data

object M3uParser {

    private val attrRegex = Regex("""([\w-]+)="([^"]*)"""")
    private val vodExtensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".m4v", ".webm")
    private val vodGroupHints = listOf("movie", "pelicul", "película", "vod", "cine", "film")
    private val palette = listOf(
        0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF453A, 0xFFBF5AF2, 0xFF64D2FF, 0xFF5E5CE6, 0xFFFF375F,
    )

    fun parse(text: String, playlist: Playlist): List<Content> {
        val auth = if (playlist.username.isNotEmpty()) {
            mapOf("Authorization" to okhttp3.Credentials.basic(playlist.username, playlist.password))
        } else emptyMap()
        val result = mutableListOf<Content>()
        var attrs: Map<String, String> = emptyMap()
        var name: String? = null
        var group: String? = null
        val headers = mutableMapOf<String, String>()

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") -> Unit
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val header = line.substringBefore(',', line)
                    attrs = attrRegex.findAll(header).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    name = line.substringAfter(',', "").trim().ifEmpty { attrs["tvg-name"] }
                    group = attrs["group-title"]
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> group = line.substringAfter(':').trim()
                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val option = line.substringAfter(':')
                    val key = option.substringBefore('=').trim().lowercase()
                    val value = option.substringAfter('=', "").trim()
                    when (key) {
                        "http-user-agent" -> headers["User-Agent"] = value
                        "http-referrer", "http-referer" -> headers["Referer"] = value
                        "http-origin" -> headers["Origin"] = value
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val url = line.substringBefore('|')
                    line.substringAfter('|', "").split('&').filter { '=' in it }.forEach {
                        headers[it.substringBefore('=')] = it.substringAfter('=')
                    }
                    result += buildContent(url, name, group, attrs, auth + headers, playlist, result.size)
                    attrs = emptyMap(); name = null; group = null; headers.clear()
                }
            }
        }
        return result
    }

    private fun buildContent(
        url: String,
        name: String?,
        group: String?,
        attrs: Map<String, String>,
        headers: Map<String, String>,
        playlist: Playlist,
        index: Int,
    ): Content {
        val title = name?.takeIf { it.isNotBlank() } ?: "Canal ${index + 1}"
        val category = group?.takeIf { it.isNotBlank() } ?: playlist.name
        val path = url.substringBefore('?').lowercase()
        val isVod = vodExtensions.any { path.endsWith(it) } ||
            vodGroupHints.any { category.lowercase().contains(it) }
        val logo = attrs["tvg-logo"]?.takeIf { it.startsWith("http") }
        return Content(
            id = "m3u:" + url.hashCode().toUInt().toString(16) + ":" + title.hashCode().toUInt().toString(16),
            title = title,
            kind = if (isVod) ContentKind.MOVIE else ContentKind.LIVE,
            description = if (isVod) "De la lista «${playlist.name}»." else "Canal de la lista «${playlist.name}».",
            genres = listOf(category),
            category = category,
            posterUrl = if (isVod) logo else null,
            logoUrl = logo,
            streamUrl = url,
            accent = palette[(title.hashCode() and 0x7fffffff) % palette.size],
            source = playlist.name,
            headers = headers,
        )
    }
}
