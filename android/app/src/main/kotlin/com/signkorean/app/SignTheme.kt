package com.signkorean.app

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Explicit tokens prevent Material defaults from introducing purple selected controls. */
internal fun signColorScheme() =
    lightColorScheme(
        primary = Color(0xff151515),
        onPrimary = Color.White,
        primaryContainer = Color(0xffe9e9e9),
        onPrimaryContainer = Color.Black,
        secondary = Color(0xff252525),
        onSecondary = Color.White,
        secondaryContainer = Color(0xffe9e9e9),
        onSecondaryContainer = Color.Black,
        tertiary = Color(0xff454545),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xffededed),
        onTertiaryContainer = Color.Black,
        background = Color.White,
        onBackground = Color(0xff151515),
        surface = Color.White,
        onSurface = Color(0xff151515),
        surfaceVariant = Color(0xfff1f1f1),
        onSurfaceVariant = Color(0xff555555),
        surfaceTint = Color(0xff151515),
        outline = Color(0xffb8b8b8),
        outlineVariant = Color(0xffdddddd),
        error = Color(0xff151515),
        onError = Color.White,
        errorContainer = Color(0xffe9e9e9),
        onErrorContainer = Color.Black,
        inverseSurface = Color(0xff202020),
        inverseOnSurface = Color.White,
        inversePrimary = Color(0xffeeeeee),
        surfaceDim = Color(0xffdddddd),
        surfaceBright = Color.White,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xfffafafa),
        surfaceContainer = Color(0xfff4f4f4),
        surfaceContainerHigh = Color(0xffeeeeee),
        surfaceContainerHighest = Color(0xffe9e9e9),
    )
