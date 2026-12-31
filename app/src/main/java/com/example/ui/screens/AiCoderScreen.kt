package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloxdCodeValidator
import com.example.data.ChatMessageUi
import com.example.data.ChatRole
import com.example.data.CodeTarget
import com.example.ui.StreamingMessageState
import com.example.ui.components.RichBloxdMessage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.VoxelCyan
import com.example.ui.theme.VoxelCyanContainer
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

private data class StarterPrompt(
    val title: String,
    val subtitle: String,
    val target: CodeTarget,
    val prompt: String
)

private val STARTER_PROMPTS = listOf(
    StarterPrompt(
        title = "Double Jump",
        subtitle = "World Code • F8",
        target = CodeTarget.WORLD_CODE,
        prompt = "Make a simple double jump system for Bloxd.io World Code with a small particle puff and sound effect when jumping the second time."
    ),
    StarterPrompt(
        title = "Welcome & Starter Kit",
        subtitle = "World Code • F8",
        target = CodeTarget.WORLD_CODE,
        prompt = "Give every new player who joins a friendly colored welcome message, a sound effect, and a safe starter kit using exact Bloxd.io API names."
    ),
    StarterPrompt(
        title = "Teleport Pad",
        subtitle = "Code Block",
        target = CodeTarget.CODE_BLOCK,
        prompt = "Write a Code Block script that teleports the player who triggers it up 20 blocks above thisPos with a sound and particle burst."
    ),
    StarterPrompt(
        title = "Killstreak Reward",
        subtitle = "World Code • F8",
        target = CodeTarget.WORLD_CODE,
        prompt = "Create a killstreak reward system in World Code that broadcasts a message and plays a sound when a player reaches 3, 5, and 10 kills."
    ),
    StarterPrompt(
        title = "NPC Skin & Pose",
        subtitle = "Code Block",
        target = CodeTarget.CODE_BLOCK,
        prompt = "Write a Code Block script that turns the clicking player into the wizard NPC skin or switches their pose to sitting using official API names."
    )
)

