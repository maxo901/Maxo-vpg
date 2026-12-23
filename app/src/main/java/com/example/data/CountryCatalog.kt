package com.example.data

import java.util.Locale

data class CountryInfo(
    val code: String,
    val persianName: String,
    val flag: String
)

object CountryCatalog {
    private val namesFa = mapOf(
        "DE" to "آلمان",
        "NL" to "هلند",
        "GB" to "انگلستان",
        "UK" to "انگلستان",
        "FR" to "فرانسه",
        "CH" to "سوئیس",
        "SE" to "سوئد",
        "NO" to "نروژ",
        "FI" to "فنلاند",
        "DK" to "دانمارک",
        "AT" to "اتریش",
        "BE" to "بلژیک",
        "ES" to "اسپانیا",
        "IT" to "ایتالیا",
        "PT" to "پرتغال",
        "PL" to "لهستان",
        "CZ" to "جمهوری چک",
        "RO" to "رومانی",
        "HU" to "مجارستان",
        "GR" to "یونان",
        "IE" to "ایرلند",
        "LU" to "لوکزامبورگ",
        "BG" to "بلغارستان",
        "HR" to "کرواسی",
        "RS" to "صربستان",
        "SK" to "اسلواکی",
        "SI" to "اسلوونی",
        "UA" to "اوکراین",
        "EE" to "استونی",
        "LV" to "لتونی",
        "LT" to "لیتوانی",
        "TR" to "ترکیه",
        "AE" to "امارات",
        "IL" to "فلسطین اشغالی",
        "US" to "آمریکا",
        "CA" to "کانادا",
        "MX" to "مکزیک",
        "BR" to "برزیل",
        "AR" to "آرژانتین",
        "CO" to "کلمبیا",
        "CL" to "شیلی",
        "PE" to "پرو",
        "JP" to "ژاپن",
        "SG" to "سنگاپور",
        "HK" to "هنگ‌کنگ",
        "KR" to "کره جنوبی",
        "AU" to "استرالیا",
        "NZ" to "نیوزیلند",
        "IN" to "هند",
        "MY" to "مالزی",
        "TH" to "تایلند",
        "ID" to "اندونزی",
        "PH" to "فیلیپین",
        "ZA" to "آفریقای جنوبی",
        "CY" to "قبرس",
        "AL" to "آلبانی",
        "ZZ" to "سفارشی"
    )

    val selectableCountries: List<CountryInfo> = listOf(
        "DE", "NL", "GB", "FR", "CH", "SE", "FI", "AT",
        "US", "CA", "TR", "AE", "JP", "SG", "AU", "IT", "ES", "PL", "ZZ"
    ).map { infoFor(it) }

    fun infoFor(rawCode: String): CountryInfo {
        val code = rawCode.uppercase(Locale.ROOT).let {
            if (it == "UK") "GB" else it
        }.ifBlank { "ZZ" }
        val persian = namesFa[code] ?: code
        return CountryInfo(code = code, persianName = persian, flag = flagEmoji(code))
    }

    fun flagEmoji(rawCode: String): String {
        val code = rawCode.uppercase(Locale.ROOT).let { if (it == "UK") "GB" else it }
        if (code.length != 2 || code == "ZZ" || !code.all { it in 'A'..'Z' }) {
            return "🌐"
        }
        val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun guessCodeFromName(name: String): String {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            "germany" in lower || "frankfurt" in lower || "berlin" in lower || lower.startsWith("de-") -> "DE"
            "netherlands" in lower || "amsterdam" in lower || lower.startsWith("nl-") -> "NL"
            "uk" in lower || "london" in lower || "manchester" in lower || "england" in lower || lower.startsWith("gb-") -> "GB"
            "france" in lower || "paris" in lower || lower.startsWith("fr-") -> "FR"
            "switzerland" in lower || "zurich" in lower || lower.startsWith("ch-") -> "CH"
            "sweden" in lower || "stockholm" in lower || lower.startsWith("se-") -> "SE"
            "finland" in lower || "helsinki" in lower || lower.startsWith("fi-") -> "FI"
            "norway" in lower || "oslo" in lower || lower.startsWith("no-") -> "NO"
            "usa" in lower || "united states" in lower || "new york" in lower || "los angeles" in lower || lower.startsWith("us-") -> "US"
            "canada" in lower || "toronto" in lower || lower.startsWith("ca-") -> "CA"
            "turkey" in lower || "istanbul" in lower || lower.startsWith("tr-") -> "TR"
            "dubai" in lower || "uae" in lower || lower.startsWith("ae-") -> "AE"
            "japan" in lower || "tokyo" in lower || lower.startsWith("jp-") -> "JP"
            "singapore" in lower || lower.startsWith("sg-") -> "SG"
            "australia" in lower || "sydney" in lower || lower.startsWith("au-") -> "AU"
            "italy" in lower || "milan" in lower || lower.startsWith("it-") -> "IT"
            "spain" in lower || "madrid" in lower || lower.startsWith("es-") -> "ES"
            "austria" in lower || "vienna" in lower || lower.startsWith("at-") -> "AT"
            "poland" in lower || "warsaw" in lower || lower.startsWith("pl-") -> "PL"
            else -> "ZZ"
        }
    }
}
