package com.example.data.metro

import com.example.model.MetroLine
import com.example.model.MetroStation

/**
 * Complete offline Cairo Metro network data (Lines 1, 2, and 3 including both western branches)
 * aligned with the official National Authority for Tunnels (NAT) / Cairo Metro network map.
 */
object CairoMetroNetwork {

    const val METRO_MINUTES_PER_STOP = 2
    const val INTERCHANGE_TRANSFER_MINUTES = 4
    const val RAIL_TO_METRO_TRANSFER_MINUTES = 5
    const val METRO_FIRST_TRAIN_TIME = "05:15"
    const val METRO_LAST_TRAIN_TIME = "23:55"

    private val line1OrderIds = listOf(
        "m_new_el_marg",
        "m_el_marg",
        "m_ezbet_el_nakhl",
        "m_ain_shams",
        "m_matareyya",
        "m_helmeyet_el_zaytoun",
        "m_hadayeq_el_zaitoun",
        "m_saray_el_qobba",
        "m_hammamat_el_qobba",
        "m_kobri_el_qobba",
        "m_manshiet_el_sadr",
        "m_el_demerdash",
        "m_ghamra",
        "m_shohadaa",
        "m_orabi",
        "m_nasser",
        "m_sadat",
        "m_saad_zaghloul",
        "m_sayeda_zeinab",
        "m_el_malek_el_saleh",
        "m_mar_girgis",
        "m_el_zahraa",
        "m_dar_el_salam",
        "m_hadayek_el_maadi",
        "m_el_maadi",
        "m_sakanat_el_maadi",
        "m_tura_el_balad",
        "m_kozzika",
        "m_tura_el_asmant",
        "m_el_maasara",
        "m_hadayek_helwan",
        "m_wadi_hof",
        "m_helwan_univ",
        "m_ain_helwan",
        "m_helwan"
    )

    private val line2OrderIds = listOf(
        "m_shubra",
        "m_kolleyet_el_zeraa",
        "m_mezallat",
        "m_khalafawy",
        "m_st_teresa",
        "m_rod_el_farag",
        "m_massara",
        "m_shohadaa",
        "m_attaba",
        "m_mohamed_naguib",
        "m_sadat",
        "m_opera",
        "m_dokki",
        "m_bohoth",
        "m_cairo_univ",
        "m_faisal",
        "m_giza",
        "m_omm_el_masryeen",
        "m_sakiat_mekki",
        "m_el_mounib"
    )

    private val line3TrunkIds = listOf(
        "m_adly_mansour",
        "m_haykestep",
        "m_omar_ibn_el_khattab",
        "m_qubaa",
        "m_hesham_barakat",
        "m_el_nozha",
        "m_el_shams_club",
        "m_alf_maskan",
        "m_heliopolis",
        "m_haroun",
        "m_al_ahram",
        "m_kolleyet_el_banat",
        "m_stadium",
        "m_fair_zone",
        "m_abbassiya",
        "m_abdou_pasha",
        "m_el_geish",
        "m_bab_el_shaariya",
        "m_attaba",
        "m_nasser",
        "m_maspero",
        "m_safaa_hegazy",
        "m_kit_kat"
    )

    private val line3NorthBranchIds = listOf(
        "m_kit_kat",
        "m_sudan",
        "m_imbaba",
        "m_el_bohy",
        "m_el_qawmia",
        "m_ring_road",
        "m_rod_el_farag_corr"
    )

    private val line3SouthBranchIds = listOf(
        "m_kit_kat",
        "m_tawfikeyya",
        "m_wadi_el_nile",
        "m_gamet_el_dowal",
        "m_boulak_el_dakrour",
        "m_cairo_univ"
    )

