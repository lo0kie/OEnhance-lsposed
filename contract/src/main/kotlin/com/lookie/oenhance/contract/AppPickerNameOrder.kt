package com.lookie.oenhance.contract

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

object AppPickerNameOrder {
    fun sortKey(
        label: String,
        transliterator: ((String) -> String?)? = null,
    ): String {
        val normalized = label.trim()
        if (normalized.isEmpty()) return ""
        val romanized =
            runCatching { transliterator?.invoke(normalized) }
                .getOrNull()
                .takeUnless { it.isNullOrEmpty() }
                ?: normalized
        val decomposed = Normalizer.normalize(romanized, Normalizer.Form.NFKD)
        val ascii = StringBuilder(decomposed.length)
        decomposed.forEach { character ->
            if (character in 'a'..'z' || character in 'A'..'Z' || character in '0'..'9') {
                ascii.append(character.lowercaseChar())
            }
        }
        return ascii.toString().ifEmpty { normalized.lowercase(Locale.ROOT) }
    }

    fun sectionKey(sortKey: String): String =
        sortKey.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' }?.toString() ?: "#"

    fun collator(): Collator? =
        runCatching { Collator.getInstance(Locale.CHINA) }.getOrNull()

    fun containsHan(text: String): Boolean =
        text.any { character ->
            val code = character.code
            code in 0x4E00..0x9FFF ||
                code in 0x3400..0x4DBF ||
                code in 0xF900..0xFAFF
        }

    fun <T> comparator(
        sortKey: (T) -> String,
        label: (T) -> String,
        tieBreak: (T) -> String,
        collator: Collator? = collator(),
    ): Comparator<T> =
        Comparator { left, right ->
            val leftKey = sortKey(left)
            val rightKey = sortKey(right)
            val byHead =
                (leftKey.firstOrNull() ?: ' ').compareTo(rightKey.firstOrNull() ?: ' ')
            if (byHead != 0) return@Comparator byHead
            val hanLeft = containsHan(label(left))
            val hanRight = containsHan(label(right))
            if (hanLeft != hanRight) return@Comparator if (hanLeft) -1 else 1
            val byKey = leftKey.compareTo(rightKey)
            if (byKey != 0) return@Comparator byKey
            val byName = collator?.compare(label(left), label(right)) ?: 0
            if (byName != 0) byName else tieBreak(left).compareTo(tieBreak(right))
        }
}
