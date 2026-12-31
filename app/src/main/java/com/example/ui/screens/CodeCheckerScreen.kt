package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CodeTarget
import com.example.data.ValidationReport
import com.example.ui.components.ValidationBadgePill
import com.example.ui.components.ValidationIssueCard
import com.example.ui.theme.CodeCanvasBg
import com.example.ui.theme.CoralError
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

@Composable
fun CodeCheckerScreen(
    code: String,
    target: CodeTarget,
    report: ValidationReport?,
    onCodeChange: (String) -> Unit,
    onSelectTarget: (CodeTarget) -> Unit,
    onStripComments: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSaveCode: (String, CodeTarget) -> Unit,
    onFixWithAi: (String, CodeTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val limit = target.charLimit
    val usageFraction = (code.length.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val overLimit = code.length > limit

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Code Bug Checker",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Validates api.* calls, // comments, sounds, options, poses, blocks, braces, and Bloxd.io character limits offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(CodeTarget.WORLD_CODE, CodeTarget.CODE_BLOCK).forEach { t ->
                    val selected = t == target
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTarget(t) },
                        label = { Text(t.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VoxelEmeraldContainer,
                            selectedLabelColor = VoxelEmerald
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = VoxelEmerald.copy(alpha = 0.6f),
                            borderColor = SlateOutline
                        ),
                        modifier = Modifier.testTag("checker_mode_${t.name.lowercase()}")
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${code.length} / $limit chars",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (overLimit) CoralError else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (report != null) {
                            ValidationBadgePill(report = report)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { usageFraction },
                        color = if (overLimit) CoralError else VoxelEmerald,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = code,
                onValueChange = onCodeChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.checker_hint),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                },
                textStyle = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                minLines = 9,
                maxLines = 18,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VoxelEmerald,
                    unfocusedBorderColor = SlateOutline,
                    focusedContainerColor = CodeCanvasBg,
                    unfocusedContainerColor = CodeCanvasBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checker_code_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onStripComments,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checker_strip_comments_button"),
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.strip_comments), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopyCode(code) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checker_copy_button"),
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Copy", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSaveCode(code, target) },
                    modifier = Modifier.testTag("checker_save_button"),
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, stringResource(R.string.cd_save_snippet), modifier = Modifier.size(18.dp))
                }
            }
        }

        item {
            Button(
                onClick = { onFixWithAi(code, target) },
                enabled = code.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoxelEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checker_fix_ai_button")
            ) {
                Icon(Icons.Rounded.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (report != null && !report.isClean) {
                        "Fix ${report.errorCount + report.warningCount} Issue(s) with Bloxd AI"
                    } else {
                        "Review & Improve with Bloxd AI"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (report != null) {
            if (report.issues.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VoxelEmeraldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, VoxelEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = VoxelEmerald,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Zero issues found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VoxelEmerald
                                )
                                Text(
                                    text = "${report.detectedApiCalls} api.* call(s) across ${report.lineCount} line(s) match your Bloxd.io reference.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "Detected Issues (${report.issues.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(report.issues) { issue ->
                    ValidationIssueCard(issue = issue)
                }
            }
        }
    }
}
