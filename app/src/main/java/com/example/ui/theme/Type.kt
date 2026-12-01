package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Engraved monumental serif for crests, titles and ceremonies. */
val CinzelFont = FontFamily(
    Font(R.font.cinzel_regular, FontWeight.Normal),
    Font(R.font.cinzel_bold, FontWeight.SemiBold),
    Font(R.font.cinzel_bold, FontWeight.Bold)
)

val PlusJakartaFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

/** Tabular figures for ledgers and scores. */
val JetBrainsMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

private fun serif(size: Int, line: Int, weight: FontWeight = FontWeight.Bold, spacing: Double = 0.6) =
    TextStyle(fontFamily = CinzelFont, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.1) =
    TextStyle(fontFamily = PlusJakartaFont, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

val AcademyTypography = Typography(
    displaySmall = serif(30, 38, spacing = 1.2),
    headlineMedium = serif(24, 30, spacing = 1.0),
    headlineSmall = serif(20, 26),
    titleLarge = serif(18, 24),
    titleMedium = sans(16, 22, FontWeight.SemiBold),
    titleSmall = sans(14, 20, FontWeight.SemiBold),
    bodyLarge = sans(16, 24),
    bodyMedium = sans(14, 20),
    bodySmall = sans(12, 16),
    labelLarge = sans(14, 20, FontWeight.SemiBold, 0.3),
    labelMedium = sans(12, 16, FontWeight.SemiBold, 0.4),
    labelSmall = sans(11, 14, FontWeight.Medium, 0.5)
)

val MonoStyle = TextStyle(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)
