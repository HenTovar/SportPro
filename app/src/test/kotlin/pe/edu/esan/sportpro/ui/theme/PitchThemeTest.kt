package pe.edu.esan.sportpro.ui.theme

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.*
import org.junit.Test

class PitchThemeTest {
    @Test fun exportedPaletteIsCompleteAndExact() {
        val stream = requireNotNull(javaClass.getResourceAsStream("/pitch-nocturne-colors.txt"))
        val expected = stream.bufferedReader().useLines { lines -> lines.associate {
            val (name, value) = it.split("=")
            name to (0xff000000L or value.removePrefix("#").toLong(16)).toInt()
        } }
        assertEquals(47, expected.size)
        assertEquals(expected, PitchPalette.tokens.mapValues { it.value.toArgb() })
    }
    @Test fun materialRolesUseExportedTokens() {
        assertEquals(PitchPalette.tokens["surface"], DarkColorScheme.surface)
        assertEquals(PitchPalette.tokens["surface-dim"], DarkColorScheme.surfaceDim)
        assertEquals(PitchPalette.tokens["surface-bright"], DarkColorScheme.surfaceBright)
        assertEquals(PitchPalette.tokens["surface-container-lowest"], DarkColorScheme.surfaceContainerLowest)
        assertEquals(PitchPalette.tokens["surface-container-low"], DarkColorScheme.surfaceContainerLow)
        assertEquals(PitchPalette.tokens["surface-container"], DarkColorScheme.surfaceContainer)
        assertEquals(PitchPalette.tokens["surface-container-high"], DarkColorScheme.surfaceContainerHigh)
        assertEquals(PitchPalette.tokens["surface-container-highest"], DarkColorScheme.surfaceContainerHighest)
        assertEquals(PitchPalette.tokens["on-surface"], DarkColorScheme.onSurface)
        assertEquals(PitchPalette.tokens["on-surface-variant"], DarkColorScheme.onSurfaceVariant)
        assertEquals(PitchPalette.tokens["inverse-surface"], DarkColorScheme.inverseSurface)
        assertEquals(PitchPalette.tokens["inverse-on-surface"], DarkColorScheme.inverseOnSurface)
        assertEquals(PitchPalette.tokens["outline"], DarkColorScheme.outline)
        assertEquals(PitchPalette.tokens["outline-variant"], DarkColorScheme.outlineVariant)
        assertEquals(PitchPalette.tokens["surface-tint"], DarkColorScheme.surfaceTint)
        assertEquals(PitchPalette.tokens["primary"], DarkColorScheme.primary)
        assertEquals(PitchPalette.tokens["on-primary"], DarkColorScheme.onPrimary)
        assertEquals(PitchPalette.tokens["primary-container"], DarkColorScheme.primaryContainer)
        assertEquals(PitchPalette.tokens["on-primary-container"], DarkColorScheme.onPrimaryContainer)
        assertEquals(PitchPalette.tokens["inverse-primary"], DarkColorScheme.inversePrimary)
        assertEquals(PitchPalette.tokens["secondary"], DarkColorScheme.secondary)
        assertEquals(PitchPalette.tokens["on-secondary"], DarkColorScheme.onSecondary)
        assertEquals(PitchPalette.tokens["secondary-container"], DarkColorScheme.secondaryContainer)
        assertEquals(PitchPalette.tokens["on-secondary-container"], DarkColorScheme.onSecondaryContainer)
        assertEquals(PitchPalette.tokens["tertiary"], DarkColorScheme.tertiary)
        assertEquals(PitchPalette.tokens["on-tertiary"], DarkColorScheme.onTertiary)
        assertEquals(PitchPalette.tokens["tertiary-container"], DarkColorScheme.tertiaryContainer)
        assertEquals(PitchPalette.tokens["on-tertiary-container"], DarkColorScheme.onTertiaryContainer)
        assertEquals(PitchPalette.tokens["error"], DarkColorScheme.error)
        assertEquals(PitchPalette.tokens["on-error"], DarkColorScheme.onError)
        assertEquals(PitchPalette.tokens["error-container"], DarkColorScheme.errorContainer)
        assertEquals(PitchPalette.tokens["on-error-container"], DarkColorScheme.onErrorContainer)
        assertEquals(PitchPalette.tokens["background"], DarkColorScheme.background)
        assertEquals(PitchPalette.tokens["on-background"], DarkColorScheme.onBackground)
        assertEquals(PitchPalette.tokens["surface-variant"], DarkColorScheme.surfaceVariant)
    }
    @Test fun explicitLightOverridesEveryDeviceMode() {
        assertFalse(PitchAppearancePolicy.useDark("light",true))
        assertFalse(PitchAppearancePolicy.useDark("light",false))
    }
    @Test fun explicitDarkOverridesEveryDeviceMode() {
        assertTrue(PitchAppearancePolicy.useDark("dark",true))
        assertTrue(PitchAppearancePolicy.useDark("dark",false))
    }
    @Test fun systemChoiceAlwaysUsesNocturneForBothDeviceModes() {
        assertTrue(PitchAppearancePolicy.useDark("system", true))
        assertTrue(PitchAppearancePolicy.useDark("system", false))
    }
    @Test fun missingOrUnknownChoiceUsesNocturne() {
        assertTrue(PitchAppearancePolicy.useDark(null, true))
        assertTrue(PitchAppearancePolicy.useDark(null,false))
        assertTrue(PitchAppearancePolicy.useDark("unexpected",true))
        assertTrue(PitchAppearancePolicy.useDark("unexpected",false))
    }
    @Test fun defaultFontPreservesDeviceAccessibilityScale() {
        assertEquals(1.8f, PitchAppearancePolicy.fontScale(1f,1.8f),0f)
    }
    @Test fun largeFontCannotShrinkDeviceAccessibilityScale() {
        assertEquals(1.8f, PitchAppearancePolicy.fontScale(1.3f,1.8f),0f)
        assertEquals(1.5f, PitchAppearancePolicy.fontScale(1.5f,1f),0f)
        assertEquals(1.3f, PitchAppearancePolicy.fontScale(1.3f,1f),0f)
    }
    @Test fun invalidFontValuesFallbackToSystem() {
        for (value in listOf(-1f,0f,4f,Float.NaN,Float.POSITIVE_INFINITY))
            assertEquals(1.2f,PitchAppearancePolicy.fontScale(value,1.2f),0f)
    }
    @Test fun lightSchemeRemainsAvailableWithOriginalContrastRoles() {
        assertEquals(0xFFF2F6FC.toInt(),LightColorScheme.background.toArgb())
        assertEquals(0xFF14263D.toInt(),LightColorScheme.onBackground.toArgb())
        assertEquals(0xFF00623E.toInt(),LightColorScheme.primary.toArgb())
        assertEquals(0xFFFFFFFF.toInt(),LightColorScheme.onPrimary.toArgb())
    }
    @Test fun scoreboardUsesBundledCondensedTypefaceAndTabularDigits() {
        assertEquals(PitchHeadlines,PitchScore.fontFamily)
        assertEquals("tnum",PitchScore.fontFeatureSettings)
        assertEquals(40.sp,PitchScore.fontSize)
        assertEquals(FontWeight.Bold,PitchScore.fontWeight)
    }
    @Test fun bodyAndLabelsUseBundledGroteskRatherThanDisplayFace() {
        assertEquals(PitchBody,Typography.bodyMedium.fontFamily)
        assertEquals(PitchBody,Typography.labelLarge.fontFamily)
        assertEquals(16.sp,Typography.bodyMedium.fontSize)
        assertEquals(24.sp,Typography.bodyMedium.lineHeight)
    }
    @Test fun heroKeepsLegacyWhiteContentReadableEvenWithManualLight() {
        fun luminance(c:Color):Double {
            fun linear(v:Float):Double = if(v<=0.04045f)v.toDouble()/12.92 else ((v.toDouble()+0.055)/1.055).pow(2.4)
            return 0.2126*linear(c.red)+0.7152*linear(c.green)+0.0722*linear(c.blue)
        }
        for(text in listOf(Color.White,HeroText,HeroMuted,HeroAccent)) {
            val a=luminance(text);val b=luminance(HeroStart)
            val contrast=(maxOf(a,b)+0.05)/(minOf(a,b)+0.05)
            assertTrue("Hero foreground contrast must be >=4.5:1",contrast>=4.5)
        }
    }
}
