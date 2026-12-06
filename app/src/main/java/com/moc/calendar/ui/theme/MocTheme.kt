package com.moc.calendar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moc.calendar.R
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.data.settings.DarkModePreference

object MocPalette {
    // Core Print Colors (Tear-off Sheet — strictly 2 inks on warm paper)
    val PaperCream = Color(0xFFE8D5A3)
    val PaperStainOcher = Color(0xFFCDB57A)
    val RedOrangeInk = Color(0xFFD8452B)
    val RedOrangeThin = Color(0xFFE67A55)
    val DarkInk = Color(0xFF1E2A2B)
    val TealHangingBar = Color(0xFF3E6B6C)

    // Light Neo-Brutalist Surfaces & Desaturated Vintage Pastels
    val AppBackgroundLight = Color(0xFFEFE2C6)
    val CardPaperLight = Color(0xFFF7EEDA)
    val Mustard = Color(0xFFD4A03A)
    val BrickRed = Color(0xFFB9503A)
    val MossTeal = Color(0xFF5E8F83)
    val DustBlue = Color(0xFF8FAFB0)
    val BlushPink = Color(0xFFD9A38E)
    val Olive = Color(0xFF7C7B3F)
    val Plum = Color(0xFF8E6C88)
    val Indigo = Color(0xFF3F5B7A)
    val ClayOrange = Color(0xFFC9733A)

    // Aged Dark-Brown Paper Dark Mode (cream ink >= 4.5:1 contrast)
    val AppBackgroundDark = Color(0xFF1A1511)
    val CardPaperDark = Color(0xFF282019)
    val PaperSheetDark = Color(0xFF32281F)
    val PaperStainDark = Color(0xFF443628)
    val CreamInk = Color(0xFFF0E3C4)
    val CreamInkMuted = Color(0xFFC9B996)
    val MustardDark = Color(0xFFB5862B)
    val BrickRedDark = Color(0xFFA44532)
    val MossTealDark = Color(0xFF4C7A6F)
    val DustBlueDark = Color(0xFF6B8C8D)
    val BlushPinkDark = Color(0xFFB47F6B)
    val TealBarDark = Color(0xFF2F5354)
}

@Immutable
data class MocColors(
    val isDark: Boolean,
    val appBackground: Color,
    val cardPaper: Color,
    val sheetPaper: Color,
    val sheetStain: Color,
    val ink: Color,
    val inkMuted: Color,
    val redOrangeInk: Color,
    val redOrangeThin: Color,
    val tealHangingBar: Color,
    val stampTeal: Color,
    val inkOnAccent: Color = MocPalette.DarkInk,
    val mustard: Color,
    val brickRed: Color,
    val mossTeal: Color,
    val dustBlue: Color,
    val blushPink: Color,
    val olive: Color,
    val plum: Color,
    val indigo: Color,
    val clayOrange: Color
) {
    fun inkForContainer(bg: Color): Color =
        if (isDark && bg.luminance() > 0.20f) inkOnAccent else ink
}

private val LightMocColors = MocColors(
    isDark = false,
    appBackground = MocPalette.AppBackgroundLight,
    cardPaper = MocPalette.CardPaperLight,
    sheetPaper = MocPalette.PaperCream,
    sheetStain = MocPalette.PaperStainOcher,
    ink = MocPalette.DarkInk,
    inkMuted = Color(0xFF465252),
    redOrangeInk = MocPalette.RedOrangeInk,
    redOrangeThin = MocPalette.RedOrangeThin,
    tealHangingBar = MocPalette.TealHangingBar,
    stampTeal = MocPalette.TealHangingBar,
    inkOnAccent = MocPalette.DarkInk,
    mustard = MocPalette.Mustard,
    brickRed = MocPalette.BrickRed,
    mossTeal = MocPalette.MossTeal,
    dustBlue = MocPalette.DustBlue,
    blushPink = MocPalette.BlushPink,
    olive = MocPalette.Olive,
    plum = MocPalette.Plum,
    indigo = MocPalette.Indigo,
    clayOrange = MocPalette.ClayOrange
)

private val DarkMocColors = MocColors(
    isDark = true,
    appBackground = MocPalette.AppBackgroundDark,
    cardPaper = MocPalette.CardPaperDark,
    sheetPaper = MocPalette.PaperSheetDark,
    sheetStain = MocPalette.PaperStainDark,
    ink = MocPalette.CreamInk,
    inkMuted = MocPalette.CreamInkMuted,
    redOrangeInk = Color(0xFFFF7A60),
    redOrangeThin = Color(0xFFEC8D77),
    tealHangingBar = MocPalette.TealBarDark,
    stampTeal = Color(0xFF6CB6B5),
    inkOnAccent = MocPalette.DarkInk,
    mustard = Color(0xFFD4A03A),
    brickRed = MocPalette.BrickRedDark,
    mossTeal = MocPalette.MossTealDark,
    dustBlue = MocPalette.DustBlueDark,
    blushPink = MocPalette.BlushPinkDark,
    olive = Color(0xFF6B6A37),
    plum = Color(0xFF7B5D76),
    indigo = Color(0xFF39526D),
    clayOrange = Color(0xFFB46432)
)

