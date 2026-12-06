package com.moc.calendar.domain.event

import androidx.annotation.StringRes
import com.moc.calendar.R
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

enum class EventType {
    BIRTHDAY,
    WEDDING,
    LUNAR_MEMORIAL,
    DATING,
    RETIREMENT,
    CONTRACT_EXPIRY,
    DEBT_PAYMENT,
    GRADUATION,
    CUSTOM;

    fun toDefaultTag(): EventTag = when (this) {
        BIRTHDAY -> EventTag.BIRTHDAY
        WEDDING -> EventTag.WEDDING
        LUNAR_MEMORIAL -> EventTag.MEMORIAL
        DATING -> EventTag.ANNIVERSARY
        RETIREMENT, GRADUATION -> EventTag.MILESTONE
        CONTRACT_EXPIRY, DEBT_PAYMENT, CUSTOM -> EventTag.PERSONAL
    }

    @StringRes
    fun labelRes(): Int = when (this) {
        BIRTHDAY -> R.string.event_type_birthday
        WEDDING -> R.string.event_type_wedding
        LUNAR_MEMORIAL -> R.string.event_type_lunar_memorial
        DATING -> R.string.event_type_dating
        RETIREMENT -> R.string.event_type_retirement
        CONTRACT_EXPIRY -> R.string.event_type_contract
        DEBT_PAYMENT -> R.string.event_type_debt
        GRADUATION -> R.string.event_type_graduation
        CUSTOM -> R.string.event_type_custom
    }
}

@StringRes
fun EventRepeatRule.labelRes(): Int = when (this) {
    EventRepeatRule.NONE -> R.string.repeat_once
    EventRepeatRule.MONTHLY -> R.string.repeat_monthly
    EventRepeatRule.YEARLY -> R.string.repeat_yearly
    EventRepeatRule.CUSTOM -> R.string.repeat_custom
}

@Serializable
data class GiftRecord(
    val year: Int,
    val gift: String,
    val place: String = ""
)

@Serializable
data class EventAttachment(
    val kind: String, // "photo" | "audio" | "link"
    val uriOrUrl: String,
    val label: String = ""
)

@Serializable
data class EmailRecipient(
    val email: String,
    val languageCode: String = "en"
)

data class BirthProfile(
    val ageYears: Int,
    val westernZodiacIndex: Int,
    val chineseZodiacIndex: Int,
    val elementIndex: Int // 0=Kim(Metal), 1=Moc(Wood), 2=Thuy(Water), 3=Hoa(Fire), 4=Tho(Earth)
)

object EventTemplateCalculators {

    fun calculateBirthProfile(birthDate: LocalDate, onDate: LocalDate = LocalDate.now()): BirthProfile {
        val age = Period.between(birthDate, onDate).years.coerceAtLeast(0)
        val m = birthDate.monthValue
        val d = birthDate.dayOfMonth
        val westernIdx = when {
            (m == 3 && d >= 21) || (m == 4 && d <= 19) -> 0  // Aries
            (m == 4 && d >= 20) || (m == 5 && d <= 20) -> 1  // Taurus
            (m == 5 && d >= 21) || (m == 6 && d <= 20) -> 2  // Gemini
            (m == 6 && d >= 21) || (m == 7 && d <= 22) -> 3  // Cancer
            (m == 7 && d >= 23) || (m == 8 && d <= 22) -> 4  // Leo
            (m == 8 && d >= 23) || (m == 9 && d <= 22) -> 5  // Virgo
            (m == 9 && d >= 23) || (m == 10 && d <= 22) -> 6 // Libra
            (m == 10 && d >= 23) || (m == 11 && d <= 21) -> 7 // Scorpio
            (m == 11 && d >= 22) || (m == 12 && d <= 21) -> 8 // Sagittarius
            (m == 12 && d >= 22) || (m == 1 && d <= 19) -> 9 // Capricorn
            (m == 1 && d >= 20) || (m == 2 && d <= 18) -> 10 // Aquarius
            else -> 11 // Pisces
        }
        val lunar = VietnameseLunarCalendar.solarToLunar(birthDate)
        val zodiacIdx = (lunar.year + 8).mod(12)

        // Traditional 60-year Nap Am / Can-Chi element calculation (Kim=0, Thuy=2, Hoa=3, Tho=4, Moc=1)
        val canPair = ((lunar.year + 6).mod(10)) / 2 // 0..4 (GiapAt=0, BinhDinh=1, MauKy=2, CanhTan=3, NhamQuy=4)
        val chiPair = (((lunar.year + 8).mod(12)) / 2) % 3 // 0..2
        val sum = (canPair + 1 + chiPair) % 5
        val elementIdx = when (sum) {
            1 -> 1 // Moc (Wood)
            2 -> 0 // Kim (Metal)
            3 -> 2 // Thuy (Water)
            4 -> 3 // Hoa (Fire)
            else -> 4 // Tho (Earth)
        }
        return BirthProfile(age, westernIdx, zodiacIdx, elementIdx)
    }

