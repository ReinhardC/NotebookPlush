package com.notebookplush

import org.json.JSONArray

/** Newest-first values for the find and replace fields' history popups. */
internal object SearchHistory {
    /** Kept per field; the popup lists the entries containing what is typed. */
    const val Limit = 50

    /** Moves [entered] to the front, dropping any earlier copy of it in another case. */
    fun record(history: List<String>, entered: String): List<String> {
        if (entered.isBlank()) return history
        return (listOf(entered) + history.filterNot { it.equals(entered, ignoreCase = true) }).take(Limit)
    }

    fun remove(history: List<String>, value: String): List<String> =
        history.filterNot { it.equals(value, ignoreCase = true) }

    fun encode(history: List<String>): String = JSONArray(history).toString()

    fun decode(encoded: String?): List<String> {
        if (encoded.isNullOrEmpty()) return emptyList()
        return runCatching {
            val values = JSONArray(encoded)
            (0 until values.length()).map { values.optString(it) }.filter { it.isNotBlank() }
                .fold(emptyList<String>()) { kept, value ->
                    if (kept.any { it.equals(value, ignoreCase = true) }) kept else kept + value
                }.take(Limit)
        }.getOrDefault(emptyList())
    }
}
