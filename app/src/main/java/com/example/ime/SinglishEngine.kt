package com.example.ime

/**
 * Direct phonetic Singlish-to-Sinhala transliteration and word-correction engine.
 * Converts English keystrokes immediately into Sinhala (e.g. k -> ක, ka -> කා, kavond -> කවොන්ඩ්)
 * and provides optional Sinhala word corrections for the suggestion bar.
 */
object SinglishEngine {

    private data class DictEntry(
        val rom: String,
        val sinhala: List<String>
    )

    private val commonDictionary: List<DictEntry> = listOf(
        DictEntry("ayubowan", listOf("ආයුබෝවන්")),
        DictEntry("kohomada", listOf("කොහොමද")),
        DictEntry("hondai", listOf("හොඳයි")),
        DictEntry("hodai", listOf("හොඳයි", "හොදයි")),
        DictEntry("honda", listOf("හොඳ")),
        DictEntry("mama", listOf("මම", "මාමා", "මමා")),
        DictEntry("mage", listOf("මගේ")),
        DictEntry("oya", listOf("ඔයා", "ඔය")),
        DictEntry("oyaa", listOf("ඔයා")),
        DictEntry("oyage", listOf("ඔයාගේ")),
        DictEntry("api", listOf("අපි")),
        DictEntry("ape", listOf("අපේ")),
        DictEntry("eya", listOf("එයා", "එය")),
        DictEntry("eyaa", listOf("එයා")),
        DictEntry("eyage", listOf("එයාගේ")),
        DictEntry("amma", listOf("අම්මා", "අම්ම")),
        DictEntry("thaththa", listOf("තාත්තා")),
        DictEntry("akka", listOf("අක්කා")),
        DictEntry("aiya", listOf("අයියා")),
        DictEntry("ayya", listOf("අයියා")),
        DictEntry("nangi", listOf("නංගි")),
        DictEntry("malli", listOf("මල්ලි")),
        DictEntry("gedara", listOf("ගෙදර")),
        DictEntry("lanka", listOf("ලංකා")),
        DictEntry("lankawa", listOf("ලංකාව")),
        DictEntry("sri", listOf("ශ්‍රී")),
        DictEntry("colombo", listOf("කොළඹ")),
        DictEntry("kandy", listOf("මහනුවර")),
        DictEntry("galle", listOf("ගාල්ල")),
        DictEntry("subha", listOf("සුභ")),
        DictEntry("suba", listOf("සුබ", "සුභ")),
        DictEntry("udasanak", listOf("උදෑසනක්")),
        DictEntry("udaesanak", listOf("උදෑසනක්")),
        DictEntry("rathriyak", listOf("රාත්‍රියක්")),
        DictEntry("dawasa", listOf("දවස")),
        DictEntry("adarei", listOf("ආදරෙයි")),
        DictEntry("adare", listOf("ආදරේ")),
        DictEntry("sathutui", listOf("සතුටුයි")),
        DictEntry("sthoothiyi", listOf("ස්තූතියි")),
        DictEntry("istuthi", listOf("ස්තූතියි")),
        DictEntry("bohoma", listOf("බොහොම")),
        DictEntry("ow", listOf("ඔව්")),
        DictEntry("nae", listOf("නෑ", "නැහැ")),
        DictEntry("naha", listOf("නැහැ")),
        DictEntry("hari", listOf("හරි")),
        DictEntry("eka", listOf("එක", "ඒක")),
        DictEntry("meka", listOf("මේක")),
        DictEntry("ara", listOf("අර")),
        DictEntry("mokada", listOf("මොකද")),
        DictEntry("mokakda", listOf("මොකක්ද")),
        DictEntry("koheda", listOf("කොහේද", "කොහෙද")),
        DictEntry("kawuda", listOf("කවුද")),
        DictEntry("kauda", listOf("කවුද")),
        DictEntry("kawada", listOf("කවදා")),
        DictEntry("kiyanna", listOf("කියන්න")),
        DictEntry("karanna", listOf("කරන්න")),
        DictEntry("yanna", listOf("යන්න")),
        DictEntry("enna", listOf("එන්න")),
        DictEntry("kanna", listOf("කන්න")),
        DictEntry("bonna", listOf("බොන්න")),
        DictEntry("ganna", listOf("ගන්න")),
        DictEntry("denna", listOf("දෙන්න")),
        DictEntry("balanna", listOf("බලන්න")),
        DictEntry("innawa", listOf("ඉන්නවා")),
        DictEntry("innavada", listOf("ඉන්නවාද")),
        DictEntry("yanawa", listOf("යනවා")),
        DictEntry("enawa", listOf("එනවා")),
        DictEntry("karanawa", listOf("කරනවා")),
        DictEntry("dan", listOf("දැන්")),
        DictEntry("ada", listOf("අද")),
        DictEntry("heta", listOf("හෙට")),
        DictEntry("iye", listOf("ඊයේ")),
        DictEntry("lassana", listOf("ලස්සන")),
        DictEntry("podi", listOf("පොඩි")),
        DictEntry("loku", listOf("ලොකු")),
        DictEntry("wathura", listOf("වතුර")),
        DictEntry("kaema", listOf("කෑම")),
        DictEntry("kema", listOf("කෑම")),
        DictEntry("bath", listOf("බත්")),
        DictEntry("mal", listOf("මල්")),
        DictEntry("gaha", listOf("ගහ")),
        DictEntry("potha", listOf("පොත")),
        DictEntry("weda", listOf("වැඩ")),
        DictEntry("waeda", listOf("වැඩ")),
        DictEntry("sinhala", listOf("සිංහල")),
        DictEntry("machan", listOf("මචං")),
        DictEntry("yaluwa", listOf("යාළුවා")),
        DictEntry("patta", listOf("පට්ට")),
        DictEntry("ela", listOf("එළ")),
        DictEntry("elakiri", listOf("එළකිරි"))
    )

