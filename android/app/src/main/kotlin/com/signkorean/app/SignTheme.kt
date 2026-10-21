package com.signkorean.app

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Warm, muted tokens keep photographs vivid without making the interface feel stark. */
internal fun signColorScheme() =
    lightColorScheme(
        primary = Color(0xff9c6259),
        onPrimary = Color(0xfffff9f7),
        primaryContainer = Color(0xfff0ded9),
        onPrimaryContainer = Color(0xff3e2723),
        secondary = Color(0xff68786e),
        onSecondary = Color(0xfffffbf7),
        secondaryContainer = Color(0xffdde6df),
        onSecondaryContainer = Color(0xff26332b),
        tertiary = Color(0xff607486),
        onTertiary = Color(0xfffffbf7),
        tertiaryContainer = Color(0xffdee7ee),
        onTertiaryContainer = Color(0xff253440),
        background = Color(0xfff7f3ec),
        onBackground = Color(0xff282623),
        surface = Color(0xfffffdf8),
        onSurface = Color(0xff282623),
        surfaceVariant = Color(0xffece6dc),
        onSurfaceVariant = Color(0xff554f48),
        surfaceTint = Color(0xff9c6259),
        outline = Color(0xff8c8277),
        outlineVariant = Color(0xffd7cec2),
        error = Color(0xffa65353),
        onError = Color(0xfffff8f6),
        errorContainer = Color(0xfff3ddda),
        onErrorContainer = Color(0xff402323),
        inverseSurface = Color(0xff35322e),
        inverseOnSurface = Color(0xfff7f3ec),
        inversePrimary = Color(0xfff0c0b7),
        surfaceDim = Color(0xffddd6cc),
        surfaceBright = Color(0xfffffdf8),
        surfaceContainerLowest = Color(0xffffffff),
        surfaceContainerLow = Color(0xfff5f0e8),
        surfaceContainer = Color(0xfff0eae1),
        surfaceContainerHigh = Color(0xffe9e2d8),
        surfaceContainerHighest = Color(0xffe1d8cc),
    )
