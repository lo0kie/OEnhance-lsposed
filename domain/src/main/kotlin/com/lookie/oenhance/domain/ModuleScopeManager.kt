package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.LsposedScope

interface ModuleScopeManager {
    fun requestScopes(
        scopes: Collection<LsposedScope>,
        onResult: (Boolean) -> Unit = {},
    ): Boolean
}