    private val defaultQuickCorrections = listOf(
        "ආයුබෝවන්", "කොහොමද", "හොඳයි", "ඔයා", "මම", "හරි", "ස්තූතියි", "ශ්‍රී ලංකා"
    )

    private val independentVowels: List<Pair<String, String>> = listOf(
        "aa" to "ආ",
        "ae" to "ඇ",
        "aee" to "ඈ",
        "ai" to "ඓ",
        "au" to "ඖ",
        "ou" to "ඖ",
        "ee" to "ඊ",
        "ii" to "ඊ",
        "oo" to "ඕ",
        "uu" to "ඌ",
        "ea" to "ඒ",
        "A" to "ඇ",
        "E" to "ඒ",
        "I" to "ඊ",
        "O" to "ඕ",
        "U" to "ඌ",
        "a" to "අ",
        "e" to "එ",
        "i" to "ඉ",
        "o" to "ඔ",
        "u" to "උ",
        "q" to "ඇ",
        "w" to "ඈ"
    ).sortedByDescending { it.first.length }

    private val dependentVowelSigns: List<Pair<String, String>> = listOf(
        "aee" to "\u0DD1", // ෑ
        "aa" to "\u0DCF",  // ා
        "ae" to "\u0DD0",  // ැ
        "ai" to "\u0DDB",  // ෛ
        "au" to "\u0DDE",  // ෞ
        "ou" to "\u0DDE",  // ෞ
        "ee" to "\u0DDA",  // ේ
        "ea" to "\u0DDA",  // ේ
        "ii" to "\u0DD3",  // ී
        "oo" to "\u0DDD",  // ෝ
        "uu" to "\u0DD6",  // ූ
        "ru" to "\u0DD8",  // ෘ
        "A" to "\u0DD0",   // ැ
        "E" to "\u0DDA",   // ේ
        "I" to "\u0DD3",   // ී
        "O" to "\u0DDD",   // ෝ
        "U" to "\u0DD6",   // ූ
        "a" to "",         // inherent vowel
        "e" to "\u0DD9",   // ෙ
        "i" to "\u0DD2",   // ි
        "o" to "\u0DDC",   // ො
        "u" to "\u0DD4",   // ු
        "q" to "\u0DD0",   // ැ
        "w" to "\u0DD1"    // ෑ
    ).sortedByDescending { it.first.length }

    private val consonants: List<Pair<String, String>> = listOf(
        "shr" to "ශ\u0DCA\u200Dර",
        "chh" to "ඡ",
        "thh" to "ථ",
        "nng" to "ඟ",
        "sh" to "ශ",
        "Sh" to "ෂ",
        "ch" to "ච",
        "th" to "ත",
        "dh" to "ධ",
        "kh" to "ඛ",
        "gh" to "ඝ",
        "jh" to "ඣ",
        "ph" to "ඵ",
        "bh" to "භ",
        "gn" to "ඥ",
        "ny" to "ඤ",
        "nD" to "ඬ",
        "ng" to "ඟ",
        "mb" to "ඹ",
        "sr" to "ශ\u0DCA\u200Dර",
        "k" to "ක",
        "K" to "ඛ",
        "g" to "ග",
        "G" to "ඝ",
        "c" to "ච",
        "C" to "ඡ",
        "j" to "ජ",
        "J" to "ඣ",
        "t" to "ට",
        "T" to "ථ",
        "d" to "ද",
        "D" to "ඩ",
        "n" to "න",
        "N" to "ණ",
        "p" to "ප",
        "P" to "ඵ",
        "f" to "ෆ",
        "b" to "බ",
        "B" to "භ",
        "m" to "ම",
        "y" to "ය",
        "r" to "ර",
        "l" to "ල",
        "L" to "ළ",
        "v" to "ව",
        "w" to "ව",
        "s" to "ස",
        "S" to "ෂ",
        "z" to "ෂ",
        "x" to "ඤ",
        "h" to "හ"
    ).sortedByDescending { it.first.length }

