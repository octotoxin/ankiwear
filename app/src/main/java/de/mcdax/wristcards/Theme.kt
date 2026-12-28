package de.mcdax.wristcards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Shapes
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme

/**
 * Google Sans Flex variable font with width slightly narrower than normal (wdth = 95, i.e. 0.95)
 * and rounded corners (ROND = 100).
 */
@OptIn(ExperimentalTextApi::class)
private fun googleSansFlexFont(weight: FontWeight, style: FontStyle = FontStyle.Normal): Font = Font(
    familyName = DeviceFontFamilyName("google-sans-flex"),
    weight = weight,
    style = style,
    variationSettings = FontVariation.Settings(
        FontVariation.width(95f),
        FontVariation.weight(weight.weight),
        FontVariation.Setting("ROND", 100f),
    ),
)

val GoogleSansFlex: FontFamily = FontFamily(
    googleSansFlexFont(FontWeight.Normal),
    googleSansFlexFont(FontWeight.Medium),
    googleSansFlexFont(FontWeight.SemiBold),
    googleSansFlexFont(FontWeight.Bold),
    googleSansFlexFont(FontWeight.Normal, FontStyle.Italic),
    googleSansFlexFont(FontWeight.Medium, FontStyle.Italic),
    googleSansFlexFont(FontWeight.Bold, FontStyle.Italic),
)

private val defaultTypography = Typography()

val AnkiTypography: Typography = defaultTypography.copy(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = GoogleSansFlex),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = GoogleSansFlex),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = GoogleSansFlex),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = GoogleSansFlex),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = GoogleSansFlex),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = GoogleSansFlex),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = GoogleSansFlex),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = GoogleSansFlex),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = GoogleSansFlex),
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = GoogleSansFlex),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = GoogleSansFlex),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = GoogleSansFlex),
    bodyExtraSmall = defaultTypography.bodyExtraSmall.copy(fontFamily = GoogleSansFlex),
    numeralExtraLarge = defaultTypography.numeralExtraLarge.copy(fontFamily = GoogleSansFlex),
    numeralLarge = defaultTypography.numeralLarge.copy(fontFamily = GoogleSansFlex),
    numeralMedium = defaultTypography.numeralMedium.copy(fontFamily = GoogleSansFlex),
    numeralSmall = defaultTypography.numeralSmall.copy(fontFamily = GoogleSansFlex),
    numeralExtraSmall = defaultTypography.numeralExtraSmall.copy(fontFamily = GoogleSansFlex),
    arcLarge = defaultTypography.arcLarge.copy(fontFamily = GoogleSansFlex),
    arcMedium = defaultTypography.arcMedium.copy(fontFamily = GoogleSansFlex),
    arcSmall = defaultTypography.arcSmall.copy(fontFamily = GoogleSansFlex),
)

/**
 * Own calm colors instead of the dynamic system colors (which come out pink/green on the watch).
 * Graphite base tone, one accent; gaps and hints get their own muted backgrounds.
 */
data class AnkiColors(
    val name: String,
    val background: Color = Color(0xFF000000),
    val surface: Color = Color(0xFF1E1F22),
    // Subdecks a touch darker than their parent deck
    val subSurface: Color = Color(0xFF151618),
    val text: Color = Color(0xFFE6E6E6),
    val textDim: Color = Color(0xFF9A9DA1),
    val accent: Color,
    val secondary: Color = accent,
    // Gap on the front ("[...]" or "[hint]") and hint fields
    val hintBg: Color,
    val hintFg: Color,
    // revealed gap on the back
    val answerBg: Color,
    val answerFg: Color,
    val tertiary: Color = answerFg,
    // Counters like in Anki: new / learning / due
    val newCount: Color = Color(0xFF7FA7D9),
    val learnCount: Color = Color(0xFFD98080),
    val reviewCount: Color = Color(0xFF8DBF8B),
    // Rating: Again / Hard / Good / Easy
    val again: Color = Color(0xFFE07A7A),
    val hard: Color = Color(0xFFE0A45E),
    val good: Color = Color(0xFF7DBE82),
    val easy: Color = Color(0xFF6FA6E0),
)

val themeVariants = listOf(
    AnkiColors(
        name = "Graphit/Blau",
        accent = Color(0xFF8AB4F8),
        hintBg = Color(0xFF3A3220), hintFg = Color(0xFFF2CD86),
        answerBg = Color(0xFF1F3350), answerFg = Color(0xFFB9D3FF),
    ),
    AnkiColors(
        name = "Graphit/Bernstein",
        accent = Color(0xFFF2B36B),
        hintBg = Color(0xFF2E3138), hintFg = Color(0xFFC9D1DC),
        answerBg = Color(0xFF3D2E1A), answerFg = Color(0xFFFFD39C),
    ),
    AnkiColors(
        name = "Graphit/Petrol",
        accent = Color(0xFF7CC4C0),
        hintBg = Color(0xFF3A3220), hintFg = Color(0xFFF2CD86),
        answerBg = Color(0xFF173836), answerFg = Color(0xFFA6E3DE),
    ),
)

