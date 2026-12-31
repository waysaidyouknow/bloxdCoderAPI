package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloxdReferenceCatalog
import com.example.data.LoadState
import com.example.ui.theme.CodeCanvasBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.VoxelCyan
import com.example.ui.theme.VoxelCyanContainer
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainPromptScreen(
    draftPrompt: String,
    isCustomPrompt: Boolean,
    hasUnsavedChanges: Boolean,
    catalogState: LoadState<BloxdReferenceCatalog>,
    liveSystemPreview: String,
    onDraftChange: (String) -> Unit,
    onSavePrompt: () -> Unit,
    onResetPrompt: () -> Unit,
    onImportTxt: () -> Unit,
    onCopyPrompt: (String) -> Unit,
    onCopyFullApiPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPreview by remember { mutableStateOf(false) }
    val catalog = (catalogState as? LoadState.Success)?.data

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.train_prompt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.train_prompt_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isCustomPrompt) VoxelCyanContainer.copy(alpha = 0.7f) else VoxelEmeraldContainer.copy(alpha = 0.7f),
                border = BorderStroke(
                    1.dp,
                    if (isCustomPrompt) VoxelCyan.copy(alpha = 0.45f) else VoxelEmerald.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCustomPrompt) Icons.Rounded.Tune else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isCustomPrompt) VoxelCyan else VoxelEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isCustomPrompt) "Custom API Train Prompt Active" else "Bundled V2 API Train Prompt Active",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCustomPrompt) VoxelCyan else VoxelEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${draftPrompt.length} chars",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (catalog != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PromptStatChip("${catalog.apiMethods.size} APIs")
                            PromptStatChip("${catalog.callbacks.size} Callbacks")
                            PromptStatChip("${catalog.blocks.size} Blocks")
                            PromptStatChip("${catalog.clientOptions.size} Opts")
                            PromptStatChip("${catalog.sounds.sounds.size} Sounds")
                            PromptStatChip("${catalog.sounds.songs.size} Songs")
                            PromptStatChip("${catalog.particles.textures.size + catalog.particles.presets.size} Particles")
                            PromptStatChip("${catalog.mobSettings.size} Mob Settings")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onImportTxt,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("train_import_txt_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.import_txt), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopyPrompt(draftPrompt) },
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("train_copy_prompt_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_prompt), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetPrompt,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.testTag("train_reset_prompt_button")
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_prompt),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = draftPrompt,
                onValueChange = onDraftChange,
                label = { Text("Active API Train Prompt (sent in full to Gemini)") },
                textStyle = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                minLines = 12,
                maxLines = 24,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VoxelEmerald,
                    unfocusedBorderColor = SlateOutline,
                    focusedContainerColor = CodeCanvasBg,
                    unfocusedContainerColor = CodeCanvasBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("train_prompt_input")
            )
        }

        item {
            Button(
                onClick = onSavePrompt,
                enabled = hasUnsavedChanges && draftPrompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoxelEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("train_save_prompt_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hasUnsavedChanges) "Save & Apply to Bloxd AI" else "Saved & Active",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryBooks,
                            contentDescription = null,
                            tint = VoxelCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Full API Train Prompt Export",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Copy the complete combined prompt containing your rules, changelog, and every official Bloxd.io API method, callback, block, sound, song, option, particle, skin, and icon list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onCopyFullApiPrompt,
                        border = BorderStroke(1.dp, VoxelCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("train_copy_full_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = VoxelCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.copy_full_api_prompt),
                            color = VoxelCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPreview = !showPreview }
                    .testTag("train_preview_toggle")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live System Prompt Preview (${liveSystemPreview.length} chars)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showPreview) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = CodeCanvasBg,
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = liveSystemPreview.take(8000) +
                                        if (liveSystemPreview.length > 8000) "\n… (${liveSystemPreview.length - 8000} more chars sent to Gemini)" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptStatChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, SlateOutline)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