@Composable
fun AiCoderScreen(
    messages: List<ChatMessageUi>,
    streaming: StreamingMessageState,
    codeTarget: CodeTarget,
    strictVerifyEnabled: Boolean,
    promptInput: String,
    indexedCount: Int,
    validator: BloxdCodeValidator,
    onSelectTarget: (CodeTarget) -> Unit,
    onToggleStrictVerify: () -> Unit,
    onPromptChange: (String) -> Unit,
    onSendPrompt: (String?) -> Unit,
    onStop: () -> Unit,
    onClearChat: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSaveCode: (String, CodeTarget) -> Unit,
    onOpenChecker: (String, CodeTarget) -> Unit,
    onFixCode: (String, CodeTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streaming.isActive, streaming.text.length / 80) {
        val total = messages.size + if (streaming.isActive) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.bloxd_coder_fg),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (indexedCount > 0) "$indexedCount API items loaded" else "Loading reference…",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = VoxelEmerald
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (strictVerifyEnabled) VoxelEmeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (strictVerifyEnabled) VoxelEmerald.copy(alpha = 0.5f) else SlateOutline
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleStrictVerify)
                    .testTag("strict_verify_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (strictVerifyEnabled) VoxelEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (strictVerifyEnabled) "Zero-Bug ON" else "Zero-Bug OFF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (strictVerifyEnabled) VoxelEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CodeTarget.entries.forEach { target ->
                val selected = target == codeTarget
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTarget(target) },
                    label = {
                        Text(
                            text = target.shortLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoxelEmeraldContainer,
                        selectedLabelColor = VoxelEmerald,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        selectedBorderColor = VoxelEmerald.copy(alpha = 0.6f),
                        borderColor = SlateOutline
                    ),
                    modifier = Modifier.testTag("target_chip_${target.name.lowercase()}")
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && !streaming.isActive) {
                EmptyCoderHero(
                    onStarterClick = { starter ->
                        onSelectTarget(starter.target)
                        onSendPrompt(starter.prompt)
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatMessageCard(
                            msg = msg,
                            validator = validator,
                            onCopyCode = onCopyCode,
                            onSaveCode = onSaveCode,
                            onOpenChecker = onOpenChecker,
                            onFixCode = onFixCode
                        )
                    }
                    if (streaming.isActive) {
                        item(key = "streaming_active") {
                            StreamingAssistantCard(
                                streaming = streaming,
                                target = codeTarget,
                                validator = validator,
                                onCopyCode = onCopyCode,
                                onSaveCode = onSaveCode,
                                onOpenChecker = onOpenChecker,
                                onFixCode = onFixCode
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.prompt_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VoxelEmerald,
                        unfocusedBorderColor = SlateOutline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendPrompt(null) }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prompt_input")
                )

                Surface(
                    shape = CircleShape,
                    color = if (streaming.isActive) MaterialTheme.colorScheme.errorContainer else VoxelEmerald,
                    modifier = Modifier
                        .size(50.dp)
                        .clickable(
                            onClick = {
                                if (streaming.isActive) onStop() else onSendPrompt(null)
                            }
                        )
                        .testTag(if (streaming.isActive) "stop_button" else "send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (streaming.isActive) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(
                                if (streaming.isActive) R.string.cd_stop_generation else R.string.cd_send_prompt
                            ),
                            tint = if (streaming.isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCoderHero(
    onStarterClick: (StarterPrompt) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = VoxelEmeraldContainer,
                    border = BorderStroke(1.dp, VoxelEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VoxelEmerald,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.empty_chat_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.empty_chat_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Quick Templates",
                    style = MaterialTheme.typography.titleSmall,
                    color = VoxelCyan,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(STARTER_PROMPTS) { starter ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clickable { onStarterClick(starter) }
                    .testTag("starter_${starter.title.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (starter.target == CodeTarget.CODE_BLOCK) VoxelCyanContainer else VoxelEmeraldContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = if (starter.target == CodeTarget.CODE_BLOCK) VoxelCyan else VoxelEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = starter.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = starter.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    msg: ChatMessageUi,
    validator: BloxdCodeValidator,
    onCopyCode: (String) -> Unit,
    onSaveCode: (String, CodeTarget) -> Unit,
    onOpenChecker: (String, CodeTarget) -> Unit,
    onFixCode: (String, CodeTarget) -> Unit
) {
    val isUser = msg.role == ChatRole.USER
    val isErr = msg.modelTag == "error"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = when {
                isUser -> VoxelEmeraldContainer
                isErr -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                1.dp,
                when {
                    isUser -> VoxelEmerald.copy(alpha = 0.45f)
                    isErr -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    else -> SlateOutline
                }
            ),
            modifier = Modifier.widthIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = if (isUser) "YOU • ${msg.target.shortLabel}" else "BLOXD CODER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isUser) VoxelEmerald else VoxelCyan
                    )
                    if (!isUser && msg.autoFixedCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = VoxelEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Auto-fixed ${msg.autoFixedCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = VoxelEmerald
                            )
                        }
                    }
                }
                if (isUser) {
                    Text(
                        text = msg.rawText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    RichBloxdMessage(
                        markdown = msg.rawText,
                        target = msg.target,
                        validator = validator,
                        onCopyCode = onCopyCode,
                        onSaveCode = onSaveCode,
                        onOpenChecker = onOpenChecker,
                        onFixCode = onFixCode
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantCard(
    streaming: StreamingMessageState,
    target: CodeTarget,
    validator: BloxdCodeValidator,
    onCopyCode: (String) -> Unit,
    onSaveCode: (String, CodeTarget) -> Unit,
    onOpenChecker: (String, CodeTarget) -> Unit,
    onFixCode: (String, CodeTarget) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, VoxelEmerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = VoxelEmerald
                )
                Text(
                    text = if (streaming.isRefining) {
                        "Auto-fixing ${streaming.autoFixedCount} detected issue(s)…"
                    } else {
                        "Writing verified Bloxd.io code…"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = VoxelEmerald
                )
            }
            if (streaming.text.isNotBlank()) {
                RichBloxdMessage(
                    markdown = streaming.text,
                    target = target,
                    validator = validator,
                    onCopyCode = onCopyCode,
                    onSaveCode = onSaveCode,
                    onOpenChecker = onOpenChecker,
                    onFixCode = onFixCode
                )
            }
        }
    }
}
