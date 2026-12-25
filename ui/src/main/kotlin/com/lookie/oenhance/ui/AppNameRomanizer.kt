package com.lookie.oenhance.ui

import android.icu.text.Transliterator

internal val appNameRomanizer: (String) -> String? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    runCatching { Transliterator.getInstance("Han-Latin") }
        .getOrNull()
        ?.let { transliterator ->
            { input ->
                synchronized(transliterator) { transliterator.transliterate(input) }
            }
        }
        ?: { null }
}
