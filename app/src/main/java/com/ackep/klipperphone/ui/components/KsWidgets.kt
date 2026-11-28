package com.ackep.klipperphone.ui.components

import android.content.Context
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.KsDimens
import com.ackep.klipperphone.ui.KsIconResources
import com.ackep.klipperphone.ui.KsMonoStyle
import com.ackep.klipperphone.ui.L10n
import com.ackep.klipperphone.ui.KsTextSize
import com.ackep.klipperphone.ui.LocalKsDimens
import com.caverock.androidsvg.SVG
import kotlin.math.min

private val multicolorIcons = setOf("notifications_important", "klipper")
private val svgPictureCache = HashMap<String, Picture?>()

private fun loadZboltPicture(context: Context, name: String): Picture? =
    synchronized(svgPictureCache) {
        if (svgPictureCache.containsKey(name)) return svgPictureCache[name]
        val picture = runCatching {
            context.assets.open("themes/z-bolt/$name.svg").use { stream ->
                SVG.getFromInputStream(stream).renderToPicture()
            }
        }.getOrNull()
        svgPictureCache[name] = picture
        picture
    }

@Composable
private fun SvgPictureIcon(
    picture: Picture,
    name: String,
    size: Dp,
    modifier: Modifier,
    tint: Color,
    tinted: Boolean,
) {
    Canvas(modifier.size(size)) {
        val pictureWidth = picture.width.toFloat().takeIf { it > 0f } ?: 64f
        val pictureHeight = picture.height.toFloat().takeIf { it > 0f } ?: 64f
        val scale = min(this.size.width / pictureWidth, this.size.height / pictureHeight)
        val dx = (this.size.width - pictureWidth * scale) / 2f
        val dy = (this.size.height - pictureHeight * scale) / 2f
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val paint = if (tinted) {
                Paint().apply {
                    colorFilter = PorterDuffColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_IN)
                }
            } else {
                null
            }
            val save = if (paint != null) {
                native.saveLayer(
                    dx,
                    dy,
                    dx + pictureWidth * scale,
                    dy + pictureHeight * scale,
                    paint,
                )
            } else {
                native.save()
            }
            native.translate(dx, dy)
            native.scale(scale, scale)
            native.drawPicture(picture)
            native.restoreToCount(save)
        }
    }
}

@Composable
fun KsIcon(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    tint: Color = KsColors.text,
) {
    if (KsColors.themeId == "z-bolt") {
        val context = LocalContext.current
        val picture = remember(context, name) { loadZboltPicture(context, name) }
        if (picture != null) {
            SvgPictureIcon(
                picture = picture,
                name = name,
                size = size,
                modifier = modifier,
                tint = tint,
                tinted = name !in multicolorIcons,
            )
            return
        }
    }
    val res = KsIconResources.resolve(name) ?: return
    val painter: Painter = painterResource(res)
    if (name in multicolorIcons) {
        Image(
            painter = painter,
            contentDescription = name,
            modifier = modifier.size(size),
        )
    } else {
        Icon(
            painter = painter,
            contentDescription = name,
            modifier = modifier.size(size),
            tint = tint,
        )
    }
}

@Composable
fun KsText(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = LocalKsDimens.current.font,
    color: Color = KsColors.text,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Start,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    style: TextStyle = TextStyle.Default,
    translate: Boolean = true,
) {
    Text(
        text = if (translate) L10n.tr(text) else text,
        modifier = modifier,
        color = color,
        maxLines = maxLines,
        textAlign = textAlign,
        overflow = overflow,
        style = style.copy(
            fontSize = KsTextSize(size),
            fontWeight = weight,
        ),
    )
}

@Composable
fun KsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    label: String? = null,
    colorIndex: Int? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    iconSize: Dp = LocalKsDimens.current.img,
    fontSize: Dp = LocalKsDimens.current.font,
    bold: Boolean = false,
    contentPadding: Dp = LocalKsDimens.current.spacing,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    textColor: Color = KsColors.text,
    fill: Boolean = true,
    horizontal: Boolean = false,
    translateLabel: Boolean = true,
) {
    val dimens = LocalKsDimens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = borderColor ?: colorIndex?.let { KsColors.cycle(it) }
    val colored = KsColors.coloredButtons &&
        colorIndex != null &&
        backgroundColor == null &&
        borderColor == null
    val radius = when {
        KsColors.squareButtons -> 0.dp
        colorIndex != null || borderColor != null -> dimens.font * 0.9f
        else -> dimens.font * 0.25f
    }
    val bg = when {
        backgroundColor != null -> backgroundColor
        active -> KsColors.activeDark
        pressed -> KsColors.activeDark
        colored -> accent ?: KsColors.buttonsBg
        colorIndex != null -> KsColors.buttonsBg
        else -> KsColors.bg
    }
    Box(
        modifier = modifier
            .then(if (fill) Modifier.fillMaxSize() else Modifier)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .then(
                if (accent != null && !colored) {
                    Modifier.drawBehind {
                        val borderPx = dimens.font.toPx() * 0.4f
                        drawRect(
                            color = accent,
                            topLeft = Offset(0f, size.height - borderPx),
                            size = Size(size.width, borderPx),
                        )
                    }
                } else Modifier
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (horizontal) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!icon.isNullOrBlank()) {
                    KsIcon(
                        name = icon,
                        size = iconSize,
                        tint = if (enabled) textColor else KsColors.textDim,
                    )
                    if (label != null) {
                        Box(Modifier.width(dimens.font * 0.35f))
                    }
                }
                if (label != null) {
                    KsText(
                        text = label,
                        size = fontSize,
                        weight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        color = if (enabled) textColor else KsColors.textDim,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        translate = translateLabel,
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!icon.isNullOrBlank()) {
                    KsIcon(
                        name = icon,
                        size = iconSize,
                        tint = if (enabled) textColor else KsColors.textDim,
                    )
                }
                if (label != null) {
                    if (!icon.isNullOrBlank()) {
                        Box(Modifier.height(dimens.font * 0.12f))
                    }
                    KsText(
                        text = label,
                        size = fontSize,
                        weight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        color = if (enabled) textColor else KsColors.textDim,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        translate = translateLabel,
                    )
                }
            }
        }
    }
}

