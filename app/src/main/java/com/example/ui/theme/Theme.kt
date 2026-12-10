package com.example.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.R

val LocalStartupLogoBitmap = staticCompositionLocalOf<ImageBitmap?> { null }

private val DarkColorScheme = darkColorScheme(
    primary = WorkshopRedBright,
    onPrimary = WorkshopPitchBlack,
    primaryContainer = WorkshopRedContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = WorkshopYellow,
    onSecondary = WorkshopPitchBlack,
    secondaryContainer = WorkshopYellowContainerDark,
    onSecondaryContainer = Color(0xFFFFE082),
    tertiary = WorkshopYellow,
    onTertiary = WorkshopPitchBlack,
    tertiaryContainer = WorkshopDarkSurfaceElevated,
    onTertiaryContainer = DarkOnSurface,
    background = WorkshopPitchBlack,
    onBackground = DarkOnSurface,
    surface = WorkshopDarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = WorkshopDarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = WorkshopRedBright,
    onError = WorkshopPitchBlack
)

private val LightColorScheme = lightColorScheme(
    primary = WorkshopRed,
    onPrimary = Color.White,
    primaryContainer = WorkshopRedTint,
    onPrimaryContainer = WorkshopRedDark,
    secondary = WorkshopBlack,
    onSecondary = Color.White,
    secondaryContainer = WorkshopYellow,
    onSecondaryContainer = WorkshopBlack,
    tertiary = WorkshopAmber,
    onTertiary = WorkshopBlack,
    tertiaryContainer = WorkshopYellowTint,
    onTertiaryContainer = Color(0xFF4E3700),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = WorkshopRedDark,
    onError = Color.White
)

private val WorkshopShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun RepairOrdersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val startupLogoBitmap = remember(context) {
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_startup_logo, opts)
                ?.asImageBitmap()
                ?.apply { prepareToDraw() }
        }.getOrNull()
    }

    CompositionLocalProvider(
        LocalStartupLogoBitmap provides startupLogoBitmap
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = WorkshopShapes,
            content = content
        )
    }
}
