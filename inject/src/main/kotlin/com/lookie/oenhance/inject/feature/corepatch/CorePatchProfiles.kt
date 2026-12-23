package com.lookie.oenhance.inject.feature.corepatch

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.inject.host.HookAdapterSpec

internal object CorePatchProfiles {
    val systemServer =
        HookAdapterSpec(
            featureId = "core_patch",
            adapterId = "corepatch-system-server-api33-plus",
            activationFeature = EnhancementFeature.CORE_PATCH,
        )

    val sharedUser =
        HookAdapterSpec(
            featureId = "core_patch",
            adapterId = "corepatch-shared-user-api33-plus",
            activationFeature = EnhancementFeature.CORE_PATCH,
        )
}
