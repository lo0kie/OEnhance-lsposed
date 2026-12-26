package com.lookie.oenhance.ui

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings

private val localizedDictionary = mutableStateOf<Map<String, String>>(emptyMap())

private fun AndroidStringResourceName(key: String): String =
    key.replace('.', '_').replace('-', '_').lowercase()

fun installI18nBridge(context: Context) {
    val resources = context.resources
    val dictionary =
        Strings.ALL_KEYS.associateWith { key ->
            val resourceId =
                resources.getIdentifier(
                    AndroidStringResourceName(key),
                    "string",
                    context.packageName,
                )
            if (resourceId == 0) key else resources.getString(resourceId)
        }
    localizedDictionary.value = dictionary
    I18n.installUiBridge(
        read = { localizedDictionary.value },
        onChanged = { localizedDictionary.value = dictionary },
    )
}