val LocalMocColors = staticCompositionLocalOf { LightMocColors }
val LocalMocLanguage = staticCompositionLocalOf { AppLanguage.EN }

val MocShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

object MocTypography {
    // Bundled offline print font families
    val StencilDigitsFont = FontFamily(
        Font(R.font.stardos_stencil_bold, FontWeight.Black)
    )

    val DisplayLatinFont = FontFamily(
        Font(R.font.oswald_bold, FontWeight.Bold),
        Font(R.font.oswald_bold, FontWeight.ExtraBold),
        Font(R.font.oswald_bold, FontWeight.Black)
    )

    val MonoLatinFont = FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_regular, FontWeight.Medium),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Black)
    )

    val BodyLatinFont = FontFamily(
        Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.Medium),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
        Font(R.font.be_vietnam_pro_bold, FontWeight.ExtraBold)
    )

    val NotoSerifScFont = FontFamily(
        Font(R.font.noto_serif_sc_regular, FontWeight.Normal),
        Font(R.font.noto_serif_sc_regular, FontWeight.Medium),
        Font(R.font.noto_serif_sc_bold, FontWeight.SemiBold),
        Font(R.font.noto_serif_sc_bold, FontWeight.Bold),
        Font(R.font.noto_serif_sc_bold, FontWeight.Black)
    )

    val NotoSerifJpFont = FontFamily(
        Font(R.font.noto_serif_jp_regular, FontWeight.Normal),
        Font(R.font.noto_serif_jp_regular, FontWeight.Medium),
        Font(R.font.noto_serif_jp_bold, FontWeight.SemiBold),
        Font(R.font.noto_serif_jp_bold, FontWeight.Bold),
        Font(R.font.noto_serif_jp_bold, FontWeight.Black)
    )

    // Backwards-compatible aliases that use Latin/Vietnamese print faces
    val DisplayFont: FontFamily = DisplayLatinFont
    val MonoFont: FontFamily = MonoLatinFont
    val BodyFont: FontFamily = BodyLatinFont

    fun typographyForLanguage(language: AppLanguage): Typography {
        val display = when (language) {
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> NotoSerifScFont
            AppLanguage.JA -> NotoSerifJpFont
            else -> DisplayLatinFont
        }
        val mono = when (language) {
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> NotoSerifScFont
            AppLanguage.JA -> NotoSerifJpFont
            else -> MonoLatinFont
        }
        val body = when (language) {
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> NotoSerifScFont
            AppLanguage.JA -> NotoSerifJpFont
            else -> BodyLatinFont
        }
        val isCjk = language == AppLanguage.JA || language == AppLanguage.ZH_HANS || language == AppLanguage.ZH_HANT
        return Typography(
            displayLarge = TextStyle(
                fontFamily = StencilDigitsFont,
                fontWeight = FontWeight.Black,
                fontSize = 52.sp,
                lineHeight = 56.sp,
                letterSpacing = (-1.5).sp
            ),
            headlineMedium = TextStyle(
                fontFamily = display,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = if (isCjk) 32.sp else 29.sp,
                letterSpacing = (-0.3).sp
            ),
            titleLarge = TextStyle(
                fontFamily = display,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = if (isCjk) 28.sp else 25.sp
            ),
            titleMedium = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = if (isCjk) 24.sp else 22.sp
            ),
            labelMedium = TextStyle(
                fontFamily = mono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = if (isCjk) 18.sp else 16.sp,
                letterSpacing = if (isCjk) 0.4.sp else 1.1.sp
            ),
            labelSmall = TextStyle(
                fontFamily = mono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = if (isCjk) 15.sp else 14.sp,
                letterSpacing = if (isCjk) 0.2.sp else 0.7.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = if (isCjk) 24.sp else 22.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = if (isCjk) 21.sp else 19.sp
            )
        )
    }

    val materialTypography: Typography = typographyForLanguage(AppLanguage.EN)
}

@Composable
fun MocTheme(
    darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePreference) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }
    val mocColors = if (isDark) DarkMocColors else LightMocColors
    val typography = remember(language) { MocTypography.typographyForLanguage(language) }
    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = mocColors.mustard,
            onPrimary = MocPalette.DarkInk,
            secondary = mocColors.mossTeal,
            onSecondary = MocPalette.DarkInk,
            tertiary = mocColors.redOrangeInk,
            background = mocColors.appBackground,
            onBackground = mocColors.ink,
            surface = mocColors.cardPaper,
            onSurface = mocColors.ink,
            outline = mocColors.ink
        )
    } else {
        lightColorScheme(
            primary = mocColors.mustard,
            onPrimary = MocPalette.DarkInk,
            secondary = mocColors.mossTeal,
            onSecondary = MocPalette.DarkInk,
            tertiary = mocColors.redOrangeInk,
            background = mocColors.appBackground,
            onBackground = mocColors.ink,
            surface = mocColors.cardPaper,
            onSurface = mocColors.ink,
            outline = mocColors.ink
        )
    }

    CompositionLocalProvider(
        LocalMocColors provides mocColors,
        LocalMocLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            shapes = MocShapes,
            content = content
        )
    }
}