    val stationsMap: Map<String, MetroStation> = listOf(
        // Line 1
        st("m_new_el_marg", "المرج الجديدة", "New El-Marg", listOf(MetroLine.LINE_1), "بجوار محطة قطار 23 يوليو", "Adjacent to 23 July rail"),
        st("m_el_marg", "المرج", "El-Marg", listOf(MetroLine.LINE_1), "تبادل مع قطار شبين القناطر / 23 يوليو", "Connects to Shebeen / 23 July rail"),
        st("m_ezbet_el_nakhl", "عزبة النخل", "Ezbet El-Nakhl", listOf(MetroLine.LINE_1)),
        st("m_ain_shams", "عين شمس", "Ain Shams", listOf(MetroLine.LINE_1)),
        st("m_matareyya", "المطرية", "El-Matareyya", listOf(MetroLine.LINE_1)),
        st("m_helmeyet_el_zaytoun", "حلمية الزيتون", "Helmeyet El-Zaytoun", listOf(MetroLine.LINE_1)),
        st("m_hadayeq_el_zaitoun", "حدائق الزيتون", "Hadayeq El-Zaitoun", listOf(MetroLine.LINE_1)),
        st("m_saray_el_qobba", "سراي القبة", "Saray El-Qobba", listOf(MetroLine.LINE_1)),
        st("m_hammamat_el_qobba", "حمامات القبة", "Hammamat El-Qobba", listOf(MetroLine.LINE_1)),
        st("m_kobri_el_qobba", "كوبري القبة", "Kobri El-Qobba", listOf(MetroLine.LINE_1)),
        st("m_manshiet_el_sadr", "منشية الصدر", "Manshiet El-Sadr", listOf(MetroLine.LINE_1)),
        st("m_el_demerdash", "الدمرداش", "El-Demerdash", listOf(MetroLine.LINE_1)),
        st("m_ghamra", "غمرة", "Ghamra", listOf(MetroLine.LINE_1)),
        st("m_shohadaa", "الشهداء (رمسيس)", "Al-Shohadaa (Ramses)", listOf(MetroLine.LINE_1, MetroLine.LINE_2), "تبادل الخط الأول ↔ الخط الثاني", "L1 ↔ L2 Interchange"),
        st("m_orabi", "عرابي", "Orabi", listOf(MetroLine.LINE_1)),
        st("m_nasser", "جمال عبد الناصر", "Nasser", listOf(MetroLine.LINE_1, MetroLine.LINE_3), "تبادل الخط الأول ↔ الخط الثالث", "L1 ↔ L3 Interchange"),
        st("m_sadat", "السادات (التحرير)", "El-Sadat (Tahrir)", listOf(MetroLine.LINE_1, MetroLine.LINE_2), "تبادل الخط الأول ↔ الخط الثاني", "L1 ↔ L2 Interchange"),
        st("m_saad_zaghloul", "سعد زغلول", "Saad Zaghloul", listOf(MetroLine.LINE_1)),
        st("m_sayeda_zeinab", "السيدة زينب", "Sayeda Zainab", listOf(MetroLine.LINE_1)),
        st("m_el_malek_el_saleh", "الملك الصالح", "El-Malek El-Saleh", listOf(MetroLine.LINE_1)),
        st("m_mar_girgis", "مار جرجس", "Mar Girgis", listOf(MetroLine.LINE_1)),
        st("m_el_zahraa", "الزهراء", "El-Zahraa", listOf(MetroLine.LINE_1)),
        st("m_dar_el_salam", "دار السلام", "Dar El-Salam", listOf(MetroLine.LINE_1)),
        st("m_hadayek_el_maadi", "حدائق المعادي", "Hadayek El-Maadi", listOf(MetroLine.LINE_1)),
        st("m_el_maadi", "المعادي", "El-Maadi", listOf(MetroLine.LINE_1)),
        st("m_sakanat_el_maadi", "ثكنات المعادي", "Sakanat El-Maadi", listOf(MetroLine.LINE_1)),
        st("m_tura_el_balad", "طرة البلد", "Tura El-Balad", listOf(MetroLine.LINE_1)),
        st("m_kozzika", "كوتسيكا", "Kozzika", listOf(MetroLine.LINE_1)),
        st("m_tura_el_asmant", "طرة الأسمنت", "Tura El-Asmant", listOf(MetroLine.LINE_1)),
        st("m_el_maasara", "المعصرة", "El-Maasara", listOf(MetroLine.LINE_1)),
        st("m_hadayek_helwan", "حدائق حلوان", "Hadayek Helwan", listOf(MetroLine.LINE_1)),
        st("m_wadi_hof", "وادي حوف", "Wadi Hof", listOf(MetroLine.LINE_1)),
        st("m_helwan_univ", "جامعة حلوان", "Helwan University", listOf(MetroLine.LINE_1)),
        st("m_ain_helwan", "عين حلوان", "Ain Helwan", listOf(MetroLine.LINE_1)),
        st("m_helwan", "حلوان", "Helwan", listOf(MetroLine.LINE_1)),

        // Line 2
        st("m_shubra", "شبرا الخيمة", "Shubra El-Kheima", listOf(MetroLine.LINE_2)),
        st("m_kolleyet_el_zeraa", "كلية الزراعة", "Kolleyet El-Zeraa", listOf(MetroLine.LINE_2)),
        st("m_mezallat", "المظلات", "El-Mezallat", listOf(MetroLine.LINE_2)),
        st("m_khalafawy", "الخلفاوي", "El-Khalafawy", listOf(MetroLine.LINE_2)),
        st("m_st_teresa", "سانتا تريزا", "St. Teresa", listOf(MetroLine.LINE_2)),
        st("m_rod_el_farag", "روض الفرج", "Rod El-Farag", listOf(MetroLine.LINE_2)),
        st("m_massara", "مسرة", "Massara", listOf(MetroLine.LINE_2)),
        st("m_attaba", "العتبة", "Attaba", listOf(MetroLine.LINE_2, MetroLine.LINE_3), "تبادل الخط الثاني ↔ الخط الثالث", "L2 ↔ L3 Interchange"),
        st("m_mohamed_naguib", "محمد نجيب", "Mohamed Naguib", listOf(MetroLine.LINE_2)),
        st("m_opera", "الأوبرا", "Opera", listOf(MetroLine.LINE_2)),
        st("m_dokki", "الدقي", "Dokki", listOf(MetroLine.LINE_2)),
        st("m_bohoth", "البحوث", "El-Bohoth", listOf(MetroLine.LINE_2)),
        st("m_cairo_univ", "جامعة القاهرة", "Cairo University", listOf(MetroLine.LINE_2, MetroLine.LINE_3), "تبادل الخط الثاني ↔ الخط الثالث", "L2 ↔ L3 Interchange"),
        st("m_faisal", "فيصل", "Faisal", listOf(MetroLine.LINE_2)),
        st("m_giza", "الجيزة", "Giza", listOf(MetroLine.LINE_2)),
        st("m_omm_el_masryeen", "أم المصريين", "Omm El-Masryeen", listOf(MetroLine.LINE_2)),
        st("m_sakiat_mekki", "ساقية مكي", "Sakiat Mekki", listOf(MetroLine.LINE_2)),
        st("m_el_mounib", "المنيب", "El-Mounib", listOf(MetroLine.LINE_2)),

        // Line 3
        st("m_adly_mansour", "عدلي منصور", "Adly Mansour", listOf(MetroLine.LINE_3), "تبادل مع القطار الكهربائي الخفيف LRT", "LRT Interchange"),
        st("m_haykestep", "الهايكستب", "El-Haykestep", listOf(MetroLine.LINE_3)),
        st("m_omar_ibn_el_khattab", "عمر بن الخطاب", "Omar Ibn El-Khattab", listOf(MetroLine.LINE_3)),
        st("m_qubaa", "قباء", "Qubaa", listOf(MetroLine.LINE_3)),
        st("m_hesham_barakat", "هشام بركات", "Hesham Barakat", listOf(MetroLine.LINE_3)),
        st("m_el_nozha", "النزهة", "El-Nozha", listOf(MetroLine.LINE_3)),
        st("m_el_shams_club", "نادي الشمس", "El-Shams Club", listOf(MetroLine.LINE_3)),
        st("m_alf_maskan", "ألف مسكن", "Alf Maskan", listOf(MetroLine.LINE_3)),
        st("m_heliopolis", "هليوبوليس", "Heliopolis", listOf(MetroLine.LINE_3)),
        st("m_haroun", "هارون", "Haroun", listOf(MetroLine.LINE_3)),
        st("m_al_ahram", "الأهرام", "Al-Ahram", listOf(MetroLine.LINE_3)),
        st("m_kolleyet_el_banat", "كلية البنات", "Kolleyet El-Banat", listOf(MetroLine.LINE_3)),
        st("m_stadium", "الاستاد", "Stadium", listOf(MetroLine.LINE_3)),
        st("m_fair_zone", "أرض المعارض", "Fair Zone", listOf(MetroLine.LINE_3)),
        st("m_abbassiya", "العباسية", "Abbassiya", listOf(MetroLine.LINE_3)),
        st("m_abdou_pasha", "عبده باشا", "Abdou Pasha", listOf(MetroLine.LINE_3)),
        st("m_el_geish", "الجيش", "El-Geish", listOf(MetroLine.LINE_3)),
        st("m_bab_el_shaariya", "باب الشعرية", "Bab El-Shaariya", listOf(MetroLine.LINE_3)),
        st("m_maspero", "ماسبيرو", "Maspero", listOf(MetroLine.LINE_3)),
        st("m_safaa_hegazy", "صفاء حجازي (الزمالك)", "Safaa Hegazy (Zamalek)", listOf(MetroLine.LINE_3)),
        st("m_kit_kat", "الكيت كات", "Kit Kat", listOf(MetroLine.LINE_3), "محطة تفرع محور روض الفرج / جامعة القاهرة", "Line 3 Western Branch Fork"),
        // Line 3 North branch
        st("m_sudan", "السودان", "Sudan", listOf(MetroLine.LINE_3)),
        st("m_imbaba", "إمبابة", "Imbaba", listOf(MetroLine.LINE_3)),
        st("m_el_bohy", "البوهي", "El-Bohy", listOf(MetroLine.LINE_3)),
        st("m_el_qawmia", "القومية العربية", "El-Qawmia", listOf(MetroLine.LINE_3)),
        st("m_ring_road", "الطريق الدائري", "Ring Road", listOf(MetroLine.LINE_3)),
        st("m_rod_el_farag_corr", "محور روض الفرج", "Rod El-Farag Corr.", listOf(MetroLine.LINE_3)),
        // Line 3 South branch
        st("m_tawfikeyya", "التوفيقية", "Al-Tawfikeyya", listOf(MetroLine.LINE_3)),
        st("m_wadi_el_nile", "وادي النيل", "Wadi El-Nile", listOf(MetroLine.LINE_3)),
        st("m_gamet_el_dowal", "جامعة الدول العربية", "Gamet El-Dowal", listOf(MetroLine.LINE_3)),
        st("m_boulak_el_dakrour", "بولاق الدكرور", "Boulak El-Dakrour", listOf(MetroLine.LINE_3))
    ).associateBy { it.id }

