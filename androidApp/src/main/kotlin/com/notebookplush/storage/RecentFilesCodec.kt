package com.notebookplush.storage

import com.notebookplush.model.RecentFile
import com.notebookplush.model.RecentFilesLimit
import org.json.JSONArray
import org.json.JSONObject

/** The recent files as they are kept in the preferences. */
internal object RecentFilesCodec {
    fun encode(recent: List<RecentFile>): String =
        JSONArray(recent.map { JSONObject().put("uri", it.uri).put("name", it.name) }).toString()

    /** What cannot be read is passed over, and nothing at all is an empty list. */
    fun decode(encoded: String?): List<RecentFile> {
        if (encoded.isNullOrEmpty()) return emptyList()
        return runCatching {
            val items = JSONArray(encoded)
            (0 until items.length()).mapNotNull { index ->
                val item = items.optJSONObject(index) ?: return@mapNotNull null
                val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                RecentFile(uri, item.optString("name").ifBlank { uri.substringAfterLast('/') })
            }.distinctBy { it.uri }.take(RecentFilesLimit)
        }.getOrDefault(emptyList())
    }
}
