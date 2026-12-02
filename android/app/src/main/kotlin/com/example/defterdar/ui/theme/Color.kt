package com.example.defterdar.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Defterdar — Modern Fintech Aydınlık tasarım sistemi renk token'ları.
 * Sakin taş/beyaz yüzeyler, derin lacivert tipografi ve yalnızca anlamsal vurgu renkleri.
 */
object DefterdarColors {
    // Yüzeyler & Arka Plan
    val CanvasBg = Color(0xFFF6F8FB)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF1F5F9)
    val SurfaceElevated = Color(0xFFFFFFFF)
    val BorderHairline = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)

    // Metin & Marka (Lacivert)
    val InkPrimary = Color(0xFF0F172A)
    val InkSecondary = Color(0xFF475569)
    val InkMuted = Color(0xFF94A3B8)

    val BrandNavy = Color(0xFF1E3A8A)
    val BrandNavyDark = Color(0xFF0F172A)
    val BrandNavySoft = Color(0xFFEFF6FF)
    val BrandNavyBorder = Color(0xFFBFDBFE)

    // Anlamsal Vurgular: Zümrüt (Gelir / Ortak Ev / Ödendi)
    val Emerald = Color(0xFF059669)
    val EmeraldDark = Color(0xFF047857)
    val EmeraldSoft = Color(0xFFECFDF5)
    val EmeraldBorder = Color(0xFFA7F3D0)

    // Anlamsal Vurgular: Altın / Kehribar (Altın Borcu / Kredi Kartı / Bekleyen)
    val Gold = Color(0xFFD97706)
    val GoldDark = Color(0xFFB45309)
    val GoldSoft = Color(0xFFFFFBEB)
    val GoldBorder = Color(0xFFFDE68A)

    // Anlamsal Vurgular: Mercan (Gider / Borç / Hata)
    val Coral = Color(0xFFDC2626)
    val CoralDark = Color(0xFFB91C1C)
    val CoralSoft = Color(0xFFFEF2F2)
    val CoralBorder = Color(0xFFFECACA)

    // Anlamsal Vurgular: İndigo (Şahsi Harcama)
    val Indigo = Color(0xFF4F46E5)
    val IndigoDark = Color(0xFF3730A3)
    val IndigoSoft = Color(0xFFEEF2FF)
    val IndigoBorder = Color(0xFFC7D2FE)
}

// Material 3 uyumluluk token'ları
val primaryLight = DefterdarColors.BrandNavy
val primaryContainerLight = DefterdarColors.BrandNavySoft
val secondaryLight = DefterdarColors.Emerald
val tertiaryLight = DefterdarColors.Gold

val primaryDark = Color(0xFF93C5FD)
val primaryContainerDark = Color(0xFF1E3A8A)
val secondaryDark = Color(0xFF6EE7B7)
val tertiaryDark = Color(0xFFFCD34D)
