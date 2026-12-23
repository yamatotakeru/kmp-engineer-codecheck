package jp.co.yumemi.codecheck.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand & Semantic Palette (GitHub-inspired Indigo / Slate Material 3)
private val IndigoPrimaryLight = Color(0xFF2855A3)
private val OnIndigoPrimaryLight = Color(0xFFFFFFFF)
private val IndigoContainerLight = Color(0xFFD9E2FF)
private val OnIndigoContainerLight = Color(0xFF001945)

private val TealSecondaryLight = Color(0xFF2B638B)
private val OnTealSecondaryLight = Color(0xFFFFFFFF)
private val TealContainerLight = Color(0xFFCBE6FF)
private val OnTealContainerLight = Color(0xFF001E31)

private val AmberTertiaryLight = Color(0xFF825500)
private val OnAmberTertiaryLight = Color(0xFFFFFFFF)
private val AmberContainerLight = Color(0xFFFFDDB3)
private val OnAmberContainerLight = Color(0xFF291800)

private val ErrorLight = Color(0xFFBA1A1A)
private val OnErrorLight = Color(0xFFFFFFFF)
private val ErrorContainerLight = Color(0xFFFFDAD6)
private val OnErrorContainerLight = Color(0xFF410002)

private val SurfaceLight = Color(0xFFF8F9FD)
private val OnSurfaceLight = Color(0xFF191C20)
private val SurfaceVariantLight = Color(0xFFE1E2EC)
private val OnSurfaceVariantLight = Color(0xFF44474F)
private val OutlineLight = Color(0xFF74777F)
private val OutlineVariantLight = Color(0xFFC4C6D0)
private val SurfaceContainerLowLight = Color(0xFFF2F3FA)
private val SurfaceContainerLight = Color(0xFFECEEF4)
private val SurfaceContainerHighLight = Color(0xFFE6E8EE)

private val IndigoPrimaryDark = Color(0xFFAFC6FF)
private val OnIndigoPrimaryDark = Color(0xFF002D6F)
private val IndigoContainerDark = Color(0xFF073E8A)
private val OnIndigoContainerDark = Color(0xFFD9E2FF)

private val TealSecondaryDark = Color(0xFF97CCF8)
private val OnTealSecondaryDark = Color(0xFF00344F)
private val TealContainerDark = Color(0xFF044B72)
private val OnTealContainerDark = Color(0xFFCBE6FF)

private val AmberTertiaryDark = Color(0xFFFFB951)
private val OnAmberTertiaryDark = Color(0xFF452B00)
private val AmberContainerDark = Color(0xFF633F00)
private val OnAmberContainerDark = Color(0xFFFFDDB3)

private val ErrorDark = Color(0xFFFFB4AB)
private val OnErrorDark = Color(0xFF690005)
private val ErrorContainerDark = Color(0xFF93000A)
private val OnErrorContainerDark = Color(0xFFFFDAD6)

private val SurfaceDark = Color(0xFF0F141B)
private val OnSurfaceDark = Color(0xFFE2E2E9)
private val SurfaceVariantDark = Color(0xFF44474F)
private val OnSurfaceVariantDark = Color(0xFFC4C6D0)
private val OutlineDark = Color(0xFF8E9099)
private val OutlineVariantDark = Color(0xFF44474F)
private val SurfaceContainerLowDark = Color(0xFF171C24)
private val SurfaceContainerDark = Color(0xFF1B2028)
private val SurfaceContainerHighDark = Color(0xFF252A33)

