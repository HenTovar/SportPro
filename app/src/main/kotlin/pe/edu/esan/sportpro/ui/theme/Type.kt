package pe.edu.esan.sportpro.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pe.edu.esan.sportpro.R

// Static, bundled OFL faces also support Android 7; licences ship in assets/licenses.
val PitchHeadlines = FontFamily(
    Font(R.font.barlow_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold)
)
val PitchBody = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

val PitchScore = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.Bold,
    fontSize=40.sp, lineHeight=40.sp, letterSpacing=0.8.sp, fontFeatureSettings="tnum")
val PitchTactical = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.Bold,
    fontSize=14.sp, lineHeight=16.sp, letterSpacing=1.12.sp)

val Typography = Typography(
    displayLarge = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.ExtraBold,
        fontSize=64.sp, lineHeight=60.sp, letterSpacing=(-1.28).sp, fontFeatureSettings="tnum"),
    displayMedium = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.ExtraBold,
        fontSize=48.sp, lineHeight=45.6.sp, letterSpacing=(-0.48).sp, fontFeatureSettings="tnum"),
    displaySmall = PitchScore,
    headlineLarge = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.Bold,
        fontSize=32.sp, lineHeight=36.sp, letterSpacing=0.32.sp),
    headlineMedium = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.Bold,
        fontSize=28.sp, lineHeight=32.sp, letterSpacing=0.28.sp),
    headlineSmall = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.SemiBold,
        fontSize=24.sp, lineHeight=28.sp, letterSpacing=0.48.sp),
    titleLarge = TextStyle(fontFamily=PitchHeadlines, fontWeight=FontWeight.SemiBold,
        fontSize=20.sp, lineHeight=24.sp, letterSpacing=0.4.sp),
    titleMedium = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.SemiBold,
        fontSize=16.sp, lineHeight=24.sp),
    titleSmall = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.SemiBold,
        fontSize=14.sp, lineHeight=20.8.sp),
    bodyLarge = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.Medium,
        fontSize=18.sp, lineHeight=25.6.sp, fontFeatureSettings="tnum"),
    bodyMedium = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.Normal,
        fontSize=16.sp, lineHeight=24.sp, fontFeatureSettings="tnum"),
    bodySmall = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.Normal,
        fontSize=14.sp, lineHeight=20.8.sp, fontFeatureSettings="tnum"),
    labelLarge = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.SemiBold,
        fontSize=14.sp, lineHeight=18.4.sp, letterSpacing=0.28.sp),
    labelMedium = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.SemiBold,
        fontSize=14.sp, lineHeight=18.4.sp, letterSpacing=0.28.sp),
    labelSmall = TextStyle(fontFamily=PitchBody, fontWeight=FontWeight.SemiBold,
        fontSize=12.sp, lineHeight=16.sp, letterSpacing=0.48.sp)
)
