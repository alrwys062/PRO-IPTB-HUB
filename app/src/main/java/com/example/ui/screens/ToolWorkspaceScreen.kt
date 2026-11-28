package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ToolCatalog
import com.example.model.ToolId
import com.example.ui.ProIptvViewModel
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.NeonBackdrop
import com.example.ui.components.NeonPillButton
import com.example.ui.components.OutputExportCard
import com.example.ui.components.ProgressStatusPanel
import com.example.ui.components.ResultsDataTable
import com.example.ui.components.SummaryStatsRow
import com.example.ui.components.ToolHistorySection
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ToolWorkspaceScreen(
    toolId: ToolId,
    viewModel: ProIptvViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val spec = ToolCatalog.getById(toolId)
    val allStates by viewModel.toolStates.collectAsStateWithLifecycle()
    val state = allStates[toolId] ?: return
    val simulationMode by viewModel.simulationMode.collectAsStateWithLifecycle()
    val toolHistory by viewModel.observeToolHistory(toolId).collectAsStateWithLifecycle(initialValue = emptyList())

    NeonBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                // Top Bar with Back Button + Sample Fill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = GlassCardBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, GlassBorderSubtle),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("tool_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_label),
                                tint = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.englishTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = spec.arabicDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.loadSample(toolId) },
                        border = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("load_sample_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = spec.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.load_sample),
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.accentColor
                        )
                    }
                }

                // Scrollable Workspace Body
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Tool Banner & Mode Chip
                    item {
                        GlassNeonCard(accentColor = spec.accentColor, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(spec.accentColor.copy(alpha = 0.16f))
                                        .border(1.dp, spec.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                ) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = spec.englishTitle,
                                        tint = spec.accentColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "أداة رقم ${spec.number}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = spec.accentColor
                                    )
                                    Text(
                                        text = spec.arabicDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }

                            if (spec.supportsLiveNetwork) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = if (simulationMode) NeonCyan.copy(alpha = 0.12f) else NeonEmerald.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (simulationMode) NeonCyan.copy(alpha = 0.4f) else NeonEmerald.copy(alpha = 0.4f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.setSimulationMode(!simulationMode) }
                                        .testTag("tool_mode_switch")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (simulationMode) Icons.Rounded.Bolt else Icons.Rounded.WifiTethering,
                                            contentDescription = null,
                                            tint = if (simulationMode) NeonCyan else NeonEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (simulationMode) {
                                                "وضع المحاكاة الذكية مفعّل (اضغط للتبديل إلى الفحص الفعلي)"
                                            } else {
                                                "وضع الفحص الشبكي الفعلي مفعّل (اضغط للتبديل إلى المحاكاة)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (simulationMode) NeonCyan else NeonEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tool-Specific Inputs
                    item {
                        ToolSpecificInputs(spec = spec, state = state, viewModel = viewModel)
                    }

                    // Primary Execution Button
                    item {
                        NeonPillButton(
                            text = if (state.isRunning) "جاري التنفيذ..." else spec.actionLabel,
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { viewModel.runTool(toolId) },
                            gradientColors = listOf(spec.accentColor, NeonViolet),
                            enabled = !state.isRunning,
                            tag = "execute_tool_button"
                        )
                    }

                    // Progress Panel
                    if (state.isRunning) {
                        item {
                            ProgressStatusPanel(
                                isRunning = state.isRunning,
                                progress = state.progress,
                                statusMessage = state.statusMessage,
                                accentColor = spec.accentColor
                            )
                        }
                    }

                    // Results Section
                    val result = state.result
                    if (result != null) {
                        item {
                            GlassNeonCard(accentColor = spec.accentColor, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                SummaryStatsRow(
                                    onlineCount = result.successCount,
                                    slowCount = result.slowCount,
                                    offlineCount = result.failCount
                                )
                            }
                        }

                        if (result.rows.isNotEmpty()) {
                            item {
                                ResultsDataTable(
                                    rows = result.rows,
                                    accentColor = spec.accentColor
                                )
                            }
                        }

                        if (result.outputText.isNotBlank()) {
                            item {
                                OutputExportCard(
                                    title = result.outputTitle,
                                    outputText = result.outputText,
                                    accentColor = spec.accentColor,
                                    onCopied = { viewModel.emitToast("تم نسخ المخرجات إلى الحافظة", isError = false) }
                                )
                            }
                        }
                    }

                    // Persistent Tool History
                    item {
                        ToolHistorySection(
                            history = toolHistory,
                            accentColor = spec.accentColor,
                            onClearHistory = { viewModel.clearToolHistory(toolId) }
                        )
                    }
                }
            }
        }
    }
}
