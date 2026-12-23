package com.headunit.launcher.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.headunit.launcher.R

/**
 * Google Sans Flex with its roundness at 100 (SIL Open Font License 1.1, see assets/OFL-GoogleSansFlex.txt), one file per weight.
 * Characters it doesn't have (Cyrillic, Greek, Asian scripts...) come from the system font by themselves.
 */
internal val AppFont = FontFamily(
    Font(R.font.gsflex_rounded_regular, FontWeight.Normal),
    Font(R.font.gsflex_rounded_medium, FontWeight.Medium),
    Font(R.font.gsflex_rounded_semibold, FontWeight.SemiBold),
    Font(R.font.gsflex_rounded_bold, FontWeight.Bold),
    Font(R.font.gsflex_rounded_extrabold, FontWeight.ExtraBold),
)

/** Material's text styles, all in [AppFont]. */
internal val AppTypography: Typography = Typography().let {
    Typography(
        displayLarge = it.displayLarge.copy(fontFamily = AppFont),
        displayMedium = it.displayMedium.copy(fontFamily = AppFont),
        displaySmall = it.displaySmall.copy(fontFamily = AppFont),
        headlineLarge = it.headlineLarge.copy(fontFamily = AppFont),
        headlineMedium = it.headlineMedium.copy(fontFamily = AppFont),
        headlineSmall = it.headlineSmall.copy(fontFamily = AppFont),
        titleLarge = it.titleLarge.copy(fontFamily = AppFont),
        titleMedium = it.titleMedium.copy(fontFamily = AppFont),
        titleSmall = it.titleSmall.copy(fontFamily = AppFont),
        bodyLarge = it.bodyLarge.copy(fontFamily = AppFont),
        bodyMedium = it.bodyMedium.copy(fontFamily = AppFont),
        bodySmall = it.bodySmall.copy(fontFamily = AppFont),
        labelLarge = it.labelLarge.copy(fontFamily = AppFont),
        labelMedium = it.labelMedium.copy(fontFamily = AppFont),
        labelSmall = it.labelSmall.copy(fontFamily = AppFont),
    )
}
