package org.fossify.calendar.compose.theme

import android.app.Activity
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.CalendarAppearance
import org.fossify.commons.extensions.isCredentialStorageAvailable

val LocalReducedMotion = compositionLocalOf { false }
val LocalCalendarAppearance = compositionLocalOf { CalendarAppearance() }

val CalendarExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val CalendarCondensedFamily = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Light),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Medium),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.SemiBold),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.ExtraBold),
)

val ExpressiveHeroCardShape = RoundedCornerShape(
    topStart = 44.dp,
    topEnd = 20.dp,
    bottomEnd = 44.dp,
    bottomStart = 20.dp,
)

val ExpressiveActiveMiniCardShape = RoundedCornerShape(
    topStart = 28.dp,
    topEnd = 14.dp,
    bottomEnd = 28.dp,
    bottomStart = 14.dp,
)

fun connectedRowShape(
    first: Boolean,
    last: Boolean,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 6.dp,
): RoundedCornerShape {
    val top = if (first) outerCorner else innerCorner
    val bottom = if (last) outerCorner else innerCorner
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalendarExpressiveTheme(
    themeRevision: Int = 0,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val configuration = LocalConfiguration.current
    val systemDark = isSystemInDarkTheme()
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val config = remember(context, preview) {
        if (!preview && context.isCredentialStorageAvailable) context.config else null
    }
    var appearance by remember(config) { mutableStateOf(config?.appearance ?: CalendarAppearance()) }
    var resumeCount by remember { mutableIntStateOf(0) }

    if (config != null) {
        DisposableEffect(config) {
            val stopObserving = config.observeAppearance { appearance = it }
            onDispose(stopObserving)
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            appearance = config.appearance
            resumeCount++
        }
    }

    val darkTheme = appearance.mode.isDark(systemDark)
    val colorScheme = remember(context, configuration, darkTheme, appearance.palette, resumeCount, themeRevision) {
        val base = context.calendarColorScheme(appearance.palette, darkTheme)
        base.copy(surface = lerp(base.surface, base.primary, 0.04f))
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val motionScheme = if (reducedMotion) {
        MotionScheme.standard()
    } else {
        MotionScheme.expressive()
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalCalendarAppearance provides appearance,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = CalendarExpressiveShapes,
            content = content,
        )
    }
}

private fun isReducedMotionEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

fun contrastOnColor(colorInt: Int): Color {
    val luminance = ColorUtils.calculateLuminance(colorInt)
    return if (luminance > 0.42) Color(0xFF111412) else Color.White
}

fun eventContainerColor(colorInt: Int, isDark: Boolean): Color {
    val base = Color(colorInt)
    val mixTarget = if (isDark) Color(0xFF151A17) else Color(0xFFFFFFFF)
    val ratio = if (isDark) 0.72f else 0.84f
    return Color(ColorUtils.blendARGB(base.toArgb(), mixTarget.toArgb(), ratio))
}

fun eventOnContainerColor(colorInt: Int, isDark: Boolean): Color {
    val base = Color(colorInt)
    val target = if (isDark) Color(0xFFFFFFFF) else Color(0xFF0D1410)
    val ratio = if (isDark) 0.52f else 0.58f
    return Color(ColorUtils.blendARGB(base.toArgb(), target.toArgb(), ratio))
}
