package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.IptvToolSpec
import com.example.model.ToolId
import com.example.ui.ProIptvViewModel
import com.example.ui.ToolUiState
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.NeonInputField
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private fun readTextFromUri(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolSpecificInputs(
    spec: IptvToolSpec,
    state: ToolUiState,
    viewModel: ProIptvViewModel
) {
    val context = LocalContext.current
    val accent = spec.accentColor
    var targetSourceIndex by remember { mutableIntStateOf(-1) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (text.isNullOrBlank()) {
                viewModel.emitToast("تعذر قراءة محتوى الملف المحدد", isError = true)
            } else {
                if (spec.id == ToolId.MULTI_IPTV_CREATOR && targetSourceIndex >= 0) {
                    viewModel.updateToolState(spec.id) { s ->
                        val updated = s.multiSources.toMutableList()
                        if (targetSourceIndex in updated.indices) {
                            updated[targetSourceIndex] = text
                        }
                        s.copy(multiSources = updated)
                    }
                } else if (spec.id == ToolId.M3U_EDITOR) {
                    viewModel.loadChannelsIntoEditor(spec.id, text)
                } else {
                    viewModel.updateToolState(spec.id) { it.copy(primaryInput = text) }
                }
                viewModel.emitToast("تم تحميل الملف بنجاح", isError = false)
            }
        }
    }

    fun launchFilePicker(sourceIdx: Int = -1) {
        targetSourceIndex = sourceIdx
        filePickerLauncher.launch(arrayOf("*/*"))
    }

    GlassNeonCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
        when (spec.id) {
            ToolId.M3U_PLAYLIST_EXTRACTOR -> {
                FilePickRow(accent = accent, label = "اختيار ملف M3U من الجهاز") { launchFilePicker() }
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "محتوى ملف M3U",
                    placeholder = "#EXTM3U\n#EXTINF:-1,Channel Name\nhttp://...",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 8,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "extractor_m3u_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.secondaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(secondaryInput = v) } },
                    label = "تصفية حسب المجموعة أو الاسم (اختياري)",
                    placeholder = "Sports, Movies...",
                    accentColor = accent,
                    tag = "extractor_filter_input"
                )
            }

            ToolId.M3U_LINK_CHECKER -> {
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "رابط M3U للفحص",
                    placeholder = "http://server.com:8080/get.php?username=...",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "link_checker_url_input"
                )
            }

            ToolId.MAC_PORTAL_CHECKER -> {
                NeonInputField(
                    value = state.hostInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(hostInput = v) } },
                    label = "رابط البورتال (Portal URL)",
                    placeholder = "http://portal.example.com/c/",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "mac_checker_portal_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "عناوين MAC (عنوان في كل سطر)",
                    placeholder = "00:1A:79:XX:XX:XX",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "mac_checker_macs_input"
                )
            }

            ToolId.MAC_PORTAL_EXTRACTOR -> {
                NeonInputField(
                    value = state.hostInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(hostInput = v) } },
                    label = "رابط البورتال (Stalker Portal)",
                    placeholder = "http://portal.example.com/c/",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "mac_extractor_portal_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "عنوان MAC",
                    placeholder = "00:1A:79:A4:3B:12",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "mac_extractor_mac_input"
                )
            }

            ToolId.XTREAM_M3U_CONVERTER -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeSelectChip(
                        text = "Xtream → M3U",
                        selected = state.toggleOptionA,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateToolState(spec.id) { it.copy(toggleOptionA = true) } }
                    )
                    ModeSelectChip(
                        text = "M3U → Xtream",
                        selected = !state.toggleOptionA,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateToolState(spec.id) { it.copy(toggleOptionA = false) } }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (state.toggleOptionA) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonInputField(
                            value = state.hostInput,
                            onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(hostInput = v) } },
                            label = "Host / Server",
                            placeholder = "http://server.com",
                            isMonospace = true,
                            accentColor = accent,
                            modifier = Modifier.weight(2f),
                            tag = "xtream_host_input"
                        )
                        NeonInputField(
                            value = state.portInput,
                            onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(portInput = v) } },
                            label = "Port",
                            placeholder = "8080",
                            isMonospace = true,
                            accentColor = accent,
                            modifier = Modifier.weight(1f),
                            tag = "xtream_port_input"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonInputField(
                            value = state.userInput,
                            onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(userInput = v) } },
                            label = "Username",
                            isMonospace = true,
                            accentColor = accent,
                            modifier = Modifier.weight(1f),
                            tag = "xtream_user_input"
                        )
                        NeonInputField(
                            value = state.passInput,
                            onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(passInput = v) } },
                            label = "Password",
                            isMonospace = true,
                            accentColor = accent,
                            modifier = Modifier.weight(1f),
                            tag = "xtream_pass_input"
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ts", "m3u8").forEach { fmt ->
                            FilterChip(
                                selected = state.selectedOption == fmt,
                                onClick = { viewModel.updateToolState(spec.id) { it.copy(selectedOption = fmt) } },
                                label = { Text("Output: ${fmt.uppercase()}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent
                                )
                            )
                        }
                    }
                } else {
                    NeonInputField(
                        value = state.primaryInput,
                        onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                        label = "رابط M3U لاستخراج بيانات Xtream",
                        placeholder = "http://host:8080/get.php?username=...&password=...",
                        singleLine = false,
                        minLines = 3,
                        isMonospace = true,
                        accentColor = accent,
                        tag = "xtream_reverse_input"
                    )
                }
            }

            ToolId.PORT_SCANNER -> {
                NeonInputField(
                    value = state.hostInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(hostInput = v) } },
                    label = "عنوان السيرفر (Host أو IP)",
                    placeholder = "stream.example.com",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "port_scanner_host_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "البورتات المطلوب فحصها",
                    placeholder = "80, 8080, 2082, 2086, 25461",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "port_scanner_ports_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.primaryInput == "80, 8080, 2082, 2086, 25461",
                        onClick = { viewModel.updateToolState(spec.id) { it.copy(primaryInput = "80, 8080, 2082, 2086, 25461") } },
                        label = { Text("IPTV القياسية") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.updateToolState(spec.id) { it.copy(primaryInput = "80, 443, 8080, 8443, 2082, 2086, 25461, 25462") } },
                        label = { Text("فحص موسع (+SSL)") }
                    )
                }
            }

            ToolId.M3U_MULTI_LINK_CHECKER -> {
                FilePickRow(accent = accent, label = "استيراد روابط من ملف نصي") { launchFilePicker() }
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "روابط M3U (رابط في كل سطر)",
                    placeholder = "http://...\nhttp://...",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 10,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "multi_checker_input"
                )
            }

            ToolId.M3U_CREATOR -> {
                var newName by remember { mutableStateOf("") }
                var newGroup by remember { mutableStateOf("Live TV") }
                var newUrl by remember { mutableStateOf("") }

                NeonInputField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "اسم القناة",
                    placeholder = "beIN Sports 1 HD",
                    accentColor = accent,
                    tag = "creator_name_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeonInputField(
                    value = newGroup,
                    onValueChange = { newGroup = it },
                    label = "المجموعة (Group Title)",
                    placeholder = "Sports",
                    accentColor = accent,
                    tag = "creator_group_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeonInputField(
                    value = newUrl,
                    onValueChange = { newUrl = it },
                    label = "رابط البث (Stream URL)",
                    placeholder = "http://server.com:8080/live/101.ts",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "creator_url_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.addCreatorChannel(spec.id, newName, newGroup, newUrl)
                        if (newName.isNotBlank() && newUrl.isNotBlank()) {
                            newName = ""
                            newUrl = ""
                        }
                    },
                    border = BorderStroke(1.dp, accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().testTag("creator_add_channel_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة القناة إلى القائمة (${state.channelsList.size})", color = accent)
                }

                if (state.channelsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    state.channelsList.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("${ch.group} • ${ch.url}", style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
                            }
                            IconButton(onClick = { viewModel.removeChannelAt(spec.id, ch.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف القناة", tint = NeonCrimson)
                            }
                        }
                    }
                }
            }

            ToolId.M3U_EDITOR -> {
                var oldGroup by remember { mutableStateOf("") }
                var newGroup by remember { mutableStateOf("") }

                FilePickRow(accent = accent, label = "فتح ملف M3U للتعديل") { launchFilePicker() }
                Spacer(modifier = Modifier.height(8.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "لصق محتوى M3U",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "editor_raw_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.loadChannelsIntoEditor(spec.id, state.primaryInput) },
                    border = BorderStroke(1.dp, accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تحليل القنوات للتعديل (${state.channelsList.size})", color = accent)
                }

                if (state.channelsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NeonInputField(
                            value = oldGroup,
                            onValueChange = { oldGroup = it },
                            label = "المجموعة القديمة",
                            accentColor = accent,
                            modifier = Modifier.weight(1f)
                        )
                        NeonInputField(
                            value = newGroup,
                            onValueChange = { newGroup = it },
                            label = "المجموعة الجديدة",
                            accentColor = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { viewModel.bulkRenameGroup(spec.id, oldGroup, newGroup) },
                        border = BorderStroke(1.dp, GlassBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إعادة تسمية المجموعة للكل", color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    state.channelsList.take(10).forEach { ch ->
                        Surface(
                            color = Color(0x66080D1A),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    NeonInputField(
                                        value = ch.name,
                                        onValueChange = { v -> viewModel.updateEditorChannel(spec.id, ch.id, v, ch.group) },
                                        label = "اسم القناة",
                                        accentColor = accent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("المجموعة: ${ch.group}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                IconButton(onClick = { viewModel.removeChannelAt(spec.id, ch.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = NeonCrimson)
                                }
                            }
                        }
                    }
                }
            }

            ToolId.M3U_PLAYLIST_TO_LINK -> {
                FilePickRow(accent = accent, label = "رفع ملف M3U لتحويله إلى Base64") { launchFilePicker() }
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "محتوى القائمة (M3U)",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 8,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "playlist_to_link_input"
                )
            }

            ToolId.IPTV_ACCOUNTS_PARSER -> {
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "لصق القوائم والحسابات المراد تنظيفها",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 9,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "parser_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow("إزالة الروابط المكررة", state.toggleOptionA, accent) { v ->
                    viewModel.updateToolState(spec.id) { it.copy(toggleOptionA = v) }
                }
                SwitchRow("فحص وإزالة الروابط الميتة", state.toggleOptionB, accent) { v ->
                    viewModel.updateToolState(spec.id) { it.copy(toggleOptionB = v) }
                }
            }

            ToolId.CHANNELS_MULTI_FORMATS -> {
                FilePickRow(accent = accent, label = "اختيار ملف M3U أو روابط") { launchFilePicker() }
                Spacer(modifier = Modifier.height(8.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "القنوات أو الروابط",
                    singleLine = false,
                    minLines = 4,
                    maxLines = 8,
                    isMonospace = true,
                    accentColor = accent,
                    tag = "multi_format_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("JSON", "CSV", "TXT", "الكل").forEach { fmt ->
                        FilterChip(
                            selected = state.selectedOption == fmt,
                            onClick = { viewModel.updateToolState(spec.id) { it.copy(selectedOption = fmt) } },
                            label = { Text(fmt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = accent
                            )
                        )
                    }
                }
            }

            ToolId.MULTI_IPTV_CREATOR -> {
                state.multiSources.forEachIndexed { index, sourceText ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ملف M3U رقم ${index + 1}", style = MaterialTheme.typography.titleSmall, color = accent)
                        Row {
                            IconButton(onClick = { launchFilePicker(index) }) {
                                Icon(Icons.Rounded.FileOpen, contentDescription = "اختيار ملف", tint = accent)
                            }
                            if (state.multiSources.size > 2) {
                                IconButton(onClick = {
                                    viewModel.updateToolState(spec.id) { s ->
                                        s.copy(multiSources = s.multiSources.filterIndexed { i, _ -> i != index })
                                    }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف المصدر", tint = NeonCrimson)
                                }
                            }
                        }
                    }
                    NeonInputField(
                        value = sourceText,
                        onValueChange = { v ->
                            viewModel.updateToolState(spec.id) { s ->
                                val list = s.multiSources.toMutableList()
                                list[index] = v
                                s.copy(multiSources = list)
                            }
                        },
                        label = "محتوى المصدر #${index + 1}",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                        isMonospace = true,
                        accentColor = accent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = {
                        viewModel.updateToolState(spec.id) { s -> s.copy(multiSources = s.multiSources + "") }
                    },
                    border = BorderStroke(1.dp, accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة مصدر M3U آخر", color = accent)
                }
                Spacer(modifier = Modifier.height(6.dp))
                SwitchRow("إزالة القنوات المكررة عند الدمج", state.toggleOptionA, accent) { v ->
                    viewModel.updateToolState(spec.id) { it.copy(toggleOptionA = v) }
                }
            }

            ToolId.M3U8_STREAM_CREATOR -> {
                NeonInputField(
                    value = state.secondaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(secondaryInput = v) } },
                    label = "اسم القناة المباشرة",
                    placeholder = "Sports Live HD",
                    accentColor = accent,
                    tag = "m3u8_channel_name_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.primaryInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(primaryInput = v) } },
                    label = "رابط البث الأساسي (Base Stream URL)",
                    placeholder = "https://cdn.example.com/live/stream",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "m3u8_base_url_input"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow("توليد Master Playlist متعدد الجودات (1080p/720p/480p)", state.toggleOptionA, accent) { v ->
                    viewModel.updateToolState(spec.id) { it.copy(toggleOptionA = v) }
                }
            }

            ToolId.CCCAM_SERVER_CHECKER -> {
                var cLineQuick by remember { mutableStateOf("") }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonInputField(
                        value = cLineQuick,
                        onValueChange = { cLineQuick = it },
                        label = "لصق C-Line سريع (اختياري)",
                        placeholder = "C: host 12000 user pass",
                        isMonospace = true,
                        accentColor = accent,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { viewModel.parseCccamCLine(spec.id, cLineQuick) },
                        border = BorderStroke(1.dp, accent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("تحليل", color = accent)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonInputField(
                        value = state.hostInput,
                        onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(hostInput = v) } },
                        label = "Host",
                        isMonospace = true,
                        accentColor = accent,
                        modifier = Modifier.weight(2f),
                        tag = "cccam_host_input"
                    )
                    NeonInputField(
                        value = state.portInput,
                        onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(portInput = v) } },
                        label = "Port",
                        isMonospace = true,
                        accentColor = accent,
                        modifier = Modifier.weight(1f),
                        tag = "cccam_port_input"
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonInputField(
                        value = state.userInput,
                        onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(userInput = v) } },
                        label = "Username",
                        isMonospace = true,
                        accentColor = accent,
                        modifier = Modifier.weight(1f),
                        tag = "cccam_user_input"
                    )
                    NeonInputField(
                        value = state.passInput,
                        onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(passInput = v) } },
                        label = "Password",
                        isMonospace = true,
                        accentColor = accent,
                        modifier = Modifier.weight(1f),
                        tag = "cccam_pass_input"
                    )
                }
            }

            ToolId.OTT_PLAYER_ACCOUNT_INFO -> {
                NeonInputField(
                    value = state.userInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(userInput = v) } },
                    label = "البريد الإلكتروني أو اسم المستخدم (OTT Player)",
                    placeholder = "user@example.com",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "ott_user_input"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeonInputField(
                    value = state.passInput,
                    onValueChange = { v -> viewModel.updateToolState(spec.id) { it.copy(passInput = v) } },
                    label = "كلمة المرور أو مفتاح الجهاز (Device Key)",
                    isMonospace = true,
                    accentColor = accent,
                    tag = "ott_pass_input"
                )
            }
        }
    }
}

@Composable
private fun FilePickRow(accent: Color, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("pick_file_button")
    ) {
        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, color = accent, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ModeSelectChip(
    text: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.2f) else Color(0x660A101E),
        border = BorderStroke(1.dp, if (selected) accent else GlassBorderSubtle),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) accent else TextSecondary,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accent
            )
        )
    }
}
