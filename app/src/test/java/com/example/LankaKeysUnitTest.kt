package com.example

import com.example.ime.EmojiCategory
import com.example.ime.EmojiRepository
import com.example.ime.KeyType
import com.example.ime.KeyboardLanguage
import com.example.ime.KeyboardLayouts
import com.example.ime.KeyboardMode
import com.example.ime.ShiftState
import com.example.ime.SinglishEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LankaKeysUnitTest {

    @Test
    fun sinhalaLayout_hasSinglishHints_enButton_emojiAndNoStickerOrGif() {
        val expectedHints = mapOf(
            "q" to "ැ", "w" to "ෑ", "e" to "ෙ", "r" to "ර", "t" to "ට",
            "y" to "ය", "u" to "උ", "i" to "ඉ", "o" to "ඔ", "p" to "ප",
            "a" to "අ", "s" to "ස", "d" to "ද", "f" to "ෆ", "g" to "ග",
            "h" to "හ", "j" to "ජ", "k" to "ක", "l" to "ල",
            "z" to "ෂ", "x" to "ඤ", "c" to "ච", "v" to "ව", "b" to "බ",
            "n" to "න", "m" to "ම"
        )

        val rows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.SINHALA,
            mode = KeyboardMode.LETTERS,
            shiftState = ShiftState.OFF,
            showNumberRow = false
        )

        val charKeys = rows.flatten().filter { it.type == KeyType.CHARACTER && it.sinhalaHint != null }
        assertEquals(26, charKeys.size)
        charKeys.forEach { key ->
            assertEquals(expectedHints[key.primaryLabel], key.sinhalaHint)
        }

        val bottomRow = rows.last()
        val langIdx = bottomRow.indexOfFirst { it.type == KeyType.LANGUAGE_SWITCH }
        val emojiIdx = bottomRow.indexOfFirst { it.type == KeyType.EMOJI }
        val spaceIdx = bottomRow.indexOfFirst { it.type == KeyType.SPACE }

        assertTrue(langIdx >= 0)
        assertEquals("EN", bottomRow[langIdx].primaryLabel)
        assertEquals("😊", bottomRow[emojiIdx].primaryLabel)
        assertEquals(emojiIdx + 1, spaceIdx)
        assertEquals("SPACE · SI", bottomRow[spaceIdx].primaryLabel)
        assertFalse(bottomRow.any { it.primaryLabel.contains("GIF", ignoreCase = true) })
    }

    @Test
    fun englishLayout_hasNoSinhalaHints_andShowsSiToggle() {
        val rows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            mode = KeyboardMode.LETTERS,
            shiftState = ShiftState.OFF,
            showNumberRow = false
        )

        val charKeys = rows.flatten().filter { it.type == KeyType.CHARACTER }
        assertTrue(charKeys.all { it.sinhalaHint == null })

        val bottomRow = rows.last()
        val langKey = bottomRow.first { it.type == KeyType.LANGUAGE_SWITCH }
        val spaceKey = bottomRow.first { it.type == KeyType.SPACE }

        assertEquals("SI", langKey.primaryLabel)
        assertEquals("SPACE · EN", spaceKey.primaryLabel)
    }

    @Test
    fun emojiAndClipboardModes_haveBackButtons_andNoStickerOrGifModesExist() {
        assertEquals(7, EmojiCategory.entries.size)
        EmojiCategory.entries.forEach { cat ->
            assertTrue(EmojiRepository.getEmojis(cat).isNotEmpty())
        }

        assertFalse(KeyboardMode.entries.any { it.name == "STICKER" || it.name == "GIF" })
        assertFalse(KeyType.entries.any { it.name == "STICKER" || it.name == "GIF" })

        listOf(KeyboardMode.EMOJI, KeyboardMode.CLIPBOARD).forEach { mode ->
            val siBottom = KeyboardLayouts.buildRows(
                language = KeyboardLanguage.SINHALA,
                mode = mode,
                shiftState = ShiftState.OFF,
                showNumberRow = false
            ).flatten()
            val siBack = siBottom.firstOrNull { it.type == KeyType.BACK_TO_KEYBOARD }
            assertEquals("ABC · SI", siBack?.primaryLabel)

            val enBottom = KeyboardLayouts.buildRows(
                language = KeyboardLanguage.ENGLISH,
                mode = mode,
                shiftState = ShiftState.OFF,
                showNumberRow = false
            ).flatten()
            val enBack = enBottom.firstOrNull { it.type == KeyType.BACK_TO_KEYBOARD }
            assertEquals("ABC · EN", enBack?.primaryLabel)
        }
    }

    @Test
    fun singlishEngine_convertsDirectlyToSinhala() {
        assertEquals("ක", SinglishEngine.directConvert("k"))
        assertEquals("කා", SinglishEngine.directConvert("ka"))
        assertEquals("කවොන්ඩ්", SinglishEngine.directConvert("kavond"))
        assertEquals("අම්මා", SinglishEngine.directConvert("amma"))
        assertEquals("කොහොමද", SinglishEngine.directConvert("kohomada"))
        assertEquals("ලංකා", SinglishEngine.directConvert("lanka"))
    }
}
