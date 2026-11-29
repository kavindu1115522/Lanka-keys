package com.example.ime

object KeyboardLayouts {

    private val numberRow: List<KeySpec> = listOf(
        KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("4"), KeySpec("5"),
        KeySpec("6"), KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("0")
    )

    private val unifiedRow1Lower = listOf(
        KeySpec("q", sinhalaHint = "ැ"),
        KeySpec("w", sinhalaHint = "ෑ"),
        KeySpec("e", sinhalaHint = "ෙ"),
        KeySpec("r", sinhalaHint = "ර"),
        KeySpec("t", sinhalaHint = "ට"),
        KeySpec("y", sinhalaHint = "ය"),
        KeySpec("u", sinhalaHint = "උ"),
        KeySpec("i", sinhalaHint = "ඉ"),
        KeySpec("o", sinhalaHint = "ඔ"),
        KeySpec("p", sinhalaHint = "ප")
    )

    private val unifiedRow2Lower = listOf(
        KeySpec("a", sinhalaHint = "අ"),
        KeySpec("s", sinhalaHint = "ස"),
        KeySpec("d", sinhalaHint = "ද"),
        KeySpec("f", sinhalaHint = "ෆ"),
        KeySpec("g", sinhalaHint = "ග"),
        KeySpec("h", sinhalaHint = "හ"),
        KeySpec("j", sinhalaHint = "ජ"),
        KeySpec("k", sinhalaHint = "ක"),
        KeySpec("l", sinhalaHint = "ල")
    )

    private val unifiedRow3Lower = listOf(
        KeySpec("SHIFT", outputText = "", weight = 1.45f, type = KeyType.SHIFT, contentDescription = "Shift"),
        KeySpec("z", sinhalaHint = "ෂ"),
        KeySpec("x", sinhalaHint = "ඤ"),
        KeySpec("c", sinhalaHint = "ච"),
        KeySpec("v", sinhalaHint = "ව"),
        KeySpec("b", sinhalaHint = "බ"),
        KeySpec("n", sinhalaHint = "න"),
        KeySpec("m", sinhalaHint = "ම"),
        KeySpec("DEL", outputText = "", weight = 1.45f, type = KeyType.DELETE, contentDescription = "Delete")
    )

    private val symbolsPrimaryRows = listOf(
        numberRow,
        listOf(
            KeySpec("@"), KeySpec("#"), KeySpec("$"), KeySpec("_"), KeySpec("&"),
            KeySpec("-"), KeySpec("+"), KeySpec("("), KeySpec(")"), KeySpec("/")
        ),
        listOf(
            KeySpec("=\\<", outputText = "", weight = 1.35f, type = KeyType.SYMBOLS, contentDescription = "More symbols"),
            KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"),
            KeySpec(";"), KeySpec("!"), KeySpec("?"),
            KeySpec("DEL", outputText = "", weight = 1.35f, type = KeyType.DELETE, contentDescription = "Delete")
        )
    )

    private val symbolsSecondaryRows = listOf(
        listOf(
            KeySpec("~"), KeySpec("`"), KeySpec("|"), KeySpec("•"), KeySpec("√"),
            KeySpec("π"), KeySpec("÷"), KeySpec("×"), KeySpec("§"), KeySpec("Δ")
        ),
        listOf(
            KeySpec("£"), KeySpec("¢"), KeySpec("€"), KeySpec("¥"), KeySpec("^"),
            KeySpec("°"), KeySpec("="), KeySpec("{"), KeySpec("}"), KeySpec("\\")
        ),
        listOf(
            KeySpec("?123", outputText = "", weight = 1.35f, type = KeyType.SYMBOLS, contentDescription = "Primary symbols"),
            KeySpec("%"), KeySpec("©"), KeySpec("®"), KeySpec("™"),
            KeySpec("✓"), KeySpec("["), KeySpec("]"),
            KeySpec("DEL", outputText = "", weight = 1.35f, type = KeyType.DELETE, contentDescription = "Delete")
        )
    )

