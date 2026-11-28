package com.ackep.klipperphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ackep.klipperphone.data.PrinterUiState
import com.ackep.klipperphone.data.UpdateProgram
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsDialog
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun UpdateScreen(
    state: PrinterUiState,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onFullUpdate: () -> Unit,
    onUpdate: (String) -> Unit,
    onRestart: (String) -> Unit,
    onRecover: (String, Boolean) -> Unit,
    onDismissProgress: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    var detailsProgram by remember { mutableStateOf<UpdateProgram?>(null) }
    var recoveryProgram by remember { mutableStateOf<UpdateProgram?>(null) }
    var confirmFull by remember { mutableStateOf(false) }
    val status = state.updateStatus

    LaunchedEffect(Unit) { onLoad() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 3.4f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { confirmFull = true },
                icon = "arrow-up",
                label = "Full Update",
                colorIndex = 1,
                horizontal = true,
                iconSize = dimens.font * 1.3f,
                enabled = !status.loading && !state.updateProgress.active,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = onRefresh,
                icon = "arrow-down",
                label = "Refresh",
                colorIndex = 3,
                horizontal = true,
                iconSize = dimens.font * 1.3f,
                enabled = !status.loading && !state.updateProgress.active,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(dimens.font * 0.5f))

        when {
            status.loading -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    KsText("Checking for updates, please wait...", size = dimens.font)
                }
            }
            !status.available -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    KsText(
                        status.error.ifBlank { "Not working or not configured" },
                        size = dimens.font,
                        color = KsColors.warning,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        modifier = Modifier.padding(dimens.font),
                    )
                }
            }
            status.programs.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    KsText("No update information available", size = dimens.font, color = KsColors.textDim)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacing),
                ) {
                    items(status.programs, key = { it.id }) { program ->
                        UpdateRow(
                            program = program,
                            onDetails = {
                                if (program.isValid && !program.isDirty) {
                                    detailsProgram = program
                                } else {
                                    recoveryProgram = program
                                }
                            },
                            onRestart = { onRestart(program.id) },
                            onUpdate = { onUpdate(program.id) },
                        )
                    }
                }
            }
        }
    }

    detailsProgram?.let { program ->
        UpdateDetailsDialog(
            program = program,
            onUpdate = {
                detailsProgram = null
                onUpdate(program.id)
            },
            onRecover = {
                detailsProgram = null
                recoveryProgram = program
            },
            onDismiss = { detailsProgram = null },
        )
    }

    recoveryProgram?.let { program ->
        RecoveryDialog(
            program = program,
            onRecover = { hard ->
                recoveryProgram = null
                onRecover(program.id, hard)
            },
            onDismiss = { recoveryProgram = null },
        )
    }

    if (confirmFull) {
        ConfirmDialog(
            message = "Perform a full upgrade?\n\nKlipper, Moonraker, the system and all clients may restart.",
            confirmLabel = "Full Update",
            onConfirm = {
                confirmFull = false
                onFullUpdate()
            },
            onDismiss = { confirmFull = false },
            danger = true,
        )
    }

    if (state.updateProgress.active) {
        UpdateProgressDialog(
            message = state.updateProgress.message.ifBlank { "Updating..." },
            complete = state.updateProgress.complete,
            error = state.updateProgress.error,
            onDismiss = onDismissProgress,
        )
    }
}

@Composable
private fun UpdateRow(
    program: UpdateProgram,
    onDetails: () -> Unit,
    onRestart: () -> Unit,
    onUpdate: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    val shape = if (KsColors.squareButtons) RoundedCornerShape(0.dp)
    else RoundedCornerShape(dimens.font * 0.35f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KsColors.listBg)
            .padding(horizontal = dimens.font * 0.6f, vertical = dimens.font * 0.35f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KsIcon("refresh", dimens.font * 1.5f)
        Column(Modifier.weight(1f).padding(start = dimens.font * 0.5f)) {
            KsText(program.name, size = dimens.font, weight = FontWeight.Bold)
            KsText(
                versionLine(program),
                size = dimens.font * 0.8f,
                color = KsColors.textDim,
                maxLines = 2,
            )
        }
        if (program.canRestart) {
            KsButton(
                onClick = onRestart,
                icon = "refresh",
                label = "Restart",
                colorIndex = 2,
                horizontal = true,
                fontSize = dimens.font * 0.82f,
                iconSize = dimens.font * 1.1f,
                modifier = Modifier
                    .width(dimens.font * 7.4f)
                    .height(dimens.font * 2.8f),
            )
            Spacer(Modifier.width(dimens.spacing))
        }
        val statusLabel = when {
            !program.isValid || program.isDirty -> "Invalid"
            program.needsUpdate -> "Update"
            else -> "Up To Date"
        }
        val enabled = (program.needsUpdate || !program.isValid || program.isDirty)
        KsButton(
            onClick = {
                if (enabled) onDetails() else Unit
            },
            label = statusLabel,
            colorIndex = if (enabled) 3 else null,
            enabled = enabled,
            fontSize = dimens.font * 0.82f,
            modifier = Modifier
                .width(dimens.font * 8.5f)
                .height(dimens.font * 2.8f),
        )
    }
}

