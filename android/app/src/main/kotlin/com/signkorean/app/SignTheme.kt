package com.signkorean.app

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal val SignPaper = Color(0xfffcf9ff)
internal val SignWhite = Color(0xffffffff)
internal val SignBlack = Color(0xff292536)
internal val SignMuted = Color(0xff746d82)
internal val SignTextSubtle = Color(0xff918a9a)
internal val SignTextOnDarkSubtle = Color(0xffe7dcff)
internal val SignLine = Color(0xffece2f1)
internal val SignLineStrong = Color(0xffead1e8)
internal val SignPrimary = Color(0xff5837ec)
internal val SignPrimaryActive = Color(0xff4528d5)
internal val SignMagenta = Color(0xfff000bd)
internal val SignAloe = Color(0xffeee9ff)
internal val SignPistachio = Color(0xfff7e6ff)
internal val SignRecords = Color(0xff5837ec)
internal val SignQuiz = Color(0xfffce8f7)
internal val SignSpeed = Color(0xff3820a8)
internal val SignSuccess = Color(0xffeee9ff)
internal val SignSuccessInk = Color(0xff5837ec)
internal val SignError = Color(0xfffff0f1)
internal val SignErrorInk = Color(0xffcf4155)
internal val SignActionText = SignPrimary
internal val SignOutlineSoft = Color(0xffcdbff5)
internal val SignOk = Color(0xffe3f5ea)
internal val SignOkInk = Color(0xff1f7a4d)

@Composable
internal fun SignTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = SignActionText),
        content = content,
    )
}

/** Violet and magenta palette shared with the current HTML presentation. */
internal fun signColorScheme() =
    lightColorScheme(
        primary = SignPrimary,
        onPrimary = SignWhite,
        primaryContainer = SignAloe,
        onPrimaryContainer = SignBlack,
        secondary = SignPrimary,
        onSecondary = SignWhite,
        secondaryContainer = SignAloe,
        onSecondaryContainer = SignBlack,
        tertiary = SignMagenta,
        onTertiary = SignWhite,
        tertiaryContainer = SignQuiz,
        onTertiaryContainer = SignBlack,
        background = SignPaper,
        onBackground = SignBlack,
        surface = SignWhite,
        onSurface = SignBlack,
        surfaceVariant = SignAloe,
        onSurfaceVariant = SignMuted,
        surfaceTint = Color.Transparent,
        outline = SignLineStrong,
        outlineVariant = SignLine,
        error = SignErrorInk,
        onError = SignWhite,
        errorContainer = SignError,
        onErrorContainer = SignErrorInk,
        inverseSurface = SignBlack,
        inverseOnSurface = SignWhite,
        inversePrimary = SignAloe,
        surfaceDim = SignLine,
        surfaceBright = SignWhite,
        surfaceContainerLowest = SignWhite,
        surfaceContainerLow = SignWhite,
        surfaceContainer = SignWhite,
        surfaceContainerHigh = SignAloe,
        surfaceContainerHighest = SignLine,
    )