    fun buildRows(
        language: KeyboardLanguage,
        mode: KeyboardMode,
        shiftState: ShiftState,
        showNumberRow: Boolean,
        enterLabel: String = "ENTER"
    ): List<List<KeySpec>> {
        if (mode == KeyboardMode.EMOJI ||
            mode == KeyboardMode.CLIPBOARD
        ) {
            return listOf(buildOverlayBottomRow(language))
        }

        val bodyRows: List<List<KeySpec>> = when (mode) {
            KeyboardMode.SYMBOLS_PRIMARY -> symbolsPrimaryRows
            KeyboardMode.SYMBOLS_SECONDARY -> symbolsSecondaryRows
            KeyboardMode.LETTERS -> buildLetterRows(language, shiftState, showNumberRow)
            else -> emptyList()
        }

        val symbolsKeyLabel = when (mode) {
            KeyboardMode.LETTERS -> "?123"
            else -> "ABC"
        }

        val langSwitchLabel = when (language) {
            KeyboardLanguage.ENGLISH -> "SI"
            KeyboardLanguage.SINHALA -> "EN"
        }

        val langSwitchDesc = when (language) {
            KeyboardLanguage.ENGLISH -> "Switch to SI Sinhala mode"
            KeyboardLanguage.SINHALA -> "Switch to EN English mode"
        }

        val spaceLabel = when (language) {
            KeyboardLanguage.ENGLISH -> "SPACE · EN"
            KeyboardLanguage.SINHALA -> "SPACE · SI"
        }

        val periodChar = if (mode == KeyboardMode.SYMBOLS_SECONDARY) ">" else "."

        // Bottom row keeps big Emoji 😊 button right next to the Space bar
        val bottomRow = listOf(
            KeySpec(symbolsKeyLabel, outputText = "", weight = 1.0f, type = KeyType.SYMBOLS, contentDescription = "Toggle symbols"),
            KeySpec(langSwitchLabel, outputText = "", weight = 1.15f, type = KeyType.LANGUAGE_SWITCH, contentDescription = langSwitchDesc),
            KeySpec("😊", outputText = "", weight = 1.25f, type = KeyType.EMOJI, contentDescription = "Open Emoji keyboard"),
            KeySpec(spaceLabel, outputText = " ", weight = 4.1f, type = KeyType.SPACE, contentDescription = "Space"),
            KeySpec(periodChar, weight = 0.7f),
            KeySpec(enterLabel, outputText = "\n", weight = 1.3f, type = KeyType.ENTER, contentDescription = "Enter")
        )

        return bodyRows + listOf(bottomRow)
    }

    fun buildLetterRows(
        language: KeyboardLanguage,
        shiftState: ShiftState,
        showNumberRow: Boolean
    ): List<List<KeySpec>> {
        val isUpper = shiftState != ShiftState.OFF
        val showSinhalaHints = language == KeyboardLanguage.SINHALA
        fun transformRow(row: List<KeySpec>): List<KeySpec> = row.map { key ->
            if (key.type == KeyType.CHARACTER) {
                key.copy(
                    primaryLabel = if (isUpper) key.primaryLabel.uppercase() else key.primaryLabel,
                    outputText = if (isUpper) key.outputText.uppercase() else key.outputText,
                    sinhalaHint = if (showSinhalaHints) key.sinhalaHint else null
                )
            } else {
                key
            }
        }
        val letterRows = listOf(
            transformRow(unifiedRow1Lower),
            transformRow(unifiedRow2Lower),
            transformRow(unifiedRow3Lower)
        )
        return if (showNumberRow) listOf(numberRow) + letterRows else letterRows
    }

    private fun buildOverlayBottomRow(language: KeyboardLanguage): List<KeySpec> {
        val langSwitchLabel = when (language) {
            KeyboardLanguage.ENGLISH -> "SI"
            KeyboardLanguage.SINHALA -> "EN"
        }
        val backLabel = when (language) {
            KeyboardLanguage.ENGLISH -> "ABC · EN"
            KeyboardLanguage.SINHALA -> "ABC · SI"
        }
        return listOf(
            KeySpec(
                primaryLabel = backLabel,
                outputText = "",
                weight = 2.1f,
                type = KeyType.BACK_TO_KEYBOARD,
                contentDescription = "Back to keyboard"
            ),
            KeySpec(
                primaryLabel = langSwitchLabel,
                outputText = "",
                weight = 1.15f,
                type = KeyType.LANGUAGE_SWITCH,
                contentDescription = "Switch language"
            ),
            KeySpec(
                primaryLabel = "SPACE",
                outputText = " ",
                weight = 2.65f,
                type = KeyType.SPACE,
                contentDescription = "Space"
            ),
            KeySpec(
                primaryLabel = "DEL",
                outputText = "",
                weight = 1.35f,
                type = KeyType.DELETE,
                contentDescription = "Delete"
            )
        )
    }
}
