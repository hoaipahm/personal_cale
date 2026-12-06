package com.moc.calendar.domain.world

import java.time.DayOfWeek
import java.util.Locale

/**
 * Complete ISO-3166 World Country catalog enriched with week start conventions,
 * weekend days, timezones, capital coordinates (for solar sunrise/sunset),
 * Vietnamese + English names, and flag colors for vector stamp badges.
 */
object CountryCatalog {

    private data class CountryMeta(
        val nameVi: String,
        val localName: String,
        val region: String,
        val weekStart: DayOfWeek = DayOfWeek.MONDAY,
        val weekendDays: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
        val timeZoneId: String,
        val lat: Double,
        val lon: Double,
        val colors: List<Long>
    )

    private val SUNDAY_START_COUNTRIES = setOf(
        "US", "CA", "BR", "MX", "JP", "KR", "TW", "PH", "TH", "ID", "IL",
        "SA", "AE", "QA", "KW", "BH", "OM", "EG", "JO", "IQ", "SY", "YE",
        "AR", "CO", "PE", "VE", "GT", "HN", "SV", "NI", "DO", "JM", "TT",
        "KE", "ZW", "BW", "ZA", "IN", "PK", "BD", "NP", "LA", "MM", "KH", "HK", "MO", "CN"
    )

    private val SATURDAY_START_COUNTRIES = setOf(
        "AF", "DZ", "BH", "DJ", "EG", "IQ", "IR", "JO", "KW", "LY", "OM", "PS", "QA", "SA", "SD", "SY", "YE"
    )

    private val FRI_SAT_WEEKEND_COUNTRIES = setOf(
        "SA", "EG", "JO", "KW", "QA", "BH", "OM", "IQ", "SY", "YE", "DZ", "LY", "SD", "PS", "IL"
    )

    private val THU_FRI_WEEKEND_COUNTRIES = setOf("AF")
    private val FRI_ONLY_WEEKEND_COUNTRIES = setOf("IR")

