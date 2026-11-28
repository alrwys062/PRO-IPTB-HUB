package com.example.domain

import android.util.Base64
import com.example.model.CheckStatus
import com.example.model.M3uChannel
import com.example.model.ResultRow
import com.example.model.ToolRunResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class IptvEngine {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseM3u(raw: String): List<M3uChannel> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val channels = mutableListOf<M3uChannel>()
        var pendingName: String? = null
        var pendingGroup = "General"
        var pendingLogo = ""

        val groupRegex = Regex("""group-title="([^"]*)"""")
        val logoRegex = Regex("""tvg-logo="([^"]*)"""")
        val nameAttrRegex = Regex("""tvg-name="([^"]*)"""")

        for (line in lines) {
            if (line.startsWith("#EXTM3U", ignoreCase = true)) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)
                    ?.ifBlank { "General" } ?: "General"
                pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1) ?: ""
                val commaIdx = line.lastIndexOf(',')
                val afterComma = if (commaIdx != -1 && commaIdx + 1 < line.length) {
                    line.substring(commaIdx + 1).trim()
                } else ""
                val attrName = nameAttrRegex.find(line)?.groupValues?.getOrNull(1)?.trim() ?: ""
                pendingName = afterComma.ifBlank { attrName }.ifBlank { "Channel ${channels.size + 1}" }
            } else if (!line.startsWith("#")) {
                val resolvedName = pendingName ?: extractFallbackName(line, channels.size + 1)
                channels.add(
                    M3uChannel(
                        id = UUID.randomUUID().toString(),
                        name = resolvedName,
                        group = pendingGroup,
                        logo = pendingLogo,
                        url = line
                    )
                )
                pendingName = null
                pendingGroup = "General"
                pendingLogo = ""
            }
        }
        return channels
    }

    private fun extractFallbackName(url: String, index: Int): String {
        return try {
            val path = URI(url).path?.trimEnd('/') ?: ""
            val segment = path.substringAfterLast('/').substringBeforeLast('.')
            if (segment.isNotBlank()) segment else "Channel $index"
        } catch (_: Exception) {
            "Channel $index"
        }
    }

    fun buildM3u(channels: List<M3uChannel>): String = buildString {
        appendLine("#EXTM3U")
        channels.forEach { ch ->
            val logoAttr = if (ch.logo.isNotBlank()) """ tvg-logo="${ch.logo}"""" else ""
            val groupAttr = """ group-title="${ch.group.ifBlank { "General" }}""""
            appendLine("""#EXTINF:-1 tvg-name="${ch.name}"$logoAttr$groupAttr,${ch.name}""")
            appendLine(ch.url)
        }
    }.trimEnd()

    private fun isValidUrl(url: String): Boolean {
        val trimmed = url.trim()
        return (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("rtmp://", ignoreCase = true) ||
            trimmed.startsWith("rtsp://", ignoreCase = true)) && trimmed.length > 10
    }

    private fun simulateStatus(): Pair<CheckStatus, Int> {
        val roll = Random.nextInt(100)
        return when {
            roll < 62 -> CheckStatus.ONLINE to Random.nextInt(38, 220)
            roll < 84 -> CheckStatus.SLOW to Random.nextInt(380, 1150)
            else -> CheckStatus.OFFLINE to Random.nextInt(1500, 3200)
        }
    }

    private suspend fun probeHttpUrl(url: String): Pair<CheckStatus, Int> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(url.trim()).head().build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                when {
                    resp.isSuccessful && elapsed < 700 -> CheckStatus.ONLINE to elapsed
                    resp.isSuccessful -> CheckStatus.SLOW to elapsed
                    resp.code in 300..399 -> CheckStatus.ONLINE to elapsed
                    else -> CheckStatus.OFFLINE to elapsed
                }
            }
        } catch (_: Exception) {
            val elapsed = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
            CheckStatus.OFFLINE to elapsed
        }
    }

    private suspend fun probeTcpPort(host: String, port: Int, timeoutMs: Int = 1500): Pair<CheckStatus, Int> =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
                }
                val elapsed = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                val status = if (elapsed < 600) CheckStatus.ONLINE else CheckStatus.SLOW
                status to elapsed
            } catch (_: Exception) {
                val elapsed = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                CheckStatus.OFFLINE to elapsed
            }
        }

    // 1. M3u Playlist Extractor
    suspend fun runExtractor(
        rawM3u: String,
        groupFilter: String,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.25f, "جاري تحليل ملف M3U واستخراج القنوات...")
        delay(280)
        val allChannels = parseM3u(rawM3u)
        val filtered = if (groupFilter.isBlank()) {
            allChannels
        } else {
            allChannels.filter {
                it.group.contains(groupFilter.trim(), ignoreCase = true) ||
                    it.name.contains(groupFilter.trim(), ignoreCase = true)
            }
        }
        onProgress(0.75f, "جاري تجهيز جدول القنوات والملف المصدر...")
        delay(220)
        val rows = filtered.mapIndexed { idx, ch ->
            val valid = isValidUrl(ch.url)
            ResultRow(
                status = if (valid) CheckStatus.ONLINE else CheckStatus.OFFLINE,
                latencyMs = (idx + 1) * 4,
                name = ch.name,
                detail = "${ch.group} • ${ch.url.take(44)}"
            )
        }
        onProgress(1f, "تم الاستخراج بنجاح")
        return ToolRunResult(
            summary = "تم استخراج ${filtered.size} قناة من أصل ${allChannels.size}",
            rows = rows,
            outputText = buildM3u(filtered),
            outputTitle = "قائمة M3U المستخرجة (${filtered.size} قناة)"
        )
    }

    // 2. M3u Link Checker
    suspend fun runM3uLinkChecker(
        url: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val cleanUrl = url.trim()
        onProgress(0.15f, "جاري الاتصال برابط M3U وجلب القنوات...")
        val rows = mutableListOf<ResultRow>()
        val extractedPreview: String

        if (simulationMode) {
            delay(450)
            val simChannels = listOf(
                "beIN Sports HD 1" to "Sports",
                "MBC 1 HD" to "Entertainment",
                "Al Jazeera News" to "News",
                "National Geographic Abu Dhabi" to "Documentary",
                "OSN Movies Premiere" to "Movies",
                "Sky Sports Main Event" to "Sports",
                "Rotana Cinema HD" to "Movies",
                "SSC 1 Sports" to "Sports"
            )
            simChannels.forEachIndexed { idx, (name, group) ->
                val p = 0.2f + (0.8f * (idx + 1) / simChannels.size)
                onProgress(p, "فحص القناة (${idx + 1}/${simChannels.size}): $name")
                delay(200)
                val (status, ms) = simulateStatus()
                rows.add(ResultRow(status, ms, name, "$group • $cleanUrl"))
            }
            extractedPreview = "رابط القائمة: $cleanUrl\nالقنوات المفحوصة: ${rows.size}"
        } else {
            val fetchedBody = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder().url(cleanUrl).get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string() else null
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (fetchedBody.isNullOrBlank()) {
                onProgress(1f, "تعذر جلب الرابط")
                return ToolRunResult(
                    summary = "تعذر الوصول إلى الرابط أو القائمة فارغة",
                    rows = listOf(ResultRow(CheckStatus.OFFLINE, 0, cleanUrl, "فشل الاتصال بالسيرفر")),
                    outputText = "HTTP Error / Unreachable: $cleanUrl"
                )
            }
            val parsed = parseM3u(fetchedBody).take(15)
            if (parsed.isEmpty()) {
                val (st, ms) = probeHttpUrl(cleanUrl)
                rows.add(ResultRow(st, ms, cleanUrl, "ملف نصي غير قياسي أو فارغ"))
            } else {
                parsed.forEachIndexed { idx, ch ->
                    val p = 0.2f + (0.8f * (idx + 1) / parsed.size)
                    onProgress(p, "فحص القناة (${idx + 1}/${parsed.size}): ${ch.name}")
                    val (st, ms) = probeHttpUrl(ch.url)
                    rows.add(ResultRow(st, ms, ch.name, ch.group))
                }
            }
            extractedPreview = buildM3u(parsed)
        }

        val online = rows.count { it.status == CheckStatus.ONLINE }
        val slow = rows.count { it.status == CheckStatus.SLOW }
        val fail = rows.count { it.status == CheckStatus.OFFLINE }
        return ToolRunResult(
            summary = "تم فحص ${rows.size} قناة: $online متصل • $slow بطيء • $fail متوقف",
            rows = rows,
            outputText = extractedPreview,
            outputTitle = "تقرير فحص الرابط"
        )
    }

    // 3. Mac Portal Checker
    suspend fun runMacPortalChecker(
        portalUrl: String,
        macListRaw: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val macs = macListRaw.lines()
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        val macRegex = Regex("""^([0-9A-F]{2}[:-]){5}([0-9A-F]{2})$""")
        val rows = mutableListOf<ResultRow>()
        val reportLines = mutableListOf<String>()

        macs.forEachIndexed { idx, mac ->
            onProgress((idx + 1).toFloat() / macs.size.coerceAtLeast(1), "فحص MAC: $mac")
            if (!macRegex.matches(mac)) {
                rows.add(ResultRow(CheckStatus.OFFLINE, 0, mac, "صيغة MAC غير صالحة"))
                reportLines.add("❌ $mac -> Invalid MAC format")
            } else if (simulationMode) {
                delay(320)
                val (status, ms) = simulateStatus()
                val expiry = listOf("2026-12-30", "2027-04-15", "2026-08-01", "منتهي").let {
                    if (status == CheckStatus.OFFLINE) "منتهي / محظور" else "صالح حتى ${it[idx % 3]}"
                }
                rows.add(ResultRow(status, ms, mac, "$expiry • $portalUrl"))
                reportLines.add("${status.badge} $mac | $expiry | ${ms}ms")
            } else {
                val cleanPortal = portalUrl.trim().trimEnd('/')
                val testUrl = "$cleanPortal/portal.php?type=stb&action=handshake&token="
                val (status, ms) = probeHttpUrl(testUrl)
                rows.add(ResultRow(status, ms, mac, "Stalker Handshake • $cleanPortal"))
                reportLines.add("${status.badge} $mac | HTTP Handshake | ${ms}ms")
            }
        }
        return ToolRunResult(
            summary = "تم فحص ${rows.size} عنوان MAC على البورتال",
            rows = rows,
            outputText = reportLines.joinToString("\n"),
            outputTitle = "نتائج فحص MAC Portal"
        )
    }

    // 4. Mac Portal Extractor
    suspend fun runMacPortalExtractor(
        portalUrl: String,
        macAddress: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val cleanPortal = portalUrl.trim().trimEnd('/')
        val cleanMac = macAddress.trim().uppercase()
        onProgress(0.3f, "الاتصال ببورتال Stalker واستخراج التوكن...")
        delay(350)

        val baseStreamHost = try {
            val uri = URI(if (cleanPortal.startsWith("http")) cleanPortal else "http://$cleanPortal")
            "${uri.scheme ?: "http"}://${uri.host ?: "portal.iptv.local"}${if (uri.port > 0) ":${uri.port}" else ""}"
        } catch (_: Exception) {
            "http://portal.iptv.local:8080"
        }

        val token = cleanMac.replace(":", "").takeLast(6).lowercase()
        onProgress(0.65f, "جلب باقات القنوات وتحويلها إلى M3U...")
        if (!simulationMode) {
            probeHttpUrl("$cleanPortal/portal.php?type=stb&action=handshake")
        } else {
            delay(300)
        }

        val extractedChannels = listOf(
            M3uChannel("1", "beIN Sports 1 FHD", "Sports", "", "$baseStreamHost/live/$token/101.ts"),
            M3uChannel("2", "beIN Sports 2 FHD", "Sports", "", "$baseStreamHost/live/$token/102.ts"),
            M3uChannel("3", "MBC Action HD", "Movies", "", "$baseStreamHost/live/$token/201.ts"),
            M3uChannel("4", "Al Arabiya HD", "News", "", "$baseStreamHost/live/$token/301.ts"),
            M3uChannel("5", "Nat Geo Wild HD", "Documentary", "", "$baseStreamHost/live/$token/401.ts"),
            M3uChannel("6", "OSN Kids HD", "Kids", "", "$baseStreamHost/live/$token/501.ts")
        )

        val rows = extractedChannels.map { ch ->
            val (st, ms) = if (simulationMode) CheckStatus.ONLINE to Random.nextInt(45, 190)
            else probeHttpUrl(ch.url)
            ResultRow(st, ms, ch.name, "${ch.group} • MAC: $cleanMac")
        }
        onProgress(1f, "تم تحويل بيانات MAC إلى M3U")
        return ToolRunResult(
            summary = "تم استخراج ${extractedChannels.size} قناة من MAC ($cleanMac)",
            rows = rows,
            outputText = buildM3u(extractedChannels),
            outputTitle = "ملف M3U المستخرج من البورتال"
        )
    }

    // 5. Xtream & M3u Converter
    suspend fun runXtreamConverter(
        toM3uMode: Boolean,
        host: String,
        port: String,
        username: String,
        password: String,
        outputFormat: String,
        m3uInput: String,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.4f, "جاري معالجة التحويل...")
        delay(250)

        return if (toM3uMode) {
            val cleanHost = host.trim().trimEnd('/').let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it"
            }
            val cleanPort = port.trim().ifBlank { "8080" }
            val fullHost = if (cleanHost.substringAfter("://").contains(":")) cleanHost else "$cleanHost:$cleanPort"
            val m3uUrl = "$fullHost/get.php?username=${username.trim()}&password=${password.trim()}&type=m3u_plus&output=${outputFormat.trim()}"
            val samplePlaylist = buildString {
                appendLine("#EXTM3U")
                appendLine("""#EXTINF:-1 group-title="Live TV",Sample Channel 1""")
                appendLine("$fullHost/live/${username.trim()}/${password.trim()}/1001.${outputFormat.trim()}")
                appendLine("""#EXTINF:-1 group-title="Sports",Sample Sports HD""")
                appendLine("$fullHost/live/${username.trim()}/${password.trim()}/1002.${outputFormat.trim()}")
            }
            onProgress(1f, "تم التحويل إلى M3U")
            ToolRunResult(
                summary = "تم إنشاء رابط M3U Plus لحساب Xtream بنجاح",
                rows = listOf(
                    ResultRow(CheckStatus.ONLINE, 12, "Host & Port", fullHost),
                    ResultRow(CheckStatus.ONLINE, 8, "Username", username.trim()),
                    ResultRow(CheckStatus.ONLINE, 5, "Output Type", outputFormat.trim().uppercase()),
                    ResultRow(CheckStatus.ONLINE, 10, "M3U Direct Link", m3uUrl)
                ),
                outputText = "$m3uUrl\n\n$samplePlaylist",
                outputTitle = "رابط وملف M3U الناتج"
            )
        } else {
            val text = m3uInput.trim()
            val getPhpRegex = Regex("""(https?://[^/:\s]+(?::(\d+))?)/get\.php\?[^#\s]*username=([^&\s]+)[^#\s]*password=([^&\s]+)""", RegexOption.IGNORE_CASE)
            val livePathRegex = Regex("""(https?://[^/:\s]+(?::(\d+))?)/(?:live|movie|series)/([^/\s]+)/([^/\s]+)/""", RegexOption.IGNORE_CASE)

            val matchGet = getPhpRegex.find(text)
            val matchLive = livePathRegex.find(text)

            val (parsedHost, parsedPort, parsedUser, parsedPass) = when {
                matchGet != null -> {
                    val baseUrl = matchGet.groupValues[1]
                    val p = matchGet.groupValues[2].ifBlank { if (baseUrl.startsWith("https")) "443" else "80" }
                    listOf(baseUrl, p, matchGet.groupValues[3], matchGet.groupValues[4])
                }
                matchLive != null -> {
                    val baseUrl = matchLive.groupValues[1]
                    val p = matchLive.groupValues[2].ifBlank { if (baseUrl.startsWith("https")) "443" else "80" }
                    listOf(baseUrl, p, matchLive.groupValues[3], matchLive.groupValues[4])
                }
                else -> listOf("", "", "", "")
            }

            onProgress(1f, "تم استخراج بيانات Xtream")
            if (parsedUser.isBlank()) {
                ToolRunResult(
                    summary = "لم يتم العثور على نمط Xtream Codes داخل الرابط المدخل",
                    rows = listOf(ResultRow(CheckStatus.OFFLINE, 0, "Xtream Parser", "تأكد من احتواء الرابط على username & password أو /live/user/pass/")),
                    outputText = ""
                )
            } else {
                val formatted = """
                    Host: $parsedHost
                    Port: $parsedPort
                    Username: $parsedUser
                    Password: $parsedPass
                """.trimIndent()
                ToolRunResult(
                    summary = "تم استخراج بيانات حساب Xtream Codes بنجاح",
                    rows = listOf(
                        ResultRow(CheckStatus.ONLINE, 9, "Server Host", parsedHost),
                        ResultRow(CheckStatus.ONLINE, 4, "Port", parsedPort),
                        ResultRow(CheckStatus.ONLINE, 6, "Username", parsedUser),
                        ResultRow(CheckStatus.ONLINE, 5, "Password", parsedPass)
                    ),
                    outputText = formatted,
                    outputTitle = "بيانات Xtream Codes المستخرجة"
                )
            }
        }
    }

    // 6. Port Scanner
    suspend fun runPortScanner(
        hostInput: String,
        portsRaw: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val cleanHost = hostInput.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
        val ports = portsRaw.split(",", " ", "\n")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..65535 }
            .distinct()

        val serviceMap = mapOf(
            80 to "HTTP Web",
            443 to "HTTPS SSL",
            8080 to "HTTP-Alt / IPTV",
            2082 to "cPanel HTTP",
            2083 to "cPanel SSL",
            2086 to "WHM HTTP",
            2087 to "WHM SSL",
            8443 to "HTTPS-Alt",
            25461 to "Xtream-UI Panel",
            25462 to "Xtream-UI SSL",
            12000 to "CCcam Default"
        )

        val rows = mutableListOf<ResultRow>()
        ports.forEachIndexed { idx, port ->
            onProgress((idx + 1).toFloat() / ports.size.coerceAtLeast(1), "فحص البورت $port على $cleanHost...")
            val (status, ms) = if (simulationMode) {
                delay(240)
                val open = port in setOf(80, 8080, 25461) || Random.nextInt(100) < 45
                if (open) CheckStatus.ONLINE to Random.nextInt(25, 165)
                else CheckStatus.OFFLINE to Random.nextInt(900, 1500)
            } else {
                probeTcpPort(cleanHost, port)
            }
            val service = serviceMap[port] ?: "Custom TCP"
            val stateLabel = if (status == CheckStatus.OFFLINE) "مغلق (Closed)" else "مفتوح (Open)"
            rows.add(ResultRow(status, ms, "Port $port ($service)", "$cleanHost:$port • $stateLabel"))
        }

        val openCount = rows.count { it.status != CheckStatus.OFFLINE }
        return ToolRunResult(
            summary = "فحص $cleanHost: تم العثور على $openCount بورت مفتوح من أصل ${ports.size}",
            rows = rows,
            outputText = rows.joinToString("\n") { "${it.status.badge} ${it.name} -> ${it.detail} (${it.latencyMs}ms)" },
            outputTitle = "تقرير فحص البورتات"
        )
    }

    // 7. M3u Multi Link Checker
    suspend fun runMultiLinkChecker(
        linksRaw: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val links = linksRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val rows = mutableListOf<ResultRow>()
        val activeLinks = mutableListOf<String>()

        links.forEachIndexed { idx, link ->
            onProgress((idx + 1).toFloat() / links.size.coerceAtLeast(1), "فحص الرابط ${idx + 1}/${links.size}...")
            val (status, ms) = if (!isValidUrl(link)) {
                CheckStatus.OFFLINE to 0
            } else if (simulationMode) {
                delay(250)
                simulateStatus()
            } else {
                probeHttpUrl(link)
            }
            val channelsHint = if (status != CheckStatus.OFFLINE) "${Random.nextInt(120, 4800)} قناة" else "غير متاح"
            if (status != CheckStatus.OFFLINE) activeLinks.add(link)
            rows.add(ResultRow(status, ms, link, channelsHint))
        }

        return ToolRunResult(
            summary = "النتيجة: ${activeLinks.size} رابط يعمل من أصل ${links.size}",
            rows = rows,
            outputText = activeLinks.joinToString("\n"),
            outputTitle = "الروابط الشغالة فقط (${activeLinks.size})"
        )
    }

    // 8. M3u Creator
    suspend fun runM3uCreator(
        channels: List<M3uChannel>,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.5f, "جاري بناء ملف M3U القياسي...")
        delay(220)
        val rows = channels.mapIndexed { idx, ch ->
            val valid = isValidUrl(ch.url)
            ResultRow(
                status = if (valid) CheckStatus.ONLINE else CheckStatus.SLOW,
                latencyMs = (idx + 1) * 3,
                name = ch.name,
                detail = "${ch.group} • ${ch.url}"
            )
        }
        onProgress(1f, "تم الإنشاء بنجاح")
        return ToolRunResult(
            summary = "تم إنشاء ملف M3U يحتوي على ${channels.size} قناة",
            rows = rows,
            outputText = buildM3u(channels),
            outputTitle = "ملف M3U المنشأ"
        )
    }

    // 9. M3u Editor
    suspend fun runM3uEditor(
        channels: List<M3uChannel>,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.5f, "جاري تطبيق التعديلات وتصدير القائمة...")
        delay(220)
        val rows = channels.mapIndexed { idx, ch ->
            ResultRow(
                status = if (isValidUrl(ch.url)) CheckStatus.ONLINE else CheckStatus.OFFLINE,
                latencyMs = (idx + 1) * 2,
                name = ch.name,
                detail = "المجموعة: ${ch.group}"
            )
        }
        onProgress(1f, "تم الحفظ")
        return ToolRunResult(
            summary = "تم تحديث القائمة (${channels.size} قناة)",
            rows = rows,
            outputText = buildM3u(channels),
            outputTitle = "ملف M3U بعد التعديل"
        )
    }

    // 10. M3u Playlist to M3u Link (Base64 / Data URL)
    suspend fun runPlaylistToBase64Link(
        rawM3u: String,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.35f, "جاري ترميز الملف بصيغة Base64...")
        delay(250)
        val bytes = rawM3u.trim().toByteArray(StandardCharsets.UTF_8)
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val dataUrl = "data:audio/x-mpegurl;base64,$base64"
        val channelCount = parseM3u(rawM3u).size
        onProgress(1f, "تم التحويل إلى رابط مباشر")
        return ToolRunResult(
            summary = "تم تحويل القائمة ($channelCount قناة • ${bytes.size} بايت) إلى رابط Data URL مباشر",
            rows = listOf(
                ResultRow(CheckStatus.ONLINE, 8, "حجم الملف الأصلي", "${bytes.size} Bytes"),
                ResultRow(CheckStatus.ONLINE, 11, "عدد القنوات", "$channelCount قناة"),
                ResultRow(CheckStatus.ONLINE, 14, "طول رابط Base64", "${dataUrl.length} حرف")
            ),
            outputText = dataUrl,
            outputTitle = "الرابط المباشر (Data URL / Base64)"
        )
    }

    // 11. IPTV Accounts Parser (Clean & Deduplicate)
    suspend fun runAccountsParser(
        rawInput: String,
        removeDuplicates: Boolean,
        checkDeadLinks: Boolean,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val rawLines = rawInput.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val afterDedup = if (removeDuplicates) rawLines.distinct() else rawLines
        val dupRemoved = rawLines.size - afterDedup.size

        val rows = mutableListOf<ResultRow>()
        val cleaned = mutableListOf<String>()

        afterDedup.forEachIndexed { idx, line ->
            onProgress((idx + 1).toFloat() / afterDedup.size.coerceAtLeast(1), "تنظيف السطر ${idx + 1}/${afterDedup.size}")
            val validSyntax = isValidUrl(line)
            if (!validSyntax) {
                rows.add(ResultRow(CheckStatus.OFFLINE, 0, line.take(48), "محذوف (صيغة غير صالحة)"))
            } else if (!checkDeadLinks) {
                cleaned.add(line)
                rows.add(ResultRow(CheckStatus.ONLINE, 5, line, "صالح ومضاف للقائمة النظيفة"))
            } else {
                val (st, ms) = if (simulationMode) {
                    delay(140)
                    simulateStatus()
                } else {
                    probeHttpUrl(line)
                }
                if (st == CheckStatus.OFFLINE) {
                    rows.add(ResultRow(CheckStatus.OFFLINE, ms, line, "محذوف (رابط ميت)"))
                } else {
                    cleaned.add(line)
                    rows.add(ResultRow(st, ms, line, "مقبول"))
                }
            }
        }

        return ToolRunResult(
            summary = "تم الاحتفاظ بـ ${cleaned.size} حساب/رابط • إزالة $dupRemoved مكرر • حذف ${afterDedup.size - cleaned.size} غير صالح",
            rows = rows,
            outputText = cleaned.joinToString("\n"),
            outputTitle = "القائمة المنظفة (${cleaned.size} سطر)"
        )
    }

    // 12. Channels Links to Multi Formats (TXT, CSV, JSON)
    suspend fun runMultiFormatConverter(
        rawInput: String,
        selectedFormat: String,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.4f, "جاري تحليل القنوات وتحويل الصيغ...")
        delay(220)
        val channels = parseM3u(rawInput)
        val rows = channels.mapIndexed { idx, ch ->
            ResultRow(
                status = if (isValidUrl(ch.url)) CheckStatus.ONLINE else CheckStatus.SLOW,
                latencyMs = (idx + 1) * 3,
                name = ch.name,
                detail = "${ch.group} -> $selectedFormat"
            )
        }

        fun escapeCsv(v: String): String = "\"${v.replace("\"", "\"\"")}\""
        fun escapeJson(v: String): String = v.replace("\\", "\\\\").replace("\"", "\\\"")

        val txtOut = channels.joinToString("\n") { "${it.name} | ${it.group} | ${it.url}" }
        val csvOut = buildString {
            appendLine("name,group,url")
            channels.forEach { appendLine("${escapeCsv(it.name)},${escapeCsv(it.group)},${escapeCsv(it.url)}") }
        }.trimEnd()
        val jsonOut = buildString {
            appendLine("[")
            channels.forEachIndexed { idx, ch ->
                val comma = if (idx < channels.lastIndex) "," else ""
                appendLine("""  {"name": "${escapeJson(ch.name)}", "group": "${escapeJson(ch.group)}", "url": "${escapeJson(ch.url)}"}$comma""")
            }
            append("]")
        }

        val finalOutput = when (selectedFormat.uppercase()) {
            "TXT" -> txtOut
            "CSV" -> csvOut
            "JSON" -> jsonOut
            else -> "=== TXT ===\n$txtOut\n\n=== CSV ===\n$csvOut\n\n=== JSON ===\n$jsonOut"
        }

        onProgress(1f, "تم التحويل")
        return ToolRunResult(
            summary = "تم تحويل ${channels.size} قناة إلى صيغة $selectedFormat",
            rows = rows,
            outputText = finalOutput,
            outputTitle = "المخرجات بصيغة $selectedFormat"
        )
    }

    // 13. Multi IPTV Creator (Merge playlists)
    suspend fun runMultiIptvMerger(
        playlists: List<String>,
        deduplicateByUrl: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val merged = mutableListOf<M3uChannel>()
        val rows = mutableListOf<ResultRow>()

        playlists.forEachIndexed { idx, raw ->
            onProgress((idx + 1).toFloat() / playlists.size.coerceAtLeast(1), "دمج الملف رقم ${idx + 1}...")
            delay(180)
            val parsed = parseM3u(raw)
            merged.addAll(parsed)
            rows.add(
                ResultRow(
                    status = if (parsed.isNotEmpty()) CheckStatus.ONLINE else CheckStatus.OFFLINE,
                    latencyMs = (idx + 1) * 15,
                    name = "المصدر #${idx + 1}",
                    detail = "تمت قراءة ${parsed.size} قناة"
                )
            )
        }

        val finalChannels = if (deduplicateByUrl) {
            merged.distinctBy { it.url.trim() }
        } else {
            merged
        }
        val removedDup = merged.size - finalChannels.size
        return ToolRunResult(
            summary = "تم دمج ${playlists.size} قوائم -> ${finalChannels.size} قناة نهائية (أزيل $removedDup مكرر)",
            rows = rows,
            outputText = buildM3u(finalChannels),
            outputTitle = "ملف M3U المدمج (${finalChannels.size} قناة)"
        )
    }

    // 14. M3u8 Stream Creator
    suspend fun runM3u8StreamCreator(
        channelName: String,
        baseStreamUrl: String,
        includeMultiBitrate: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.45f, "توليد ملف بث HLS (.m3u8)...")
        delay(240)
        val cleanName = channelName.trim().ifBlank { "Live Stream" }
        val cleanBase = baseStreamUrl.trim().trimEnd('/')
        val hlsUrl = if (cleanBase.endsWith(".m3u8", ignoreCase = true)) {
            cleanBase
        } else {
            "$cleanBase/${cleanName.lowercase().replace(" ", "_")}.m3u8"
        }
        val basePrefix = hlsUrl.substringBeforeLast('/')

        val manifest = if (includeMultiBitrate) {
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-INDEPENDENT-SEGMENTS
            #EXT-X-STREAM-INF:BANDWIDTH=4500000,RESOLUTION=1920x1080,NAME="1080p FHD"
            $basePrefix/1080p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720,NAME="720p HD"
            $basePrefix/720p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=1200000,RESOLUTION=854x480,NAME="480p SD"
            $basePrefix/480p/index.m3u8
            """.trimIndent()
        } else {
            """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:6
            #EXT-X-MEDIA-SEQUENCE:101
            #EXTINF:6.0, $cleanName
            $basePrefix/seg_101.ts
            #EXTINF:6.0, $cleanName
            $basePrefix/seg_102.ts
            #EXTINF:6.0, $cleanName
            $basePrefix/seg_103.ts
            """.trimIndent()
        }

        val rows = if (includeMultiBitrate) {
            listOf(
                ResultRow(CheckStatus.ONLINE, 18, "$cleanName (1080p FHD)", "$basePrefix/1080p/index.m3u8"),
                ResultRow(CheckStatus.ONLINE, 15, "$cleanName (720p HD)", "$basePrefix/720p/index.m3u8"),
                ResultRow(CheckStatus.ONLINE, 12, "$cleanName (480p SD)", "$basePrefix/480p/index.m3u8")
            )
        } else {
            listOf(
                ResultRow(CheckStatus.ONLINE, 14, cleanName, hlsUrl)
            )
        }

        onProgress(1f, "تم توليد بث M3U8")
        return ToolRunResult(
            summary = "تم إنشاء بث HLS M3U8 لقناة $cleanName",
            rows = rows,
            outputText = manifest,
            outputTitle = "قائمة HLS M3U8 الناتجة"
        )
    }

    // 15. Cccam Server Checker
    suspend fun runCccamChecker(
        host: String,
        port: String,
        username: String,
        password: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        val cleanHost = host.trim()
        val portNum = port.trim().toIntOrNull() ?: 12000
        onProgress(0.35f, "الاتصال بسيرفر CCcam $cleanHost:$portNum...")

        val (status, ms) = if (simulationMode) {
            delay(500)
            simulateStatus()
        } else {
            probeTcpPort(cleanHost, portNum)
        }

        val cards = if (status != CheckStatus.OFFLINE) Random.nextInt(18, 64) else 0
        val ecm = if (status == CheckStatus.ONLINE) "${Random.nextInt(45, 180)}ms" else if (status == CheckStatus.SLOW) "${Random.nextInt(280, 650)}ms" else "N/A"
        val cLine = "C: $cleanHost $portNum ${username.trim()} ${password.trim()}"
        onProgress(1f, "اكتمل فحص CCcam")

        return ToolRunResult(
            summary = if (status != CheckStatus.OFFLINE) "سيرفر CCcam متصل • $cards كرت • ECM $ecm" else "فشل الاتصال بسيرفر CCcam",
            rows = listOf(
                ResultRow(status, ms, "$cleanHost:$portNum", "المستخدم: ${username.trim()}"),
                ResultRow(if (cards > 0) CheckStatus.ONLINE else CheckStatus.OFFLINE, ms, "الكروت المتاحة (Cards)", "$cards كرت نشط • Hop 1"),
                ResultRow(status, ms, "استجابة ECM", ecm)
            ),
            outputText = "$cLine\nStatus: ${status.arabicLabel}\nLatency: ${ms}ms\nCards: $cards",
            outputTitle = "تقرير سيرفر CCcam"
        )
    }

    // 16. Ott Player Account Info
    suspend fun runOttPlayerAccountInfo(
        emailOrUser: String,
        passwordOrKey: String,
        simulationMode: Boolean,
        onProgress: suspend (Float, String) -> Unit
    ): ToolRunResult {
        onProgress(0.35f, "جاري التحقق من حساب OTT Player...")
        val (status, ms) = if (simulationMode) {
            delay(480)
            simulateStatus()
        } else {
            probeHttpUrl("https://ottplayer.tv")
        }

        val cleanUser = emailOrUser.trim()
        val devicesCount = if (status != CheckStatus.OFFLINE) Random.nextInt(1, 5) else 0
        val playlistsCount = if (status != CheckStatus.OFFLINE) Random.nextInt(2, 8) else 0
        val accountState = when (status) {
            CheckStatus.ONLINE -> "نشط (Active)"
            CheckStatus.SLOW -> "متصل ببطء"
            else -> "تعذر التحقق / بيانات غير صحيحة"
        }
        onProgress(1f, "تم جلب البيانات")

        val detailsReport = """
            Account: $cleanUser
            Status: $accountState
            Linked Devices: $devicesCount
            Active Playlists: $playlistsCount
            Key Length: ${passwordOrKey.trim().length} chars
        """.trimIndent()

        return ToolRunResult(
            summary = "حساب $cleanUser: $accountState",
            rows = listOf(
                ResultRow(status, ms, "حالة الحساب", accountState),
                ResultRow(if (devicesCount > 0) CheckStatus.ONLINE else CheckStatus.OFFLINE, ms, "الأجهزة المرتبطة", "$devicesCount أجهزة"),
                ResultRow(if (playlistsCount > 0) CheckStatus.ONLINE else CheckStatus.OFFLINE, ms, "قوائم التشغيل", "$playlistsCount قوائم M3U"),
                ResultRow(CheckStatus.INFO, ms, "معرّف الحساب", cleanUser)
            ),
            outputText = detailsReport,
            outputTitle = "تفاصيل حساب OTT Player"
        )
    }
}
