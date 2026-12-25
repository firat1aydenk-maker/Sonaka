package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

val LocalSonoraThemeConfig = staticCompositionLocalOf { SonoraThemePresets.ALL.first() }

fun SonoraThemeConfig.toColorScheme(): ColorScheme {
    val bg = backgroundColor
    val surfaceBase = surfaceColor
    val elevated = surfaceElevatedColor
    val primary = primaryColor
    val secondary = secondaryColor
    val tertiary = tertiaryColor
    val onBg = textPrimaryColor
    val onSurfaceVar = textSecondaryColor
    val outlineCol = outlineColor

    val primaryCont = lerp(surfaceBase, primary, if (isDark) 0.24f else 0.16f)
    val secondaryCont = lerp(surfaceBase, secondary, if (isDark) 0.24f else 0.16f)
    val tertiaryCont = lerp(surfaceBase, tertiary, if (isDark) 0.24f else 0.16f)
    val highest = lerp(elevated, onBg, 0.08f)

    // When a background photo is active, cards become softly translucent so the image shines through
    val effectiveCardAlpha = if (hasPhoto) cardAlpha.coerceIn(0.45f, 0.96f) else 1.0f
    val container = surfaceBase.copy(alpha = effectiveCardAlpha)
    val containerLow = surfaceBase.copy(alpha = (effectiveCardAlpha * 0.92f).coerceIn(0.40f, 1.0f))
    val containerHigh = elevated.copy(alpha = (effectiveCardAlpha + 0.05f).coerceIn(0.55f, 1.0f))
    val onPrimaryColor = if (isDark) Color(0xFF0A0B0F) else Color(0xFFFFFFFF)

    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryCont,
            onPrimaryContainer = lerp(primary, Color.White, 0.35f),
            secondary = secondary,
            onSecondary = onPrimaryColor,
            secondaryContainer = secondaryCont,
            onSecondaryContainer = secondary,
            tertiary = tertiary,
            onTertiary = onPrimaryColor,
            tertiaryContainer = tertiaryCont,
            onTertiaryContainer = tertiary,
            background = if (hasPhoto) Color.Transparent else bg,
            onBackground = onBg,
            surface = if (hasPhoto) bg.copy(alpha = 0.72f) else surfaceBase,
            onSurface = onBg,
            surfaceVariant = container,
            onSurfaceVariant = onSurfaceVar,
            surfaceContainerLowest = bg,
            surfaceContainerLow = containerLow,
            surfaceContainer = container,
            surfaceContainerHigh = containerHigh,
            surfaceContainerHighest = highest,
            outline = outlineCol,
            outlineVariant = elevated,
            error = DangerRed,
            onError = Color(0xFF0A0B0F)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryCont,
            onPrimaryContainer = lerp(primary, Color.Black, 0.35f),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondaryCont,
            onSecondaryContainer = lerp(secondary, Color.Black, 0.35f),
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = tertiaryCont,
            onTertiaryContainer = lerp(tertiary, Color.Black, 0.35f),
            background = if (hasPhoto) Color.Transparent else bg,
            onBackground = onBg,
            surface = if (hasPhoto) bg.copy(alpha = 0.80f) else surfaceBase,
            onSurface = onBg,
            surfaceVariant = container,
            onSurfaceVariant = onSurfaceVar,
            surfaceContainerLowest = bg,
            surfaceContainerLow = containerLow,
            surfaceContainer = container,
            surfaceContainerHigh = containerHigh,
            surfaceContainerHighest = highest,
            outline = outlineCol,
            outlineVariant = elevated,
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }
}

fun SonoraThemeConfig.toShapes(): Shapes {
    val r = cornerRadiusDp.coerceIn(6f, 28f)
    return Shapes(
        small = RoundedCornerShape((r * 0.55f).dp),
        medium = RoundedCornerShape((r * 0.88f).dp),
        large = RoundedCornerShape((r * 1.15f).dp),
        extraLarge = RoundedCornerShape((r * 1.45f).dp)
    )
}

@Composable
fun SonoraTheme(
    themeConfig: SonoraThemeConfig = SonoraThemePresets.ALL.first(),
    content: @Composable () -> Unit
) {
    val colorScheme = remember(themeConfig) { themeConfig.toColorScheme() }
    val shapes = remember(themeConfig.cornerRadiusDp) { themeConfig.toShapes() }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, themeConfig.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * themeConfig.fontScale).coerceIn(0.85f, 1.35f)
        )
    }

    CompositionLocalProvider(
        LocalSonoraThemeConfig provides themeConfig,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonoraTypography,
            shapes = shapes
        ) {
            ThemeBackdropLayer(themeConfig = themeConfig, content = content)
        }
    }
}

@Composable
fun ThemeBackdropLayer(
    themeConfig: SonoraThemeConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeConfig.backgroundColor)
    ) {
        val photoFile = remember(themeConfig.photoPath) {
            themeConfig.photoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        }
        if (photoFile != null) {
            val imgModifier = if (themeConfig.photoBlurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.fillMaxSize().blur(themeConfig.photoBlurDp.dp)
            } else {
                Modifier.fillMaxSize()
            }
            AsyncImage(
                model = remember(photoFile) {
                    ImageRequest.Builder(context)
                        .data(photoFile)
                        .crossfade(true)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = imgModifier
            )
            // Scrim overlay for readability
            val extraDim = if (themeConfig.photoBlurDp > 0.5f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.12f else 0f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        themeConfig.backgroundColor.copy(
                            alpha = (themeConfig.photoDimAlpha + extraDim).coerceIn(0.18f, 0.94f)
                        )
                    )
            )
        }

        if (themeConfig.accentGlow) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to themeConfig.primaryColor.copy(alpha = if (themeConfig.isDark) 0.14f else 0.08f),
                            0.35f to themeConfig.secondaryColor.copy(alpha = if (themeConfig.isDark) 0.05f else 0.03f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        content()
    }
}
