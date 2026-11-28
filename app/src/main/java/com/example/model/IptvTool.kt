package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolId(val routeKey: String) {
    M3U_PLAYLIST_EXTRACTOR("m3u_playlist_extractor"),
    M3U_LINK_CHECKER("m3u_link_checker"),
    MAC_PORTAL_CHECKER("mac_portal_checker"),
    MAC_PORTAL_EXTRACTOR("mac_portal_extractor"),
    XTREAM_M3U_CONVERTER("xtream_m3u_converter"),
    PORT_SCANNER("port_scanner"),
    M3U_MULTI_LINK_CHECKER("m3u_multi_link_checker"),
    M3U_CREATOR("m3u_creator"),
    M3U_EDITOR("m3u_editor"),
    M3U_PLAYLIST_TO_LINK("m3u_playlist_to_link"),
    IPTV_ACCOUNTS_PARSER("iptv_accounts_parser"),
    CHANNELS_MULTI_FORMATS("channels_multi_formats"),
    MULTI_IPTV_CREATOR("multi_iptv_creator"),
    M3U8_STREAM_CREATOR("m3u8_stream_creator"),
    CCCAM_SERVER_CHECKER("cccam_server_checker"),
    OTT_PLAYER_ACCOUNT_INFO("ott_player_account_info");

    companion object {
        fun fromKey(key: String?): ToolId? = entries.firstOrNull { it.routeKey == key }
    }
}

data class IptvToolSpec(
    val id: ToolId,
    val number: Int,
    val englishTitle: String,
    val arabicDescription: String,
    val icon: ImageVector,
    val accentColor: Color,
    val supportsLiveNetwork: Boolean,
    val actionLabel: String
)

