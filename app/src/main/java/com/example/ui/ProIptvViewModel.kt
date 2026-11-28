package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.HistoryEntity
import com.example.domain.IptvEngine
import com.example.model.M3uChannel
import com.example.model.ToolCatalog
import com.example.model.ToolId
import com.example.model.ToolRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ToastEvent(
    val message: String,
    val isError: Boolean = false
)

data class ToolUiState(
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val result: ToolRunResult? = null,
    // Shared/tool-specific inputs
    val primaryInput: String = "",
    val secondaryInput: String = "",
    val hostInput: String = "",
    val portInput: String = "",
    val userInput: String = "",
    val passInput: String = "",
    val toggleOptionA: Boolean = true,
    val toggleOptionB: Boolean = true,
    val selectedOption: String = "ts",
    val channelsList: List<M3uChannel> = emptyList(),
    val multiSources: List<String> = listOf("", "")
)

class ProIptvViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = IptvEngine()
    private val historyDao = AppDatabase.getInstance(application).historyDao()

    private val _simulationMode = MutableStateFlow(true)
    val simulationMode: StateFlow<Boolean> = _simulationMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val allHistory: StateFlow<List<HistoryEntity>> = historyDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toastEvents = MutableSharedFlow<ToastEvent>()
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private val _toolStates = MutableStateFlow<Map<ToolId, ToolUiState>>(
        ToolId.entries.associateWith { defaultStateFor(it) }
    )
    val toolStates: StateFlow<Map<ToolId, ToolUiState>> = _toolStates.asStateFlow()

    fun observeToolHistory(toolId: ToolId): Flow<List<HistoryEntity>> =
        historyDao.observeByTool(toolId.routeKey)

    fun setSimulationMode(enabled: Boolean) {
        _simulationMode.value = enabled
        emitToast(
            if (enabled) "تم تفعيل وضع المحاكاة الذكية"
            else "تم تفعيل وضع الفحص الشبكي الفعلي",
            isError = false
        )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateToolState(toolId: ToolId, transform: (ToolUiState) -> ToolUiState) {
        _toolStates.update { current ->
            val prev = current[toolId] ?: defaultStateFor(toolId)
            current + (toolId to transform(prev))
        }
    }

    fun loadChannelsIntoEditor(toolId: ToolId, rawM3u: String) {
        val parsed = engine.parseM3u(rawM3u)
        if (parsed.isEmpty()) {
            emitToast("لم يتم العثور على قنوات صالحة داخل النص", isError = true)
            return
        }
        updateToolState(toolId) { it.copy(primaryInput = rawM3u, channelsList = parsed) }
        emitToast("تم تحميل ${parsed.size} قناة للتعديل", isError = false)
    }

    fun addCreatorChannel(toolId: ToolId, name: String, group: String, url: String) {
        if (name.isBlank() || url.isBlank()) {
            emitToast("يرجى إدخال اسم القناة والرابط", isError = true)
            return
        }
        val ch = M3uChannel(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            group = group.trim().ifBlank { "General" },
            url = url.trim()
        )
        updateToolState(toolId) { it.copy(channelsList = it.channelsList + ch) }
        emitToast("تمت إضافة القناة: ${ch.name}", isError = false)
    }

    fun removeChannelAt(toolId: ToolId, channelId: String) {
        updateToolState(toolId) { state ->
            state.copy(channelsList = state.channelsList.filterNot { it.id == channelId })
        }
    }

    fun updateEditorChannel(toolId: ToolId, channelId: String, newName: String, newGroup: String) {
        updateToolState(toolId) { state ->
            state.copy(
                channelsList = state.channelsList.map { ch ->
                    if (ch.id == channelId) ch.copy(name = newName, group = newGroup) else ch
                }
            )
        }
    }

    fun bulkRenameGroup(toolId: ToolId, oldGroup: String, newGroup: String) {
        if (oldGroup.isBlank() || newGroup.isBlank()) {
            emitToast("أدخل اسم المجموعة القديم والجديد", isError = true)
            return
        }
        updateToolState(toolId) { state ->
            state.copy(
                channelsList = state.channelsList.map { ch ->
                    if (ch.group.equals(oldGroup.trim(), ignoreCase = true)) ch.copy(group = newGroup.trim()) else ch
                }
            )
        }
        emitToast("تمت إعادة تسمية المجموعة إلى $newGroup", isError = false)
    }

    fun parseCccamCLine(toolId: ToolId, cLine: String) {
        val parts = cLine.trim().removePrefix("C:").removePrefix("c:").trim().split(Regex("\\s+"))
        if (parts.size >= 4) {
            updateToolState(toolId) {
                it.copy(
                    hostInput = parts[0],
                    portInput = parts[1],
                    userInput = parts[2],
                    passInput = parts[3]
                )
            }
            emitToast("تم تحليل سطر C-Line تلقائياً", isError = false)
        } else {
            emitToast("صيغة C-Line غير مكتملة (C: host port user pass)", isError = true)
        }
    }

    fun loadSample(toolId: ToolId) {
        val sampleState = sampleStateFor(toolId)
        _toolStates.update { it + (toolId to sampleState) }
        emitToast("تم تعبئة بيانات نموذج تجريبي", isError = false)
    }

    fun clearToolHistory(toolId: ToolId) {
        viewModelScope.launch {
            historyDao.deleteByTool(toolId.routeKey)
            emitToast("تم مسح سجل الأداة", isError = false)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
            emitToast("تم مسح جميع السجلات", isError = false)
        }
    }

    fun runTool(toolId: ToolId) {
        val state = _toolStates.value[toolId] ?: defaultStateFor(toolId)
        if (state.isRunning) return

        val validationError = validateInputs(toolId, state)
        if (validationError != null) {
            emitToast(validationError, isError = true)
            return
        }

        val sim = _simulationMode.value
        val spec = ToolCatalog.getById(toolId)

        viewModelScope.launch {
            updateToolState(toolId) {
                it.copy(isRunning = true, progress = 0.08f, statusMessage = "جاري بدء التشغيل...")
            }

            try {
                val onProgress: suspend (Float, String) -> Unit = { p, msg ->
                    updateToolState(toolId) { it.copy(progress = p.coerceIn(0f, 1f), statusMessage = msg) }
                }

                val result = when (toolId) {
                    ToolId.M3U_PLAYLIST_EXTRACTOR ->
                        engine.runExtractor(state.primaryInput, state.secondaryInput, onProgress)

                    ToolId.M3U_LINK_CHECKER ->
                        engine.runM3uLinkChecker(state.primaryInput, sim, onProgress)

                    ToolId.MAC_PORTAL_CHECKER ->
                        engine.runMacPortalChecker(state.hostInput, state.primaryInput, sim, onProgress)

                    ToolId.MAC_PORTAL_EXTRACTOR ->
                        engine.runMacPortalExtractor(state.hostInput, state.primaryInput, sim, onProgress)

                    ToolId.XTREAM_M3U_CONVERTER ->
                        engine.runXtreamConverter(
                            toM3uMode = state.toggleOptionA,
                            host = state.hostInput,
                            port = state.portInput,
                            username = state.userInput,
                            password = state.passInput,
                            outputFormat = state.selectedOption,
                            m3uInput = state.primaryInput,
                            onProgress = onProgress
                        )

                    ToolId.PORT_SCANNER ->
                        engine.runPortScanner(state.hostInput, state.primaryInput, sim, onProgress)

                    ToolId.M3U_MULTI_LINK_CHECKER ->
                        engine.runMultiLinkChecker(state.primaryInput, sim, onProgress)

                    ToolId.M3U_CREATOR ->
                        engine.runM3uCreator(state.channelsList, onProgress)

                    ToolId.M3U_EDITOR -> {
                        val listToSave = state.channelsList.ifEmpty { engine.parseM3u(state.primaryInput) }
                        engine.runM3uEditor(listToSave, onProgress)
                    }

                    ToolId.M3U_PLAYLIST_TO_LINK ->
                        engine.runPlaylistToBase64Link(state.primaryInput, onProgress)

                    ToolId.IPTV_ACCOUNTS_PARSER ->
                        engine.runAccountsParser(
                            rawInput = state.primaryInput,
                            removeDuplicates = state.toggleOptionA,
                            checkDeadLinks = state.toggleOptionB,
                            simulationMode = sim,
                            onProgress = onProgress
                        )

                    ToolId.CHANNELS_MULTI_FORMATS ->
                        engine.runMultiFormatConverter(state.primaryInput, state.selectedOption, onProgress)

                    ToolId.MULTI_IPTV_CREATOR ->
                        engine.runMultiIptvMerger(state.multiSources.filter { it.isNotBlank() }, state.toggleOptionA, onProgress)

                    ToolId.M3U8_STREAM_CREATOR ->
                        engine.runM3u8StreamCreator(state.secondaryInput, state.primaryInput, state.toggleOptionA, onProgress)

                    ToolId.CCCAM_SERVER_CHECKER ->
                        engine.runCccamChecker(state.hostInput, state.portInput, state.userInput, state.passInput, sim, onProgress)

                    ToolId.OTT_PLAYER_ACCOUNT_INFO ->
                        engine.runOttPlayerAccountInfo(state.userInput, state.passInput, sim, onProgress)
                }

                updateToolState(toolId) {
                    it.copy(
                        isRunning = false,
                        progress = 1f,
                        statusMessage = "اكتملت العملية بنجاح",
                        result = result
                    )
                }

                historyDao.insert(
                    HistoryEntity(
                        toolId = toolId.routeKey,
                        toolTitle = spec.englishTitle,
                        summary = result.summary,
                        successCount = result.successCount,
                        slowCount = result.slowCount,
                        failCount = result.failCount,
                        outputPreview = result.outputText.take(300)
                    )
                )

                emitToast("تم التنفيذ: ${result.summary}", isError = false)
            } catch (e: Exception) {
                updateToolState(toolId) {
                    it.copy(isRunning = false, progress = 0f, statusMessage = "حدث خطأ أثناء التنفيذ")
                }
                emitToast("خطأ: ${e.localizedMessage ?: "تعذر إتمام العملية"}", isError = true)
            }
        }
    }

    private fun validateInputs(toolId: ToolId, state: ToolUiState): String? {
        return when (toolId) {
            ToolId.M3U_PLAYLIST_EXTRACTOR,
            ToolId.M3U_PLAYLIST_TO_LINK,
            ToolId.CHANNELS_MULTI_FORMATS ->
                if (state.primaryInput.isBlank()) "يرجى لصق محتوى M3U أو اختيار ملف أولاً" else null

            ToolId.M3U_LINK_CHECKER ->
                if (state.primaryInput.isBlank()) "يرجى إدخال رابط M3U للفحص" else null

            ToolId.MAC_PORTAL_CHECKER,
            ToolId.MAC_PORTAL_EXTRACTOR ->
                when {
                    state.hostInput.isBlank() -> "يرجى إدخال رابط البورتال"
                    state.primaryInput.isBlank() -> "يرجى إدخال عنوان MAC"
                    else -> null
                }

            ToolId.XTREAM_M3U_CONVERTER ->
                if (state.toggleOptionA) {
                    if (state.hostInput.isBlank() || state.userInput.isBlank() || state.passInput.isBlank()) {
                        "يرجى إدخال Host و Username و Password"
                    } else null
                } else {
                    if (state.primaryInput.isBlank()) "يرجى إدخال رابط M3U لاستخراج بيانات Xtream" else null
                }

            ToolId.PORT_SCANNER ->
                when {
                    state.hostInput.isBlank() -> "يرجى إدخال عنوان السيرفر (Host/IP)"
                    state.primaryInput.isBlank() -> "يرجى إدخال رقم بورت واحد على الأقل"
                    else -> null
                }

            ToolId.M3U_MULTI_LINK_CHECKER,
            ToolId.IPTV_ACCOUNTS_PARSER ->
                if (state.primaryInput.isBlank()) "يرجى إدخال الروابط (رابط في كل سطر)" else null

            ToolId.M3U_CREATOR ->
                if (state.channelsList.isEmpty()) "أضف قناة واحدة على الأقل لبناء ملف M3U" else null

            ToolId.M3U_EDITOR ->
                if (state.channelsList.isEmpty() && state.primaryInput.isBlank()) "قم بتحميل أو لصق قائمة M3U للتعديل" else null

            ToolId.MULTI_IPTV_CREATOR ->
                if (state.multiSources.count { it.isNotBlank() } < 2) "أدخل قائمتي M3U على الأقل للدمج" else null

            ToolId.M3U8_STREAM_CREATOR ->
                if (state.primaryInput.isBlank()) "يرجى إدخال رابط البث الأساسي" else null

            ToolId.CCCAM_SERVER_CHECKER ->
                if (state.hostInput.isBlank() || state.userInput.isBlank() || state.passInput.isBlank()) {
                    "يرجى إدخال Host و User و Pass"
                } else null

            ToolId.OTT_PLAYER_ACCOUNT_INFO ->
                if (state.userInput.isBlank()) "يرجى إدخال البريد الإلكتروني أو اسم المستخدم" else null
        }
    }

    fun emitToast(message: String, isError: Boolean) {
        viewModelScope.launch {
            _toastEvents.emit(ToastEvent(message, isError))
        }
    }

    companion object {
        private const val SAMPLE_M3U = """#EXTM3U
#EXTINF:-1 tvg-name="beIN Sports 1 HD" group-title="Sports",beIN Sports 1 HD
http://demo-iptv.example.com:8080/live/user1/pass1/101.ts
#EXTINF:-1 tvg-name="MBC 1 HD" group-title="Entertainment",MBC 1 HD
http://demo-iptv.example.com:8080/live/user1/pass1/202.ts
#EXTINF:-1 tvg-name="Al Jazeera News" group-title="News",Al Jazeera News
http://demo-iptv.example.com:8080/live/user1/pass1/303.m3u8
#EXTINF:-1 tvg-name="Nat Geo Abu Dhabi" group-title="Documentary",Nat Geo Abu Dhabi
http://demo-iptv.example.com:8080/live/user1/pass1/404.ts"""

        private fun defaultStateFor(toolId: ToolId): ToolUiState = when (toolId) {
            ToolId.PORT_SCANNER -> ToolUiState(primaryInput = "80, 8080, 2082, 2086, 25461")
            ToolId.XTREAM_M3U_CONVERTER -> ToolUiState(portInput = "8080", selectedOption = "ts", toggleOptionA = true)
            ToolId.CHANNELS_MULTI_FORMATS -> ToolUiState(selectedOption = "JSON")
            ToolId.CCCAM_SERVER_CHECKER -> ToolUiState(portInput = "12000")
            else -> ToolUiState()
        }

        private fun sampleStateFor(toolId: ToolId): ToolUiState = when (toolId) {
            ToolId.M3U_PLAYLIST_EXTRACTOR -> ToolUiState(primaryInput = SAMPLE_M3U, secondaryInput = "")
            ToolId.M3U_LINK_CHECKER -> ToolUiState(primaryInput = "http://demo-iptv.example.com:8080/get.php?username=pro_user&password=demo2026&type=m3u_plus")
            ToolId.MAC_PORTAL_CHECKER -> ToolUiState(
                hostInput = "http://stalker-portal.example.com/c/",
                primaryInput = "00:1A:79:A4:3B:12\n00:1A:79:91:7C:44\n00:1A:79:55:D0:8E"
            )
            ToolId.MAC_PORTAL_EXTRACTOR -> ToolUiState(
                hostInput = "http://stalker-portal.example.com/c/",
                primaryInput = "00:1A:79:A4:3B:12"
            )
            ToolId.XTREAM_M3U_CONVERTER -> ToolUiState(
                toggleOptionA = true,
                hostInput = "http://xtream-hub.example.com",
                portInput = "8080",
                userInput = "vip_user99",
                passInput = "pass_7741",
                selectedOption = "ts",
                primaryInput = "http://xtream-hub.example.com:8080/get.php?username=vip_user99&password=pass_7741&type=m3u_plus&output=ts"
            )
            ToolId.PORT_SCANNER -> ToolUiState(
                hostInput = "stream.example.com",
                primaryInput = "80, 8080, 2082, 2086, 25461, 443"
            )
            ToolId.M3U_MULTI_LINK_CHECKER -> ToolUiState(
                primaryInput = """
                    http://srv1.example.com:8080/get.php?username=user1&password=123
                    http://srv2.example.com:25461/get.php?username=user2&password=456
                    https://cdn-iptv.example.org/playlist/live.m3u8
                    http://offline-node.example.net/list.m3u
                """.trimIndent()
            )
            ToolId.M3U_CREATOR -> ToolUiState(
                channelsList = listOf(
                    M3uChannel(UUID.randomUUID().toString(), "beIN Sports 1 HD", "Sports", "", "http://stream.example.com:8080/live/101.ts"),
                    M3uChannel(UUID.randomUUID().toString(), "MBC Action FHD", "Movies", "", "http://stream.example.com:8080/live/205.ts")
                )
            )
            ToolId.M3U_EDITOR -> ToolUiState(
                primaryInput = SAMPLE_M3U,
                channelsList = IptvEngine().parseM3u(SAMPLE_M3U)
            )
            ToolId.M3U_PLAYLIST_TO_LINK -> ToolUiState(primaryInput = SAMPLE_M3U)
            ToolId.IPTV_ACCOUNTS_PARSER -> ToolUiState(
                primaryInput = """
                    http://srv1.example.com:8080/live/a/b/1.ts
                    http://srv1.example.com:8080/live/a/b/1.ts
                    invalid-broken-line
                    http://srv2.example.com:8080/live/c/d/2.m3u8
                    # comment line
                    http://srv3.example.com:25461/get.php?username=x&password=y
                """.trimIndent(),
                toggleOptionA = true,
                toggleOptionB = true
            )
            ToolId.CHANNELS_MULTI_FORMATS -> ToolUiState(primaryInput = SAMPLE_M3U, selectedOption = "JSON")
            ToolId.MULTI_IPTV_CREATOR -> ToolUiState(
                multiSources = listOf(
                    """#EXTM3U
#EXTINF:-1 group-title="Sports",Sports 1 HD
http://s1.example.com/live/1.ts""",
                    """#EXTM3U
#EXTINF:-1 group-title="Movies",Cinema Gold
http://s2.example.com/live/2.ts"""
                ),
                toggleOptionA = true
            )
            ToolId.M3U8_STREAM_CREATOR -> ToolUiState(
                secondaryInput = "Pro Sports Live",
                primaryInput = "https://cdn.example.com/live/stream",
                toggleOptionA = true
            )
            ToolId.CCCAM_SERVER_CHECKER -> ToolUiState(
                hostInput = "cccam-eu.example.com",
                portInput = "12000",
                userInput = "pro_client",
                passInput = "cc998811"
            )
            ToolId.OTT_PLAYER_ACCOUNT_INFO -> ToolUiState(
                userInput = "pro_user@ott-demo.com",
                passInput = "OTT-9921-KEY"
            )
        }
    }
}
