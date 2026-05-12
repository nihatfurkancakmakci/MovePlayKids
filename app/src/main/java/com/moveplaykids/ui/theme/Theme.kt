package com.moveplaykids.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MovePlayColorScheme = lightColorScheme(
    primary = Coral,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = SoftPink,
    secondary = Turquoise,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = MintGreen,
    tertiary = SunYellow,
    background = LightGray,
    surface = androidx.compose.ui.graphics.Color.White,
    surfaceVariant = IceBlue,
    error = SoftPink,
)

private val MovePlayShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

@Composable
fun MovePlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MovePlayColorScheme,
        typography = MovePlayTypography,
        shapes = MovePlayShapes,
        content = content,
    )
}
