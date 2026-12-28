package com.velin.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.velin.launcher.R
import com.velin.launcher.model.PaperFont
import com.velin.launcher.model.PaperTone

@Immutable
data class PaperColors(
    val paper: Color,
    val paperElevated: Color,
    val paperVignette: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val ruleLine: Color,
    val bookmarkAccent: Color,
    val isDark: Boolean
)

val WarmCreamPaperColors = PaperColors(
    paper = Color(0xFFF5EFE4),
    paperElevated = Color(0xFFFAF6EE),
    paperVignette = Color(0xFFE6DCC8),
    inkPrimary = Color(0xFF231F1C),
    inkSecondary = Color(0xFF6B6258),
    inkMuted = Color(0xFF9C9286),
    ruleLine = Color(0xFFD8CEBE),
    bookmarkAccent = Color(0xFF8C3B32),
    isDark = false
)

val CrispIvoryPaperColors = PaperColors(
    paper = Color(0xFFFAF8F3),
    paperElevated = Color(0xFFFFFFFF),
    paperVignette = Color(0xFFECE8DF),
    inkPrimary = Color(0xFF1C1B19),
    inkSecondary = Color(0xFF625F5A),
    inkMuted = Color(0xFF97938C),
    ruleLine = Color(0xFFDFDBD2),
    bookmarkAccent = Color(0xFF7D352D),
    isDark = false
)

val NightInkPaperColors = PaperColors(
    paper = Color(0xFF181614),
    paperElevated = Color(0xFF221F1C),
    paperVignette = Color(0xFF0E0D0B),
    inkPrimary = Color(0xFFE8E0D0),
    inkSecondary = Color(0xFF9E9588),
    inkMuted = Color(0xFF6B645A),
    ruleLine = Color(0xFF302C28),
    bookmarkAccent = Color(0xFFC86D60),
    isDark = true
)

@Immutable
data class PaperTypography(
    val fontFamily: FontFamily,
    val clock: TextStyle,
    val dateSubtitle: TextStyle,
    val favoriteItem: TextStyle,
    val sectionCap: TextStyle,
    val drawerTitle: TextStyle,
    val drawerItem: TextStyle,
    val body: TextStyle,
    val caption: TextStyle
)

private val BookSerifFontFamily = FontFamily(
    Font(resId = R.font.shippori_mincho_regular, weight = FontWeight.Light),
    Font(resId = R.font.shippori_mincho_regular, weight = FontWeight.Normal),
    Font(resId = R.font.shippori_mincho_regular, weight = FontWeight.Medium)
)

fun createPaperTypography(paperFont: PaperFont): PaperTypography {
    val family = when (paperFont) {
        PaperFont.SERIF -> BookSerifFontFamily
        PaperFont.SANS -> FontFamily.SansSerif
    }
    return PaperTypography(
        fontFamily = family,
        clock = TextStyle(
            fontFamily = family,
            fontSize = 54.sp,
            lineHeight = 62.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 1.5.sp,
            fontFeatureSettings = "tnum"
        ),
        dateSubtitle = TextStyle(
            fontFamily = family,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 1.2.sp,
            fontFeatureSettings = "tnum"
        ),
        favoriteItem = TextStyle(
            fontFamily = family,
            fontSize = 22.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.9.sp
        ),
        sectionCap = TextStyle(
            fontFamily = family,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.2.sp
        ),
        drawerTitle = TextStyle(
            fontFamily = family,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 1.0.sp
        ),
        drawerItem = TextStyle(
            fontFamily = family,
            fontSize = 17.5.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.6.sp
        ),
        body = TextStyle(
            fontFamily = family,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.4.sp
        ),
        caption = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.6.sp
        )
    )
}

val LocalPaperColors = staticCompositionLocalOf { WarmCreamPaperColors }
val LocalPaperTypography = staticCompositionLocalOf { createPaperTypography(PaperFont.SERIF) }

object PaperTheme {
    val colors: PaperColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPaperColors.current

    val typography: PaperTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPaperTypography.current
}

@Composable
fun VelinTheme(
    paperTone: PaperTone,
    paperFont: PaperFont,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val paperColors = when (paperTone) {
        PaperTone.WARM_CREAM -> WarmCreamPaperColors
        PaperTone.CRISP_IVORY -> CrispIvoryPaperColors
        PaperTone.NIGHT_INK -> NightInkPaperColors
        PaperTone.AUTO_DAY_NIGHT -> if (systemDark) NightInkPaperColors else WarmCreamPaperColors
    }
    val typography = remember(paperFont) { createPaperTypography(paperFont) }

    val materialColors = if (paperColors.isDark) {
        darkColorScheme(
            background = paperColors.paper,
            surface = paperColors.paperElevated,
            onBackground = paperColors.inkPrimary,
            onSurface = paperColors.inkPrimary,
            primary = paperColors.inkPrimary,
            secondary = paperColors.bookmarkAccent,
            outline = paperColors.ruleLine
        )
    } else {
        lightColorScheme(
            background = paperColors.paper,
            surface = paperColors.paperElevated,
            onBackground = paperColors.inkPrimary,
            onSurface = paperColors.inkPrimary,
            primary = paperColors.inkPrimary,
            secondary = paperColors.bookmarkAccent,
            outline = paperColors.ruleLine
        )
    }

    CompositionLocalProvider(
        LocalPaperColors provides paperColors,
        LocalPaperTypography provides typography
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
