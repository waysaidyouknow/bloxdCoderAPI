package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BloxdCodeValidator
import com.example.data.CodeMarkdownParser
import com.example.data.CodeTarget
import com.example.data.MessageSegment
import com.example.ui.theme.CodeApiCall
import com.example.ui.theme.CodeCanvasBg
import com.example.ui.theme.CodeCommentBad
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeNumber
import com.example.ui.theme.CodeString
import com.example.ui.theme.CoralError
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.VoxelCyan
import com.example.ui.theme.VoxelEmerald

@Composable
fun RichBloxdMessage(
    markdown: String,
    target: CodeTarget,
    validator: BloxdCodeValidator?,
    onCopyCode: (String) -> Unit,
    onSaveCode: (String, CodeTarget) -> Unit,
    onOpenChecker: (String, CodeTarget) -> Unit,
    onFixCode: (String, CodeTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = remember(markdown, target) {
        CodeMarkdownParser.parseSegments(markdown, validator, target)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.Text -> FormattedProseBlock(segment.content)
                is MessageSegment.CodeBlock -> BloxdCodeCard(
                    code = segment.code,
                    language = segment.language,
                    report = segment.report,
                    onCopy = { onCopyCode(segment.code) },
                    onSave = { onSaveCode(segment.code, target) },
                    onOpenChecker = { onOpenChecker(segment.code, target) },
                    onFix = { onFixCode(segment.code, target) }
                )
            }
        }
    }
}

@Composable
private fun FormattedProseBlock(text: String) {
    val styled = remember(text) { formatInlineMarkdown(text) }
    Text(
        text = styled,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun BloxdCodeCard(
    code: String,
    language: String,
    report: com.example.data.ValidationReport?,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onOpenChecker: () -> Unit,
    onFix: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highlighted = remember(code) { highlightBloxdJs(code) }
    val lineCount = remember(code) { code.lines().size }
    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = CodeCanvasBg,
        border = BorderStroke(
            1.dp,
            if (report != null && report.errorCount > 0) CoralError.copy(alpha = 0.5f) else SlateOutline
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = VoxelCyan
                )
                Spacer(Modifier.width(8.dp))
                if (report != null) {
                    ValidationBadgePill(report = report)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpenChecker,
                    modifier = Modifier.testTag("code_card_check_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = stringResource(R.string.cd_open_checker),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("code_card_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.cd_save_snippet),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("code_card_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_code),
                        tint = VoxelEmerald,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(end = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    for (line in 1..lineCount) {
                        Text(
                            text = line.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }
                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (report != null && (report.errorCount > 0 || report.warningCount > 0)) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = report.issues.first().title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.errorCount > 0) CoralError else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    TextButton(
                        onClick = onFix,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = VoxelEmerald),
                        modifier = Modifier.testTag("code_card_fix_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(text = stringResource(R.string.fix_with_ai))
                    }
                }
            }
        }
    }
}

private val keywordRegex = Regex("""\b(function|const|let|var|if|else|for|while|return|true|false|null|undefined|new|break|continue|try|catch|of|in)\b""")
private val apiRegex = Regex("""\b(api\.[A-Za-z_][A-Za-z0-9_]*|myId|playerId|thisPos|ownerDbId)\b""")
private val stringRegex = Regex("""("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`)""")
private val numberRegex = Regex("""\b\d+(\.\d+)?\b""")
private val badCommentRegex = Regex("""//[^\n]*""")

private fun highlightBloxdJs(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    keywordRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeKeyword, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
    }
    numberRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeNumber), m.range.first, m.range.last + 1)
    }
    apiRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeApiCall, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
    }
    stringRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeString), m.range.first, m.range.last + 1)
    }
    badCommentRegex.findAll(code).forEach { m ->
        addStyle(SpanStyle(color = CodeCommentBad), m.range.first, m.range.last + 1)
    }
}

private val boldRegex = Regex("""\*\*([^*]+)\*\*""")
private val inlineCodeRegex = Regex("""`([^`]+)`""")

private fun formatInlineMarkdown(raw: String): AnnotatedString {
    val cleanLines = raw.lines().joinToString("\n") { line ->
        line.replace(Regex("""^#{1,4}\s+"""), "")
    }
    val sb = StringBuilder()
    val spans = mutableListOf<Triple<Int, Int, SpanStyle>>()

    var i = 0
    while (i < cleanLines.length) {
        val boldMatch = boldRegex.matchAt(cleanLines, i)
        if (boldMatch != null) {
            val start = sb.length
            sb.append(boldMatch.groupValues[1])
            spans += Triple(start, sb.length, SpanStyle(fontWeight = FontWeight.Bold))
            i = boldMatch.range.last + 1
            continue
        }
        val codeMatch = inlineCodeRegex.matchAt(cleanLines, i)
        if (codeMatch != null) {
            val start = sb.length
            sb.append(codeMatch.groupValues[1])
            spans += Triple(
                start,
                sb.length,
                SpanStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = VoxelCyan,
                    background = CodeCanvasBg.copy(alpha = 0.8f)
                )
            )
            i = codeMatch.range.last + 1
            continue
        }
        sb.append(cleanLines[i])
        i++
    }

    return buildAnnotatedString {
        append(sb.toString())
        spans.forEach { (start, end, style) ->
            addStyle(style, start, end)
        }
    }
}
