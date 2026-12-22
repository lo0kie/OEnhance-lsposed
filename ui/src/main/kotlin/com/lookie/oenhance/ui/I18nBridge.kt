package com.lookie.oenhance.ui

import androidx.compose.runtime.mutableStateOf
import com.lookie.oenhance.contract.I18n

private val localizedDictionary = mutableStateOf<Map<String, String>>(emptyMap())

fun installI18nBridge() {
    I18n.installUiBridge(
        read = { localizedDictionary.value },
        onChanged = { localizedDictionary.value = I18n.snapshot() },
    )
}