@Composable
private fun UpdateDetailsDialog(
    program: UpdateProgram,
    onUpdate: () -> Unit,
    onRecover: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    KsDialog(onDismiss = onDismiss, title = "Update") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = dimens.font * 19f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.font * 0.4f),
        ) {
            if (!program.isValid || program.isDirty) {
                KsText(
                    "Do you want to recover ${program.name}?",
                    size = dimens.font,
                    weight = FontWeight.Bold,
                )
            } else if (program.id == "system") {
                KsText(
                    "${program.packageCount} package(s) will be updated:",
                    size = dimens.font,
                    weight = FontWeight.Bold,
                )
                for (packageName in program.packageList) {
                    KsText("• $packageName", size = dimens.font * 0.9f, maxLines = 1)
                }
            } else if (program.commitsBehind.isNotEmpty()) {
                KsText(
                    "Outdated by ${program.commitsBehind.size} commit(s):",
                    size = dimens.font,
                    weight = FontWeight.Bold,
                )
                for (commit in program.commitsBehind) {
                    Column(Modifier.padding(vertical = dimens.font * 0.2f)) {
                        KsText(commit.subject, size = dimens.font * 0.95f, weight = FontWeight.Bold)
                        KsText("${commit.author}", size = dimens.font * 0.78f, color = KsColors.textDim)
                        KsText(commit.message, size = dimens.font * 0.78f, maxLines = 4)
                    }
                }
            } else {
                KsText(
                    "${program.name} will be updated to version: ${program.remoteVersion}",
                    size = dimens.font,
                    weight = FontWeight.Bold,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = dimens.font * 0.8f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            if (!program.isValid || program.isDirty) {
                KsButton(
                    onClick = onRecover,
                    label = "Recover",
                    colorIndex = 2,
                    modifier = Modifier.weight(1f).height(dimens.font * 3.2f),
                )
            } else {
                KsButton(
                    onClick = onUpdate,
                    label = "Update",
                    colorIndex = 1,
                    modifier = Modifier.weight(1f).height(dimens.font * 3.2f),
                )
            }
            KsButton(
                onClick = onDismiss,
                label = "Cancel",
                colorIndex = 2,
                modifier = Modifier.weight(1f).height(dimens.font * 3.2f),
            )
        }
    }
}

@Composable
private fun RecoveryDialog(
    program: UpdateProgram,
    onRecover: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    KsDialog(onDismiss = onDismiss, title = "Recover") {
        KsText(
            "Do you want to recover ${program.name}?\n\n" +
                "Hard recovery discards local changes. Soft recovery keeps them.",
            size = dimens.font,
            maxLines = 4,
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = dimens.font * 0.7f),
            verticalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { onRecover(true) },
                label = "Recover Hard",
                colorIndex = 2,
                modifier = Modifier.fillMaxWidth().height(dimens.font * 3.2f),
            )
            KsButton(
                onClick = { onRecover(false) },
                label = "Recover Soft",
                colorIndex = 1,
                modifier = Modifier.fillMaxWidth().height(dimens.font * 3.2f),
            )
            KsButton(
                onClick = onDismiss,
                label = "Cancel",
                colorIndex = null,
                modifier = Modifier.fillMaxWidth().height(dimens.font * 3.2f),
            )
        }
    }
}

@Composable
private fun UpdateProgressDialog(
    message: String,
    complete: Boolean,
    error: Boolean,
    onDismiss: () -> Unit,
) {
    val dimens = LocalKsDimens.current
    KsDialog(
        onDismiss = { if (complete || error) onDismiss() },
        title = "Update",
    ) {
        KsText(
            message,
            size = dimens.font,
            maxLines = 6,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = dimens.font * 0.3f),
        )
        if (complete || error) {
            KsButton(
                onClick = onDismiss,
                label = if (error) "Close" else "Done",
                colorIndex = if (error) 2 else 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimens.font * 3.2f)
                    .padding(top = dimens.font * 0.6f),
            )
        }
    }
}

private fun versionLine(program: UpdateProgram): String = when {
    program.id == "system" -> "${program.packageCount} package(s)"
    program.version.isBlank() -> program.remoteVersion.ifBlank { "-" }
    program.remoteVersion.isBlank() || program.remoteVersion == program.version ->
        program.version
    else -> "${program.version}  →  ${program.remoteVersion}"
}
