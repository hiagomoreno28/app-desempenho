package com.hiago.desempenho.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.hiago.desempenho.data.DateInput

/** Mostra os dígitos digitados como dd/mm/aaaa, pondo as barras sozinho. */
object DateMask : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val masked = DateInput.mask(digits)
        return TransformedText(
            AnnotatedString(masked),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = DateInput.toMasked(offset, digits.length).coerceAtMost(masked.length)
                override fun transformedToOriginal(offset: Int) = DateInput.toDigits(offset, digits.length)
            },
        )
    }
}
