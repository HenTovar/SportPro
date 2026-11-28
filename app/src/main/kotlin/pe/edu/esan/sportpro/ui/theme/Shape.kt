package pe.edu.esan.sportpro.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object PitchDimensions {
    const val MinimumTouchDp = 52
    const val PrimaryButtonDp = 54
    const val BaseRadiusDp = 4
    const val LargeRadiusDp = 8
    val MinimumTouch = MinimumTouchDp.dp
    val PrimaryButton = PrimaryButtonDp.dp
    val Gutter = 16.dp
}

val SportShapes = Shapes(
    extraSmall = RoundedCornerShape(PitchDimensions.BaseRadiusDp.dp),
    small = RoundedCornerShape(PitchDimensions.BaseRadiusDp.dp),
    medium = RoundedCornerShape(PitchDimensions.BaseRadiusDp.dp),
    large = RoundedCornerShape(PitchDimensions.LargeRadiusDp.dp),
    extraLarge = RoundedCornerShape(PitchDimensions.LargeRadiusDp.dp)
)
