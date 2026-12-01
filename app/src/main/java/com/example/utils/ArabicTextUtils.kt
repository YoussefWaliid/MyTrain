package com.example.utils

/**
 * Arabic fuzzy search & HTML/text sanitization utilities.
 */
object ArabicTextUtils {

    private val TASHKEEL_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val HTML_TAG_REGEX = Regex("<[^>]*>")

    /**
     * Normalizes Arabic text for fuzzy station matching:
     * removes tashkeel, unifies أ/إ/آ -> ا, ة -> ه, ى -> ي, and collapses whitespace.
     */
    fun normalizeArabic(input: String): String {
        if (input.isBlank()) return ""
        val noDiacritics = input.replace(TASHKEEL_REGEX, "")
        val sb = StringBuilder(noDiacritics.length)
        for (ch in noDiacritics) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                'ـ' -> Unit // strip tatweel
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    /**
     * Matches query against Arabic or English station names using normalized substring + ordered token match.
     */
    fun fuzzyMatchStation(query: String, nameAr: String, nameEn: String): Boolean {
        val normQuery = normalizeArabic(query)
        if (normQuery.isEmpty()) return true

        val normAr = normalizeArabic(nameAr)
        val normEn = nameEn.lowercase().trim()

        if (normAr.contains(normQuery) || normEn.contains(normQuery)) return true

        // Check word-by-word tokens so "الجبل المنشية" or partial prefixes match
        val queryTokens = normQuery.split(" ").filter { it.isNotEmpty() }
        if (queryTokens.all { token -> normAr.contains(token) || normEn.contains(token) }) {
            return true
        }

        // Character-order subsequence fallback for minor typos/missing spaces
        return isSubsequence(normQuery.replace(" ", ""), normAr.replace(" ", ""))
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.length < 2) return false
        var i = 0
        var j = 0
        while (i < needle.length && j < haystack.length) {
            if (needle[i] == haystack[j]) i++
            j++
        }
        return i == needle.length
    }

    /**
     * Strips HTML/script markup and control characters from any external JSON field before display.
     */
    fun sanitizeExternalText(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(HTML_TAG_REGEX, "")
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
            .trim()
    }
}
