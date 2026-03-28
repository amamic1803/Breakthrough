package io.github.amamic1803.breakthrough.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.roboto_italic_variable
import breakthrough.composeapp.generated.resources.roboto_variable
import org.jetbrains.compose.resources.Font


private val AppTypography = Typography(
    titleMedium = TextStyle(
        fontWeight = FontWeight(500),
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)


@Composable
private fun robotoFontFamily(): FontFamily {
    return FontFamily(
        Font(
            resource = Res.font.roboto_variable,
            weight = FontWeight.Normal,
            style = FontStyle.Normal
        ),
        Font(
            resource = Res.font.roboto_italic_variable,
            weight = FontWeight.Normal,
            style = FontStyle.Italic
        )
    )
}


@Composable
fun appTypography(): Typography {
    val roboto = robotoFontFamily()

    return with(AppTypography) {
        copy(
            displayLarge = displayLarge.copy(fontFamily = roboto),
            displayMedium = displayMedium.copy(fontFamily = roboto),
            displaySmall = displaySmall.copy(fontFamily = roboto),
            headlineLarge = headlineLarge.copy(fontFamily = roboto),
            headlineMedium = headlineMedium.copy(fontFamily = roboto),
            headlineSmall = headlineSmall.copy(fontFamily = roboto),
            titleLarge = titleLarge.copy(fontFamily = roboto),
            titleMedium = titleMedium.copy(fontFamily = roboto),
            titleSmall = titleSmall.copy(fontFamily = roboto),
            bodyLarge = bodyLarge.copy(fontFamily = roboto),
            bodyMedium = bodyMedium.copy(fontFamily = roboto),
            bodySmall = bodySmall.copy(fontFamily = roboto),
            labelLarge = labelLarge.copy(fontFamily = roboto),
            labelMedium = labelMedium.copy(fontFamily = roboto),
            labelSmall = labelSmall.copy(fontFamily = roboto),
        )
    }
}
