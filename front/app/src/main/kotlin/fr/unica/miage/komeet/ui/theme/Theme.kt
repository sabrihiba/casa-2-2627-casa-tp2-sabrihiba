
package fr.unica.miage.komeet.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    secondary = Color(0xFFF9A8D4),
    tertiary = Color(0xFF72DDCF),

    background = DarkGray,
    surface = Color(0xFF231D33),
    surfaceVariant = Color(0xFF352D47),
    surfaceContainerLow = Color(0xFF20192E),
    surfaceContainer = Color(0xFF282039),
    surfaceContainerHigh = Color(0xFF302742),
    surfaceContainerHighest = Color(0xFF3B3050),

    primaryContainer = Color(0xFF4C1D95),
    secondaryContainer = Color(0xFF831843),

    onPrimary = Color(0xFF32136B),
    onSecondary = Color(0xFF500724),
    onTertiary = Color(0xFF093A34),

    onPrimaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFFFCE7F3),

    onBackground = Color(0xFFF5F3FF),
    onSurface = Color(0xFFF5F3FF),
    onSurfaceVariant = Color(0xFFD8CFE8),

    outline = Color(0xFF827591),
    error = Color(0xFFFCA5A5)
)

private val LightColorScheme = lightColorScheme(
    primary = BrandViolet,
    secondary = BrandPink,
    tertiary = Color(0xFF06796D),

    background = LightGray,
    surface = CardBackground,
    surfaceVariant = Color(0xFFF0EAF8),
    surfaceContainerLow = Color(0xFFF8F5FF),
    surfaceContainer = Color(0xFFF2EBFC),
    surfaceContainerHigh = Color(0xFFEBE3F8),
    surfaceContainerHighest = Color(0xFFE4DAF4),

    primaryContainer = Color(0xFFEDE9FE),
    secondaryContainer = Color(0xFFFCE7F3),

    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,

    onPrimaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFF831843),

    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,

    outline = Color(0xFF9485A8),
    error = PassRed
)

// Formes arrondies des composants
private val MeetMeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MeetMeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MeetMeShapes,
        content = content
    )
}
