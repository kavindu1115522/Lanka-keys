package com.example.ime

enum class KeyboardLanguage {
    ENGLISH,
    SINHALA
}

enum class KeyboardMode {
    LETTERS,
    SYMBOLS_PRIMARY,
    SYMBOLS_SECONDARY,
    EMOJI,
    CLIPBOARD
}

enum class ShiftState {
    OFF,
    SHIFTED,
    CAPS_LOCK
}

enum class KeyType {
    CHARACTER,
    SHIFT,
    DELETE,
    LANGUAGE_SWITCH,
    SYMBOLS,
    EMOJI,
    BACK_TO_KEYBOARD,
    SPACE,
    ENTER
}

enum class EmojiCategory(val label: String, val icon: String) {
    SMILEYS("Smileys", "😊"),
    ANIMALS("Animals", "🐶"),
    FOOD("Food", "🍔"),
    SPORTS("Sports", "⚽"),
    TRAVEL("Travel", "✈️"),
    OBJECTS("Objects", "💡"),
    SYMBOLS("Symbols", "❤️")
}

enum class ClipboardAction {
    COPY,
    PASTE,
    CUT,
    SELECT_ALL,
    CLEAR_HISTORY
}

data class KeySpec(
    val primaryLabel: String,
    val outputText: String = primaryLabel,
    val sinhalaHint: String? = null,
    val weight: Float = 1f,
    val type: KeyType = KeyType.CHARACTER,
    val contentDescription: String = primaryLabel
)

data class SinglishSuggestion(
    val text: String,
    val isEnglishFallback: Boolean = false
)
