package pe.edu.esan.sportpro.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Original geometric vectors. They add no icon library, download, or club identity. */
object PitchIcons {
    val Ball: ImageVector by lazy {
        ImageVector.Builder("Football",24.dp,24.dp,24f,24f).apply {
            path(fill=null,stroke=SolidColor(Color.Black),strokeLineWidth=1.7f,
                strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round) {
                moveTo(12f,2f)
                curveTo(17.52f,2f,22f,6.48f,22f,12f)
                curveTo(22f,17.52f,17.52f,22f,12f,22f)
                curveTo(6.48f,22f,2f,17.52f,2f,12f)
                curveTo(2f,6.48f,6.48f,2f,12f,2f)
                close()
                moveTo(12f,7f);lineTo(17f,10.5f);lineTo(15f,16f)
                lineTo(9f,16f);lineTo(7f,10.5f);close()
                moveTo(12f,7f);lineTo(12f,2f)
                moveTo(17f,10.5f);lineTo(21.5f,9f)
                moveTo(15f,16f);lineTo(18f,20f)
                moveTo(9f,16f);lineTo(6f,20f)
                moveTo(7f,10.5f);lineTo(2.5f,9f)
            }
        }.build()
    }
    val Shield: ImageVector by lazy {
        ImageVector.Builder("TeamShield",24.dp,24.dp,24f,24f).apply {
            path(fill=null,stroke=SolidColor(Color.Black),strokeLineWidth=1.8f,
                strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round) {
                moveTo(12f,2f);lineTo(21f,6f);lineTo(21f,12f)
                curveTo(21f,17f,17f,20f,12f,22f)
                curveTo(7f,20f,3f,17f,3f,12f)
                lineTo(3f,6f);close()
            }
        }.build()
    }
}
