package com.coctracker.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** এলিক্সির-রাতের প্যালেট: গেমের এলিক্সির বেগুনি জমিন, গোল্ড কয়েনের অ্যাকসেন্ট */
object Pal {
    val Night = Color(0xFF130E26)
    val Panel = Color(0xFF1D1639)
    val PanelHi = Color(0xFF2A2150)
    val Line = Color(0xFF3A2F68)
    val Gold = Color(0xFFF2B83C)
    val GoldDeep = Color(0xFFD9901A)
    val OnGold = Color(0xFF2B1B00)
    val Text = Color(0xFFF1EDFF)
    val TextLo = Color(0xFFA79FCB)
    val Green = Color(0xFF4BD18B)
    val Red = Color(0xFFFF7A7A)
    val Elixir = Color(0xFFE85BD0)
    val Spell = Color(0xFF55B6FF)
    val Siege = Color(0xFFFF8F4A)
    val Pet = Color(0xFF3FD3C3)
    val Violet = Color(0xFF9B8CFF)
    val Rose = Color(0xFFFF6F91)
    val Sky = Color(0xFF7FA8FF)
    val Sand = Color(0xFFE0B66E)
}

fun Section.accent(): Color = when (this) {
    Section.HEROES -> Pal.Gold
    Section.TROOPS -> Pal.Elixir
    Section.SPELLS -> Pal.Spell
    Section.SIEGE -> Pal.Siege
    Section.PETS -> Pal.Pet
    Section.EQUIPMENT -> Pal.Violet
    Section.SUPER -> Pal.Rose
    Section.SQUADS -> Pal.Sky
    Section.GUARDIANS -> Pal.Sand
    Section.BB_HEROES -> Pal.Gold
    Section.BB_TROOPS -> Pal.Elixir
}

private val scheme = darkColorScheme(
    primary = Pal.Gold,
    onPrimary = Pal.OnGold,
    secondary = Pal.Elixir,
    background = Pal.Night,
    onBackground = Pal.Text,
    surface = Pal.Panel,
    onSurface = Pal.Text,
    surfaceVariant = Pal.PanelHi,
    onSurfaceVariant = Pal.TextLo,
    outline = Pal.Line,
    error = Pal.Red,
)

/** Hind Siliguri: বাংলা ও ইংরেজি দুটোই এক ফন্টে। ★ → জাতীয় কিছু চিহ্ন এতে নেই, সেগুলো ফোনের ফন্ট থেকে আসে। */
val AppFont = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold),
    Font(R.font.hind_siliguri_bold, FontWeight.ExtraBold), // ৮০০ ওজনের আলাদা ফাইল নেই, Bold-ই ব্যবহার হয়
)

private fun Typography.withFont(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

private val type = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
).withFont(AppFont)

private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun CocTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, shapes = shapes, content = content)
}
