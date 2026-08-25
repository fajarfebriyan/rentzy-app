package com.rentzy.design.component

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Display-only grouping of a digits-only field into thousands with [separator]
 * (Indonesian "." convention, e.g. `1000000` shows as `1.000.000`). The backing
 * value stays raw digits — the caller's state and parsing are untouched; only the
 * rendered text and cursor mapping are transformed. Use with money inputs where
 * the ViewModel already keeps `value.filter { it.isDigit() }`.
 */
class ThousandsSeparatorTransformation(
    private val separator: Char = '.',
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val grouped = digits
            .reversed()
            .chunked(3)
            .joinToString(separator.toString())
            .reversed()

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                val len = digits.length
                var separators = 0
                for (i in 1 until offset.coerceAtMost(len)) {
                    if ((len - i) % 3 == 0) separators++
                }
                return offset + separators
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                var separators = 0
                for (i in 0 until offset.coerceAtMost(grouped.length)) {
                    if (grouped[i] == separator) separators++
                }
                return (offset - separators).coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(grouped), mapping)
    }
}
