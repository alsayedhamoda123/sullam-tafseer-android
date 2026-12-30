package com.example.core.common

/**
 * Normalizes Arabic text for fair, tolerant evaluation of short answers,
 * fill-in-the-blank, and search without punishing diacritic or hamza differences.
 */
object ArabicNormalizer {

    // Arabic diacritics (harakat, shadda, sukun, tanwin, superscript alef) + Quranic stop marks
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val tatweelRegex = Regex("\\u0640")
    private val punctuationRegex = Regex("[\\p{Punct}«»﴿﴾،؛؟ـ\"'`]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalize(input: String, unifyTaMarbuta: Boolean = true): String {
        if (input.isBlank()) return ""
        var text = input.trim()
        text = diacriticsRegex.replace(text, "")
        text = tatweelRegex.replace(text, "")
        text = text
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('ى', 'ي')
        if (unifyTaMarbuta) {
            text = text.replace('ة', 'ه')
        }
        text = punctuationRegex.replace(text, " ")
        text = multiSpaceRegex.replace(text, " ")
        return text.trim().lowercase()
    }

    fun matchesAny(userInput: String, acceptedValues: List<String>): Boolean {
        val normalizedUser = normalize(userInput)
        if (normalizedUser.isEmpty()) return false
        return acceptedValues.any { normalize(it) == normalizedUser }
    }
}
