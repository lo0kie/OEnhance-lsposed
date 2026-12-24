package com.lookie.oenhance.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.min
import kotlin.math.roundToInt

internal class StatusBarSlotIconLoader(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val systemUiResources = loadSystemUiResources()
    private val frameworkResources = Resources.getSystem()
    private val cache = mutableMapOf<String, ImageBitmap?>()

    fun load(slots: List<String>): Map<String, ImageBitmap> =
        buildMap {
            slots.forEach { slot ->
                loadSlot(slot)?.let { icon -> put(slot, icon) }
            }
        }

    private fun loadSlot(slot: String): ImageBitmap? {
        if (cache.containsKey(slot)) return cache[slot]
        val icon =
            iconCandidates(slot)
                .firstNotNullOfOrNull(::loadDrawable)
                ?.toImageBitmap()
        cache[slot] = icon
        return icon
    }

    private fun loadDrawable(resource: IconResource): Drawable? {
        val resources =
            when (resource.packageName) {
                SYSTEM_UI_PACKAGE -> systemUiResources
                ANDROID_PACKAGE -> frameworkResources
                else -> null
            } ?: return null
        val id =
            resources.getIdentifier(
                resource.name,
                DRAWABLE_TYPE,
                resource.packageName,
            )
        if (id == 0) return null
        return runCatching {
                resources.getDrawable(id, null)
            }
            .getOrNull()
    }

    private fun loadSystemUiResources(): Resources? =
        runCatching {
                packageManager.getResourcesForApplication(SYSTEM_UI_PACKAGE)
            }
            .getOrNull()
            ?: runCatching {
                    appContext
                        .createPackageContext(
                            SYSTEM_UI_PACKAGE,
                            Context.CONTEXT_IGNORE_SECURITY,
                        )
                        .resources
                }
                .getOrNull()

    private fun Drawable.toImageBitmap(): ImageBitmap {
        val bitmap =
            Bitmap.createBitmap(
                ICON_BITMAP_SIZE,
                ICON_BITMAP_SIZE,
                Bitmap.Config.ARGB_8888,
            )
        val canvas = Canvas(bitmap)
        val intrinsicWidth = intrinsicWidth.coerceAtLeast(1)
        val intrinsicHeight = intrinsicHeight.coerceAtLeast(1)
        val scale =
            min(
                ICON_BITMAP_SIZE.toFloat() / intrinsicWidth,
                ICON_BITMAP_SIZE.toFloat() / intrinsicHeight,
            )
        val width = (intrinsicWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (intrinsicHeight * scale).roundToInt().coerceAtLeast(1)
        val left = (ICON_BITMAP_SIZE - width) / 2
        val top = (ICON_BITMAP_SIZE - height) / 2
        setBounds(left, top, left + width, top + height)
        draw(canvas)
        return bitmap.asImageBitmap()
    }
}

private data class IconResource(
    val packageName: String,
    val name: String,
)

private fun systemUi(name: String): IconResource =
    IconResource(
        packageName = SYSTEM_UI_PACKAGE,
        name = name,
    )

private fun framework(name: String): IconResource =
    IconResource(
        packageName = ANDROID_PACKAGE,
        name = name,
    )

private fun iconCandidates(slot: String): List<IconResource> =
    when (slot) {
        "logging" -> listOf(systemUi("stat_sys_logging"))
        "hotspot" -> listOf(systemUi("stat_sys_hotspot"))
        "data_saver" -> listOf(systemUi("stat_sys_data_saver"))
        "cast" -> listOf(systemUi("stat_sys_cast"), systemUi("ic_cast"))
        "connected_display" -> listOf(systemUi("stat_sys_connected_display"))
        "vpn" -> listOf(systemUi("stat_sys_vpn_ic"))
        "nfc" -> listOf(systemUi("stat_sys_nfc"))
        "headset" -> listOf(systemUi("stat_sys_headset"))
        "high_performance" -> listOf(systemUi("stat_sys_high_performance"))
        "alarm_clock" -> listOf(systemUi("stat_sys_alarm"))
        "volume" ->
            listOf(
                systemUi("stat_sys_ringer_vibrate"),
                systemUi("stat_sys_ringer_silent"),
                systemUi("ic_volume_ringer"),
            )
        "bluetooth" ->
            listOf(
                systemUi("stat_sys_data_bluetooth"),
                systemUi("stat_sys_data_bluetooth_connected"),
            )
        "sos" -> listOf(systemUi("stat_sys_sos"))
        "location" -> listOf(systemUi("stat_sys_location"), systemUi("ic_location"))
        "microphone" ->
            listOf(
                systemUi("stat_sys_mic_none"),
                systemUi("privacy_icon_microphone"),
                systemUi("ic_mic_off"),
            )
        "camera" -> listOf(systemUi("stat_sys_camera"), systemUi("ic_camera"))
        "rotate" ->
            listOf(
                systemUi("stat_sys_rotate_portrait"),
                systemUi("stat_sys_rotate_landscape"),
            )
        "ime" -> listOf(systemUi("ic_keyboard"), systemUi("ic_lockscreen_ime"))
        "sync_failing" ->
            listOf(
                framework("stat_notify_sync_error"),
                systemUi("ic_sync_saved_locally"),
            )
        "sync_active" ->
            listOf(
                framework("stat_notify_sync"),
                systemUi("ic_sync_saved_locally"),
            )
        "tty" -> listOf(systemUi("stat_sys_tty_mode"))
        "speakerphone" ->
            listOf(
                framework("stat_sys_speakerphone"),
                systemUi("ic_speaker_on"),
            )
        "cdma_eri" ->
            listOf(
                systemUi("stat_sys_signal_roaming_signal_4"),
                systemUi("stat_sys_signal_roaming_5_bar_signal_5"),
            )
        "data_connection" ->
            listOf(
                systemUi("stat_sys_data_fully_connected_5g_plus"),
                systemUi("stat_signal_connected_lte_big"),
            )
        "phone_evdo_signal" ->
            listOf(
                systemUi("stat_sys_data_fully_connected_3g"),
                systemUi("stat_sys_data_fully_connected_2g"),
            )
        "phone_signal" ->
            listOf(
                systemUi("stat_sys_signal_4_fully"),
                systemUi("stat_sys_signal_5_bar_5_fully"),
            )
        "secure" -> listOf(framework("ic_lock_lock"))
        "managed_profile" -> listOf(systemUi("stat_sys_managed_profile_status"))
        "mute" ->
            listOf(
                framework("stat_notify_mute"),
                systemUi("stat_sys_ringer_silent"),
            )
        "ethernet" -> listOf(systemUi("stat_sys_ethernet_fully"))
        "network_speed" ->
            listOf(
                systemUi("stat_signal_activity_inout_public"),
                systemUi("stat_signal_activity_default_public"),
            )
        "vowifi" -> listOf(systemUi("stat_signal_vowifi"))
        "volte" -> listOf(systemUi("stat_signal_volte"))
        "zen" -> listOf(systemUi("stat_sys_dnd"))
        "satellite" -> listOf(systemUi("stat_satellite_icon"))
        "scenario_assistant" -> listOf(systemUi("scenario_assistant_icon"))
        "stacked_mobile" ->
            listOf(
                systemUi("stat_signal_lte_signal_stacked_primary_4"),
                systemUi("stat_signal_lte_signal_stacked_secondary_4"),
            )
        "mobile" ->
            listOf(
                systemUi("stat_sys_signal_4_fully"),
                systemUi("stat_signal_signal_lte_single_4"),
            )
        "nosim_all",
        "nosim_one",
        "nosim_two",
        ->
            listOf(
                systemUi("ic_no_sim"),
                systemUi("ic_qs_no_sim"),
            )
        "wifi" ->
            listOf(
                systemUi("stat_signal_wifi_signal_4"),
                systemUi("ic_wifi_3"),
            )
        "dynamic_info" ->
            listOf(
                systemUi("ic_dynamic_bundle"),
                systemUi("stat_signal_activity_default_public"),
            )
        "secure_pay" -> listOf(systemUi("stat_high_light_payment_safe"))
        "privacy_call" -> listOf(systemUi("stat_high_light_privacy_call"))
        "stealth_mode" -> listOf(systemUi("stat_stealth_mode"))
        "airplane" -> listOf(systemUi("stat_sys_airplane_mode"))
        "oplus_satellite" ->
            listOf(
                systemUi("ic_satellite_connected_1"),
                systemUi("stat_satellite_icon"),
            )
        "battery" -> listOf(systemUi("stat_battery"))
        else -> emptyList()
    }

private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
private const val ANDROID_PACKAGE = "android"
private const val DRAWABLE_TYPE = "drawable"
private const val ICON_BITMAP_SIZE = 96
