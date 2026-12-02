package com.example.defterdar.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Defterdar — Sakin Finans Arayüzü (Calm Slate & Warm Stone) renk token'ları.
 * Gözü yormayan kırık beyaz yüzeyler, derin arduvaz otoritesi, dengeli zümrüt (gelir)
 * ve yumuşatılmış kiremit/mercan (gider) anlamsal vurgu renkleri.
 */
object DefterdarColors {
    // Yüzeyler & Arka Plan (Sıcak Kırık Beyaz & Saf Kart)
    val CanvasBg = Color(0xFFF7F7F5)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFEFF1F4)
    val SurfaceElevated = Color(0xFFFFFFFF)
    val BorderHairline = Color(0xFFE5E7EB)
    val BorderStrong = Color(0xFFCBD5E1)

    // Metin & Marka (Derin Arduvaz & Lacivert-Arduvaz)
    val InkPrimary = Color(0xFF111827)
    val InkSecondary = Color(0xFF4B5563)
    val InkMuted = Color(0xFF8B95A5)

    val BrandNavy = Color(0xFF1E3A5F)
    val BrandNavyDark = Color(0xFF142033)
    val BrandNavySoft = Color(0xFFEEF3F8)
    val BrandNavyBorder = Color(0xFFC8D7E8)

    // Anlamsal Vurgular: Dengeli Zümrüt (Gelir / Ortak Ev / Ödendi)
    val Emerald = Color(0xFF15803D)
    val EmeraldDark = Color(0xFF166534)
    val EmeraldSoft = Color(0xFFEDF8F1)
    val EmeraldBorder = Color(0xFFBBE5CB)

    // Anlamsal Vurgular: Oturaklı Kehribar / Altın (Altın Borcu / Kredi Kartı / Bekleyen)
    val Gold = Color(0xFFB45309)
    val GoldDark = Color(0xFF92400E)
    val GoldSoft = Color(0xFFFEF8EC)
    val GoldBorder = Color(0xFFF3DCAB)

    // Anlamsal Vurgular: Yumuşatılmış Kiremit / Mercan (Gider / Borç / Hata)
    val Coral = Color(0xFFC24B3B)
    val CoralDark = Color(0xFF9F3527)
    val CoralSoft = Color(0xFFFDF2F0)
    val CoralBorder = Color(0xFFF5C9C2)

    // Anlamsal Vurgular: Dengeli İndigo (Şahsi Harcama)
    val Indigo = Color(0xFF4338CA)
    val IndigoDark = Color(0xFF3730A3)
    val IndigoSoft = Color(0xFFEEF0FF)
    val IndigoBorder = Color(0xFFC7CEFA)
}

// Material 3 uyumluluk token'ları
val primaryLight = DefterdarColors.BrandNavy
val primaryContainerLight = DefterdarColors.BrandNavySoft
val secondaryLight = DefterdarColors.Emerald
val tertiaryLight = DefterdarColors.Gold

val primaryDark = Color(0xFF93C5FD)
val primaryContainerDark = Color(0xFF1E3A5F)
val secondaryDark = Color(0xFF6EE7B7)
val tertiaryDark = Color(0xFFFCD34D)
