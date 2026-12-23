package com.lookie.oenhance.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Density
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.TextStyles
import io.github.suqi8.coui.kmp.theme.ThemeColorSpec
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.theme.ThemePaletteStyle

enum class OEnhanceThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class OEnhanceAccentColor(
    val seed: Color?,
) {
    SYSTEM(null),
    BLUE(Color(0xFF0066FF)),
    GREEN(Color(0xFF0C9A5B)),
    ORANGE(Color(0xFFE0700B)),
    PURPLE(Color(0xFF7C4DFF)),
    PINK(Color(0xFFD4407E)),
}

@Composable
fun OEnhanceTheme(
    uiScalePercent: Int = 100,
    fontSizePercent: Int = 100,
    themeMode: OEnhanceThemeMode = OEnhanceThemeMode.SYSTEM,
    accentColor: OEnhanceAccentColor = OEnhanceAccentColor.SYSTEM,
    content: @Composable () -> Unit,
) {
    val controller =
        remember(themeMode, accentColor) {
            ThemeController(
                colorSchemeMode =
                    when (themeMode) {
                        OEnhanceThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
                        OEnhanceThemeMode.LIGHT -> ColorSchemeMode.MonetLight
                        OEnhanceThemeMode.DARK -> ColorSchemeMode.MonetDark
                    },
                keyColor = accentColor.seed,
                colorSpec = ThemeColorSpec.Spec2021,
                paletteStyle = ThemePaletteStyle.Fidelity,
            )
        }
    val hostDensity = LocalDensity.current
    val density =
        remember(hostDensity, uiScalePercent, fontSizePercent) {
            val uiScale = (uiScalePercent / 100f).coerceIn(0.5f, 2f)
            val fontScale = (fontSizePercent / 100f).coerceIn(0.5f, 2f)
            if (uiScale == 1f && fontScale == 1f) {
                hostDensity
            } else {
                Density(
                    density = hostDensity.density * uiScale,
                    fontScale = hostDensity.fontScale * fontScale,
                )
            }
        }
    val baseTextStyles = COUITheme.textStyles
    val textStyles = remember(baseTextStyles) {
        baseTextStyles.withLineBreak(LineBreak.Paragraph)
    }
    CompositionLocalProvider(LocalDensity provides density) {
        COUITheme(
            controller = controller,
            textStyles = textStyles,
            content = content,
        )
    }
}

private fun TextStyles.withLineBreak(lineBreak: LineBreak): TextStyles =
    copy(
        displayL = displayL.copy(lineBreak = lineBreak),
        display = display.copy(lineBreak = lineBreak),
        displayM = displayM.copy(lineBreak = lineBreak),
        displayS = displayS.copy(lineBreak = lineBreak),
        displayXS = displayXS.copy(lineBreak = lineBreak),
        headlineL = headlineL.copy(lineBreak = lineBreak),
        headlineM = headlineM.copy(lineBreak = lineBreak),
        headlineS = headlineS.copy(lineBreak = lineBreak),
        headlineXS = headlineXS.copy(lineBreak = lineBreak),
        bodyXL = bodyXL.copy(lineBreak = lineBreak),
        bodyL = bodyL.copy(lineBreak = lineBreak),
        bodyM = bodyM.copy(lineBreak = lineBreak),
        bodyS = bodyS.copy(lineBreak = lineBreak),
        bodyXS = bodyXS.copy(lineBreak = lineBreak),
        buttonL = buttonL.copy(lineBreak = lineBreak),
        buttonM = buttonM.copy(lineBreak = lineBreak),
        buttonS = buttonS.copy(lineBreak = lineBreak),
        description = description.copy(lineBreak = lineBreak),
        caption = caption.copy(lineBreak = lineBreak),
        tag = tag.copy(lineBreak = lineBreak),
    )

@Composable
fun accentPreviewColor(accentColor: OEnhanceAccentColor): Color {
    accentColor.seed?.let { return it }
    val context = LocalContext.current
    val fallback = COUITheme.colorScheme.primary
    return remember(context) {
            runCatching {
                Color(context.getColor(android.R.color.system_accent1_500))
            }.getOrNull()
        }
        ?: fallback
}