    fun westernZodiacName(index: Int, lang: AppLanguage): String {
        val table = when (lang) {
            AppLanguage.VI -> listOf("Bạch Dương", "Kim Ngưu", "Song Tử", "Cự Giải", "Sư Tử", "Xử Nữ", "Thiên Bình", "Bọ Cạp", "Nhân Mã", "Ma Kết", "Bảo Bình", "Song Ngư")
            AppLanguage.FR -> listOf("Bélier", "Taureau", "Gémeaux", "Cancer", "Lion", "Vierge", "Balance", "Scorpion", "Sagittaire", "Capricorne", "Verseau", "Poissons")
            AppLanguage.ZH_HANS -> listOf("白羊座", "金牛座", "双子座", "巨蟹座", "狮子座", "处女座", "天秤座", "天蝎座", "射手座", "摩羯座", "水瓶座", "双鱼座")
            AppLanguage.ZH_HANT -> listOf("牡羊座", "金牛座", "雙子座", "巨蟹座", "獅子座", "處女座", "天秤座", "天蠍座", "射手座", "摩羯座", "水瓶座", "雙魚座")
            AppLanguage.JA -> listOf("おひつじ座", "おうし座", "ふたご座", "かに座", "しし座", "おとめ座", "てんびん座", "さそり座", "いて座", "やぎ座", "みずがめ座", "うお座")
            AppLanguage.NL_BE -> listOf("Ram", "Stier", "Tweelingen", "Kreeft", "Leeuw", "Maagd", "Weegschaal", "Schorpioen", "Boogschutter", "Steenbok", "Waterman", "Vissen")
            AppLanguage.DE -> listOf("Widder", "Stier", "Zwillinge", "Krebs", "Löwe", "Jungfrau", "Waage", "Skorpion", "Schütze", "Steinbock", "Wassermann", "Fische")
            AppLanguage.EN -> listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
        }
        return table[index.mod(12)]
    }

    fun elementName(index: Int, lang: AppLanguage): String {
        val table = when (lang) {
            AppLanguage.VI -> listOf("Kim", "Mộc", "Thủy", "Hỏa", "Thổ")
            AppLanguage.FR -> listOf("Métal", "Bois", "Eau", "Feu", "Terre")
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> listOf("金", "木", "水", "火", "土")
            AppLanguage.JA -> listOf("金", "木", "水", "火", "土")
            AppLanguage.NL_BE -> listOf("Metaal", "Hout", "Water", "Vuur", "Aarde")
            AppLanguage.DE -> listOf("Metall", "Holz", "Wasser", "Feuer", "Erde")
            AppLanguage.EN -> listOf("Metal", "Wood", "Water", "Fire", "Earth")
        }
        return table[index.mod(5)]
    }