    private val CURATED: Map<String, CountryMeta> = mapOf(
        "VN" to CountryMeta("Việt Nam", "Việt Nam", "Asia", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Ho_Chi_Minh", 21.0285, 105.8542, listOf(0xFFDA251D, 0xFFFFCD00)),
        "GB" to CountryMeta("Vương quốc Anh", "United Kingdom", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/London", 51.5074, -0.1278, listOf(0xFF012169, 0xFFC8102E, 0xFFFFFFFF)),
        "FR" to CountryMeta("Pháp", "France", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Paris", 48.8566, 2.3522, listOf(0xFF0055A4, 0xFFFFFFFF, 0xFFEF4135)),
        "US" to CountryMeta("Hoa Kỳ", "United States", "Americas", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "America/New_York", 38.9072, -77.0369, listOf(0xFFB22234, 0xFFFFFFFF, 0xFF3C3B6E)),
        "ES" to CountryMeta("Tây Ban Nha", "España", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Madrid", 40.4168, -3.7038, listOf(0xFFAA151B, 0xFFF1BF00)),
        "JP" to CountryMeta("Nhật Bản", "日本", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Tokyo", 35.6762, 139.6503, listOf(0xFFFFFFFF, 0xFFBC002D)),
        "KR" to CountryMeta("Hàn Quốc", "대한민국", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Seoul", 37.5665, 126.9780, listOf(0xFFFFFFFF, 0xFFCD2E3A, 0xFF0047A0)),
        "CN" to CountryMeta("Trung Quốc", "中国", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Shanghai", 39.9042, 116.4074, listOf(0xFFDE2910, 0xFFFFDE00)),
        "DE" to CountryMeta("Đức", "Deutschland", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Berlin", 52.5200, 13.4050, listOf(0xFF1E2A2B, 0xFFDD0000, 0xFFFFCE00)),
        "IT" to CountryMeta("Ý", "Italia", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Rome", 41.9028, 12.4964, listOf(0xFF009246, 0xFFFFFFFF, 0xFFCE2B37)),
        "AU" to CountryMeta("Úc", "Australia", "Oceania", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Australia/Sydney", -35.2809, 149.1300, listOf(0xFF00008B, 0xFFFFFFFF, 0xFFFF0000)),
        "CA" to CountryMeta("Canada", "Canada", "Americas", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "America/Toronto", 45.4215, -75.6972, listOf(0xFFFF0000, 0xFFFFFFFF)),
        "SG" to CountryMeta("Singapore", "Singapore", "Asia", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Singapore", 1.3521, 103.8198, listOf(0xFFEF3340, 0xFFFFFFFF)),
        "TH" to CountryMeta("Thái Lan", "ประเทศไทย", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Bangkok", 13.7563, 100.5018, listOf(0xFFA51931, 0xFFF4F5F8, 0xFF2D2A4A)),
        "IN" to CountryMeta("Ấn Độ", "भारत", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SUNDAY), "Asia/Kolkata", 28.6139, 77.2090, listOf(0xFFFF9933, 0xFFFFFFFF, 0xFF138808)),
        "ID" to CountryMeta("Indonesia", "Indonesia", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Jakarta", -6.2088, 106.8456, listOf(0xFFFF0000, 0xFFFFFFFF)),
        "PH" to CountryMeta("Philippines", "Pilipinas", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Manila", 14.5995, 120.9842, listOf(0xFF0038A8, 0xFFCE1126, 0xFFFCD116)),
        "MY" to CountryMeta("Malaysia", "Malaysia", "Asia", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Kuala_Lumpur", 3.1390, 101.6869, listOf(0xFFCC0001, 0xFFFFFFFF, 0xFF010066)),
        "RU" to CountryMeta("Nga", "Россия", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Moscow", 55.7558, 37.6173, listOf(0xFFFFFFFF, 0xFF0039A6, 0xFFD52B1E)),
        "PL" to CountryMeta("Ba Lan", "Polska", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Warsaw", 52.2297, 21.0122, listOf(0xFFFFFFFF, 0xFFDC143C)),
        "CZ" to CountryMeta("Séc", "Česko", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Prague", 50.0755, 14.4378, listOf(0xFFFFFFFF, 0xFFD7141A, 0xFF11457E)),
        "NL" to CountryMeta("Hà Lan", "Nederland", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Amsterdam", 52.3676, 4.9041, listOf(0xFFAE1C28, 0xFFFFFFFF, 0xFF21468B)),
        "SE" to CountryMeta("Thụy Điển", "Sverige", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Stockholm", 59.3293, 18.0686, listOf(0xFF006AA7, 0xFFFECC00)),
        "NO" to CountryMeta("Na Uy", "Norge", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Oslo", 59.9139, 10.7522, listOf(0xFFBA0C2F, 0xFFFFFFFF, 0xFF00205B)),
        "FI" to CountryMeta("Phần Lan", "Suomi", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Helsinki", 60.1699, 24.9384, listOf(0xFFFFFFFF, 0xFF003580)),
        "CH" to CountryMeta("Thụy Sĩ", "Schweiz", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Zurich", 46.9480, 7.4474, listOf(0xFFFF0000, 0xFFFFFFFF)),
        "PT" to CountryMeta("Bồ Đào Nha", "Portugal", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Lisbon", 38.7223, -9.1393, listOf(0xFF006600, 0xFFFF0000)),
        "BR" to CountryMeta("Brazil", "Brasil", "Americas", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "America/Sao_Paulo", -15.7975, -47.8919, listOf(0xFF009C3B, 0xFFFFDF00, 0xFF002776)),
        "MX" to CountryMeta("Mexico", "México", "Americas", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "America/Mexico_City", 19.4326, -99.1332, listOf(0xFF006847, 0xFFFFFFFF, 0xFFCE1126)),
        "AR" to CountryMeta("Argentina", "Argentina", "Americas", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "America/Argentina/Buenos_Aires", -34.6037, -58.3816, listOf(0xFF74ACDF, 0xFFFFFFFF)),
        "SA" to CountryMeta("Ả Rập Xê Út", "السعودية", "Middle East", DayOfWeek.SUNDAY, setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), "Asia/Riyadh", 24.7136, 46.6753, listOf(0xFF006C35, 0xFFFFFFFF)),
        "AE" to CountryMeta("UAE", "الإمارات", "Middle East", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Dubai", 24.4539, 54.3773, listOf(0xFF00732F, 0xFFFFFFFF, 0xFF1E2A2B, 0xFFFF0000)),
        "IL" to CountryMeta("Israel", "ישראל", "Middle East", DayOfWeek.SUNDAY, setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), "Asia/Jerusalem", 31.7683, 35.2137, listOf(0xFFFFFFFF, 0xFF0038B8)),
        "EG" to CountryMeta("Ai Cập", "مصر", "Africa", DayOfWeek.SATURDAY, setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), "Africa/Cairo", 30.0444, 31.2357, listOf(0xFFCE1126, 0xFFFFFFFF, 0xFF1E2A2B)),
        "ZA" to CountryMeta("Nam Phi", "South Africa", "Africa", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Africa/Johannesburg", -25.7479, 28.2293, listOf(0xFF007749, 0xFFFFB81C, 0xFFE03C31, 0xFF001489)),
        "NZ" to CountryMeta("New Zealand", "Aotearoa", "Oceania", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Pacific/Auckland", -41.2865, 174.7762, listOf(0xFF012169, 0xFFFFFFFF, 0xFFC8102E)),
        "TW" to CountryMeta("Đài Loan", "台灣", "Asia", DayOfWeek.SUNDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Asia/Taipei", 25.0330, 121.5654, listOf(0xFFFE0000, 0xFF000095, 0xFFFFFFFF)),
        "UA" to CountryMeta("Ukraina", "Україна", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Kyiv", 50.4501, 30.5234, listOf(0xFF0057B7, 0xFFFFDD00)),
        "TR" to CountryMeta("Thổ Nhĩ Kỳ", "Türkiye", "Europe", DayOfWeek.MONDAY, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), "Europe/Istanbul", 39.9334, 32.8597, listOf(0xFFE30A17, 0xFFFFFFFF))
    )

    val allCountries: List<CountryInfo> by lazy {
        val viLocale = Locale.forLanguageTag("vi")
        val enLocale = Locale.ENGLISH
        Locale.getISOCountries()
            .filter { it.length == 2 }
            .map { code ->
                val upper = code.uppercase(Locale.ROOT)
                val curated = CURATED[upper]
                val locale = Locale("", upper)
                val nameEn = locale.getDisplayCountry(enLocale).ifBlank { upper }
                val nameVi = curated?.nameVi ?: locale.getDisplayCountry(viLocale).ifBlank { nameEn }
                val localName = curated?.localName ?: locale.getDisplayCountry(locale).ifBlank { nameEn }
                val weekStart = curated?.weekStart ?: when {
                    upper in SATURDAY_START_COUNTRIES -> DayOfWeek.SATURDAY
                    upper in SUNDAY_START_COUNTRIES -> DayOfWeek.SUNDAY
                    else -> DayOfWeek.MONDAY
                }
                val weekendDays = curated?.weekendDays ?: when {
                    upper in FRI_SAT_WEEKEND_COUNTRIES -> setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
                    upper in THU_FRI_WEEKEND_COUNTRIES -> setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                    upper in FRI_ONLY_WEEKEND_COUNTRIES -> setOf(DayOfWeek.FRIDAY)
                    else -> setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                }
                CountryInfo(
                    code = upper,
                    nameEn = nameEn,
                    nameVi = nameVi,
                    localName = localName,
                    region = curated?.region ?: inferRegion(upper),
                    flagEmoji = isoToFlagEmoji(upper),
                    weekStart = weekStart,
                    weekendDays = weekendDays,
                    timeZoneId = curated?.timeZoneId ?: inferTimeZone(upper),
                    capitalLat = curated?.lat ?: 21.0285,
                    capitalLon = curated?.lon ?: 105.8542,
                    primaryColorsHex = curated?.colors ?: listOf(0xFFD8452B, 0xFF3E6B6C)
                )
            }
            .sortedWith(compareBy({ priorityRank(it.code) }, { it.nameEn }))
    }

    fun findByCode(code: String?): CountryInfo {
        val normalized = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return allCountries.firstOrNull { it.code == normalized }
            ?: allCountries.first { it.code == "VN" }
    }

    fun defaultHomeCountryCode(): String {
        val deviceCountry = Locale.getDefault().country.uppercase(Locale.ROOT)
        return if (deviceCountry.length == 2 && allCountries.any { it.code == deviceCountry }) {
            deviceCountry
        } else {
            "VN"
        }
    }

    fun search(query: String): List<CountryInfo> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return allCountries
        return allCountries.filter {
            it.nameEn.lowercase(Locale.ROOT).contains(q) ||
                it.nameVi.lowercase(Locale.ROOT).contains(q) ||
                it.localName.lowercase(Locale.ROOT).contains(q) ||
                it.code.lowercase(Locale.ROOT) == q
        }
    }

    private fun priorityRank(code: String): Int = when (code) {
        "VN" -> 0
        "GB", "FR", "US", "ES", "JP", "KR", "DE", "IT", "AU", "CA", "SG", "TH" -> 1
        else -> 2
    }

    private fun isoToFlagEmoji(countryCode: String): String {
        if (countryCode.length != 2) return ""
        val first = Character.codePointAt(countryCode, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(countryCode, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    private fun inferRegion(code: String): String = when (code) {
        "AL", "AD", "AT", "BY", "BE", "BA", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR",
        "DE", "GR", "HU", "IS", "IE", "IT", "LV", "LI", "LT", "LU", "MT", "MD", "MC", "ME",
        "NL", "MK", "NO", "PL", "PT", "RO", "RU", "SM", "RS", "SK", "SI", "ES", "SE", "CH",
        "UA", "GB", "VA" -> "Europe"
        "AR", "BO", "BR", "CA", "CL", "CO", "CR", "CU", "DO", "EC", "SV", "GT", "HT", "HN",
        "JM", "MX", "NI", "PA", "PY", "PE", "PR", "TT", "US", "UY", "VE" -> "Americas"
        "AU", "FJ", "NZ", "PG", "WS", "TO", "VU" -> "Oceania"
        "DZ", "AO", "BJ", "BW", "BF", "BI", "CM", "CV", "CF", "TD", "KM", "CD", "CG", "CI",
        "DJ", "EG", "GQ", "ER", "SZ", "ET", "GA", "GM", "GH", "GN", "GW", "KE", "LS", "LR",
        "LY", "MG", "MW", "ML", "MR", "MU", "MA", "MZ", "NA", "NE", "NG", "RW", "ST", "SN",
        "SC", "SL", "SO", "ZA", "SS", "SD", "TZ", "TG", "TN", "UG", "ZM", "ZW" -> "Africa"
        else -> "Asia / Middle East"
    }

    private fun inferTimeZone(code: String): String = when (inferRegion(code)) {
        "Europe" -> "Europe/Berlin"
        "Americas" -> "America/New_York"
        "Oceania" -> "Australia/Sydney"
        "Africa" -> "Africa/Nairobi"
        else -> "Asia/Bangkok"
    }
}