    val allStations: List<MetroStation> = stationsMap.values.toList()

    fun getStationsForLine(line: MetroLine): List<MetroStation> {
        val ids = when (line) {
            MetroLine.LINE_1 -> line1OrderIds
            MetroLine.LINE_2 -> line2OrderIds
            MetroLine.LINE_3 -> line3TrunkIds +
                line3NorthBranchIds.drop(1) +
                line3SouthBranchIds.drop(1)
        }
        return ids.mapNotNull { stationsMap[it] }
    }

    internal fun getLineSegments(): List<Pair<MetroLineSegmentKey, List<String>>> = listOf(
        MetroLineSegmentKey(MetroLine.LINE_1, "L1") to line1OrderIds,
        MetroLineSegmentKey(MetroLine.LINE_2, "L2") to line2OrderIds,
        MetroLineSegmentKey(MetroLine.LINE_3, "L3_TRUNK") to line3TrunkIds,
        MetroLineSegmentKey(MetroLine.LINE_3, "L3_NORTH") to line3NorthBranchIds,
        MetroLineSegmentKey(MetroLine.LINE_3, "L3_SOUTH") to line3SouthBranchIds
    )

    fun calculateMetroFareEgp(stopCount: Int): Int {
        return when {
            stopCount <= 0 -> 0
            stopCount <= 9 -> 8
            stopCount <= 16 -> 10
            stopCount <= 23 -> 15
            else -> 20
        }
    }

    private fun st(
        id: String,
        ar: String,
        en: String,
        lines: List<MetroLine>,
        noteAr: String? = null,
        noteEn: String? = null
    ) = MetroStation(
        id = id,
        nameAr = ar,
        nameEn = en,
        lines = lines,
        isInterchange = lines.size > 1,
        transferNoteAr = noteAr,
        transferNoteEn = noteEn
    )
}

internal data class MetroLineSegmentKey(
    val metroLine: MetroLine,
    val branchId: String
)
