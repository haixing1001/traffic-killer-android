package com.traffickiller.android

import java.net.URI
import java.util.Locale
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

data class PresetNode(
    val title: String,
    val url: String,
    val userAgent: String? = null
)

object PresetNodes {
    const val MIGU_VIDEO_USER_AGENT = "MGPlayer4Android/v9.67.0.2.28/MGProxy/1.8.10.1"

    /** Native Migu playurl/v1 dynamic targets (resolved locally via MD5 sign + ddCalcu). */
    const val MIGU_LIVE_LOCAL_URL =
        "https://play.miguvideo.com/playurl/v1/play/playurl?contId=608807420"
    const val MIGU_VOD_LOCAL_URL =
        "https://play.miguvideo.com/playurl/v1/play/playurl?contId=738323833"

    /** External Migu live provider entry. */
    const val MIGU_LIVE_EXTERNAL_URL =
        "http://154.8.225.238:9991/migu/migu.php?id=624878356"
    private const val MIGU_LIVE_EXTERNAL_PREFIX =
        "http://154.8.225.238:9991/migu/migu.php"

    private val miguVideoHostSuffixes = arrayOf("cmvideo.cn", "miguvideo.com")

    val items: List<PresetNode> = listOf(
        PresetNode("自定义链接", ""),
        PresetNode(
            "移动云手机 H5 JS（326KB）",
            "https://cloudphoneh5.buy.139.com/public-assets/fp.min.js"
        ),
        PresetNode(
            "移动云手机 引导图（729KB）",
            "https://cloudphoneh5.buy.139.com/img/guide_buy_bg-XxZHjiAP.png"
        ),
        PresetNode(
            "移动云手机 Banner（392KB）",
            "https://cloud.139.com/cloudimage/dashboard/202604/2039876149437403136.png"
        ),
        PresetNode(
            "咪咕快游 影之刃零（342MB）",
            "https://gcache.migu.cn/prod/upload/game_resource/small_screen_file/202610/1410/34/media-file-696ca8be0e3748139e6e6f988447644c/yingzhirenling.mp4"
        ),
        PresetNode(
            "咪咕快游 Banner（706KB）",
            "https://gcache.migu.cn/prod/upload/game_resource/channel_for_homepage_game2/202610/2910/51/20261029105122602_mgwebp1.webp"
        ),
        PresetNode(
            "咪咕视频 直播（本地取址）",
            MIGU_LIVE_LOCAL_URL
        ),
        PresetNode(
            "咪咕视频 视频（本地取址）",
            MIGU_VOD_LOCAL_URL
        ),
        PresetNode(
            "咪咕视频 直播（外部取址）",
            MIGU_LIVE_EXTERNAL_URL
        )
    )

    /** True when the URL must be resolved dynamically (local playurl/v1 or external provider). */
    fun isDynamicLiveUrl(url: String): Boolean {
        val trimmed = url.trim()
        return MiguPlayUrlSigner.parseDynamicTarget(trimmed) != null ||
            trimmed.startsWith(MIGU_LIVE_EXTERNAL_PREFIX)
    }

    fun isMiguVideoHost(url: String): Boolean {
        val host = try {
            URI(url.trim()).host?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        }
        return host != null && miguVideoHostSuffixes.any { host == it || host.endsWith(".$it") }
    }

    fun resolveUserAgent(url: String, defaultUserAgent: String): String {
        val normalizedUrl = url.trim()
        items.firstOrNull { it.url == normalizedUrl && !it.userAgent.isNullOrBlank() }
            ?.userAgent
            ?.let { return it }

        if (isMiguVideoHost(normalizedUrl)) {
            return MIGU_VIDEO_USER_AGENT
        }
        return defaultUserAgent
    }
}

object TrafficUnitFormatter {
    const val MIN_THREADS = 1
    const val MAX_THREADS = 32
    const val DEFAULT_THREADS = 4
    const val GIB_BYTES = 1024L * 1024L * 1024L

    private val byteUnits = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    private val bytePrecisions = intArrayOf(0, 0, 1, 2, 2, 2)
    private val speedUnits = arrayOf("B/s", "KB/s", "MB/s", "GB/s", "TB/s", "PB/s")
    private val bitUnits = arrayOf("bps", "Kbps", "Mbps", "Gbps", "Tbps", "Pbps")
    private val bitPrecisions = intArrayOf(0, 0, 2, 2, 2, 2)

    fun clampThreadCount(raw: Int): Int = raw.coerceIn(MIN_THREADS, MAX_THREADS)

    fun parseThreadCount(raw: String): Int =
        raw.trim().toIntOrNull()?.let(::clampThreadCount) ?: DEFAULT_THREADS

    fun parseLimitGbToBytes(raw: String): Long {
        val gb = raw.trim().toDoubleOrNull() ?: return 0L
        if (!gb.isFinite() || gb <= 0.0) return 0L
        return (gb * GIB_BYTES.toDouble()).toLong().coerceAtLeast(1L)
    }

    fun isValidHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun formatBytes(bytes: Long): String =
        formatUnits(bytes.toDouble(), 1024.0, byteUnits, bytePrecisions)

    fun formatSpeed(bytesPerSec: Double): String =
        formatUnits(bytesPerSec, 1024.0, speedUnits, bytePrecisions)

    fun formatBitsPerSec(bitsPerSec: Double): String =
        formatUnits(bitsPerSec, 1000.0, bitUnits, bitPrecisions)

    private fun formatUnits(
        value: Double,
        base: Double,
        units: Array<String>,
        precisions: IntArray
    ): String {
        if (!value.isFinite() || value <= 0.0) return "0${units[0]}"
        val rawIndex = floor(ln(value) / ln(base)).toInt()
        val idx = rawIndex.coerceIn(0, units.lastIndex)
        val scaled = value / base.pow(idx.toDouble())
        val digits = precisions[idx]
        return String.format(Locale.US, "%.${digits}f%s", scaled, units[idx])
    }
}
