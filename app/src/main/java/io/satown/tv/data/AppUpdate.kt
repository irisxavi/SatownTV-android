package io.satown.tv.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Kiểm tra bản mới — phần THUẦN (parse + so sánh), test được trên JVM.
 *
 * Nguồn: GitHub Releases của repo CÔNG KHAI [UPDATE_REPO] (repo mã nguồn SatownTV là private nên app
 * không đọc được nếu không nhúng token — không nhúng). Quy ước phát hành:
 *  - tag `v<versionName>-<versionCode>`, vd `v1.0.1-101`
 *  - asset `SatownTV-<flavor>-<versionName>-<versionCode>.apk` (flavor = `tv` | `mobile`)
 */
const val UPDATE_REPO = "irisxavi/SatownTV-releases"
const val UPDATE_API_URL = "https://api.github.com/repos/$UPDATE_REPO/releases/latest"

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val sizeBytes: Long,
)

private val TAG_REGEX = Regex("""^v?(.+)-(\d+)$""")

/** Trả null nếu JSON hỏng, tag sai quy ước, hoặc release không có APK cho [flavor]. */
fun parseLatestRelease(json: String, flavor: String): UpdateInfo? {
    val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
    val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull ?: return null
    val m = TAG_REGEX.matchEntire(tag) ?: return null
    val code = m.groupValues[2].toIntOrNull() ?: return null
    val assets = (root["assets"] as? JsonArray) ?: return null
    val asset = assets.map { it.jsonObject }.firstOrNull { a -> assetMatches(a, flavor) } ?: return null
    val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return null
    return UpdateInfo(
        versionName = m.groupValues[1],
        versionCode = code,
        apkUrl = url,
        sizeBytes = asset["size"]?.jsonPrimitive?.longOrNull ?: -1L,
    )
}

private fun assetMatches(a: JsonObject, flavor: String): Boolean {
    val name = a["name"]?.jsonPrimitive?.contentOrNull ?: return false
    // "-tv-" chứ không phải "tv": tránh khớp nhầm tên khác chứa chữ "tv"
    return name.endsWith(".apk") && name.contains("-$flavor-")
}

fun isNewerVersion(remoteCode: Int, currentCode: Int): Boolean = remoteCode > currentCode