@Composable
fun ToggleStrip(
    values: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalKsDimens.current
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (value in values) {
            val isSelected = value == selected
            val shape = if (KsColors.squareButtons) {
                RoundedCornerShape(0.dp)
            } else {
                RoundedCornerShape(dimens.font * 0.15f)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 2.9f)
                    .clip(shape)
                    .background(if (isSelected) KsColors.active else KsColors.buttonsBg)
                    .border(1.dp, KsColors.toggleBorder, shape)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                KsText(
                    text = value,
                    color = if (isSelected) {
                        if (KsColors.coloredButtons) KsColors.text else Color.White
                    } else KsColors.text,
                    weight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}

/**
 * Compose dialogs use a separate window, which otherwise brings back the
 * Android status and navigation bars. Keep that window immersive as well.
 */
@Composable
fun ImmersiveDialogWindow() {
    val view = LocalView.current
    LaunchedEffect(view) {
        fun applyImmersive() {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            WindowInsetsControllerCompat(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        applyImmersive()
        view.post { applyImmersive() }
    }
}

@Composable
fun KsDialog(
    onDismiss: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = LocalKsDimens.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ImmersiveDialogWindow()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(dimens.font * 26)
                    .clip(RoundedCornerShape(dimens.font * 0.5f))
                    .background(KsColors.bg)
                    .border(1.dp, KsColors.lines, RoundedCornerShape(dimens.font * 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(dimens.font),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (title != null) {
                    KsText(
                        text = title,
                        size = dimens.font * 1.15f,
                        weight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = dimens.font * 0.6f),
                    )
                }
                content()
            }
        }
    }
}

@Composable
fun KsSelectionDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    KsDialog(onDismiss = onDismiss, title = title) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = dimens.font * 18f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            for ((value, label) in options) {
                KsButton(
                    onClick = {
                        onSelect(value)
                        onDismiss()
                    },
                    label = label,
                    colorIndex = if (value == selected) 4 else null,
                    backgroundColor = if (value == selected) KsColors.activeDark else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.font * 3f),
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Confirm",
    danger: Boolean = false,
) {
    val dimens = LocalKsDimens.current
    KsDialog(onDismiss = onDismiss) {
        KsText(
            text = message,
            size = dimens.font,
            maxLines = 6,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = dimens.font * 0.3f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = dimens.font * 1.1f),
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.5f),
        ) {
            KsButton(
                onClick = onDismiss,
                label = "Cancel",
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 3.2f),
                colorIndex = null,
                backgroundColor = KsColors.activeDark,
                fontSize = dimens.font,
            )
            KsButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                label = confirmLabel,
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 3.2f),
                colorIndex = if (danger) null else 1,
                backgroundColor = if (danger) KsColors.error else null,
                fontSize = dimens.font,
                bold = true,
            )
        }
    }
}

@Composable
fun KsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    monospace: Boolean = false,
    textSize: Dp = LocalKsDimens.current.font,
    onDone: (() -> Unit)? = null,
) {
    val dimens = LocalKsDimens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(dimens.font * 0.2f))
            .background(KsColors.activeDark)
            .border(1.dp, KsColors.bg, RoundedCornerShape(dimens.font * 0.2f))
            .padding(horizontal = dimens.font * 0.5f, vertical = dimens.font * 0.35f),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            KsText(placeholder, color = KsColors.textDim, size = textSize)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = (if (monospace) KsMonoStyle else TextStyle.Default).copy(
                color = KsColors.text,
                fontSize = KsTextSize(textSize),
            ),
            cursorBrush = SolidColor(KsColors.active),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (singleLine) androidx.compose.ui.text.input.KeyboardType.Text
                else androidx.compose.ui.text.input.KeyboardType.Text,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onDone = { onDone?.invoke() },
            ),
        )
    }
}
