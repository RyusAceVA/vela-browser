package io.github.velabrowser.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.expressivekit.components.ExpressiveCtaButton
import io.github.expressivekit.components.ExpressiveEdgePosition
import io.github.expressivekit.components.ExpressiveProgressiveEdgeBlur
import io.github.expressivekit.components.ExpressiveSectionHeader
import io.github.expressivekit.components.SegmentedListCard
import io.github.expressivekit.components.TonalIconBadge
import io.github.expressivekit.tokens.ExpressiveShapes
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.extensions.ExtensionKind
import io.github.velabrowser.extensions.ExtensionRepository
import io.github.velabrowser.extensions.VelaExtension

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExtensionsScreen(
    controller: BrowserController,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var showCreateScriptDialog by remember { mutableStateOf(false) }
    var inspectExtension by remember { mutableStateOf<VelaExtension?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "extension"
            context.contentResolver.openInputStream(uri)?.use { stream ->
                if (fileName.endsWith(".js", ignoreCase = true)) {
                    val code = stream.bufferedReader().readText()
                    val ext = ExtensionRepository.parseUserscript(code, fileName.removeSuffix(".user.js").removeSuffix(".js"))
                    controller.addExtension(ext)
                } else {
                    val result = ExtensionRepository.parseExtensionArchive(stream, fileName)
                    result.onSuccess { controller.addExtension(it) }
                        .onFailure { controller.notify(it.message ?: "Archive invalide") }
                }
            }
        }.onFailure {
            controller.notify("Impossible de lire le fichier d'extension")
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalIconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
                Column(Modifier.weight(1f)) {
                    Text("Extensions", style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(
                        "WebExtensions (.zip / .crx / .xpi) & Userscripts (.user.js)",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Box(Modifier.weight(1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Surface(
                            shape = ExpressiveShapes.HeroCard,
                            color = cs.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "Installer une extension",
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = cs.onSecondaryContainer,
                                )
                                Text(
                                    "Importez une archive WebExtension (Manifest V2/V3) ou un script .user.js depuis votre téléphone, ou écrivez votre propre script.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveCtaButton(
                                        text = "Importer fichier",
                                        icon = Icons.Rounded.FileOpen,
                                        onClick = { filePicker.launch(arrayOf("*/*")) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    ExpressiveCtaButton(
                                        text = "Nouveau script",
                                        icon = Icons.Rounded.Code,
                                        tonal = true,
                                        onClick = { showCreateScriptDialog = true },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ExpressiveSectionHeader(
                            title = "Extensions installées (${controller.extensions.size})",
                            subtitle = "100 % locales, code inspectable, sans boutique forcée",
                            modifier = Modifier.padding(horizontal = 0.dp),
                        )
                    }

                    itemsIndexed(controller.extensions, key = { _, e -> e.id }) { idx, ext ->
                        SegmentedListCard(
                            index = idx,
                            count = controller.extensions.size,
                            onClick = { inspectExtension = ext },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TonalIconBadge(
                                    icon = if (ext.kind == ExtensionKind.WEB_EXTENSION) Icons.Rounded.Extension else Icons.Rounded.Code,
                                    accentColor = if (ext.enabled) cs.primary else cs.outline,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = ext.name,
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ext.kind.label} · v${ext.version}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.primary,
                                    )
                                    if (ext.description.isNotBlank()) {
                                        Text(
                                            text = ext.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (!ext.isBuiltIn) {
                                    IconButton(onClick = { controller.deleteExtension(ext.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer")
                                    }
                                }
                                Switch(
                                    checked = ext.enabled,
                                    onCheckedChange = { controller.toggleExtension(ext.id, it) },
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }

                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.TOP,
                    height = 20.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                ExpressiveProgressiveEdgeBlur(
                    edge = ExpressiveEdgePosition.BOTTOM,
                    height = 32.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    if (showCreateScriptDialog) {
        CreateUserscriptDialog(
            onDismiss = { showCreateScriptDialog = false },
            onSave = { code ->
                controller.addExtension(ExtensionRepository.parseUserscript(code))
                showCreateScriptDialog = false
            },
        )
    }

    inspectExtension?.let { ext ->
        val previewCode = ext.contentScripts.joinToString("\n\n") { csItem ->
            buildString {
                append("// Matches: ${csItem.matches.joinToString()}\n")
                if (csItem.cssCode.isNotBlank()) append("/* CSS */\n${csItem.cssCode}\n")
                if (csItem.jsCode.isNotBlank()) append("/* JS */\n${csItem.jsCode}")
            }
        }
        AlertDialog(
            onDismissRequest = { inspectExtension = null },
            title = { Text("${ext.name} (v${ext.version})") },
            text = {
                Text(
                    text = previewCode.take(1500),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )
            },
            confirmButton = {
                TextButton(onClick = { inspectExtension = null }) { Text("Fermer") }
            },
        )
    }
}

@Composable
private fun CreateUserscriptDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var code by remember {
        mutableStateOf(
            """
            // ==UserScript==
            // @name Mon Script Perso
            // @version 1.0
            // @description Exemple de script utilisateur
            // @match <all_urls>
            // @run-at document-end
            // ==/UserScript==

            GM_addStyle('body { scroll-behavior: smooth; }');
            """.trimIndent(),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Créer un Userscript") },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                minLines = 8,
                maxLines = 14,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (code.isNotBlank()) onSave(code) }) { Text("Installer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
