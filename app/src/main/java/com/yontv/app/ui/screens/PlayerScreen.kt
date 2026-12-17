package com.yontv.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.yontv.app.USER_AGENT
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.data.Episode
import com.yontv.app.ui.components.AppIcons
import com.yontv.app.ui.components.AppleButton
import com.yontv.app.ui.components.LiveBadge
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens
import kotlinx.coroutines.delay

private const val SEEK_STEP_MS = 10_000L
private const val CONTROLS_TIMEOUT_MS = 4_000L

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    content: Content,
    episode: Episode?,
    startPositionMs: Long,
    onBack: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onEnded: () -> Unit,
) {
    val context = LocalContext.current
    val dimens = LocalDimens.current
    val url = episode?.streamUrl ?: content.streamUrl.orEmpty()
    val isLive = content.kind == ContentKind.LIVE
    val title = episode?.title ?: content.title
    val subtitle = when {
        episode != null -> "${content.title} · Episodio ${episode.number}"
        isLive -> content.category
        else -> content.metaLine
    }
    var error by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactions by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val rootRequester = remember { FocusRequester() }
    val retryRequester = remember { FocusRequester() }

    val player = remember(url) {
        val headers = content.headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(content.headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value ?: USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(headers)
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(subtitle).build())
            .apply {
                val lower = url.lowercase()
                when {
                    "m3u8" in lower -> setMimeType(MimeTypes.APPLICATION_M3U8)
                    ".mpd" in lower -> setMimeType(MimeTypes.APPLICATION_MPD)
                }
            }
            .build()
        // El fallback permite pasar a un decodificador por software si el de hardware falla
        // (frecuente en emuladores y en TV boxes económicos).
        ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setSeekBackIncrementMs(SEEK_STEP_MS)
            .setSeekForwardIncrementMs(SEEK_STEP_MS)
            .build()
            .apply {
                setMediaItem(item, if (isLive) 0L else startPositionMs)
                playWhenReady = true
                prepare()
            }
    }
    val canSeek = !isLive && durationMs > 0

    fun reportProgress() {
        if (!isLive && !player.isCurrentMediaItemLive && player.duration > 0) {
            currentOnProgress(player.currentPosition, player.duration)
        }
    }

    fun showControls() {
        controlsVisible = true
        interactions++
    }

    fun togglePlay() {
        if (player.isPlaying) player.pause() else player.play()
        showControls()
    }

    fun seekBy(deltaMs: Long) {
        if (!canSeek) return
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, player.duration))
        positionMs = player.currentPosition
        showControls()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                error = when (e.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "No hay conexión con el servidor."
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "El servidor rechazó la conexión (${e.cause?.message ?: "HTTP"})."
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> "Este formato de video no es compatible."
                    else -> e.errorCodeName.removePrefix("ERROR_CODE_").replace('_', ' ').lowercase()
                        .replaceFirstChar { it.uppercase() }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    error = null
                    durationMs = player.duration.coerceAtLeast(0L)
                }
                if (state == Player.STATE_ENDED && !isLive) {
                    currentOnProgress(player.duration, player.duration)
                    currentOnEnded()
                }
            }
        }
        player.addListener(listener)
        onDispose {
            reportProgress()
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        var ticks = 0
        while (true) {
            delay(500)
            positionMs = player.currentPosition
            if (player.duration > 0) durationMs = player.duration
            if (++ticks % 10 == 0 && player.isPlaying) reportProgress()
        }
    }

    LaunchedEffect(interactions, isPlaying, controlsVisible) {
        if (controlsVisible && isPlaying) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }

    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        if (!dimens.isTv) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (!dimens.isTv) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(error) {
        withFrameNanos { }
        runCatching { if (error != null) retryRequester.requestFocus() else rootRequester.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootRequester)
            .onKeyEvent { event ->
                if (error != null || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar, Key.MediaPlayPause -> togglePlay()
                    Key.MediaPlay -> { player.play(); showControls() }
                    Key.MediaPause -> { player.pause(); showControls() }
                    Key.DirectionLeft, Key.MediaRewind -> { seekBy(-SEEK_STEP_MS); showControls() }
                    Key.DirectionRight, Key.MediaFastForward -> { seekBy(SEEK_STEP_MS); showControls() }
                    Key.DirectionUp, Key.DirectionDown, Key.Menu, Key.Info -> showControls()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { if (controlsVisible) controlsVisible = false else showControls() })
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    keepScreenOn = true
                    isFocusable = false
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && error == null) {
            androidx.compose.material3.CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center).size(48.dp),
            )
        }

        AnimatedVisibility(
            visible = controlsVisible && error == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                TopInfo(title, subtitle, isLive, onBack, Modifier.align(Alignment.TopStart))
                if (dimens.isTv && !isPlaying && !isBuffering) {
                    Box(Modifier.align(Alignment.Center)) {
                        GlassCircle(AppIcons.Pause, null, 88.dp) { togglePlay() }
                    }
                }
                if (!dimens.isTv) {
                    Row(
                        Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canSeek) GlassCircle(AppIcons.Replay, "10", 56.dp) { seekBy(-SEEK_STEP_MS) }
                        GlassCircle(if (isPlaying) AppIcons.Pause else Icons.Filled.PlayArrow, null, 72.dp) { togglePlay() }
                        if (canSeek) GlassCircle(AppIcons.Replay, "10", 56.dp, mirrored = true) { seekBy(SEEK_STEP_MS) }
                    }
                }
                BottomBar(
                    isLive = isLive,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeekTo = { fraction ->
                        if (canSeek) {
                            player.seekTo((durationMs * fraction).toLong())
                            showControls()
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        if (error != null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("No se pudo reproducir", style = AppleType.title(dimens.pageTitle * 0.8f))
                Spacer(Modifier.height(8.dp))
                Text(
                    error.orEmpty(),
                    style = AppleType.body(dimens.body, AppleColors.SecondaryLabel),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 520.dp),
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AppleButton(
                        text = "Reintentar",
                        icon = Icons.Filled.Refresh,
                        primary = true,
                        focusRequester = retryRequester,
                        onClick = {
                            error = null
                            player.prepare()
                            player.play()
                        },
                    )
                    AppleButton(text = "Volver", icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onBack)
                }
            }
        }
    }
}

