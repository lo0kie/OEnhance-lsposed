package com.lookie.oenhance.ui

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.lookie.oenhance.contract.I18n

private val localizedDictionary = mutableStateOf<Map<String, String>>(emptyMap())

fun installI18nBridge(context: Context) {
    val resources = context.resources
    val dictionary =
        STRING_RESOURCE_IDS.mapValues { (_, resourceId) ->
            resources.getString(resourceId)
        }
    localizedDictionary.value = dictionary
    I18n.installUiBridge(
        read = { localizedDictionary.value },
        onChanged = { localizedDictionary.value = dictionary },
    )
}
