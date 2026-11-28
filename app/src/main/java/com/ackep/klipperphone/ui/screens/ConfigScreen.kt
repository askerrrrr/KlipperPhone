package com.ackep.klipperphone.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.ackep.klipperphone.data.StorageAccess
import com.ackep.klipperphone.ui.KsColors
import com.ackep.klipperphone.ui.LocalKsDimens
import com.ackep.klipperphone.ui.components.ConfirmDialog
import com.ackep.klipperphone.ui.components.KsButton
import com.ackep.klipperphone.ui.components.KsIcon
import com.ackep.klipperphone.ui.components.KsText

@Composable
fun ConfigScreen(
    configPath: String,
    onGetText: () -> String,
    onGetEditUri: () -> Uri?,
    onReload: () -> String?,
    onReset: () -> String?,
    onImport: (String) -> String?,
) {
    val dimens = LocalKsDimens.current
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var accessState by remember { mutableStateOf(StorageAccess.hasAccess(context)) }

    fun report(message: String, error: Boolean = false) {
        status = message
        statusIsError = error
    }

    fun launchEditor() {
        val uri = onGetEditUri()
        if (uri == null) {
            report("Unable to open the configuration file", error = true)
            return
        }
        fun intent(action: String): Intent = Intent(action).apply {
            setDataAndType(uri, "text/plain")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            clipData = ClipData.newRawUri("KlipperPhone.conf", uri)
        }
        val chooser = Intent.createChooser(intent(Intent.ACTION_EDIT), "Edit KlipperPhone.conf")
        try {
            context.startActivity(chooser)
            report("Opened in an external editor. Press Reload after returning.")
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent.createChooser(intent(Intent.ACTION_VIEW), "Edit KlipperPhone.conf")
                )
                report("Opened in an external viewer. Press Reload after returning.")
            } catch (_: Exception) {
                report("No text editor found. Install a text editor to edit the file.", error = true)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        accessState = StorageAccess.hasAccess(context)
        if (granted) {
            val error = onReload()
            if (error == null) report("Storage access granted and configuration applied.")
            else report(error, error = true)
        } else {
            report("Storage access denied. Enable it in Android settings.", error = true)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text == null) {
            report("Unable to read the selected file", error = true)
            return@rememberLauncherForActivityResult
        }
        val error = onImport(text)
        if (error == null) report("Configuration imported and applied.")
        else report(error, error = true)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                it.write(onGetText())
            }
        }.isSuccess
        if (ok) report("Configuration exported.")
        else report("Unable to export the configuration", error = true)
    }

    fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
            try {
                context.startActivity(intent)
                report("Grant all files access, then press Reload.")
            } catch (_: Exception) {
                report("Unable to open the storage access settings.", error = true)
            }
        } else {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimens.spacing),
        verticalArrangement = Arrangement.spacedBy(dimens.spacing),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KsIcon("file", dimens.font * 2.2f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = dimens.font * 0.6f)
            ) {
                KsText(
                    "KlipperPhone.conf",
                    size = dimens.font * 1.2f,
                    weight = FontWeight.Bold,
                )
                KsText(
                    configPath,
                    size = dimens.font * 0.72f,
                    color = KsColors.textDim,
                    maxLines = 2,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 3.8f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { launchEditor() },
                icon = "edit",
                label = "Edit",
                colorIndex = 1,
                iconSize = dimens.font * 1.5f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = {
                    accessState = StorageAccess.hasAccess(context)
                    val error = onReload()
                    if (error == null) report("Configuration reloaded and applied.")
                    else report(error, error = true)
                },
                icon = "refresh",
                label = "Reload",
                colorIndex = 4,
                iconSize = dimens.font * 1.5f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = { confirmReset = true },
                icon = "delete",
                label = "Reset",
                colorIndex = 2,
                iconSize = dimens.font * 1.5f,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimens.font * 3.8f),
            horizontalArrangement = Arrangement.spacedBy(dimens.spacing),
        ) {
            KsButton(
                onClick = { importLauncher.launch(arrayOf("text/plain", "text/*", "application/octet-stream")) },
                icon = "arrow-down",
                label = "Import",
                colorIndex = 3,
                iconSize = dimens.font * 1.5f,
                modifier = Modifier.weight(1f),
            )
            KsButton(
                onClick = { exportLauncher.launch("KlipperPhone.conf") },
                icon = "arrow-up",
                label = "Export",
                colorIndex = 4,
                iconSize = dimens.font * 1.5f,
                modifier = Modifier.weight(1f),
            )
            if (!accessState) {
                KsButton(
                    onClick = { requestStorageAccess() },
                    icon = "warning",
                    label = "Access",
                    colorIndex = 2,
                    iconSize = dimens.font * 1.5f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (status.isNotBlank()) {
            KsText(
                status,
                size = dimens.font * 0.82f,
                color = if (statusIsError) KsColors.error else KsColors.echo,
                maxLines = 3,
            )
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            message = "Replace the current configuration with the default template?",
            confirmLabel = "Reset",
            onConfirm = {
                val error = onReset()
                if (error == null) report("Default configuration restored and applied.")
                else report(error, error = true)
            },
            onDismiss = { confirmReset = false },
            danger = true,
        )
    }
}
