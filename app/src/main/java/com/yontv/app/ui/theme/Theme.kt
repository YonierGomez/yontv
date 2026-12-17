package com.yontv.app.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Colores del sistema de Apple (modo oscuro), según las Human Interface Guidelines. */
object AppleColors {
    val Background = Color(0xFF000000)
    val Elevated = Color(0xFF1C1C1E)
    val Elevated2 = Color(0xFF2C2C2E)
    val Elevated3 = Color(0xFF3A3A3C)
    val Separator = Color(0x5C545458)
    val Label = Color(0xFFFFFFFF)
    val SecondaryLabel = Color(0x99EBEBF5)
    val TertiaryLabel = Color(0x4DEBEBF5)
    val Glass = Color(0x2EFFFFFF)
    val GlassStrong = Color(0x4DFFFFFF)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Red = Color(0xFFFF453A)
    val Orange = Color(0xFFFF9F0A)
    val Yellow = Color(0xFFFFD60A)
}

/** Medidas que cambian entre celular y televisor (la TV se ve a 3 metros). */
data class Dimens(
    val isTv: Boolean,
    val screenWidth: Dp,
    val screenHeight: Dp,
    val gutter: Dp,
    val posterWidth: Dp,
    val landscapeWidth: Dp,
    val itemSpacing: Dp,
    val shelfSpacing: Dp,
    val heroHeight: Dp,
    val heroTitle: TextUnit,
    val pageTitle: TextUnit,
    val sectionTitle: TextUnit,
    val body: TextUnit,
    val caption: TextUnit,
    val cornerRadius: Dp,
    val focusScale: Float,
)

val LocalDimens = staticCompositionLocalOf<Dimens> { error("Dimens no inicializado") }

private val SfLike = FontFamily.SansSerif

object AppleType {
    fun largeTitle(size: TextUnit) = TextStyle(
        fontFamily = SfLike, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = (-0.02).em,
        color = AppleColors.Label,
    )

    fun title(size: TextUnit) = TextStyle(
        fontFamily = SfLike, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = (-0.01).em,
        color = AppleColors.Label,
    )

    fun headline(size: TextUnit) = TextStyle(
        fontFamily = SfLike, fontWeight = FontWeight.SemiBold, fontSize = size, color = AppleColors.Label,
    )

    fun body(size: TextUnit, color: Color = AppleColors.Label) = TextStyle(
        fontFamily = SfLike, fontWeight = FontWeight.Normal, fontSize = size, lineHeight = size * 1.35f, color = color,
    )

    fun caption(size: TextUnit, color: Color = AppleColors.SecondaryLabel) = TextStyle(
        fontFamily = SfLike, fontWeight = FontWeight.Medium, fontSize = size, color = color,
    )
}

@Composable
fun YonTVTheme(isTv: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AppleColors.Blue,
            onPrimary = Color.White,
            background = AppleColors.Background,
            onBackground = AppleColors.Label,
            surface = AppleColors.Elevated,
            onSurface = AppleColors.Label,
            surfaceVariant = AppleColors.Elevated2,
            onSurfaceVariant = AppleColors.SecondaryLabel,
        ),
    ) {
        BoxWithConstraints {
            val dimens = if (isTv) {
                Dimens(
                    isTv = true,
                    screenWidth = maxWidth, screenHeight = maxHeight,
                    gutter = 48.dp,
                    posterWidth = 124.dp,
                    landscapeWidth = 228.dp,
                    itemSpacing = 22.dp,
                    shelfSpacing = 26.dp,
                    heroHeight = maxHeight * 0.78f,
                    heroTitle = 40.sp, pageTitle = 30.sp, sectionTitle = 19.sp, body = 14.sp, caption = 12.sp,
                    cornerRadius = 12.dp,
                    focusScale = 1.1f,
                )
            } else {
                val wide = maxWidth > 600.dp
                Dimens(
                    isTv = false,
                    screenWidth = maxWidth, screenHeight = maxHeight,
                    gutter = if (wide) 32.dp else 20.dp,
                    posterWidth = if (wide) 150.dp else 118.dp,
                    landscapeWidth = if (wide) 300.dp else (maxWidth * 0.72f).coerceAtMost(300.dp),
                    itemSpacing = 12.dp,
                    shelfSpacing = 28.dp,
                    heroHeight = if (wide) maxHeight * 0.6f else (maxWidth * 1.3f).coerceAtMost(maxHeight * 0.72f),
                    heroTitle = if (wide) 40.sp else 32.sp,
                    pageTitle = 34.sp, sectionTitle = 21.sp, body = 15.sp, caption = 13.sp,
                    cornerRadius = 10.dp,
                    focusScale = 1.05f,
                )
            }
            CompositionLocalProvider(LocalDimens provides dimens, content = content)
        }
    }
}
