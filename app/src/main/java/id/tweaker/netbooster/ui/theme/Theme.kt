package id.tweaker.netbooster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Clean Light Palette inspired by modern SaaS analytics cards
val SoftCanvasBg = Color(0xFFF5F7FB)
val PureWhiteSurface = Color(0xFFFFFFFF)
val SoftSecondarySurface = Color(0xFFF1F5F9)
val CrispBorder = Color(0xFFE8EDF5)

val VibrantRoyalBlue = Color(0xFF0088FF)
val SoftBlueTint = Color(0xFFE0F2FE)
val TrendEmerald = Color(0xFF10B981)
val SoftEmeraldTint = Color(0xFFD1FAE5)
val AccentPurple = Color(0xFF7C3AED)
val SoftPurpleTint = Color(0xFFEDE9FE)
val DarkActionNavy = Color(0xFF0F172A)

val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF64748B)
val InkTertiary = Color(0xFF94A3B8)

val GoldMedal = Color(0xFFF59E0B)
val SilverMedal = Color(0xFF94A3B8)
val BronzeMedal = Color(0xFFD97706)
val CoralAlert = Color(0xFFEF4444)

private val TweakerLightColorScheme = lightColorScheme(
    primary = VibrantRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = SoftBlueTint,
    onPrimaryContainer = Color(0xFF003B73),
    secondary = TrendEmerald,
    onSecondary = Color.White,
    tertiary = AccentPurple,
    background = SoftCanvasBg,
    onBackground = InkPrimary,
    surface = PureWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSecondarySurface,
    onSurfaceVariant = InkSecondary,
    outline = CrispBorder,
    error = CoralAlert
)

@Composable
fun TweakerNetBoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TweakerLightColorScheme,
        content = content
    )
}
