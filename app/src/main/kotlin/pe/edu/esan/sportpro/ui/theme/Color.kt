package pe.edu.esan.sportpro.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Exact exported Pitch Nocturne tokens. Fixed roles are retained for Material 3 versions
 * that do not yet expose them in ColorScheme. No network or dynamic colour is required. */
object PitchPalette {
    val Surface = Color(0xFF0C1510)
    val SurfaceDim = Color(0xFF0C1510)
    val SurfaceBright = Color(0xFF313C35)
    val SurfaceContainerLowest = Color(0xFF07100B)
    val SurfaceContainerLow = Color(0xFF141E18)
    val SurfaceContainer = Color(0xFF18221C)
    val SurfaceContainerHigh = Color(0xFF222C26)
    val SurfaceContainerHighest = Color(0xFF2D3730)
    val OnSurface = Color(0xFFDAE5DB)
    val OnSurfaceVariant = Color(0xFFBACBB9)
    val InverseSurface = Color(0xFFDAE5DB)
    val InverseOnSurface = Color(0xFF28332C)
    val Outline = Color(0xFF859585)
    val OutlineVariant = Color(0xFF3B4A3D)
    val SurfaceTint = Color(0xFF00E475)
    val Primary = Color(0xFF75FF9E)
    val OnPrimary = Color(0xFF003918)
    val PrimaryContainer = Color(0xFF00E676)
    val OnPrimaryContainer = Color(0xFF00612E)
    val InversePrimary = Color(0xFF006D35)
    val Secondary = Color(0xFFFFB778)
    val OnSecondary = Color(0xFF4C2700)
    val SecondaryContainer = Color(0xFFFD9000)
    val OnSecondaryContainer = Color(0xFF613400)
    val Tertiary = Color(0xFFCEE8FF)
    val OnTertiary = Color(0xFF00344F)
    val TertiaryContainer = Color(0xFF92CFFF)
    val OnTertiaryContainer = Color(0xFF005984)
    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF93000A)
    val OnErrorContainer = Color(0xFFFFDAD6)
    val PrimaryFixed = Color(0xFF62FF96)
    val PrimaryFixedDim = Color(0xFF00E475)
    val OnPrimaryFixed = Color(0xFF00210B)
    val OnPrimaryFixedVariant = Color(0xFF005226)
    val SecondaryFixed = Color(0xFFFFDCC1)
    val SecondaryFixedDim = Color(0xFFFFB778)
    val OnSecondaryFixed = Color(0xFF2E1500)
    val OnSecondaryFixedVariant = Color(0xFF6C3A00)
    val TertiaryFixed = Color(0xFFCAE6FF)
    val TertiaryFixedDim = Color(0xFF8DCDFF)
    val OnTertiaryFixed = Color(0xFF001E30)
    val OnTertiaryFixedVariant = Color(0xFF004B70)
    val Background = Color(0xFF0C1510)
    val OnBackground = Color(0xFFDAE5DB)
    val SurfaceVariant = Color(0xFF2D3730)
    val tokens: Map<String, Color> = linkedMapOf(
        "surface" to Surface,
        "surface-dim" to SurfaceDim,
        "surface-bright" to SurfaceBright,
        "surface-container-lowest" to SurfaceContainerLowest,
        "surface-container-low" to SurfaceContainerLow,
        "surface-container" to SurfaceContainer,
        "surface-container-high" to SurfaceContainerHigh,
        "surface-container-highest" to SurfaceContainerHighest,
        "on-surface" to OnSurface,
        "on-surface-variant" to OnSurfaceVariant,
        "inverse-surface" to InverseSurface,
        "inverse-on-surface" to InverseOnSurface,
        "outline" to Outline,
        "outline-variant" to OutlineVariant,
        "surface-tint" to SurfaceTint,
        "primary" to Primary,
        "on-primary" to OnPrimary,
        "primary-container" to PrimaryContainer,
        "on-primary-container" to OnPrimaryContainer,
        "inverse-primary" to InversePrimary,
        "secondary" to Secondary,
        "on-secondary" to OnSecondary,
        "secondary-container" to SecondaryContainer,
        "on-secondary-container" to OnSecondaryContainer,
        "tertiary" to Tertiary,
        "on-tertiary" to OnTertiary,
        "tertiary-container" to TertiaryContainer,
        "on-tertiary-container" to OnTertiaryContainer,
        "error" to Error,
        "on-error" to OnError,
        "error-container" to ErrorContainer,
        "on-error-container" to OnErrorContainer,
        "primary-fixed" to PrimaryFixed,
        "primary-fixed-dim" to PrimaryFixedDim,
        "on-primary-fixed" to OnPrimaryFixed,
        "on-primary-fixed-variant" to OnPrimaryFixedVariant,
        "secondary-fixed" to SecondaryFixed,
        "secondary-fixed-dim" to SecondaryFixedDim,
        "on-secondary-fixed" to OnSecondaryFixed,
        "on-secondary-fixed-variant" to OnSecondaryFixedVariant,
        "tertiary-fixed" to TertiaryFixed,
        "tertiary-fixed-dim" to TertiaryFixedDim,
        "on-tertiary-fixed" to OnTertiaryFixed,
        "on-tertiary-fixed-variant" to OnTertiaryFixedVariant,
        "background" to Background,
        "on-background" to OnBackground,
        "surface-variant" to SurfaceVariant
    )
}