    /**
     * Immediately converts typed English letters into Sinhala for Direct Sinhala Typing:
     * - "k" -> "ක"
     * - "ka" -> "කා"
     * - "kavond" -> "කවොන්ඩ්"
     */
    fun directConvert(roman: String): String {
        if (roman.isEmpty()) return ""
        val lower = roman.lowercase()
        if (lower.length >= 3) {
            commonDictionary.firstOrNull { it.rom == lower }?.sinhala?.firstOrNull()?.let { return it }
        }
        return transliterate(
            input = roman,
            preferDentalT = false,
            preferAnusvara = true,
            directTypingMode = true
        )
    }

    /**
     * Returns Sinhala word corrections for the suggestion bar while typing directly in Sinhala.
     * Never suggests raw English words in Sinhala Direct mode.
     */
    fun getCorrections(composingRoman: String): List<SinglishSuggestion> {
        if (composingRoman.isEmpty()) {
            return defaultQuickCorrections.map { SinglishSuggestion(it) }
        }

        val lower = composingRoman.lowercase()
        val ordered = LinkedHashSet<String>()

        val direct = directConvert(composingRoman)
        if (direct.isNotEmpty()) ordered.add(direct)

        commonDictionary.firstOrNull { it.rom == lower }?.sinhala?.forEach { ordered.add(it) }

        val dental = transliterate(composingRoman, preferDentalT = true, preferAnusvara = true, directTypingMode = false)
        if (dental.isNotEmpty()) ordered.add(dental)

        val halVariant = transliterate(composingRoman, preferDentalT = false, preferAnusvara = false, directTypingMode = false)
        if (halVariant.isNotEmpty()) ordered.add(halVariant)

        if (lower == "ka" || (lower.length == 2 && lower[1] == 'a')) {
            val shortForm = transliterate(composingRoman, preferDentalT = false, preferAnusvara = true, directTypingMode = false)
            if (shortForm.isNotEmpty()) ordered.add(shortForm)
        }

        // Prefix dictionary completions for longer words
        if (lower.length >= 2) {
            commonDictionary
                .filter { it.rom.startsWith(lower) && it.rom != lower }
                .take(4)
                .forEach { entry ->
                    entry.sinhala.firstOrNull()?.let { ordered.add(it) }
                }
        }

        return ordered.take(6).map { SinglishSuggestion(text = it, isEnglishFallback = false) }
    }

    fun getEnglishQuickChips(): List<SinglishSuggestion> {
        return listOf(".", ",", "?", "!", "'", "\"", "-", "_", "/", "@")
            .map { SinglishSuggestion(text = it, isEnglishFallback = true) }
    }

    fun extractActiveWord(textBeforeCursor: CharSequence?): String {
        if (textBeforeCursor.isNullOrEmpty()) return ""
        var index = textBeforeCursor.length - 1
        while (index >= 0) {
            val ch = textBeforeCursor[index]
            if (ch in 'a'..'z' || ch in 'A'..'Z') {
                index--
            } else {
                break
            }
        }
        return textBeforeCursor.substring(index + 1)
    }

    fun transliterate(
        input: String,
        preferDentalT: Boolean = false,
        preferAnusvara: Boolean = true,
        directTypingMode: Boolean = false
    ): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder()
        var i = 0
        val len = input.length