@Composable
private fun TopInfo(title: String, subtitle: String, isLive: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val dimens = LocalDimens.current
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
            .padding(horizontal = dimens.gutter, vertical = if (dimens.isTv) 32.dp else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!dimens.isTv) {
            AppleButton(text = null, icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onBack)
            Spacer(Modifier.width(16.dp))
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isLive) {
                    LiveBadge()
                    Spacer(Modifier.width(10.dp))
                }
                Text(title, style = AppleType.title(dimens.sectionTitle * 1.15f), maxLines = 1)
            }
            Text(subtitle, style = AppleType.caption(dimens.caption), maxLines = 1)
        }
    }
}

@Composable
private fun BottomBar(
    isLive: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalDimens.current
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
            .padding(horizontal = dimens.gutter)
            .padding(top = 40.dp, bottom = if (dimens.isTv) 36.dp else 24.dp),
    ) {
        if (isLive) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isPlaying) AppIcons.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("Transmisión en directo", style = AppleType.caption(dimens.caption, Color.White))
            }
            return@Column
        }
        val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (dimens.isTv) 8.dp else 24.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset -> onSeekTo((offset.x / size.width).coerceIn(0f, 1f)) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (dimens.isTv) 8.dp else 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Color.White))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatTime(positionMs), style = AppleType.caption(dimens.caption, Color.White))
            Spacer(Modifier.weight(1f))
            if (dimens.isTv) {
                Text(
                    "OK  pausa  ·  ◀ ▶  10 s",
                    style = AppleType.caption(dimens.caption * 0.9f, AppleColors.SecondaryLabel),
                )
                Spacer(Modifier.weight(1f))
            }
            Text("-" + formatTime((durationMs - positionMs).coerceAtLeast(0)), style = AppleType.caption(dimens.caption, Color.White))
        }
    }
}

@Composable
private fun GlassCircle(
    icon: ImageVector,
    label: String?,
    size: androidx.compose.ui.unit.Dp,
    mirrored: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(AppleColors.GlassStrong)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f).graphicsLayer { if (mirrored) scaleX = -1f },
        )
        if (label != null) {
            Text(
                label,
                style = AppleType.caption(9.sp, Color.White).copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
