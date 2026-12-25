package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings

/**
 * The only activation contract a hook declares. The shared runtime derives
 * install / uninstall / settings-changed transitions from this spec, so a
 * hook cannot be registered without one.
 */
internal data class FeatureSpec(
    val feature: EnhancementFeature? = null,
    val alwaysActive: Boolean = false,
) {
    fun isActive(settings: EnhancementSettings): Boolean {
        if (alwaysActive) return true
        val target = feature ?: return false
        return when (target) {
            EnhancementFeature.CORE_PATCH ->
                settings.corePatchEnabled &&
                    settings.corePatchOptions.isNotEmpty()
            EnhancementFeature.XIAOBU_FONT_WEIGHT ->
                settings.xiaobuFontWeightEnabled
            else -> settings.isFeatureEnabled(target)
        }
    }
}

/**
 * Typed, scoped view of the process-wide settings snapshot handed to a hook.
 * Hooks read only this view; the raw RemoteSettingsReader remains private.
 */
internal class FeatureSession(
    private val spec: FeatureSpec,
    private val reader: RemoteSettingsReader,
) {
    fun snapshot(): EnhancementSettings = reader.snapshot()

    fun refresh(): EnhancementSettings = reader.refresh()

    fun isAvailable(): Boolean = reader.isAvailable()

    fun isEffective(feature: EnhancementFeature): Boolean = reader.isEffective(feature)

    fun isAllowScreenCaptureEnabled(): Boolean =
        reader.isAllowScreenCaptureEnabled()

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        reader.isCorePatchEnabled(option)

    fun isAppSelected(
        key: AppSelectionKey,
        packageName: String,
        userId: Int?,
    ): Boolean = reader.isAppSelected(key, packageName, userId)

    fun xiaobuMaterialSnapshot(): XiaobuMaterialSnapshot =
        reader.xiaobuMaterialSnapshot()

    fun isActive(): Boolean = spec.isActive(reader.snapshot())
}
