package com.yontv.app.ui

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yontv.app.YonTVApplication
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.data.ContentRepository
import com.yontv.app.data.DemoCatalog
import com.yontv.app.data.Episode
import com.yontv.app.data.Playlist
import com.yontv.app.data.PlaylistType
import com.yontv.app.data.Progress
import com.yontv.app.data.XtreamClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Tab(val title: String) {
    SEARCH("Buscar"),
    HOME("Inicio"),
    MOVIES("Películas"),
    SERIES("Series"),
    LIVE("En vivo"),
    SETTINGS("Ajustes"),
}

sealed interface Screen {
    data class Detail(val contentId: String) : Screen
    data class Player(val contentId: String, val episodeId: String? = null) : Screen
}

data class PlaylistStatus(
    val loading: Boolean = false,
    val count: Int = 0,
    val error: String? = null,
    val info: String? = null,
)

data class AppState(
    val demo: List<Content> = DemoCatalog.items,
    val playlists: List<Playlist> = emptyList(),
    val playlistContent: Map<String, List<Content>> = emptyMap(),
    val playlistStatus: Map<String, PlaylistStatus> = emptyMap(),
    val favorites: Set<String> = emptySet(),
    val progress: Map<String, Progress> = emptyMap(),
    val seriesEpisodes: Map<String, List<Episode>> = emptyMap(),
    val episodesLoading: Set<String> = emptySet(),
    val episodesError: Map<String, String> = emptyMap(),
) {
    val all: List<Content> by lazy {
        demo + playlists.flatMap { p ->
            playlistContent[p.id].orEmpty().map { c -> seriesEpisodes[c.id]?.let { c.copy(episodes = it) } ?: c }
        }
    }
    private val byId: Map<String, Content> by lazy { all.associateBy { it.id } }

    fun find(id: String): Content? = byId[id]

    fun ofKind(kind: ContentKind) = all.filter { it.kind == kind }

    val continueWatching: List<Pair<Content, Progress>> by lazy {
        progress.values.sortedByDescending { it.updatedAt }
            .mapNotNull { p -> find(p.contentId)?.let { it to p } }
            .distinctBy { it.first.id }
    }

    val myList: List<Content> by lazy { favorites.mapNotNull { find(it) } }

    /** Para series devuelve el episodio a reanudar (o el primero). */
    fun resumeTarget(content: Content): Pair<Episode?, Progress?> {
        if (content.kind != ContentKind.SERIES) return null to progress[content.id]
        val last = progress.values.filter { it.contentId == content.id }.maxByOrNull { it.updatedAt }
        val episode = content.episodes.firstOrNull { it.id == last?.episodeId } ?: content.episodes.firstOrNull()
        return episode to last?.takeIf { it.episodeId == episode?.id }
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ContentRepository(app, (app as YonTVApplication).httpClient)

    private val _state = MutableStateFlow(
        AppState(
            playlists = repo.playlists(),
            favorites = repo.favorites(),
            progress = repo.progress(),
        ),
    )
    val state: StateFlow<AppState> = _state.asStateFlow()

    val tab = mutableStateOf(Tab.HOME)
    val backStack = mutableStateListOf<Screen>()

    init {
        _state.value.playlists.forEach { refreshPlaylist(it) }
    }

    fun open(screen: Screen) {
        backStack.add(screen)
    }

    fun replaceTop(screen: Screen) {
        if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex)
        backStack.add(screen)
    }

    /** Devuelve false si no hay nada a dónde volver (la app debe cerrarse). */
    fun back(): Boolean {
        if (backStack.isNotEmpty()) {
            backStack.removeAt(backStack.lastIndex)
            return true
        }
        if (tab.value != Tab.HOME) {
            tab.value = Tab.HOME
            return true
        }
        return false
    }

    fun play(content: Content, episode: Episode? = null) {
        val target = if (content.kind == ContentKind.SERIES && episode == null) {
            _state.value.resumeTarget(content).first
        } else episode
        open(Screen.Player(content.id, target?.id))
    }

    fun toggleFavorite(id: String) {
        _state.update { s ->
            val favs = if (id in s.favorites) s.favorites - id else s.favorites + id
            repo.saveFavorites(favs)
            s.copy(favorites = favs)
        }
    }

    fun saveProgress(contentId: String, episodeId: String?, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0) return
        val key = episodeId ?: contentId
        _state.update { s ->
            val finished = positionMs > durationMs * 0.95
            val updated = if (positionMs < 5_000 || finished) {
                s.progress - key
            } else {
                s.progress + (key to Progress(key, contentId, episodeId, positionMs, durationMs, System.currentTimeMillis()))
            }
            repo.saveProgress(updated)
            s.copy(progress = updated)
        }
    }

    fun addPlaylist(
        name: String,
        url: String,
        type: PlaylistType = PlaylistType.M3U,
        username: String = "",
        password: String = "",
    ): String? {
        val user = username.trim()
        val cleanUrl = when (type) {
            PlaylistType.XTREAM -> XtreamClient.serverBase(url)
            PlaylistType.M3U -> url.trim()
        }
        if (type == PlaylistType.XTREAM && (url.isBlank() || user.isEmpty() || password.isEmpty())) {
            return "Escribe el servidor, el usuario y la contraseña"
        }
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return "La URL debe empezar por http:// o https://"
        }
        val defaultName = if (type == PlaylistType.XTREAM) cleanUrl.substringAfter("://").substringBefore(':').substringBefore('/') else "Mi lista ${_state.value.playlists.size + 1}"
        val playlist = Playlist(name.trim().ifEmpty { defaultName }, cleanUrl, type, user, password)
        if (_state.value.playlists.any { it.id == playlist.id }) return "Esa lista ya está agregada"
        _state.update { s ->
            val list = s.playlists + playlist
            repo.savePlaylists(list)
            s.copy(playlists = list)
        }
        refreshPlaylist(playlist)
        return null
    }

    fun removePlaylist(playlist: Playlist) {
        _state.update { s ->
            val list = s.playlists - playlist
            repo.savePlaylists(list)
            s.copy(
                playlists = list,
                playlistContent = s.playlistContent - playlist.id,
                playlistStatus = s.playlistStatus - playlist.id,
            )
        }
    }

    fun refreshPlaylist(playlist: Playlist) {
        _state.update { it.copy(playlistStatus = it.playlistStatus + (playlist.id to PlaylistStatus(loading = true))) }
        viewModelScope.launch {
            val result = runCatching { repo.fetchPlaylist(playlist) }
            _state.update { s ->
                result.fold(
                    onSuccess = { loaded ->
                        s.copy(
                            playlistContent = s.playlistContent + (playlist.id to loaded.items),
                            playlistStatus = s.playlistStatus +
                                (playlist.id to PlaylistStatus(count = loaded.items.size, info = loaded.info)),
                        )
                    },
                    onFailure = { e ->
                        s.copy(
                            playlistStatus = s.playlistStatus +
                                (playlist.id to PlaylistStatus(error = friendlyError(e))),
                        )
                    },
                )
            }
        }
    }

    /** Pide los episodios de una serie Xtream (solo la primera vez que se abre). */
    fun loadEpisodes(content: Content) {
        val seriesId = content.seriesRef ?: return
        val playlist = _state.value.playlists.firstOrNull { it.id == content.playlistId } ?: return
        if (content.id in _state.value.episodesLoading || content.id in _state.value.seriesEpisodes) return
        _state.update { it.copy(episodesLoading = it.episodesLoading + content.id, episodesError = it.episodesError - content.id) }
        viewModelScope.launch {
            val result = runCatching { repo.seriesEpisodes(playlist, seriesId) }
            _state.update { s ->
                val base = s.copy(episodesLoading = s.episodesLoading - content.id)
                result.fold(
                    onSuccess = { eps ->
                        if (eps.isEmpty()) base.copy(episodesError = base.episodesError + (content.id to "Esta serie no tiene episodios disponibles"))
                        else base.copy(seriesEpisodes = base.seriesEpisodes + (content.id to eps))
                    },
                    onFailure = { e -> base.copy(episodesError = base.episodesError + (content.id to friendlyError(e))) },
                )
            }
        }
    }

    private fun friendlyError(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> "No se encontró el servidor. Revisa la dirección."
        is java.net.ConnectException -> "No se pudo conectar con el servidor."
        is java.net.SocketTimeoutException -> "El servidor tardó demasiado en responder."
        is org.json.JSONException -> "El servidor no respondió como un servidor Xtream."
        else -> e.message ?: "No se pudo cargar la lista"
    }
}
