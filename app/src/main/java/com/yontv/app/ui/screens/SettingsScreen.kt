package com.yontv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.yontv.app.data.Playlist
import com.yontv.app.data.PlaylistType
import com.yontv.app.ui.components.FocusSurface
import com.yontv.app.ui.AppState
import com.yontv.app.ui.AppViewModel
import androidx.compose.foundation.lazy.rememberLazyListState
import com.yontv.app.ui.PlaylistStatus
import com.yontv.app.ui.ReportScroll
import com.yontv.app.ui.components.AppleButton
import com.yontv.app.ui.components.AppleTextField
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens

@Composable
fun SettingsScreen(state: AppState, vm: AppViewModel) {
    val dimens = LocalDimens.current
    var type by rememberSaveable { mutableStateOf(PlaylistType.XTREAM) }
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val submit = {
        error = vm.addPlaylist(name, url, type, username, password)
        if (error == null) { name = ""; url = ""; username = ""; password = "" }
    }

    val listState = rememberLazyListState()
    ReportScroll { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60 }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        item("title") { PageTop("Ajustes") }

        item("playlists") {
            SettingsSection(
                title = "Listas de reproducción",
                footer = "Agrega servidores o listas a los que tengas acceso. Todo, incluidas las contraseñas, " +
                    "se guarda cifrado solo en este dispositivo.",
            ) {
                if (state.playlists.isEmpty()) {
                    Text(
                        "Todavía no has agregado ninguna lista.",
                        style = AppleType.body(dimens.body, AppleColors.SecondaryLabel),
                        modifier = Modifier.padding(16.dp),
                    )
                }
                state.playlists.forEachIndexed { i, playlist ->
                    PlaylistRow(
                        playlist = playlist,
                        status = state.playlistStatus[playlist.id] ?: PlaylistStatus(),
                        onRefresh = { vm.refreshPlaylist(playlist) },
                        onRemove = { vm.removePlaylist(playlist) },
                    )
                    if (i < state.playlists.lastIndex) Separator()
                }
            }
        }

        item("add") {
            SettingsSection(title = "Agregar lista") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SegmentButton("Servidor con usuario", type == PlaylistType.XTREAM) { type = PlaylistType.XTREAM; error = null }
                        SegmentButton("Lista M3U", type == PlaylistType.M3U) { type = PlaylistType.M3U; error = null }
                    }
                    AppleTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Nombre (opcional)",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppleTextField(
                        value = url,
                        onValueChange = { url = it; error = null },
                        placeholder = if (type == PlaylistType.XTREAM) "Servidor (ej. http://servidor.com:8080)" else "https://servidor.com/lista.m3u",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppleTextField(
                        value = username,
                        onValueChange = { username = it; error = null },
                        placeholder = if (type == PlaylistType.XTREAM) "Usuario" else "Usuario (opcional)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppleTextField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        placeholder = if (type == PlaylistType.XTREAM) "Contraseña" else "Contraseña (opcional)",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onDone = submit,
                        password = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, style = AppleType.caption(dimens.caption, AppleColors.Red)) }
                    AppleButton(text = "Agregar lista", icon = Icons.Filled.Add, primary = true, onClick = submit)
                }
            }
        }

        item("about") {
            SettingsSection(title = "Acerca de") {
                InfoRow("Aplicación", "YonTV")
                Separator()
                InfoRow("Versión", "1.1.0")
                Separator()
                InfoRow("Reproductor", "Media3 ExoPlayer · HLS, DASH, MP4, MPEG-TS")
                Separator()
                InfoRow("Catálogo incluido", "Películas abiertas de Blender y señales públicas")
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val dimens = LocalDimens.current
    Column(Modifier.padding(horizontal = dimens.gutter).widthIn(max = 820.dp)) {
        Text(
            title.uppercase(),
            style = AppleType.caption(dimens.caption * 0.95f),
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.cornerRadius))
                .background(AppleColors.Elevated),
            content = content,
        )
        if (footer != null) {
            Text(
                footer,
                style = AppleType.caption(dimens.caption * 0.95f),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
        }
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, status: PlaylistStatus, onRefresh: () -> Unit, onRemove: () -> Unit) {
    val dimens = LocalDimens.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = AppleType.headline(dimens.body))
            Text(
                playlist.displayUrl,
                style = AppleType.caption(dimens.caption * 0.9f, AppleColors.TertiaryLabel),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            when {
                status.loading -> Text("Cargando…", style = AppleType.caption(dimens.caption))
                status.error != null -> Text(status.error, style = AppleType.caption(dimens.caption, AppleColors.Red))
                else -> Text(
                    listOfNotNull("${status.count} elementos", status.info).joinToString(" · "),
                    style = AppleType.caption(dimens.caption, AppleColors.Green),
                )
            }
        }
        if (status.loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = AppleColors.SecondaryLabel, strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
        }
        AppleButton(text = null, icon = Icons.Filled.Refresh, onClick = onRefresh)
        Spacer(Modifier.width(10.dp))
        AppleButton(text = null, icon = Icons.Filled.Delete, onClick = onRemove)
    }
}

@Composable
private fun SegmentButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val dimens = LocalDimens.current
    FocusSurface(onClick = onClick, shape = RoundedCornerShape(50)) { focused ->
        Text(
            text,
            style = AppleType.headline(dimens.body).copy(
                color = if (selected || focused) AppleColors.Background else AppleColors.Label,
            ),
            modifier = Modifier
                .background(if (selected || focused) androidx.compose.ui.graphics.Color.White else AppleColors.Elevated2)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val dimens = LocalDimens.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label, style = AppleType.body(dimens.body), maxLines = 1)
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            style = AppleType.body(dimens.body, AppleColors.SecondaryLabel).copy(textAlign = TextAlign.End),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Separator() {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(AppleColors.Separator))
}