    fun weddingMilestoneName(years: Int, lang: AppLanguage): String? {
        val key = when (years) {
            1 -> "paper"
            2 -> "cotton"
            3 -> "leather"
            4 -> "linen"
            5 -> "wood"
            10 -> "tin"
            15 -> "crystal"
            20 -> "china"
            25 -> "silver"
            30 -> "pearl"
            40 -> "ruby"
            50 -> "gold"
            60 -> "diamond"
            else -> return null
        }
        return when (lang) {
            AppLanguage.VI -> mapOf(
                "paper" to "Đám cưới Giấy", "cotton" to "Đám cưới Bông", "leather" to "Đám cưới Da",
                "linen" to "Đám cưới Lụa", "wood" to "Đám cưới Gỗ", "tin" to "Đám cưới Thiếc",
                "crystal" to "Đám cưới Pha lê", "china" to "Đám cưới Sứ", "silver" to "Đám cưới Bạc",
                "pearl" to "Đám cưới Ngọc trai", "ruby" to "Đám cưới Hồng ngọc", "gold" to "Đám cưới Vàng",
                "diamond" to "Đám cưới Kim cương"
            )[key]
            AppLanguage.FR -> mapOf(
                "paper" to "Noces de Coton/Papier", "cotton" to "Noces de Cuir", "leather" to "Noces de Froment",
                "linen" to "Noces de Cire", "wood" to "Noces de Bois", "tin" to "Noces d'Étain",
                "crystal" to "Noces de Cristal", "china" to "Noces de Porcelaine", "silver" to "Noces d'Argent",
                "pearl" to "Noces de Perle", "ruby" to "Noces de Rubis", "gold" to "Noces d'Or",
                "diamond" to "Noces de Diamant"
            )[key]
            AppLanguage.ZH_HANS -> mapOf(
                "paper" to "纸婚", "cotton" to "棉婚", "leather" to "皮革婚",
                "linen" to "丝麻婚", "wood" to "木婚", "tin" to "锡婚",
                "crystal" to "水晶婚", "china" to "瓷婚", "silver" to "银婚",
                "pearl" to "珍珠婚", "ruby" to "红宝石婚", "gold" to "金婚",
                "diamond" to "钻石婚"
            )[key]
            AppLanguage.ZH_HANT -> mapOf(
                "paper" to "紙婚", "cotton" to "棉婚", "leather" to "皮革婚",
                "linen" to "絲麻婚", "wood" to "木婚", "tin" to "錫婚",
                "crystal" to "水晶婚", "china" to "瓷婚", "silver" to "銀婚",
                "pearl" to "珍珠婚", "ruby" to "紅寶石婚", "gold" to "金婚",
                "diamond" to "鑽石婚"
            )[key]
            AppLanguage.JA -> mapOf(
                "paper" to "紙婚式", "cotton" to "藁婚式・綿婚式", "leather" to "革婚式",
                "linen" to "花婚式", "wood" to "木婚式", "tin" to "錫婚式",
                "crystal" to "水晶婚式", "china" to "磁器婚式", "silver" to "銀婚式",
                "pearl" to "真珠婚式", "ruby" to "ルビー婚式", "gold" to "金婚式",
                "diamond" to "ダイヤモンド婚式"
            )[key]
            AppLanguage.NL_BE -> mapOf(
                "paper" to "Papieren bruiloft", "cotton" to "Katoenen bruiloft", "leather" to "Lederen bruiloft",
                "linen" to "Linnen bruiloft", "wood" to "Houten bruiloft", "tin" to "Tinnen bruiloft",
                "crystal" to "Kristallen bruiloft", "china" to "Porseleinen bruiloft", "silver" to "Zilveren bruiloft",
                "pearl" to "Parelen bruiloft", "ruby" to "Robijnen bruiloft", "gold" to "Gouden bruiloft",
                "diamond" to "Diamanten bruiloft"
            )[key]
            AppLanguage.DE -> mapOf(
                "paper" to "Papierhochzeit", "cotton" to "Baumwollhochzeit", "leather" to "Lederhochzeit",
                "linen" to "Leinenhochzeit", "wood" to "Hölzerne Hochzeit", "tin" to "Zinnhochzeit",
                "crystal" to "Kristallhochzeit", "china" to "Porzellanhochzeit", "silver" to "Silberhochzeit",
                "pearl" to "Perlenhochzeit", "ruby" to "Rubinhochzeit", "gold" to "Goldene Hochzeit",
                "diamond" to "Diamantene Hochzeit"
            )[key]
            AppLanguage.EN -> mapOf(
                "paper" to "Paper Anniversary", "cotton" to "Cotton Anniversary", "leather" to "Leather Anniversary",
                "linen" to "Linen Anniversary", "wood" to "Wood Anniversary", "tin" to "Tin Anniversary",
                "crystal" to "Crystal Anniversary", "china" to "China Anniversary", "silver" to "Silver Anniversary",
                "pearl" to "Pearl Anniversary", "ruby" to "Ruby Anniversary", "gold" to "Golden Anniversary",
                "diamond" to "Diamond Anniversary"
            )[key]
        }
    }
}
