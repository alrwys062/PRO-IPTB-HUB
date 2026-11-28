package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HistoryEntity
import com.example.model.CheckStatus
import com.example.model.ResultRow
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TableHeaderBg
import com.example.ui.theme.TableRowAltBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NeonBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCyan.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.28f),
                        radius = size.maxDimension * 0.50f
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.15f, size.height * 0.28f)
                )
            },
        content = content
    )
}

@Composable
fun GlassNeonCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    GlassCardElevated,
                    GlassCardBg
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.40f),
                    GlassBorderSubtle
                )
            ),
            shape = shape
        )
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .padding(16.dp)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun NeonInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    isMonospace: Boolean = false,
    accentColor: Color = NeonCyan,
    tag: String = "neon_input"
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = TextMuted, style = MaterialTheme.typography.bodySmall) }
        } else null,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = if (isMonospace) {
            MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, color = TextPrimary)
        } else {
            MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = Color(0xFF28354E),
            focusedLabelColor = accentColor,
            unfocusedLabelColor = TextSecondary,
            cursorColor = accentColor,
            focusedContainerColor = Color(0x990A101E),
            unfocusedContainerColor = Color(0x800A101E)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
fun NeonPillButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(NeonCyan, NeonViolet),
    contentColor: Color = Color(0xFF04111E),
    enabled: Boolean = true,
    tag: String = "neon_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFF1E293B),
            disabledContentColor = TextMuted
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(gradientColors)
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF1E293B)))
                    },
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ProgressStatusPanel(
    isRunning: Boolean,
    progress: Float,
    statusMessage: String,
    accentColor: Color
) {
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "progressAnim")
    AnimatedVisibility(visible = isRunning) {
        GlassNeonCard(accentColor = accentColor, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = statusMessage.ifBlank { "جاري المعالجة..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accentColor,
                trackColor = Color(0xFF1E293B),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
fun SummaryStatsRow(
    onlineCount: Int,
    slowCount: Int,
    offlineCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatBadgeChip("✅ ناجح", onlineCount, NeonEmerald, Modifier.weight(1f))
        StatBadgeChip("⚠️ بطيء", slowCount, NeonAmber, Modifier.weight(1f))
        StatBadgeChip("❌ فشل", offlineCount, NeonCrimson, Modifier.weight(1f))
    }
}

@Composable
private fun StatBadgeChip(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ResultsDataTable(
    rows: List<ResultRow>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) return

    GlassNeonCard(accentColor = accentColor, modifier = modifier.fillMaxWidth()) {
        Text(
            text = "جدول النتائج (${rows.size})",
            style = MaterialTheme.typography.titleSmall,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(10.dp))

        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                .horizontalScroll(scrollState)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .background(TableHeaderBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الحالة", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(62.dp))
                Text("الاستجابة", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(78.dp))
                Text("القناة / العنصر", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(175.dp))
                Text("التفاصيل", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(210.dp))
            }
            HorizontalDivider(color = GlassBorderSubtle)

            rows.forEachIndexed { index, row ->
                val rowBg = if (index % 2 == 1) TableRowAltBg else Color.Transparent
                val statusColor = when (row.status) {
                    CheckStatus.ONLINE -> NeonEmerald
                    CheckStatus.SLOW -> NeonAmber
                    CheckStatus.OFFLINE -> NeonCrimson
                    CheckStatus.INFO -> NeonCyan
                }
                Row(
                    modifier = Modifier
                        .background(rowBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.status.badge,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(62.dp)
                    )
                    Text(
                        text = if (row.latencyMs > 0) "${row.latencyMs} ms" else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.width(78.dp)
                    )
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(175.dp)
                    )
                    Text(
                        text = row.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(210.dp)
                    )
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = GlassBorderSubtle.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
fun OutputExportCard(
    title: String,
    outputText: String,
    accentColor: Color,
    onCopied: () -> Unit
) {
    if (outputText.isBlank()) return
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    GlassNeonCard(accentColor = accentColor, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(outputText))
                    onCopied()
                },
                modifier = Modifier.testTag("copy_output_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", tint = NeonCyan)
            }
            IconButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, outputText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, title))
                },
                modifier = Modifier.testTag("share_output_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "مشاركة", tint = NeonViolet)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xB3050811))
                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text(
                text = outputText,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0),
                maxLines = 12,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ToolHistorySection(
    history: List<HistoryEntity>,
    accentColor: Color,
    onClearHistory: () -> Unit
) {
    GlassNeonCard(accentColor = accentColor.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "سجل العمليات الأخيرة (${history.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("clear_tool_history_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مسح", color = NeonCrimson, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (history.isEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "لا توجد عمليات محفوظة لهذه الأداة بعد. سيتم حفظ النتائج تلقائياً هنا.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            history.take(5).forEachIndexed { idx, item ->
                HistoryRowItem(item = item, accentColor = accentColor)
                if (idx < minOf(history.lastIndex, 4)) {
                    HorizontalDivider(
                        color = GlassBorderSubtle.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryRowItem(item: HistoryEntity, accentColor: Color) {
    val formattedTime = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH).format(Date(item.timestampMillis))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$formattedTime • ✅${item.successCount} ⚠️${item.slowCount} ❌${item.failCount}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
