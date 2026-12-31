package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ValidationIssue
import com.example.data.ValidationReport
import com.example.data.ValidationSeverity
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AmberWarnContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

@Composable
fun ValidationBadgePill(
    report: ValidationReport,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon, text) = when {
        report.errorCount > 0 -> Quad(
            CoralErrorContainer,
            CoralError,
            Icons.Rounded.ErrorOutline,
            "${report.errorCount} ${if (report.errorCount == 1) "error" else "errors"}"
        )
        report.warningCount > 0 -> Quad(
            AmberWarnContainer,
            AmberWarn,
            Icons.Rounded.WarningAmber,
            "${report.warningCount} ${if (report.warningCount == 1) "warning" else "warnings"}"
        )
        else -> Quad(
            VoxelEmeraldContainer,
            VoxelEmerald,
            Icons.Rounded.CheckCircle,
            "Verified clean"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = fg
            )
        }
    }
}

@Composable
fun ValidationIssueCard(
    issue: ValidationIssue,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (issue.severity) {
        ValidationSeverity.ERROR -> Triple(CoralErrorContainer, CoralError, Icons.Rounded.ErrorOutline)
        ValidationSeverity.WARNING -> Triple(AmberWarnContainer, AmberWarn, Icons.Rounded.WarningAmber)
        ValidationSeverity.INFO -> Triple(InfoBlueContainer, InfoBlue, Icons.Rounded.Info)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bg.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "L${issue.line}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = fg
                    )
                    Text(
                        text = issue.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = issue.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!issue.suggestion.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VoxelEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = issue.suggestion,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = VoxelEmerald
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
