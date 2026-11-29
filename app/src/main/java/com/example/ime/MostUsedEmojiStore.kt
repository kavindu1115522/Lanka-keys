package com.example.ime

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class MostUsedEmojiStore(context: Context) {

    private data class EmojiUsage(
        val emoji: String,
        val count: Int,
        val seq: Long
    )

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getTopEmojis(limit: Int = MAX_DISPLAY_EMOJIS): List<String> {
        val entries = loadEntries()
        if (entries.isEmpty()) {
            return DEFAULT_EMOJIS.take(limit)
        }

        val sortedUsed = entries
            .sortedWith(compareByDescending<EmojiUsage> { it.count }.thenByDescending { it.seq })
            .map { it.emoji }

        val result = ArrayList<String>(limit)
        for (emoji in sortedUsed) {
            if (result.size >= limit) break
            if (!result.contains(emoji)) {
                result.add(emoji)
            }
        }

        if (result.size < DEFAULT_EMOJIS.size) {
            for (fallback in DEFAULT_EMOJIS) {
                if (result.size >= limit || result.size >= DEFAULT_EMOJIS.size) break
                if (!result.contains(fallback)) {
                    result.add(fallback)
                }
            }
        }
        return result
    }

    fun recordEmojiUsed(emoji: String): List<String> {
        if (emoji.isBlank()) return getTopEmojis()

        val entries = loadEntries().toMutableList()
        val nextSeq = (prefs.getLong(KEY_SEQ_COUNTER, 0L) + 1L)
        val existingIdx = entries.indexOfFirst { it.emoji == emoji }
        if (existingIdx >= 0) {
            val prev = entries[existingIdx]
            entries[existingIdx] = prev.copy(count = prev.count + 1, seq = nextSeq)
        } else {
            entries.add(EmojiUsage(emoji = emoji, count = 1, seq = nextSeq))
        }

        // Retain top tracked entries so storage stays bounded
        val trimmed = entries
            .sortedWith(compareByDescending<EmojiUsage> { it.count }.thenByDescending { it.seq })
            .take(MAX_TRACKED_EMOJIS)

        saveEntries(trimmed, nextSeq)
        return getTopEmojis()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_USAGE_JSON).remove(KEY_SEQ_COUNTER).apply()
    }

    private fun loadEntries(): List<EmojiUsage> {
        val raw = prefs.getString(KEY_USAGE_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val emoji = obj.optString("e")
                    val count = obj.optInt("c", 0)
                    val seq = obj.optLong("s", 0L)
                    if (emoji.isNotEmpty() && count > 0) {
                        add(EmojiUsage(emoji = emoji, count = count, seq = seq))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveEntries(entries: List<EmojiUsage>, seqCounter: Long) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("e", entry.emoji)
                    put("c", entry.count)
                    put("s", entry.seq)
                }
            )
        }
        prefs.edit()
            .putString(KEY_USAGE_JSON, array.toString())
            .putLong(KEY_SEQ_COUNTER, seqCounter)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "lankakeys_most_used_emojis"
        private const val KEY_USAGE_JSON = "emoji_usage_json"
        private const val KEY_SEQ_COUNTER = "emoji_seq_counter"
        const val MAX_DISPLAY_EMOJIS = 12
        private const val MAX_TRACKED_EMOJIS = 40

        val DEFAULT_EMOJIS: List<String> = listOf(
            "😂", "❤️", "🙏", "😊", "🔥", "👍", "🥺", "😍"
        )
    }
}
