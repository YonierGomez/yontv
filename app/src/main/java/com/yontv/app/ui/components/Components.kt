package com.yontv.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens

/** Recuerda qué tarjeta tenía el foco para devolvérselo al volver de otra pantalla (control remoto). */
class FocusMemory {
    var last: String? = null
    var pending: String? = null
    val stack = mutableListOf<String?>()
    var initialFocusDone = false
}

val LocalFocusMemory = staticCompositionLocalOf { FocusMemory() }

/** Scroll vertical "pivote" de TV: la fila enfocada queda cerca del tercio superior, como en tvOS. */
@OptIn(ExperimentalFoundationApi::class)
class TvColumnBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val trailing = offset + size
        val margin = containerSize * 0.06f
        if (offset >= margin && trailing <= containerSize - margin) return 0f
        if (size > containerSize * 0.5f) {
            return if (offset < margin) offset - margin else trailing - (containerSize - margin)
        }
        return offset - containerSize * 0.24f
    }
}

/** Scroll horizontal de TV: solo lo justo para que la tarjeta enfocada se vea con margen. */
@OptIn(ExperimentalFoundationApi::class)
class TvRowBringIntoViewSpec(private val marginPx: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val trailing = offset + size
        return when {
            offset < marginPx -> offset - marginPx
            trailing > containerSize - marginPx -> trailing - (containerSize - marginPx)
            else -> 0f
        }
    }
}

/**
 * Superficie enfocable al estilo tvOS: al recibir el foco crece, se eleva con sombra
 * y muestra un brillo especular. En pantallas táctiles se hunde un poco al pulsar.
 */
@Composable
fun FocusSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusKey: String? = null,
    shape: RoundedCornerShape = RoundedCornerShape(LocalDimens.current.cornerRadius),
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val dimens = LocalDimens.current
    val memory = LocalFocusMemory.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val requester = remember { FocusRequester() }
    val scale by animateFloatAsState(
        targetValue = when {
            focused -> dimens.focusScale
            pressed -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "focusScale",
    )

    if (focusKey != null) {
        LaunchedEffect(focusKey) {
            if (memory.pending == focusKey) {
                withFrameNanos { }
                if (runCatching { requester.requestFocus() }.getOrDefault(false)) memory.pending = null
            }
        }
    }

    Box(
        modifier
            .zIndex(if (focused) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = if (focused) 28.dp.toPx() else 0f
                this.shape = shape
                clip = true
            }
            .background(AppleColors.Elevated)
            .focusRequester(requester)
            .onFocusChanged {
                if (it.isFocused) {
                    focusKey?.let { key -> memory.last = key }
                    onFocused?.invoke()
                }
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        content(focused)
        if (focused) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.22f),
                            0.45f to Color.Transparent,
                        ),
                    ),
            )
        }
    }
}

/** Imagen con un degradado de color y el título como respaldo mientras carga o si falla. */
@Composable
fun Artwork(
    url: String?,
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    fit: Boolean = false,
    showFallbackTitle: Boolean = true,
) {
    var loaded by remember(url) { mutableStateOf(false) }
    Box(
        modifier.background(
            Brush.linearGradient(listOf(accent.copy(alpha = 0.95f), lerpToBlack(accent, 0.75f))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (showFallbackTitle && !loaded) {
            Text(
                title,
                style = AppleType.title(18.sp),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp),
            )
        }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = title,
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
                onState = { loaded = it is AsyncImagePainter.State.Success },
                modifier = if (fit) Modifier.fillMaxSize().padding(18.dp) else Modifier.fillMaxSize(),
            )
        }
    }
}

private fun lerpToBlack(color: Color, amount: Float) = Color(
    red = color.red * (1 - amount),
    green = color.green * (1 - amount),
    blue = color.blue * (1 - amount),
    alpha = 1f,
)

