package com.example.model

enum class CheckStatus(val badge: String, val arabicLabel: String) {
    ONLINE("✅", "متصل"),
    SLOW("⚠️", "بطيء"),
    OFFLINE("❌", "غير متصل"),
    INFO("ℹ️", "معلومة")
}

data class ResultRow(
    val status: CheckStatus,
    val latencyMs: Int,
    val name: String,
    val detail: String
)

data class M3uChannel(
    val id: String,
    val name: String,
    val group: String,
    val logo: String = "",
    val url: String
)

data class ToolRunResult(
    val summary: String,
    val rows: List<ResultRow>,
    val outputText: String = "",
    val outputTitle: String = "المخرجات الجاهزة",
    val successCount: Int = rows.count { it.status == CheckStatus.ONLINE },
    val slowCount: Int = rows.count { it.status == CheckStatus.SLOW },
    val failCount: Int = rows.count { it.status == CheckStatus.OFFLINE }
)
