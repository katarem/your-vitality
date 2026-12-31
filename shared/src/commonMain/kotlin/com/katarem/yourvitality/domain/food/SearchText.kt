package com.katarem.yourvitality.domain.food

/** Makes names and queries comparable. Written by hand because common Kotlin has no Unicode normalization. */
internal object SearchText {
    /** Accented and special Latin letters, lowercase, by the plain letters people type for them. */
    private val lettersByPlainText =
        mapOf(
            "a" to "àáâãäåāăąạảấầẩẫậắằẳẵặ",
            "ae" to "æ",
            "c" to "çćč",
            "d" to "ďđ",
            "e" to "èéêëēęěẹẻẽếềểễệ",
            "g" to "ğģġ",
            "i" to "ìíîïīįıỉịĩ",
            "l" to "łľļ",
            "n" to "ñńňņ",
            "o" to "òóôõöøōőơọỏốồổỗộớờởỡợ",
            "oe" to "œ",
            "r" to "řŕ",
            "s" to "śşšș",
            "ss" to "ß",
            "t" to "ťţț",
            "u" to "ùúûüūůűųưụủũứừửữự",
            "y" to "ýÿỳỵỷỹ",
            "z" to "źżž",
        )
    private val plainTextByLetter: Map<Char, String> =
        lettersByPlainText.flatMap { (plain, letters) -> letters.map { it to plain } }.toMap()

    /** Accents typed as separate characters after their letter. */
    private val combiningMarks = '\u0300'..'\u036F'

    /** [text] in lowercase plain letters and digits, its words separated by single spaces. */
    fun normalize(text: String): String =
        buildString {
            text.lowercase().forEach { char ->
                when {
                    char in combiningMarks -> Unit
                    char.isLetterOrDigit() -> append(plainTextByLetter[char] ?: char)
                    isNotEmpty() && last() != ' ' -> append(' ')
                }
            }
        }.trimEnd()
}
