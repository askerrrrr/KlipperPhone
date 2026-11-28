package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.GcodeFile
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.formatDuration
import com.ackep.klipperphone.data.gcodeDisplayName
import com.ackep.klipperphone.data.num
import com.ackep.klipperphone.data.obj
import com.ackep.klipperphone.data.roundInt
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText
import com.ackep.klipperphone.ui.components.KsTextField
import com.ackep.klipperphone.ui.components.NetworkImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesScreen(
    state: PrinterUiState,
    onRefresh: () -> Unit,
    onStartPrint: (String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRenameFile: (String, String) -> Unit,
    listMode: Boolean = true,
    onToggleMode: () -> Unit = {},
    sort: String = "name",
    onSort: (String) -> Unit = {},
    onEnsureMetadata: (String) -> Unit = {},
) {
    val dimens = LocalKsDimens.current
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<GcodeFile?>(null) }
    var renameTarget by remember { mutableStateOf<GcodeFile?>(null) }
    var renameText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { onRefresh() }

    val files = remember(state.files, sort) {
        when (sort) {
            "date" -> state.files.sortedByDescending { it.modified }
            else -> state.files.sortedBy { it.path.lowercase() }
        }
    }
    val selectedFile = selectedPath?.let { path -> files.firstOrNull { it.path == path } }
    val filamentDiameter = state.config?.obj(state.extruderName)?.num("filament_diameter")

    val openDetails: (GcodeFile) -> Unit = {
        selectedPath = it.path
        onEnsureMetadata(it.path)
    }
    val requestDelete: (GcodeFile) -> Unit = { deleteTarget = it }
    val requestRename: (GcodeFile) -> Unit = {
        renameTarget = it
        renameText = it.path
    }

    when {
        selectedFile != null -> {
            FileDetailPanel(
                file = selectedFile,
                apiKey = state.apiKey,
                filamentDiameter = filamentDiameter,
                onPrint = {
                    selectedPath = null
                    onStartPrint(selectedFile.path)
                },
                onDelete = { deleteTarget = selectedFile },
                onCancel = { selectedPath = null },
            )
        }
        renameTarget != null -> {
            val file = renameTarget!!
            RenameFilePanel(
                value = renameText,
                onValueChange = { renameText = it },
                onSave = {
                    val newPath = renameText.trim()
                    if (newPath.isNotBlank() && newPath != file.path) {
                        onRenameFile(file.path, newPath)
                    }
                    renameTarget = null
                },
                onCancel = { renameTarget = null },
            )
        }
        else -> {
            FileBrowser(
                files = files,
                apiKey = state.apiKey,
                sort = sort,
                onSort = onSort,
                listMode = listMode,
                onToggleMode = onToggleMode,
                onRefresh = onRefresh,
                onOpen = openDetails,
                onDelete = requestDelete,
                onRename = requestRename,
            )
        }
    }

    deleteTarget?.let { file ->
        ConfirmDialog(
            message = "Delete file?\n\n${file.displayName}",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteFile(file.path)
                if (selectedPath == file.path) selectedPath = null
            },
            onDismiss = { deleteTarget = null },
            danger = true,
        )
    }
}

/* ------------------------------------------------------------------ */
/* File browser (header + list/tiles)                                  */
/* ------------------------------------------------------------------ */

