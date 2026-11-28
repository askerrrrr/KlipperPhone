package com.ackep.klipperphone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens

data class MenuItem(
    val key: String,
    val name: String,
    val icon: String?,
    val color: Int,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val translate: Boolean = true,
)

/**
 * Mimics KlipperScreen's AutoGrid arrangement for menu panels.
 */
@Composable
fun MenuGrid(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    expandLast: Boolean = true,
    onItem: (MenuItem) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val enabledItems = items.filter { it.enabled }
    if (enabledItems.isEmpty()) return
    val rows = enabledItems.chunked(columns)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        rows.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                val isLastRow = rowIndex == rows.lastIndex
                row.forEachIndexed { index, item ->
                    KsButton(
                        onClick = { onItem(item) },
                        icon = item.icon,
                        label = item.name,
                        colorIndex = item.color,
                        active = item.active,
                        fontSize = if (enabledItems.size > 12) dimens.font * 0.9f else dimens.font,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        fill = true,
                        translateLabel = item.translate,
                    )
                }
                if (!(expandLast && isLastRow && row.size < columns)) {
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * KlipperScreen AutoGrid layout for menu panels.
 *
 * Columns follow `autogrid.py`: 2 for 2/4 items, 3 for 3/5/6, otherwise 4.
 * Rows are homogeneous; when there are up to four rows the buttons fill the
 * panel, otherwise each button keeps at least a quarter of the panel height and
 * the grid scrolls.
 */
@Composable
fun AutoMenuGrid(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
    onItem: (MenuItem) -> Unit,
) {
    val dimens = LocalKsDimens.current
    val enabledItems = items.filter { it.enabled }
    if (enabledItems.isEmpty()) return

    val columns = when (enabledItems.size) {
        2, 4 -> 2
        3, 5, 6 -> 3
        else -> 4
    }
    val rows = (enabledItems.size + columns - 1) / columns

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val spacing = dimens.spacing
        val available = (maxHeight - spacing * 2f).coerceAtLeast(1.dp)
        val visibleRows = rows.coerceAtMost(4)
        val itemHeight = (available - spacing * (visibleRows - 1).toFloat()) /
            visibleRows.toFloat()

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            items(enabledItems, key = { it.key }) { item ->
                KsButton(
                    onClick = { onItem(item) },
                    icon = item.icon,
                    label = item.name,
                    colorIndex = item.color,
                    active = item.active,
                    fontSize = if (enabledItems.size > 12) dimens.font * 0.9f else dimens.font,
                    translateLabel = item.translate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val dimens = LocalKsDimens.current
    KsText(
        text = text,
        size = dimens.font,
        color = KsColors.text,
        modifier = modifier.padding(horizontal = dimens.font * 0.2f),
    )
}