// Retained public aliases for existing feature previews.
val HeroStart = PitchPalette.SurfaceContainerLow
val HeroEnd = PitchPalette.SurfaceContainerLow
val HeroText = PitchPalette.OnSurface
val HeroMuted = PitchPalette.OnSurfaceVariant
val HeroAccent = PitchPalette.Primary

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00623E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCEF9E0),
    onPrimaryContainer = Color(0xFF093B26),
    secondary = Color(0xFF805000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE6AE),
    onSecondaryContainer = Color(0xFF3D2800),
    tertiary = Color(0xFF235B94),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6E7FF),
    onTertiaryContainer = Color(0xFF12385F),
    background = Color(0xFFF2F6FC),
    onBackground = Color(0xFF14263D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14263D),
    surfaceVariant = Color(0xFFE3EBF5),
    onSurfaceVariant = Color(0xFF3E5670),
    surfaceDim = Color(0xFFD5DFEC),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FD),
    surfaceContainer = Color(0xFFEEF3FA),
    surfaceContainerHigh = Color(0xFFE3EBF5),
    surfaceContainerHighest = Color(0xFFD5E2F1),
    outline = Color(0xFF526B86),
    outlineVariant = Color(0xFFB5C7DB),
    error = Color(0xFFA9252B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE3E1),
    onErrorContainer = Color(0xFF5A1015),
    inverseSurface = Color(0xFF20364F),
    inverseOnSurface = Color(0xFFF2F6FC),
    inversePrimary = Color(0xFF4CF49F),
    surfaceTint = Color(0xFF00623E),
    scrim = Color(0xFF000000)
)


val DarkColorScheme = darkColorScheme(
    surface = PitchPalette.Surface,
    surfaceDim = PitchPalette.SurfaceDim,
    surfaceBright = PitchPalette.SurfaceBright,
    surfaceContainerLowest = PitchPalette.SurfaceContainerLowest,
    surfaceContainerLow = PitchPalette.SurfaceContainerLow,
    surfaceContainer = PitchPalette.SurfaceContainer,
    surfaceContainerHigh = PitchPalette.SurfaceContainerHigh,
    surfaceContainerHighest = PitchPalette.SurfaceContainerHighest,
    onSurface = PitchPalette.OnSurface,
    onSurfaceVariant = PitchPalette.OnSurfaceVariant,
    inverseSurface = PitchPalette.InverseSurface,
    inverseOnSurface = PitchPalette.InverseOnSurface,
    outline = PitchPalette.Outline,
    outlineVariant = PitchPalette.OutlineVariant,
    surfaceTint = PitchPalette.SurfaceTint,
    primary = PitchPalette.Primary,
    onPrimary = PitchPalette.OnPrimary,
    primaryContainer = PitchPalette.PrimaryContainer,
    onPrimaryContainer = PitchPalette.OnPrimaryContainer,
    inversePrimary = PitchPalette.InversePrimary,
    secondary = PitchPalette.Secondary,
    onSecondary = PitchPalette.OnSecondary,
    secondaryContainer = PitchPalette.SecondaryContainer,
    onSecondaryContainer = PitchPalette.OnSecondaryContainer,
    tertiary = PitchPalette.Tertiary,
    onTertiary = PitchPalette.OnTertiary,
    tertiaryContainer = PitchPalette.TertiaryContainer,
    onTertiaryContainer = PitchPalette.OnTertiaryContainer,
    error = PitchPalette.Error,
    onError = PitchPalette.OnError,
    errorContainer = PitchPalette.ErrorContainer,
    onErrorContainer = PitchPalette.OnErrorContainer,
    background = PitchPalette.Background,
    onBackground = PitchPalette.OnBackground,
    surfaceVariant = PitchPalette.SurfaceVariant,
    scrim = Color.Black
)
