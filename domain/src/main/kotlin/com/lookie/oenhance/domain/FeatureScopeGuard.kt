package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.LsposedScope

data class ModuleScopeSnapshot(
    val available: Boolean,
    val selectedScopes: Set<LsposedScope>,
    val selectedPackages: Set<String> =
        selectedScopes.mapTo(linkedSetOf()) { scope -> scope.identifier },
) {
    companion object {
        val unavailable =
            ModuleScopeSnapshot(
                available = false,
                selectedScopes = emptySet(),
                selectedPackages = emptySet(),
            )
    }
}

fun interface ModuleScopeSource {
    fun read(): ModuleScopeSnapshot
}

sealed interface FeatureMutationResult {
    data object Applied : FeatureMutationResult

    data class MissingScopes(
        val scopes: Set<LsposedScope>,
    ) : FeatureMutationResult

    data object ScopeQueryUnavailable : FeatureMutationResult
}