@Composable
private fun FileBrowser(
    files: List<GcodeFile>,
    apiKey: String,
    sort: String,
    onSort: (String) -> Unit,
    listMode: Boolean,
    onToggleMode: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (GcodeFile) -> Unit,
    onDelete: (GcodeFile) -> Unit,
    onRename: (GcodeFile) -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.8f),
            horizontalArrangement = Arrangement.spacedBy(dimens.font * 0.4f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KsText(
                "Sort:",
                size = dimens.font,
                modifier = Modifier.padding(end = dimens.font * 0.3f),
            )
            KsButton(
                onClick = { onSort("name") },
                label = "Name",
                colorIndex = if (sort == "name") 1 else null,
                backgroundColor = if (sort == "name") null else KsColors.activeDark,
                modifier = Modifier
                    .width(dimens.font * 7f)
                    .height(dimens.font * 2.4f),
            )
            KsButton(
                onClick = { onSort("date") },
                label = "Date",
                colorIndex = if (sort == "date") 2 else null,
                backgroundColor = if (sort == "date") null else KsColors.activeDark,
                modifier = Modifier
                    .width(dimens.font * 7f)
                    .height(dimens.font * 2.4f),
            )
            Spacer(Modifier.weight(1f))
            KsButton(
                onClick = onRefresh,
                icon = "refresh",
                iconSize = dimens.font * 1.4f,
                backgroundColor = KsColors.activeDark,
                fill = false,
                modifier = Modifier.size(dimens.font * 2.4f),
            )
            // Same toggle as KlipperScreen's gcodes panel (fine-tune icon).
            KsButton(
                onClick = onToggleMode,
                icon = "fine-tune",
                iconSize = dimens.font * 1.4f,
                backgroundColor = KsColors.activeDark,
                fill = false,
                modifier = Modifier.size(dimens.font * 2.4f),
            )
        }
        if (files.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KsIcon("files", dimens.font * 4f, tint = KsColors.textDim)
                    KsText(
                        "No gcode files found",
                        size = dimens.font,
                        color = KsColors.textDim,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else if (listMode) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(files, key = { it.path }) { file ->
                    FileListRow(
                        file = file,
                        apiKey = apiKey,
                        onPrint = { onOpen(file) },
                        onDelete = { onDelete(file) },
                        onRename = { onRename(file) },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    top = dimens.spacing,
                ),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
                verticalArrangement = Arrangement.spacedBy(dimens.spacing),
            ) {
                gridItems(files, key = { it.path }) { file ->
                    FileTile(
                        file = file,
                        apiKey = apiKey,
                        onClick = { onOpen(file) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FileListRow(
    file: GcodeFile,
    apiKey: String,
    onPrint: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val date = remember(file.modified) { formatDate(file.modified) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.font * 4.6f)
            .background(KsColors.bg)
            .padding(horizontal = dimens.font * 0.15f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Thumbnail: tapping starts the print confirmation panel.
        Box(
            modifier = Modifier
                .size(dimens.font * 3.6f)
                .clip(RoundedCornerShape(dimens.font * 0.4f))
                .background(KsColors.activeDark)
                .clickable(onClick = onPrint),
            contentAlignment = Alignment.Center,
        ) {
            KsIcon("file", dimens.font * 2.2f, tint = KsColors.text)
            if (file.thumbnailUrl != null) {
                NetworkImage(
                    url = file.thumbnailUrl,
                    apiKey = apiKey,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Spacer(Modifier.width(dimens.font * 0.55f))
        // Filename and info are not clickable.
        Column(Modifier.weight(1f)) {
            KsText(
                displayName(file),
                size = dimens.font * 1.1f,
                weight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (file.folder.isNotEmpty()) {
                KsText(file.folder, size = dimens.font * 0.8f, color = KsColors.textDim)
            }
            KsText(
                "Uploaded: $date",
                size = dimens.font * 0.78f,
                color = KsColors.textDim,
            )
            Row {
                KsText(
                    "Size: ${formatSize(file.size)}",
                    size = dimens.font * 0.78f,
                    color = KsColors.textDim,
                )
                file.printTime?.let {
                    Spacer(Modifier.width(dimens.font * 0.6f))
                    KsText(
                        "Print Time: ${formatDuration(it)}",
                        size = dimens.font * 0.78f,
                        color = KsColors.textDim,
                    )
                }
            }
        }
        KsButton(
            onClick = onRename,
            icon = "edit",
            colorIndex = 2,
            iconSize = dimens.font * 1.6f,
            fill = false,
            modifier = Modifier.size(dimens.font * 3.0f),
        )
        Spacer(Modifier.width(dimens.font * 0.2f))
        KsButton(
            onClick = onDelete,
            icon = "delete",
            colorIndex = 1,
            iconSize = dimens.font * 1.6f,
            fill = false,
            modifier = Modifier.size(dimens.font * 3.0f),
        )
        Spacer(Modifier.width(dimens.font * 0.2f))
        KsButton(
            onClick = onPrint,
            icon = "printer",
            colorIndex = 3,
            iconSize = dimens.font * 1.7f,
            fill = false,
            modifier = Modifier.size(dimens.font * 3.2f),
        )
        Spacer(Modifier.width(dimens.font * 0.2f))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(KsColors.textDim.copy(alpha = 0.15f))
    )
}

@Composable
private fun FileTile(
    file: GcodeFile,
    apiKey: String,
    onClick: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.font * 9f)
            .clip(RoundedCornerShape(dimens.font * 0.4f))
            .background(KsColors.listBg)
            .clickable(onClick = onClick)
            .padding(dimens.font * 0.3f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(dimens.font * 0.3f))
                .background(KsColors.activeDark),
            contentAlignment = Alignment.Center,
        ) {
            KsIcon("file", dimens.font * 3.2f, tint = KsColors.textDim)
            if (file.thumbnailUrl != null) {
                NetworkImage(
                    url = file.thumbnailUrl,
                    apiKey = apiKey,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Spacer(Modifier.height(dimens.font * 0.2f))
        KsText(
            displayName(file),
            size = dimens.font * 0.9f,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* ------------------------------------------------------------------ */
/* Print confirmation panel (thumbnail + Delete/Print/Cancel)          */
/* ------------------------------------------------------------------ */

@Composable
private fun FileDetailPanel(
    file: GcodeFile,
    apiKey: String,
    filamentDiameter: Double?,
    onPrint: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing)
    ) {
        KsText(
            file.displayName,
            size = dimens.font * 1.5f,
            weight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(dimens.spacing))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(dimens.font * 0.5f))
                    .background(KsColors.activeDark),
                contentAlignment = Alignment.Center,
            ) {
                KsIcon("file", dimens.font * 5f, tint = KsColors.textDim)
                if (file.thumbnailUrl != null) {
                    NetworkImage(
                        url = file.thumbnailUrl,
                        apiKey = apiKey,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = dimens.font * 0.2f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(dimens.font * 0.05f),
            ) {
                if (file.folder.isNotEmpty()) {
                    InfoLine("Folder:", file.folder)
                }
                InfoLine("Modified:", formatDate(file.modified))
                file.layerHeight?.let {
                    InfoLine("Layer height:", "${fmt(it, 2)} mm")
                }
                file.filamentType?.let {
                    InfoLine("Filament:", it)
                }
                file.filamentName?.let {
                    InfoLine("Material:", it)
                }
                file.filamentWeight?.let {
                    InfoLine("Filament weight:", "${fmt(it, 2)} g")
                }
                file.nozzleDiameter?.let {
                    InfoLine("Nozzle diameter:", "${fmt(it, 2)} mm")
                }
                filamentDiameter?.let {
                    InfoLine("Filament diameter:", "${fmt(it, 2)} mm")
                }
                file.firstLayerExtrTemp?.let {
                    InfoLine("Nozzle temp:", "${it.roundInt()} °C")
                }
                file.firstLayerBedTemp?.let {
                    InfoLine("Bed temp:", "${it.roundInt()} °C")
                }
                val slicer = listOfNotNull(file.slicer, file.slicerVersion)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                if (slicer.isNotBlank()) {
                    InfoLine("Slicer:", slicer)
                }
                InfoLine("Size:", formatSize(file.size))
                file.printTime?.let {
                    InfoLine("Estimated time:", formatDuration(it))
                }
            }
        }
        Spacer(Modifier.height(dimens.spacing))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 4.4f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = onDelete,
                icon = "delete",
                label = "Delete",
                colorIndex = 2,
                iconSize = dimens.font * 1.8f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = onPrint,
                icon = "printer",
                label = "Print",
                colorIndex = 3,
                iconSize = dimens.font * 1.8f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = onCancel,
                icon = "cancel",
                label = "Cancel",
                colorIndex = 4,
                iconSize = dimens.font * 1.8f,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val dimens = LocalKsDimens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimens.font * 1.2f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KsText(
            text = label,
            size = dimens.font,
            color = KsColors.textDim,
            modifier = Modifier.weight(1f),
        )
        KsText(
            text = value,
            size = dimens.font,
            weight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* ------------------------------------------------------------------ */
/* Rename / move panel                                                 */
/* ------------------------------------------------------------------ */

@Composable
private fun RenameFilePanel(
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(dimens.font * 0.5f))
        KsText(
            "Rename/Move:",
            size = dimens.font * 1.2f,
            weight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(dimens.spacing))
        KsTextField(
            value = value,
            onValueChange = onValueChange,
            onDone = onSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 2.3f),
        )
        Spacer(Modifier.height(dimens.spacing))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = onSave,
                icon = "complete",
                label = "Save",
                colorIndex = 3,
                iconSize = dimens.font * 1.4f,
                fontSize = dimens.font * 0.9f,
                horizontal = true,
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 2.3f),
            )
            KsButton(
                onClick = onCancel,
                icon = "back",
                label = "Cancel",
                colorIndex = 4,
                iconSize = dimens.font * 1.4f,
                fontSize = dimens.font * 0.9f,
                horizontal = true,
                modifier = Modifier
                    .weight(1f)
                    .height(dimens.font * 2.3f),
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Helpers                                                             */
/* ------------------------------------------------------------------ */

private fun displayName(file: GcodeFile): String = file.displayName.gcodeDisplayName()

private fun fmt(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

private fun formatDate(modified: Double): String =
    if (modified > 0) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            .format(Date((modified * 1000).toLong()))
    } else {
        "unknown"
    }

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_000_000 -> String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
    bytes >= 1_000 -> String.format(Locale.US, "%.1f kB", bytes / 1_000.0)
    else -> "$bytes B"
}