        while (i < len) {
            // Retroflex nd cluster at end of word or before consonant (e.g. kavond -> කවොන්ඩ්)
            if (directTypingMode && i > 0 && i + 2 == len &&
                input.substring(i).equals("nd", ignoreCase = true)
            ) {
                sb.append("\u0DB1\u0DCA\u0DA9\u0DCA") // න්ඩ්
                i += 2
                continue
            }

            // Nasal 'n' before k/g/c/j/s/h -> ං
            if (preferAnusvara && i > 0 && (input[i] == 'n' || input[i] == 'N')) {
                val next = if (i + 1 < len) input[i + 1].lowercaseChar() else null
                if (next in setOf('k', 'g', 'c', 'j', 's', 'h')) {
                    sb.append('\u0D82') // ං
                    i++
                    continue
                }
            }

            val consStart = i
            val consMatch = matchConsonant(input, i, preferDentalT)
            if (consMatch != null) {
                val (consToken, consSinhala) = consMatch
                i += consToken.length

                // Rakaaranshaya (C + r + vowel)
                if (i < len && (input[i] == 'r') &&
                    consToken.length == 1 &&
                    consToken[0].lowercaseChar() !in setOf('r', 'y', 'w', 'v', 'h', 'q')
                ) {
                    val afterConj = i + 1
                    val hasVowelAfterConj = afterConj < len && matchDependentVowel(input, afterConj) != null
                    if (hasVowelAfterConj) {
                        sb.append(consSinhala).append("\u0DCA\u200D\u0DBB")
                        i++
                        val vowelAfter = matchDependentVowel(input, i)
                        if (vowelAfter != null) {
                            sb.append(vowelAfter.second)
                            i += vowelAfter.first.length
                        }
                        continue
                    }
                }

                val vowelMatch = matchDependentVowel(input, i)
                if (vowelMatch != null) {
                    val (vowelToken, vowelSign) = vowelMatch
                    // In Direct Typing: "ka" (single consonant + 'a' at end of word) -> "කා",
                    // while inside a longer word like "kavond", "ka" keeps inherent vowel "ක".
                    if (directTypingMode &&
                        consStart == 0 &&
                        vowelToken.equals("a", ignoreCase = true) &&
                        i + vowelToken.length == len
                    ) {
                        sb.append(consSinhala).append('\u0DCF') // ා
                    } else {
                        sb.append(consSinhala).append(vowelSign)
                    }
                    i += vowelToken.length
                } else {
                    // Single consonant typed by itself (e.g. "k") -> "ක" in Direct Typing,
                    // trailing consonant in multi-syllable word (e.g. "kavond") -> hal kirima "්"
                    if (directTypingMode && consStart == 0 && i == len) {
                        sb.append(consSinhala)
                    } else {
                        sb.append(consSinhala).append('\u0DCA')
                    }
                }
                continue
            }

            val indepMatch = matchIndependentVowel(input, i)
            if (indepMatch != null) {
                sb.append(indepMatch.second)
                i += indepMatch.first.length
                continue
            }

            sb.append(input[i])
            i++
        }

        return sb.toString()
    }

    private fun matchConsonant(input: String, start: Int, preferDentalT: Boolean): Pair<String, String>? {
        for ((token, sinhala) in consonants) {
            if (input.startsWith(token, startIndex = start)) {
                val mapped = if (preferDentalT && token == "t") "ත" else sinhala
                return token to mapped
            }
        }
        val lowerSlice = input.substring(start).lowercase()
        for ((token, sinhala) in consonants) {
            if (token.all { it.isLowerCase() } && lowerSlice.startsWith(token)) {
                val mapped = if (preferDentalT && token == "t") "ත" else sinhala
                return input.substring(start, start + token.length) to mapped
            }
        }
        return null
    }

    private fun matchDependentVowel(input: String, start: Int): Pair<String, String>? {
        val remaining = input.substring(start)
        for ((token, sign) in dependentVowelSigns) {
            if (token == "w" && remaining.length >= 2 && remaining[1].lowercaseChar() in setOf('a', 'e', 'i', 'o', 'u')) {
                continue
            }
            if (remaining.startsWith(token)) {
                return token to sign
            }
        }
        val lowerRemaining = remaining.lowercase()
        for ((token, sign) in dependentVowelSigns) {
            if (token == "w" && lowerRemaining.length >= 2 && lowerRemaining[1] in setOf('a', 'e', 'i', 'o', 'u')) {
                continue
            }
            if (token.all { it.isLowerCase() } && lowerRemaining.startsWith(token)) {
                return remaining.substring(0, token.length) to sign
            }
        }
        return null
    }

    private fun matchIndependentVowel(input: String, start: Int): Pair<String, String>? {
        val remaining = input.substring(start)
        for ((token, vowel) in independentVowels) {
            if (remaining.startsWith(token)) {
                return token to vowel
            }
        }
        val lowerRemaining = remaining.lowercase()
        for ((token, vowel) in independentVowels) {
            if (token.all { it.isLowerCase() } && lowerRemaining.startsWith(token)) {
                return remaining.substring(0, token.length) to vowel
            }
        }
        return null
    }
}