object ToolCatalog {
    val allTools: List<IptvToolSpec> = listOf(
        IptvToolSpec(
            id = ToolId.M3U_PLAYLIST_EXTRACTOR,
            number = 1,
            englishTitle = "M3u Playlist Extractor",
            arabicDescription = "استخراج القنوات من ملف M3U وتصديرها",
            icon = Icons.Rounded.ContentCut,
            accentColor = Color(0xFF00E5FF),
            supportsLiveNetwork = false,
            actionLabel = "استخراج القنوات"
        ),
        IptvToolSpec(
            id = ToolId.M3U_LINK_CHECKER,
            number = 2,
            englishTitle = "M3u Link Checker",
            arabicDescription = "فحص رابط M3U واحد وإظهار حالة القنوات بداخله",
            icon = Icons.Rounded.FactCheck,
            accentColor = Color(0xFF10B981),
            supportsLiveNetwork = true,
            actionLabel = "بدء الفحص"
        ),
        IptvToolSpec(
            id = ToolId.MAC_PORTAL_CHECKER,
            number = 3,
            englishTitle = "Mac Portal Checker",
            arabicDescription = "فحص سيرفرات MAC (Stalker Portal)",
            icon = Icons.Rounded.Router,
            accentColor = Color(0xFFA855F7),
            supportsLiveNetwork = true,
            actionLabel = "فحص البورتال"
        ),
        IptvToolSpec(
            id = ToolId.MAC_PORTAL_EXTRACTOR,
            number = 4,
            englishTitle = "Mac Portal Extractor",
            arabicDescription = "استخراج بيانات MAC من البورتال وتحويلها إلى M3U",
            icon = Icons.Rounded.Key,
            accentColor = Color(0xFFEC4899),
            supportsLiveNetwork = true,
            actionLabel = "استخراج وتحويل"
        ),
        IptvToolSpec(
            id = ToolId.XTREAM_M3U_CONVERTER,
            number = 5,
            englishTitle = "Xtream & M3u Converter",
            arabicDescription = "تحويل حساب Xtream Codes إلى ملف M3U والعكس",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = Color(0xFF38BDF8),
            supportsLiveNetwork = false,
            actionLabel = "تحويل الآن"
        ),
        IptvToolSpec(
            id = ToolId.PORT_SCANNER,
            number = 6,
            englishTitle = "Port Scanner",
            arabicDescription = "فحص البورتات المفتوحة لسيرفر معين (80, 8080, 2082, 2086, 25461)",
            icon = Icons.Rounded.Radar,
            accentColor = Color(0xFFF59E0B),
            supportsLiveNetwork = true,
            actionLabel = "فحص البورتات"
        ),
        IptvToolSpec(
            id = ToolId.M3U_MULTI_LINK_CHECKER,
            number = 7,
            englishTitle = "M3u Multi Link Checker",
            arabicDescription = "فحص عدة روابط M3U في وقت واحد (Bulk check)",
            icon = Icons.Rounded.PlaylistAddCheck,
            accentColor = Color(0xFF22C55E),
            supportsLiveNetwork = true,
            actionLabel = "فحص الروابط"
        ),
        IptvToolSpec(
            id = ToolId.M3U_CREATOR,
            number = 8,
            englishTitle = "M3u Creator",
            arabicDescription = "إنشاء ملف M3U من الصفر (إدخال اسم القناة والرابط)",
            icon = Icons.Rounded.AddCircleOutline,
            accentColor = Color(0xFF06B6D4),
            supportsLiveNetwork = false,
            actionLabel = "إنشاء ملف M3U"
        ),
        IptvToolSpec(
            id = ToolId.M3U_EDITOR,
            number = 9,
            englishTitle = "M3u Editor",
            arabicDescription = "تعديل ملف M3U (تغيير الأسماء، حذف قنوات، إعادة تسمية المجموعات)",
            icon = Icons.Rounded.EditNote,
            accentColor = Color(0xFF8B5CF6),
            supportsLiveNetwork = false,
            actionLabel = "تطبيق وحفظ التعديلات"
        ),
        IptvToolSpec(
            id = ToolId.M3U_PLAYLIST_TO_LINK,
            number = 10,
            englishTitle = "M3u Playlist to M3u Link",
            arabicDescription = "رفع ملف M3U وتحويله إلى رابط مباشر (Base64 / Data URL)",
            icon = Icons.Rounded.Link,
            accentColor = Color(0xFF14B8A6),
            supportsLiveNetwork = false,
            actionLabel = "تحويل إلى رابط مباشر"
        ),
        IptvToolSpec(
            id = ToolId.IPTV_ACCOUNTS_PARSER,
            number = 11,
            englishTitle = "IPTV Accounts Parser",
            arabicDescription = "فرز وتنظيف قوائم IPTV (إزالة المكرر، إزالة الروابط الميتة)",
            icon = Icons.Rounded.CleaningServices,
            accentColor = Color(0xFFF97316),
            supportsLiveNetwork = true,
            actionLabel = "فرز وتنظيف القائمة"
        ),
        IptvToolSpec(
            id = ToolId.CHANNELS_MULTI_FORMATS,
            number = 12,
            englishTitle = "Channels Links to Multi Formats",
            arabicDescription = "تحويل روابط القنوات إلى صيغ متعددة (TXT, CSV, JSON)",
            icon = Icons.Rounded.Code,
            accentColor = Color(0xFF6366F1),
            supportsLiveNetwork = false,
            actionLabel = "تحويل الصيغ"
        ),
        IptvToolSpec(
            id = ToolId.MULTI_IPTV_CREATOR,
            number = 13,
            englishTitle = "Multi IPTV Creator",
            arabicDescription = "دمج عدة ملفات M3U في ملف واحد",
            icon = Icons.Rounded.LibraryAdd,
            accentColor = Color(0xFFD946EF),
            supportsLiveNetwork = false,
            actionLabel = "دمج القوائم"
        ),
        IptvToolSpec(
            id = ToolId.M3U8_STREAM_CREATOR,
            number = 14,
            englishTitle = "M3u8 Stream Creator",
            arabicDescription = "إنشاء روابط بث M3u8 من قنوات مباشرة",
            icon = Icons.Rounded.LiveTv,
            accentColor = Color(0xFFEF4444),
            supportsLiveNetwork = false,
            actionLabel = "توليد بث M3u8"
        ),
        IptvToolSpec(
            id = ToolId.CCCAM_SERVER_CHECKER,
            number = 15,
            englishTitle = "Cccam Server Checker",
            arabicDescription = "فحص سيرفرات Cccam (إدخال Host, Port, User, Pass)",
            icon = Icons.Rounded.Dns,
            accentColor = Color(0xFFEAB308),
            supportsLiveNetwork = true,
            actionLabel = "فحص السيرفر"
        ),
        IptvToolSpec(
            id = ToolId.OTT_PLAYER_ACCOUNT_INFO,
            number = 16,
            englishTitle = "Ott Player Account Info",
            arabicDescription = "جلب معلومات حساب OTT Player",
            icon = Icons.Rounded.AccountCircle,
            accentColor = Color(0xFF3B82F6),
            supportsLiveNetwork = true,
            actionLabel = "جلب معلومات الحساب"
        )
    )

    fun getById(id: ToolId): IptvToolSpec = allTools.first { it.id == id }
}