internal val LightColorScheme =
    lightColorScheme(
        primary = IndigoPrimaryLight,
        onPrimary = OnIndigoPrimaryLight,
        primaryContainer = IndigoContainerLight,
        onPrimaryContainer = OnIndigoContainerLight,
        secondary = TealSecondaryLight,
        onSecondary = OnTealSecondaryLight,
        secondaryContainer = TealContainerLight,
        onSecondaryContainer = OnTealContainerLight,
        tertiary = AmberTertiaryLight,
        onTertiary = OnAmberTertiaryLight,
        tertiaryContainer = AmberContainerLight,
        onTertiaryContainer = OnAmberContainerLight,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
        background = SurfaceLight,
        onBackground = OnSurfaceLight,
        surface = SurfaceLight,
        onSurface = OnSurfaceLight,
        surfaceVariant = SurfaceVariantLight,
        onSurfaceVariant = OnSurfaceVariantLight,
        outline = OutlineLight,
        outlineVariant = OutlineVariantLight,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = SurfaceContainerLowLight,
        surfaceContainer = SurfaceContainerLight,
        surfaceContainerHigh = SurfaceContainerHighLight,
        surfaceContainerHighest = Color(0xFFE0E2E9),
        inverseSurface = Color(0xFF2E3136),
        inverseOnSurface = Color(0xFFF0F0F7),
        inversePrimary = IndigoPrimaryDark,
    )

internal val DarkColorScheme =
    darkColorScheme(
        primary = IndigoPrimaryDark,
        onPrimary = OnIndigoPrimaryDark,
        primaryContainer = IndigoContainerDark,
        onPrimaryContainer = OnIndigoContainerDark,
        secondary = TealSecondaryDark,
        onSecondary = OnTealSecondaryDark,
        secondaryContainer = TealContainerDark,
        onSecondaryContainer = OnTealContainerDark,
        tertiary = AmberTertiaryDark,
        onTertiary = OnAmberTertiaryDark,
        tertiaryContainer = AmberContainerDark,
        onTertiaryContainer = OnAmberContainerDark,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
        background = SurfaceDark,
        onBackground = OnSurfaceDark,
        surface = SurfaceDark,
        onSurface = OnSurfaceDark,
        surfaceVariant = SurfaceVariantDark,
        onSurfaceVariant = OnSurfaceVariantDark,
        outline = OutlineDark,
        outlineVariant = OutlineVariantDark,
        surfaceContainerLowest = Color(0xFF0A0E14),
        surfaceContainerLow = SurfaceContainerLowDark,
        surfaceContainer = SurfaceContainerDark,
        surfaceContainerHigh = SurfaceContainerHighDark,
        surfaceContainerHighest = Color(0xFF30353E),
        inverseSurface = Color(0xFFE2E2E9),
        inverseOnSurface = Color(0xFF2E3136),
        inversePrimary = IndigoPrimaryLight,
    )

private val LanguageKotlin = Color(0xFFA97BFF)
private val LanguageJava = Color(0xFFB07219)
private val LanguageSwift = Color(0xFFF05138)
private val LanguageTypeScript = Color(0xFF3178C6)
private val LanguageJavaScript = Color(0xFFF1E05A)
private val LanguagePython = Color(0xFF3572A5)
private val LanguageRust = Color(0xFFDEA584)
private val LanguageGo = Color(0xFF00ADD8)
private val LanguageDart = Color(0xFF00B4AB)
private val LanguageCpp = Color(0xFFF34B7D)
private val LanguageRuby = Color(0xFF701516)

/**
 * 主要プログラミング言語に応じた装飾用インジケータードットの色を返す。
 *
 * テキスト前景色ではなく装飾ドット専用（コントラスト要件は隣接する言語名テキスト側で満たす）。
 * 未登録言語の場合はテーマのプライマリカラーへフォールバックする。
 */
fun languageAccentColor(
    language: String?,
    fallback: Color,
): Color =
    when (language?.lowercase()) {
        "kotlin" -> LanguageKotlin
        "java" -> LanguageJava
        "swift" -> LanguageSwift
        "typescript" -> LanguageTypeScript
        "javascript" -> LanguageJavaScript
        "python" -> LanguagePython
        "rust" -> LanguageRust
        "go" -> LanguageGo
        "dart" -> LanguageDart
        "c++", "c" -> LanguageCpp
        "ruby" -> LanguageRuby
        else -> fallback
    }
