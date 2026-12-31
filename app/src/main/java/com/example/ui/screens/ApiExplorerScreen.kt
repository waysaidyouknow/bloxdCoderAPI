package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloxdReferenceCatalog
import com.example.data.DocEntry
import com.example.data.LoadState
import com.example.data.RefCategory
import com.example.ui.theme.CodeCanvasBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.VoxelCyan
import com.example.ui.theme.VoxelCyanContainer
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiExplorerScreen(
    catalogState: LoadState<BloxdReferenceCatalog>,
    selectedCategory: RefCategory,
    searchQuery: String,
    selectedDoc: DocEntry?,
    onSelectCategory: (RefCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenDoc: (DocEntry?) -> Unit,
    onCopyText: (String) -> Unit,
    onAskAi: (DocEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Bloxd.io API Reference",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Exact names extracted from your attached training prompt.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search methods, blocks, sounds, options…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("ref_clear_search_button")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VoxelCyan,
                    unfocusedBorderColor = SlateOutline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ref_search_input")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RefCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoxelCyanContainer,
                        selectedLabelColor = VoxelCyan
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        selectedBorderColor = VoxelCyan.copy(alpha = 0.6f),
                        borderColor = SlateOutline
                    ),
                    modifier = Modifier.testTag("ref_cat_${cat.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        when (catalogState) {
            is LoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VoxelEmerald)
                }
            }
            is LoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = catalogState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is LoadState.Success -> {
                val catalog = catalogState.data
                val entries = remember(catalog, selectedCategory, searchQuery) {
                    val base = buildCategoryEntries(catalog, selectedCategory)
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) base else base.filter {
                        it.name.lowercase().contains(q) ||
                            it.subtitle.lowercase().contains(q) ||
                            it.doc.lowercase().contains(q)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedCategory == RefCategory.BLOCKS) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = VoxelEmeraldContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, VoxelEmerald.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Variants: R=rot1..4  O=open/closed  H=top/bot/side  G=Growing  FG=FreshlyGrown  TB=TreeBase  TC=TreeCanopy  B=books1..6",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = VoxelEmerald,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "${entries.size} item(s) in ${selectedCategory.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    items(entries, key = { "${it.category.name}_${it.name}_${it.subtitle.take(12)}" }) { entry ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDoc(entry) }
                                .testTag("ref_entry_${entry.name.take(20).lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = VoxelCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.subtitle.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onCopyText(entry.copyValue) },
                                    modifier = Modifier.testTag("ref_copy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_code),
                                        tint = VoxelEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDoc != null) {
        ModalBottomSheet(
            onDismissRequest = { onOpenDoc(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = selectedDoc.category.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = VoxelEmerald
                )
                Text(
                    text = selectedDoc.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = VoxelCyan
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = CodeCanvasBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedDoc.doc.ifBlank { "Exact Bloxd.io identifier: \"${selectedDoc.name}\"" },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyText(selectedDoc.name) },
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.copy_name))
                    }
                    if (selectedDoc.copyValue != selectedDoc.name) {
                        OutlinedButton(
                            onClick = { onCopyText(selectedDoc.copyValue) },
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.copy_call))
                        }
                    }
                }
                Button(
                    onClick = { onAskAi(selectedDoc) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoxelEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ref_ask_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ask_ai_use), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun buildCategoryEntries(catalog: BloxdReferenceCatalog, category: RefCategory): List<DocEntry> {
    return when (category) {
        RefCategory.API -> catalog.apiMethods
        RefCategory.CALLBACKS -> catalog.callbacks
        RefCategory.BLOCKS -> catalog.blocks.map { b ->
            DocEntry(
                name = b.name,
                subtitle = if (b.meta.isNotEmpty()) "Meta variants: [${b.meta}]" else "Root block only",
                doc = if (b.meta.isNotEmpty()) {
                    "Block name: \"${b.name}\"\nVariant codes: [${b.meta}]\n\nExample root usage:\napi.setBlock(x, y, z, \"${b.name}\")"
                } else {
                    "Block name: \"${b.name}\"\nNo meta variants.\n\nExample:\napi.setBlock(x, y, z, \"${b.name}\")"
                },
                copyValue = "\"${b.name}\"",
                category = RefCategory.BLOCKS
            )
        }
        RefCategory.CLIENT_OPTS -> catalog.clientOptions
        RefCategory.ENTITY -> catalog.entitySettings
        RefCategory.MOBS -> catalog.mobSettings
        RefCategory.QTES -> catalog.qtes
        RefCategory.SOUNDS -> catalog.sounds.sounds.map { s ->
            DocEntry(
                name = s,
                subtitle = "Sound effect • playSound / broadcastSound",
                doc = "api.playSound(playerId, \"$s\", 1.0, 1.0)\n\napi.broadcastSound(\"$s\", 1.0, 1.0)",
                copyValue = "api.playSound(playerId, \"$s\", 1.0, 1.0)",
                category = RefCategory.SOUNDS
            )
        }
        RefCategory.SONGS -> catalog.sounds.songs.map { song ->
            DocEntry(
                name = song.name,
                subtitle = "Music track • Duration ${song.duration}",
                doc = "Play music for a player:\napi.setClientOption(playerId, \"music\", \"${song.name}\")\n\nStop music:\napi.setClientOption(playerId, \"music\", null)",
                copyValue = "api.setClientOption(playerId, \"music\", \"${song.name}\")",
                category = RefCategory.SONGS
            )
        }
        RefCategory.PARTICLES -> buildList {
            catalog.particles.textures.forEach { t ->
                add(
                    DocEntry(
                        name = t,
                        subtitle = "Particle texture",
                        doc = "api.playParticleEffect({\n  dir1: [-1, -1, -1],\n  dir2: [1, 1, 1],\n  pos1: [x, y, z],\n  pos2: [x + 1, y + 1, z + 1],\n  texture: \"$t\",\n  minLifeTime: 0.2,\n  maxLifeTime: 0.6,\n  manualEmitCount: 20\n})",
                        copyValue = "\"$t\"",
                        category = RefCategory.PARTICLES
                    )
                )
            }
            catalog.particles.presets.forEach { p ->
                add(
                    DocEntry(
                        name = p,
                        subtitle = "Particle presetId",
                        doc = "api.playParticleEffect({\n  presetId: \"$p\",\n  pos1: [x, y, z],\n  pos2: [x + 1, y + 1, z + 1]\n})",
                        copyValue = "presetId: \"$p\"",
                        category = RefCategory.PARTICLES
                    )
                )
            }
        }
        RefCategory.SKINS -> buildList {
            catalog.skins.poses.forEach { p ->
                add(
                    DocEntry(
                        name = p,
                        subtitle = "Player pose",
                        doc = "api.setPlayerPose(playerId, \"$p\")",
                        copyValue = "api.setPlayerPose(playerId, \"$p\")",
                        category = RefCategory.SKINS
                    )
                )
            }
            catalog.skins.npcSkins.forEach { npc ->
                add(
                    DocEntry(
                        name = npc,
                        subtitle = "NPC full-body skin (apply on head)",
                        doc = "api.changePlayerIntoSkin(playerId, \"head\", \"$npc\")",
                        copyValue = "api.changePlayerIntoSkin(playerId, \"head\", \"$npc\")",
                        category = RefCategory.SKINS
                    )
                )
            }
            catalog.skins.parts.forEach { (part, values) ->
                val partLower = part.lowercase()
                values.forEach { v ->
                    add(
                        DocEntry(
                            name = v,
                            subtitle = "Skin part: $partLower",
                            doc = "api.changePlayerIntoSkin(playerId, \"$partLower\", \"$v\")",
                            copyValue = "api.changePlayerIntoSkin(playerId, \"$partLower\", \"$v\")",
                            category = RefCategory.SKINS
                        )
                    )
                }
            }
        }
        RefCategory.ICONS -> buildList {
            catalog.icons.ingame.forEach { icon ->
                add(
                    DocEntry(
                        name = icon,
                        subtitle = "Bloxd native ingame icon",
                        doc = "api.sendMessage(playerId, [{ icon: \"$icon\" }, \" Hello!\"])",
                        copyValue = "{ icon: \"$icon\" }",
                        category = RefCategory.ICONS
                    )
                )
            }
            catalog.icons.fontAwesome.forEach { icon ->
                add(
                    DocEntry(
                        name = icon,
                        subtitle = "Font Awesome icon",
                        doc = "api.sendMessage(playerId, [{ icon: \"$icon\" }, \" Hello!\"])",
                        copyValue = "{ icon: \"$icon\" }",
                        category = RefCategory.ICONS
                    )
                )
            }
        }
        RefCategory.GUIDES -> listOf(
            DocEntry(
                name = "Code Blocks & Boards",
                subtitle = "Globals: myId, playerId, thisPos, ownerDbId",
                doc = catalog.codeApiNotes.take(4000),
                copyValue = "thisPos",
                category = RefCategory.GUIDES
            ),
            DocEntry(
                name = "Mesh Entities & Throwables",
                subtitle = "3D server-synced objects and bone attachments",
                doc = catalog.meshNotes.take(4000),
                copyValue = "api.attemptCreateMeshEntity",
                category = RefCategory.GUIDES
            ),
            DocEntry(
                name = "AI Training Rules & Changelog",
                subtitle = "Full bundled API train prompt guiding Bloxd Coder",
                doc = catalog.trainingPrompt,
                copyValue = catalog.trainingPrompt,
                category = RefCategory.GUIDES
            )
        )
    }
}
