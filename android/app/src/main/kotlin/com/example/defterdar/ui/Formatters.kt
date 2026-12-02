package com.example.defterdar.ui

import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val trLocale: Locale = Locale.forLanguageTag("tr-TR")
private val isoDateRegex = Regex("""^\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])$""")
private val yearMonthRegex = Regex("""^\d{4}-(0[1-9]|1[0-2])$""")

fun currencySymbol(currency: String): String = when (currency.uppercase(Locale.US)) {
    "USD" -> "$"
    "EUR" -> "€"
    else -> "₺"
}

fun formatMoney(amount: Double, privacyMode: Boolean, currency: String = "TRY"): String {
    val sym = currencySymbol(currency)
    if (privacyMode) return "XXXXXX $sym"
    val nf = NumberFormat.getNumberInstance(trLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "${nf.format(amount)} $sym"
}

fun isValidIsoDate(raw: String): Boolean = isoDateRegex.matches(raw.trim())

fun isValidYearMonth(raw: String): Boolean = yearMonthRegex.matches(raw.trim())

/** Sunucu URL'sini doğrular; http:// veya https:// şeması zorunludur. */
fun normalizeServerUrl(raw: String): String? {
    val clean = raw.trim().trimEnd('/')
    if (clean.isEmpty()) return null
    val lower = clean.lowercase(Locale.US)
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
    val hostPart = clean.substringAfter("://")
    if (hostPart.isBlank() || hostPart.contains(' ')) return null
    return clean
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF475569)): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun currentMonthIso(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

fun assetDisplayName(assetType: String): String = when (assetType) {
    "gram_24" -> "24A Gram"
    "gram_22" -> "22A Bilezik"
    "ceyrek" -> "Çeyrek Altın"
    "yarim" -> "Yarım Altın"
    "tam" -> "Tam Altın"
    "cumhuriyet" -> "Cumhuriyet"
    "usd" -> "USD"
    "eur" -> "EUR"
    "TRY" -> "TL"
    else -> assetType
}
