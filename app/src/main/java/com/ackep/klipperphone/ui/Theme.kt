package com.ackep.klipperphone.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Palette of one KlipperScreen theme. */
data class KsThemePalette(
    val id: String,
    val label: String,
    val bg: Color,
    val buttonsBg: Color,
    val listBg: Color,
    val active: Color,
    val activeDark: Color,
    val text: Color,
    val textDim: Color,
    val lines: Color,
    val echo: Color,
    val warning: Color,
    val error: Color,
    val slider: Color,
    val toggleBorder: Color,
    val color1: Color,
    val color2: Color,
    val color3: Color,
    val color4: Color,
    val coloredButtons: Boolean = false,
    val squareButtons: Boolean = false,
)

object KsThemes {
    val materialDark = KsThemePalette(
        id = "material-dark",
        label = "Material Dark",
        bg = Color(0xFF121212),
        buttonsBg = Color(0xFF090909),
        listBg = Color(0xFF121212),
        active = Color(0xFFD46900),
        activeDark = Color(0xFF282828),
        text = Color(0xFFE2E2E2),
        textDim = Color(0xFFA2A2A2),
        lines = Color(0xFFA2A2A2),
        echo = Color(0xFF006412),
        warning = Color(0xFFEF6C00),
        error = Color(0xFFB71C1C),
        slider = Color(0xFFD81549),
        toggleBorder = Color(0xFF121212),
        color1 = Color(0xFFD46900),
        color2 = Color(0xFFED3C63),
        color3 = Color(0xFF849900),
        color4 = Color(0xFF007DB4),
    )

    val materialDarker = KsThemePalette(
        id = "material-darker",
        label = "Material Darker",
        bg = Color(0xFF121212),
        buttonsBg = Color(0xFF252525),
        listBg = Color(0xFF121212),
        active = Color(0xFF424242),
        activeDark = Color(0xFF424242),
        text = Color(0xFFE2E2E2),
        textDim = Color(0xFFA2A2A2),
        lines = Color(0xFFA2A2A2),
        echo = Color(0xFF006412),
        warning = Color(0xFFFB8C00),
        error = Color(0xFFB71C1C),
        slider = Color(0xFF2196F3),
        toggleBorder = Color(0xFF545454),
        color1 = Color(0xFF252525),
        color2 = Color(0xFF252525),
        color3 = Color(0xFF252525),
        color4 = Color(0xFF252525),
    )

    val materialLight = KsThemePalette(
        id = "material-light",
        label = "Material Light",
        bg = Color(0xFFFAFAFA),
        buttonsBg = Color(0xFFFFFFFF),
        listBg = Color(0xFFFAFAFA),
        active = Color(0xFFFFAB91),
        activeDark = Color(0xFFFFCCBC),
        text = Color(0xFF212121),
        textDim = Color(0xFF616161),
        lines = Color(0xFFBDBDBD),
        echo = Color(0xFF2E7D32),
        warning = Color(0xFFF9A825),
        error = Color(0xFFC62828),
        slider = Color(0xFFFF7043),
        toggleBorder = Color(0xFFBDBDBD),
        color1 = Color(0xFFFFF59D),
        color2 = Color(0xFFF48FB1),
        color3 = Color(0xFFC5E1A5),
        color4 = Color(0xFF80DEEA),
        coloredButtons = true,
    )

    val zBolt = KsThemePalette(
        id = "z-bolt",
        label = "Z-Bolt",
        bg = Color(0xFF13181C),
        buttonsBg = Color(0xFF13181C),
        listBg = Color(0xFF13181C),
        active = Color(0xFF324A5E),
        activeDark = Color(0xFF324A5E),
        text = Color(0xFFFFFFFF),
        textDim = Color(0xFFCCCCCC),
        lines = Color(0xFFCCCCCC),
        echo = Color(0xFF007D70),
        warning = Color(0xFFF9A825),
        error = Color(0xFF981E1F),
        slider = Color(0xFF3584E4),
        toggleBorder = Color(0xFFCCCCCC),
        color1 = Color(0xFFED6500),
        color2 = Color(0xFFB10080),
        color3 = Color(0xFF009384),
        color4 = Color(0xFFA7E100),
        squareButtons = true,
    )

    val all = listOf(materialDark, materialDarker, materialLight, zBolt)

    fun byId(id: String?): KsThemePalette {
        val value = id?.trim()?.lowercase() ?: return materialDark
        return all.firstOrNull { it.id == value } ?: materialDark
    }
}

/**
 * Current theme palette. The values are backed by Compose state, so changing
 * the theme updates every screen without restarting the application.
 */
object KsColors {
    private var appliedId: String? = null
    private var palette by mutableStateOf(KsThemes.materialDark)

    val themeId: String get() = palette.id

    val bg: Color get() = palette.bg
    val buttonsBg: Color get() = palette.buttonsBg
    val listBg: Color get() = palette.listBg
    val active: Color get() = palette.active
    val activeDark: Color get() = palette.activeDark
    val text: Color get() = palette.text
    val textDim: Color get() = palette.textDim
    val lines: Color get() = palette.lines
    val echo: Color get() = palette.echo
    val warning: Color get() = palette.warning
    val error: Color get() = palette.error
    val slider: Color get() = palette.slider
    val toggleBorder: Color get() = palette.toggleBorder
    val color1: Color get() = palette.color1
    val color2: Color get() = palette.color2
    val color3: Color get() = palette.color3
    val color4: Color get() = palette.color4
    val coloredButtons: Boolean get() = palette.coloredButtons
    val squareButtons: Boolean get() = palette.squareButtons

    fun apply(id: String?) {
        val selected = KsThemes.byId(id)
        if (appliedId == selected.id) return
        appliedId = selected.id
        palette = selected
    }

    fun cycle(index: Int): Color = when ((index - 1).mod(4)) {
        0 -> color1
        1 -> color2
        2 -> color3
        else -> color4
    }
}

data class KsDimens(
    val font: Dp,
    val img: Dp,
    val actionBarWidth: Dp,
    val titleBarHeight: Dp,
    val spacing: Dp,
) {
    fun em(value: Float): Dp = font * value
}

val LocalKsDimens = compositionLocalOf { KsDimens(18.dp, 36.dp, 80.dp, 36.dp, 4.dp) }

fun ksDimens(width: Dp, height: Dp, fontScale: Float = 1f): KsDimens {
    val font = (minOf(width.value / 40f, height.value / 27f) *
        fontScale.coerceIn(0.8f, 1.2f)).coerceAtLeast(8f).dp
    // KlipperScreen shrinks icons as the font size grows.
    val iconScale = when {
        fontScale >= 1.029f -> 0.7f
        fontScale >= 1.02f -> 0.85f
        else -> 1f
    }
    return KsDimens(
        font = font,
        img = font * 2 * iconScale,
        actionBarWidth = width * 0.1f,
        titleBarHeight = font * 2,
        spacing = (font.value * 0.22f).dp,
    )
}

@Composable
fun KsTextSize(dp: Dp): TextUnit = with(LocalDensity.current) { dp.toSp() }

val KsMonoStyle = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)

@Composable
fun KsFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = 1f),
        content = content,
    )
}