/** Anki theme using the uploaded primary, secondary, and tertiary colors. */
val ankiTheme = AnkiColors(
    name = "Anki",
    accent = Color(0xFF78B8E0),
    secondary = Color(0xFF85929D),
    tertiary = Color(0xFF948DA9),
    hintBg = Color(0xFF3A3220), hintFg = Color(0xFFF2CD86),
    answerBg = Color(0xFF1F3350), answerFg = Color(0xFFB9D3FF),
)

val LocalAnkiColors = staticCompositionLocalOf { themeVariants[0] }

/** Share of the hue in a tonal container (rating buttons, error container) on the black background. */
internal const val TONAL_ALPHA = 0.22f

/** Same, for a disabled tonal container (rating buttons while a rating is being saved). */
internal const val TONAL_DISABLED_ALPHA = 0.08f

/**
 * Opaque tonal container of [hue] on [background], as Material 3's "container" roles: the hue mixed into the
 * background, so card text behind a rating button does not show through.
 */
internal fun tonalContainer(hue: Color, background: Color, alpha: Float = TONAL_ALPHA): Color =
    hue.copy(alpha = alpha).compositeOver(background)

/**
 * Wear Material 3 colour roles from our own colours, so Material components (buttons, switches, cards, scroll
 * indicator) and our own drawing use the same palette. The background stays pure black (OLED).
 * primary = the theme's accent; error = Anki's "Again" red. Wear Material 3 has no role for Hard, Good and Easy
 * (secondary and tertiary would be further accents of the theme), they keep Anki's colours, see [AnkiColors].
 */
internal fun ankiColorScheme(c: AnkiColors): ColorScheme = ColorScheme(
    primary = c.accent,
    primaryDim = c.accent.copy(alpha = 0.8f).compositeOver(c.background),
    primaryContainer = tonalContainer(c.accent, c.background),
    onPrimary = Color.Black,
    onPrimaryContainer = c.accent,
    secondary = c.secondary,
    secondaryDim = c.secondary.copy(alpha = 0.8f).compositeOver(c.background),
    secondaryContainer = c.surface,
    onSecondary = Color.Black,
    onSecondaryContainer = c.text,
    tertiary = c.tertiary,
    tertiaryDim = c.tertiary.copy(alpha = 0.8f).compositeOver(c.background),
    tertiaryContainer = c.answerBg,
    onTertiary = Color.Black,
    onTertiaryContainer = c.answerFg,
    surfaceContainerLow = c.subSurface,
    surfaceContainer = c.surface,
    surfaceContainerHigh = Color(0xFF2A2B2F),
    onSurface = c.text,
    onSurfaceVariant = c.textDim,
    outline = c.textDim,
    outlineVariant = Color(0xFF3A3B3F),
    background = c.background,
    onBackground = c.text,
    error = c.again,
    errorDim = c.again.copy(alpha = 0.8f).compositeOver(c.background),
    errorContainer = tonalContainer(c.again, c.background),
    onError = Color.Black,
    onErrorContainer = c.again,
)

private fun ankiColorsFromScheme(base: AnkiColors, scheme: ColorScheme): AnkiColors = base.copy(
    background = scheme.background,
    surface = scheme.surfaceContainer,
    subSurface = scheme.surfaceContainerLow,
    text = scheme.onSurface,
    textDim = scheme.onSurfaceVariant,
    accent = scheme.primary,
    secondary = scheme.secondary,
    tertiary = scheme.tertiary,
    answerBg = scheme.tertiaryContainer,
    answerFg = scheme.onTertiaryContainer,
)

@Composable
fun AnkiTheme(colors: AnkiColors, dynamic: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dynamicScheme = if (dynamic) dynamicColorScheme(context) else null
    val scheme = dynamicScheme ?: ankiColorScheme(colors)
    val resolvedColors = if (dynamicScheme != null) ankiColorsFromScheme(colors, dynamicScheme) else colors
    MaterialTheme(
        colorScheme = scheme,
        // Wear Material 3's own type scale and shapes: the deck list and the rating buttons take their label
        // styles (labelMedium 15/18 sp, labelSmall) and corner radii from here.
        // Font weight: every button label is medium (Material's label styles: rating, edge, undo, conflict, "Back"
        // and settings buttons) and so are the titles of the finished and error screens; all other text is normal,
        // also where it borrows a label style (deck rows and their counts).
        typography = AnkiTypography,
        shapes = Shapes(),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalAnkiColors provides resolvedColors) {
            content()
        }
    }
}
