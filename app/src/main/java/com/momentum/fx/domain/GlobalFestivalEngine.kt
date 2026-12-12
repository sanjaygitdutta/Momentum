package com.momentum.fx.domain

import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit
import java.util.Locale

data class CountryFestivalPalette(
    val isoCode: String,
    val name: String,
    val region: FestivalRegion,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    /** Converts ISO-3166 alpha-2 code (e.g. "IN") into standard Unicode regional indicator emoji. */
    val flagEmoji: String
        get() {
            if (isoCode.length != 2) return ""
            val first = Character.codePointAt(isoCode.uppercase(Locale.US), 0) - 0x41 + 0x1F1E6
            val second = Character.codePointAt(isoCode.uppercase(Locale.US), 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }
}

/**
 * Complete 195-country UN sovereign state celebration palette directory.
 * Uses pure celebratory firework/confetti light colors (zero government seals or stamps —
 * 100% compliant with Google Play's Deceptive Behavior policy).
 */
object WorldCountryPalettes {

    private fun c(iso: String, name: String, r: FestivalRegion, c1: Long, c2: Long) =
        CountryFestivalPalette(iso, name, r, c1, c2)

    val all195Countries: List<CountryFestivalPalette> = listOf(
        // =====================================================================
        // 1. SOUTH ASIA (8)
        // =====================================================================
        c("AF", "Afghanistan", FestivalRegion.SOUTH_ASIA, 0xFF1EB980, 0xFFFF3B30),
        c("BD", "Bangladesh", FestivalRegion.SOUTH_ASIA, 0xFF00A86B, 0xFFFF2A44),
        c("BT", "Bhutan", FestivalRegion.SOUTH_ASIA, 0xFFFFB703, 0xFFFF6A1A),
        c("IN", "India", FestivalRegion.SOUTH_ASIA, 0xFFFF7A18, 0xFF18D86A),
        c("MV", "Maldives", FestivalRegion.SOUTH_ASIA, 0xFFFF2442, 0xFF00B86B),
        c("NP", "Nepal", FestivalRegion.SOUTH_ASIA, 0xFFDC143C, 0xFF3A86FF),
        c("PK", "Pakistan", FestivalRegion.SOUTH_ASIA, 0xFF00C86F, 0xFFFFFFFF),
        c("LK", "Sri Lanka", FestivalRegion.SOUTH_ASIA, 0xFFFFBE0B, 0xFFC1121F),

        // =====================================================================
        // 2. EAST ASIA (5)
        // =====================================================================
        c("CN", "China", FestivalRegion.EAST_ASIA, 0xFFFF1E2E, 0xFFFFD60A),
        c("JP", "Japan", FestivalRegion.EAST_ASIA, 0xFFFF2E54, 0xFFFFC8DD),
        c("KP", "North Korea", FestivalRegion.EAST_ASIA, 0xFF2B6CB0, 0xFFE53E3E),
        c("KR", "South Korea", FestivalRegion.EAST_ASIA, 0xFFFF2E55, 0xFF2E86FF),
        c("MN", "Mongolia", FestivalRegion.EAST_ASIA, 0xFFE63946, 0xFF0096C7),

        // =====================================================================
        // 3. SOUTHEAST ASIA (11)
        // =====================================================================
        c("BN", "Brunei", FestivalRegion.SOUTHEAST_ASIA, 0xFFFFD60A, 0xFFFFFFFF),
        c("KH", "Cambodia", FestivalRegion.SOUTHEAST_ASIA, 0xFF2563EB, 0xFFE11D48),
        c("ID", "Indonesia", FestivalRegion.SOUTHEAST_ASIA, 0xFFFF2442, 0xFFFFFFFF),
        c("LA", "Laos", FestivalRegion.SOUTHEAST_ASIA, 0xFFDC2626, 0xFF38BDF8),
        c("MY", "Malaysia", FestivalRegion.SOUTHEAST_ASIA, 0xFFFFC300, 0xFF2563EB),
        c("MM", "Myanmar", FestivalRegion.SOUTHEAST_ASIA, 0xFFFFD166, 0xFF10B981),
        c("PH", "Philippines", FestivalRegion.SOUTHEAST_ASIA, 0xFF2563EB, 0xFFFFD60A),
        c("SG", "Singapore", FestivalRegion.SOUTHEAST_ASIA, 0xFFFF2442, 0xFFFFFFFF),
        c("TH", "Thailand", FestivalRegion.SOUTHEAST_ASIA, 0xFF3B82F6, 0xFFFF2E55),
        c("TL", "Timor-Leste", FestivalRegion.SOUTHEAST_ASIA, 0xFFFF2438, 0xFFFFC300),
        c("VN", "Vietnam", FestivalRegion.SOUTHEAST_ASIA, 0xFFFF1E2E, 0xFFFFD60A),

        // =====================================================================
        // 4. MIDDLE EAST, NORTH AFRICA & CENTRAL ASIA (29)
        // =====================================================================
        c("DZ", "Algeria", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C86F, 0xFFFF2E4C),
        c("AM", "Armenia", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2E4C, 0xFFFF9F1C),
        c("AZ", "Azerbaijan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C2FF, 0xFF00D67D),
        c("BH", "Bahrain", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFFFFFFFF),
        c("EG", "Egypt", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2438, 0xFFFFC83D),
        c("GE", "Georgia", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFFFFFFFF),
        c("IR", "Iran", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF18D86A, 0xFFFF3B5C),
        c("IQ", "Iraq", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2E44, 0xFF10B981),
        c("IL", "Israel", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF2E86FF, 0xFFFFFFFF),
        c("JO", "Jordan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF10B981, 0xFFFF2E44),
        c("KZ", "Kazakhstan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C2FF, 0xFFFFD60A),
        c("KW", "Kuwait", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C86F, 0xFFFF2E44),
        c("KG", "Kyrgyzstan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2438, 0xFFFFD60A),
        c("LB", "Lebanon", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFF18D86A),
        c("LY", "Libya", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF10B981, 0xFFFF2E44),
        c("MA", "Morocco", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFE62438, 0xFF18D86A),
        c("OM", "Oman", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFF10B981),
        c("PS", "Palestine", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF10B981, 0xFFFF2E44),
        c("QA", "Qatar", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFB5175B, 0xFFFFFFFF),
        c("SA", "Saudi Arabia", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00D67D, 0xFFFFD666),
        c("SD", "Sudan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFF10B981),
        c("SY", "Syria", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2E44, 0xFF18D86A),
        c("TJ", "Tajikistan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFF18D86A),
        c("TN", "Tunisia", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF1E38, 0xFFFFFFFF),
        c("TR", "Turkey", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF1E38, 0xFFFFFFFF),
        c("TM", "Turkmenistan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C86F, 0xFFFFC300),
        c("AE", "United Arab Emirates", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00D67D, 0xFFFFC83D),
        c("UZ", "Uzbekistan", FestivalRegion.MENA_CENTRAL_ASIA, 0xFF00C2FF, 0xFF18D86A),
        c("YE", "Yemen", FestivalRegion.MENA_CENTRAL_ASIA, 0xFFFF2442, 0xFFFFD166),

        // =====================================================================
        // 5. SUB-SAHARAN AFRICA (48)
        // =====================================================================
        c("AO", "Angola", FestivalRegion.AFRICA, 0xFFFF2442, 0xFFFFD60A),
        c("BJ", "Benin", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("BW", "Botswana", FestivalRegion.AFRICA, 0xFF38BDF8, 0xFFFFFFFF),
        c("BF", "Burkina Faso", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF18D86A),
        c("BI", "Burundi", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF18D86A),
        c("CV", "Cabo Verde", FestivalRegion.AFRICA, 0xFF2563EB, 0xFFFFD60A),
        c("CM", "Cameroon", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("CF", "Central African Republic", FestivalRegion.AFRICA, 0xFF2563EB, 0xFFFFD60A),
        c("TD", "Chad", FestivalRegion.AFRICA, 0xFF2563EB, 0xFFFFD60A),
        c("KM", "Comoros", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("CG", "Congo", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("CD", "DR Congo", FestivalRegion.AFRICA, 0xFF00B4FF, 0xFFFFD60A),
        c("CI", "Côte d'Ivoire", FestivalRegion.AFRICA, 0xFFFF7A18, 0xFF18D86A),
        c("DJ", "Djibouti", FestivalRegion.AFRICA, 0xFF38BDF8, 0xFF18D86A),
        c("GQ", "Equatorial Guinea", FestivalRegion.AFRICA, 0xFF18D86A, 0xFF38BDF8),
        c("ER", "Eritrea", FestivalRegion.AFRICA, 0xFFFF2442, 0xFFFFD60A),
        c("SZ", "Eswatini", FestivalRegion.AFRICA, 0xFF3B82F6, 0xFFFFD60A),
        c("ET", "Ethiopia", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("GA", "Gabon", FestivalRegion.AFRICA, 0xFF18D86A, 0xFF38BDF8),
        c("GM", "Gambia", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF2563EB),
        c("GH", "Ghana", FestivalRegion.AFRICA, 0xFFFF2442, 0xFFFFD60A),
        c("GN", "Guinea", FestivalRegion.AFRICA, 0xFFFF2442, 0xFFFFD60A),
        c("GW", "Guinea-Bissau", FestivalRegion.AFRICA, 0xFFFFD60A, 0xFF18D86A),
        c("KE", "Kenya", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF18D86A),
        c("LS", "Lesotho", FestivalRegion.AFRICA, 0xFF2563EB, 0xFF18D86A),
        c("LR", "Liberia", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF2563EB),
        c("MG", "Madagascar", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF18D86A),
        c("MW", "Malawi", FestivalRegion.AFRICA, 0xFFFF2442, 0xFF18D86A),
        c("ML", "Mali", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("MR", "Mauritania", FestivalRegion.AFRICA, 0xFF10B981, 0xFFFFD60A),
        c("MU", "Mauritius", FestivalRegion.AFRICA, 0xFFFF2442, 0xFFFFD60A),
        c("MZ", "Mozambique", FestivalRegion.AFRICA, 0xFF10B981, 0xFFFFD60A),
        c("NA", "Namibia", FestivalRegion.AFRICA, 0xFF2563EB, 0xFFFF2442),
        c("NE", "Niger", FestivalRegion.AFRICA, 0xFFFF7A18, 0xFF18D86A),
        c("NG", "Nigeria", FestivalRegion.AFRICA, 0xFF00D67D, 0xFFFFFFFF),
        c("RW", "Rwanda", FestivalRegion.AFRICA, 0xFF00B4FF, 0xFFFFD60A),
        c("ST", "São Tomé and Príncipe", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("SN", "Senegal", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("SC", "Seychelles", FestivalRegion.AFRICA, 0xFF2563EB, 0xFFFFD60A),
        c("SL", "Sierra Leone", FestivalRegion.AFRICA, 0xFF18D86A, 0xFF38BDF8),
        c("SO", "Somalia", FestivalRegion.AFRICA, 0xFF38BDF8, 0xFFFFFFFF),
        c("ZA", "South Africa", FestivalRegion.AFRICA, 0xFF00D67D, 0xFFFFC300),
        c("SS", "South Sudan", FestivalRegion.AFRICA, 0xFF00B4FF, 0xFFFFD60A),
        c("TZ", "Tanzania", FestivalRegion.AFRICA, 0xFF00D67D, 0xFF00C2FF),
        c("TG", "Togo", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),
        c("UG", "Uganda", FestivalRegion.AFRICA, 0xFFFFD60A, 0xFFFF2442),
        c("ZM", "Zambia", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFF7A18),
        c("ZW", "Zimbabwe", FestivalRegion.AFRICA, 0xFF18D86A, 0xFFFFD60A),

        // =====================================================================
        // 6. EUROPE (45)
        // =====================================================================
        c("AL", "Albania", FestivalRegion.EUROPE, 0xFFFF1E38, 0xFFFFC83D),
        c("AD", "Andorra", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFFD60A),
        c("AT", "Austria", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFFFFF),
        c("BY", "Belarus", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF18D86A),
        c("BE", "Belgium", FestivalRegion.EUROPE, 0xFFFFD60A, 0xFFFF2442),
        c("BA", "Bosnia & Herzegovina", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFFD60A),
        c("BG", "Bulgaria", FestivalRegion.EUROPE, 0xFF18D86A, 0xFFFF2442),
        c("HR", "Croatia", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF2563EB),
        c("CY", "Cyprus", FestivalRegion.EUROPE, 0xFFFF9F1C, 0xFFFFFFFF),
        c("CZ", "Czechia", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFF2442),
        c("DK", "Denmark", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFFFFF),
        c("EE", "Estonia", FestivalRegion.EUROPE, 0xFF38BDF8, 0xFFFFFFFF),
        c("FI", "Finland", FestivalRegion.EUROPE, 0xFF3B82F6, 0xFFFFFFFF),
        c("FR", "France", FestivalRegion.EUROPE, 0xFF2E6BFF, 0xFFFF2E4C),
        c("DE", "Germany", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFD60A),
        c("GR", "Greece", FestivalRegion.EUROPE, 0xFF00A8FF, 0xFFFFFFFF),
        c("HU", "Hungary", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF18D86A),
        c("IS", "Iceland", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFF2442),
        c("IE", "Ireland", FestivalRegion.EUROPE, 0xFF00D67D, 0xFFFF8C24),
        c("IT", "Italy", FestivalRegion.EUROPE, 0xFF18D86A, 0xFFFF2442),
        c("LV", "Latvia", FestivalRegion.EUROPE, 0xFFB91C1C, 0xFFFFFFFF),
        c("LI", "Liechtenstein", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFF2442),
        c("LT", "Lithuania", FestivalRegion.EUROPE, 0xFFFFD60A, 0xFF18D86A),
        c("LU", "Luxembourg", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF38BDF8),
        c("MT", "Malta", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFFFFF),
        c("MD", "Moldova", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFFD60A),
        c("MC", "Monaco", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFFFFF),
        c("ME", "Montenegro", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFD60A),
        c("NL", "Netherlands", FestivalRegion.EUROPE, 0xFFFF7A18, 0xFF3B82F6),
        c("MK", "North Macedonia", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFD60A),
        c("NO", "Norway", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF3B82F6),
        c("PL", "Poland", FestivalRegion.EUROPE, 0xFFFFFFFF, 0xFFFF2442),
        c("PT", "Portugal", FestivalRegion.EUROPE, 0xFF18D86A, 0xFFFF2442),
        c("RO", "Romania", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFFD60A),
        c("RU", "Russia", FestivalRegion.EUROPE, 0xFF2E6BFF, 0xFFFF2E4C),
        c("SM", "San Marino", FestivalRegion.EUROPE, 0xFF38BDF8, 0xFFFFFFFF),
        c("RS", "Serbia", FestivalRegion.EUROPE, 0xFFFF2442, 0xFF2563EB),
        c("SK", "Slovakia", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFF2442),
        c("SI", "Slovenia", FestivalRegion.EUROPE, 0xFF2563EB, 0xFFFF2442),
        c("ES", "Spain", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFD60A),
        c("SE", "Sweden", FestivalRegion.EUROPE, 0xFF0096FF, 0xFFFFD60A),
        c("CH", "Switzerland", FestivalRegion.EUROPE, 0xFFFF2442, 0xFFFFFFFF),
        c("UA", "Ukraine", FestivalRegion.EUROPE, 0xFF00A8FF, 0xFFFFD60A),
        c("GB", "United Kingdom", FestivalRegion.EUROPE, 0xFF2E6BFF, 0xFFFF2442),
        c("VA", "Vatican City", FestivalRegion.EUROPE, 0xFFFFD60A, 0xFFFFFFFF),

        // =====================================================================
        // 7. NORTH AMERICA, CENTRAL AMERICA & CARIBBEAN (23)
        // =====================================================================
        c("AG", "Antigua & Barbuda", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFFFF2442, 0xFFFFD60A),
        c("BS", "Bahamas", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF00E5FF, 0xFFFFD60A),
        c("BB", "Barbados", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFFD60A),
        c("BZ", "Belize", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("CA", "Canada", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFFFF2442, 0xFFFFFFFF),
        c("CR", "Costa Rica", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("CU", "Cuba", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("DM", "Dominica", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF18D86A, 0xFFFFD60A),
        c("DO", "Dominican Republic", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("SV", "El Salvador", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFFFFFF),
        c("GD", "Grenada", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFFFF2442, 0xFFFFD60A),
        c("GT", "Guatemala", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF38BDF8, 0xFFFFFFFF),
        c("HT", "Haiti", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("HN", "Honduras", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF00C2FF, 0xFFFFFFFF),
        c("JM", "Jamaica", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF18D86A, 0xFFFFD60A),
        c("MX", "Mexico", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF00D67D, 0xFFFF2442),
        c("NI", "Nicaragua", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF38BDF8, 0xFFFFFFFF),
        c("PA", "Panama", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFF2442),
        c("KN", "Saint Kitts & Nevis", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF18D86A, 0xFFFF2442),
        c("LC", "Saint Lucia", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF38BDF8, 0xFFFFD60A),
        c("VC", "Saint Vincent & Grenadines", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2563EB, 0xFFFFD60A),
        c("TT", "Trinidad & Tobago", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFFFF2442, 0xFFFFFFFF),
        c("US", "United States", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFF2E6BFF, 0xFFFF2E4C),

        // =====================================================================
        // 8. SOUTH AMERICA (12) & OCEANIA (14) = 26
        // =====================================================================
        c("AR", "Argentina", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFD666),
        c("BO", "Bolivia", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFFFFD60A),
        c("BR", "Brazil", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF00E676, 0xFFFFD600),
        c("CL", "Chile", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF2563EB, 0xFFFF2442),
        c("CO", "Colombia", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFFD60A, 0xFF2563EB),
        c("EC", "Ecuador", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFFD60A, 0xFF2563EB),
        c("GY", "Guyana", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF18D86A, 0xFFFFD60A),
        c("PY", "Paraguay", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFF2563EB),
        c("PE", "Peru", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFFFFD666),
        c("SR", "Suriname", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF18D86A, 0xFFFF2442),
        c("UY", "Uruguay", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFD60A),
        c("VE", "Venezuela", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFFD60A, 0xFF2563EB),

        c("AU", "Australia", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF00B4FF, 0xFFFFD60A),
        c("FJ", "Fiji", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFD666),
        c("KI", "Kiribati", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFFFFD60A),
        c("MH", "Marshall Islands", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF2563EB, 0xFFFF8C24),
        c("FM", "Micronesia", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFFFFF),
        c("NR", "Nauru", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF2563EB, 0xFFFFD60A),
        c("NZ", "New Zealand", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF00F5D4, 0xFF7B61FF),
        c("PW", "Palau", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFD60A),
        c("PG", "Papua New Guinea", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFFFFD60A),
        c("WS", "Samoa", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFF2563EB),
        c("SB", "Solomon Islands", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF2563EB, 0xFF18D86A),
        c("TO", "Tonga", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFFFF2442, 0xFFFFFFFF),
        c("TV", "Tuvalu", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF38BDF8, 0xFFFFD60A),
        c("VU", "Vanuatu", FestivalRegion.SOUTH_AMERICA_OCEANIA, 0xFF18D86A, 0xFFFFD60A)
    )

    private val byIso: Map<String, CountryFestivalPalette> = all195Countries.associateBy { it.isoCode }

    /** Graceful territory aliases so devices reporting TW/HK/MO/PR also match seamlessly. */
    private val territoryFallbacks: Map<String, CountryFestivalPalette> = mapOf(
        "TW" to c("TW", "Taiwan", FestivalRegion.EAST_ASIA, 0xFFFF2442, 0xFF2563EB),
        "HK" to c("HK", "Hong Kong", FestivalRegion.EAST_ASIA, 0xFFFF1E38, 0xFFFFD666),
        "MO" to c("MO", "Macau", FestivalRegion.EAST_ASIA, 0xFF00C86F, 0xFFFFD666),
        "PR" to c("PR", "Puerto Rico", FestivalRegion.NORTH_CENTRAL_AMERICA, 0xFFFF2442, 0xFF2563EB)
    )

    fun findByIso(isoCode: String): CountryFestivalPalette {
        val normalized = isoCode.trim().uppercase(Locale.US)
        return byIso[normalized] ?: territoryFallbacks[normalized] ?: byIso["US"]!!
    }

    fun detectDeviceCountryIso(): String {
        val raw = Locale.getDefault().country.uppercase(Locale.US)
        return if (byIso.containsKey(raw) || territoryFallbacks.containsKey(raw)) raw else "US"
    }

    fun searchCountries(query: String): List<CountryFestivalPalette> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return all195Countries
        return all195Countries.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.isoCode.lowercase(Locale.US).contains(q) ||
                it.region.label.lowercase(Locale.US).contains(q)
        }
    }
}

/**
 * Zero-permission Festival Radar: matches the user's selected/detected country and calendar date
 * to surface active & upcoming festivals and automatically unlock active local festival Pro VFX
 * 100% FREE during their celebration window!
 */
object FestivalRadarEngine {

    /**
     * Returns true if a Festival VFX template is currently within its celebration window
     * (including 14-day pre-festival countdown) for the given date.
     */
    fun isInActiveWindow(template: VfxTemplate, date: LocalDate = LocalDate.now()): Boolean {
        val meta = template.festivalMeta ?: return false
        val start = meta.startMonthDay
        val end = meta.endMonthDay
        if (start != null && end != null) {
            val year = date.year
            val startDate = safeDate(year, start.first, start.second).minusDays(14)
            var endDate = safeDate(year, end.first, end.second).plusDays(2)
            if (endDate.isBefore(startDate)) {
                // Year-wrap festival (e.g. Dec 26 - Jan 1)
                val inLateYear = !date.isBefore(startDate)
                val inEarlyYear = !date.isAfter(safeDate(year, end.first, end.second).plusDays(2))
                return inLateYear || inEarlyYear
            }
            return !date.isBefore(startDate) && !date.isAfter(endDate)
        }
        if (meta.activeMonths.isNotEmpty()) {
            val currentMonth = date.monthValue
            val nextMonth = date.plusDays(14).monthValue
            return currentMonth in meta.activeMonths || nextMonth in meta.activeMonths
        }
        return false
    }

    /**
     * Returns true when a template belongs to the user's country or broader cultural region.
     */
    fun matchesCountryOrRegion(template: VfxTemplate, countryIso: String): Boolean {
        val meta = template.festivalMeta ?: return false
        val palette = WorldCountryPalettes.findByIso(countryIso)
        if (meta.countryCodes.isEmpty()) return true // Universal festival
        if (palette.isoCode in meta.countryCodes) return true
        return meta.region == palette.region
    }

    /**
     * Viral Growth Hook: Any Pro Festival VFX celebrating in the user's country/region during its
     * active calendar window unlocks 100% FREE automatically!
     */
    fun isFestivalFreeToday(
        template: VfxTemplate,
        countryIso: String,
        date: LocalDate = LocalDate.now()
    ): Boolean {
        val meta = template.festivalMeta ?: return false
        if (meta.isCountryColorDynamic) return true
        return matchesCountryOrRegion(template, countryIso) && isInActiveWindow(template, date)
    }

    /**
     * Ranks festival templates for the "Celebrating Near You" spotlight:
     * 1) Active right now in user's exact country
     * 2) Active right now in user's region / globally
     * 3) User's exact country signature festivals
     * 4) Dynamic "My Country" effects
     */
    fun getSpotlightFestivals(
        allTemplates: List<VfxTemplate>,
        countryIso: String,
        date: LocalDate = LocalDate.now(),
        limit: Int = 8
    ): List<VfxTemplate> {
        val palette = WorldCountryPalettes.findByIso(countryIso)
        val festivalOnly = allTemplates.filter { it.festivalMeta != null }
        return festivalOnly
            .sortedByDescending { tpl ->
                val meta = tpl.festivalMeta!!
                var score = 0
                val exactCountry = palette.isoCode in meta.countryCodes
                val sameRegion = meta.region == palette.region
                val activeNow = isInActiveWindow(tpl, date)
                if (exactCountry && activeNow) score += 100
                if (sameRegion && activeNow) score += 70
                if (meta.countryCodes.isEmpty() && activeNow) score += 60
                if (meta.isCountryColorDynamic) score += 55
                if (exactCountry) score += 45
                if (sameRegion) score += 25
                if (!tpl.isPro) score += 5
                score
            }
            .take(limit)
    }

    /**
     * Dynamically tints country-customizable VFX (like "My Country Fireworks" and
     * "Stadium Victory Confetti") to any of the 195 selected countries' exact palette colors.
     */
    fun resolveTemplateForCountry(template: VfxTemplate, countryIso: String): VfxTemplate {
        val meta = template.festivalMeta ?: return template
        if (!meta.isCountryColorDynamic) return template
        val country = WorldCountryPalettes.findByIso(countryIso)
        return template.copy(
            name = when (template.id) {
                "country_custom_fireworks" -> "${country.name} Fireworks"
                "country_custom_confetti" -> "${country.name} Victory Confetti"
                else -> "${country.name} ${template.name}"
            },
            defaultColorHex = country.primaryHex,
            secondaryColorHex = country.secondaryHex,
            festivalMeta = meta.copy(badgeLabel = "${country.flagEmoji} ${country.name}")
        )
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate {
        val md = MonthDay.of(month.coerceIn(1, 12), day.coerceIn(1, 28))
        return md.atYear(year)
    }

    fun daysUntilNextMonthStart(month: Int, date: LocalDate = LocalDate.now()): Long {
        var target = LocalDate.of(date.year, month.coerceIn(1, 12), 1)
        if (target.isBefore(date)) target = target.plusYears(1)
        return ChronoUnit.DAYS.between(date, target)
    }
}