@Composable
fun PosterCard(
    content: Content,
    onClick: () -> Unit,
    focusKey: String,
    modifier: Modifier = Modifier,
    width: Dp = LocalDimens.current.posterWidth,
) {
    val dimens = LocalDimens.current
    var focused by remember { mutableStateOf(false) }
    Column(modifier.width(width)) {
        FocusSurface(
            onClick = onClick,
            focusKey = focusKey,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
        ) { isFocused ->
            focused = isFocused
            Artwork(content.posterUrl, content.title, Color(content.accent), Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(if (dimens.isTv) 12.dp else 8.dp))
        Text(
            content.title,
            style = AppleType.caption(dimens.caption, if (focused || !dimens.isTv) AppleColors.Label else AppleColors.SecondaryLabel),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!dimens.isTv) {
            Text(
                listOfNotNull(content.year?.toString(), content.genres.firstOrNull()).joinToString(" · "),
                style = AppleType.caption(dimens.caption * 0.9f),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LandscapeCard(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    accent: Color,
    onClick: () -> Unit,
    focusKey: String,
    modifier: Modifier = Modifier,
    width: Dp = LocalDimens.current.landscapeWidth,
    progress: Float? = null,
    isLive: Boolean = false,
    fitImage: Boolean = false,
) {
    val dimens = LocalDimens.current
    var focused by remember { mutableStateOf(false) }
    Column(modifier.width(width)) {
        FocusSurface(
            onClick = onClick,
            focusKey = focusKey,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        ) { isFocused ->
            focused = isFocused
            Artwork(imageUrl, title, accent, Modifier.fillMaxSize(), fit = fitImage)
            if (isLive) {
                LiveBadge(Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            if (progress != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    ProgressBar(progress, Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(if (dimens.isTv) 12.dp else 8.dp))
        Text(
            title,
            style = AppleType.caption(dimens.caption, if (focused || !dimens.isTv) AppleColors.Label else AppleColors.SecondaryLabel),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(subtitle, style = AppleType.caption(dimens.caption * 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ContentCard(content: Content, onClick: () -> Unit, focusKey: String, modifier: Modifier = Modifier) {
    if (content.kind == ContentKind.LIVE) {
        LandscapeCard(
            title = content.title,
            subtitle = content.category,
            imageUrl = content.logoUrl,
            accent = Color(content.accent),
            onClick = onClick,
            focusKey = focusKey,
            modifier = modifier,
            isLive = true,
            fitImage = true,
        )
    } else {
        PosterCard(content, onClick, focusKey, modifier)
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0.02f, 1f)).background(Color.White))
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(5.dp))
            .background(AppleColors.Red)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("EN VIVO", style = AppleType.caption(9.sp, Color.White).copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
fun OutlineBadge(text: String) {
    Text(
        text,
        style = AppleType.caption(LocalDimens.current.caption * 0.85f, AppleColors.SecondaryLabel)
            .copy(fontWeight = FontWeight.Bold),
        modifier = Modifier
            .border(1.dp, AppleColors.SecondaryLabel, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/**
 * Botón cápsula. En TV todos son de cristal y se vuelven blancos con el foco (como tvOS);
 * en celular el principal es blanco y el secundario de cristal (como iOS).
 */
@Composable
fun AppleButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    focusRequester: FocusRequester? = null,
) {
    val dimens = LocalDimens.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val highlighted = if (dimens.isTv) focused else primary
    val bg by animateColorAsState(if (highlighted) Color.White else AppleColors.GlassStrong, label = "btnBg")
    val fg by animateColorAsState(if (highlighted) Color.Black else Color.White, label = "btnFg")
    val scale by animateFloatAsState(
        when {
            focused && dimens.isTv -> 1.08f
            pressed -> 0.95f
            else -> 1f
        },
        label = "btnScale",
    )
    val height = if (dimens.isTv) 40.dp else 46.dp
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale; scaleY = scale
                shadowElevation = if (focused && dimens.isTv) 16.dp.toPx() else 0f
                shape = CircleShape
                clip = true
            }
            .background(bg)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .height(height)
            .padding(horizontal = if (text == null) 0.dp else 22.dp)
            .then(if (text == null) Modifier.width(height) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = text, tint = fg, modifier = Modifier.size(if (dimens.isTv) 20.dp else 22.dp))
            if (text != null) Spacer(Modifier.width(8.dp))
        }
        if (text != null) {
            Text(text, style = AppleType.headline(if (dimens.isTv) 15.sp else 16.sp).copy(color = fg), maxLines = 1)
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val dimens = LocalDimens.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = dimens.gutter),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(title, style = AppleType.title(dimens.sectionTitle), modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = AppleType.caption(dimens.caption))
    }
}

/** Fila horizontal de tarjetas con título, como los "shelves" de la app TV de Apple. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun <T> Shelf(
    title: String,
    items: List<T>,
    key: (T) -> String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val dimens = LocalDimens.current
    val density = LocalDensity.current
    val rowSpec = remember(dimens.gutter, density) { TvRowBringIntoViewSpec(with(density) { dimens.gutter.toPx() }) }
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title, trailing = trailing)
        Spacer(Modifier.height(if (dimens.isTv) 14.dp else 10.dp))
        CompositionLocalProvider(LocalBringIntoViewSpec provides if (dimens.isTv) rowSpec else LocalBringIntoViewSpec.current) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().focusRestorer(),
            contentPadding = PaddingValues(
                start = dimens.gutter,
                end = dimens.gutter,
                top = if (dimens.isTv) 10.dp else 0.dp,
                bottom = if (dimens.isTv) 10.dp else 0.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing),
        ) {
            items(items, key = key) { itemContent(it) }
        }
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = AppleType.title(20.sp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, style = AppleType.body(15.sp, AppleColors.SecondaryLabel), textAlign = TextAlign.Center)
    }
}
