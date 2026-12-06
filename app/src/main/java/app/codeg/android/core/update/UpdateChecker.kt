package app.codeg.android.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** The fork's rolling release; its APK asset is replaced in place on every build. */
private const val RELEASE_API =
    "https://api.github.com/repos/1229984599/codeg-android-fork/releases/tags/fork-latest"

/** Where the newest fork build lives and when GitHub first saw the asset. */
data class UpdateInfo(val apkUrl: String, val createdAt: String)

/**
 * Client-only update check against the fork's release. The asset date is compared with this
 * install's `lastUpdateTime`, so the app only needs to know when *this* copy was installed.
 */
object UpdateChecker {

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "codeg-android")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val assets = JSONObject(body).optJSONArray("assets") ?: return@runCatching null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    if (!asset.optString("name").endsWith(".apk", ignoreCase = true)) continue
                    return@runCatching UpdateInfo(
                        apkUrl = asset.optString("browser_download_url"),
                        createdAt = asset.optString("created_at"),
                    )
                }
                null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}