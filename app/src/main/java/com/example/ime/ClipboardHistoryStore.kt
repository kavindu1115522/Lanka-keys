package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

class ClipboardHistoryStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun syncFromSystemClipboard(): List<String> {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0)?.coerceToText(appContext)?.toString()?.trim()
            if (!text.isNullOrEmpty()) {
                addClip(text)
            }
        }
        return getClips()
    }

    fun copyToSystemClipboard(text: String) {
        if (text.isEmpty()) return
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("LankaKeys", text))
        addClip(text)
    }

    fun getSystemClipboardText(): String? {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0)?.coerceToText(appContext)?.toString()?.takeIf { it.isNotEmpty() }
    }

    fun addClip(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val current = getClips().toMutableList()
        current.removeAll { it == trimmed }
        current.add(0, trimmed)
        val bounded = current.take(MAX_CLIPS)
        saveClips(bounded)
    }

    fun removeClip(text: String): List<String> {
        val updated = getClips().filterNot { it == text }
        saveClips(updated)
        return updated
    }

    fun clearAll() {
        prefs.edit().remove(KEY_CLIPS).apply()
    }

    fun getClips(): List<String> {
        val raw = prefs.getString(KEY_CLIPS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optString(i)
                    if (!item.isNullOrEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveClips(clips: List<String>) {
        val array = JSONArray()
        clips.forEach { array.put(it) }
        prefs.edit().putString(KEY_CLIPS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "lankakeys_clipboard"
        private const val KEY_CLIPS = "clips_json"
        private const val MAX_CLIPS = 20
    }
}
