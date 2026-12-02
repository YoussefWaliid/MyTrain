package com.example.model

import androidx.compose.ui.graphics.Color

enum class MetroLine(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val shortNameAr: String,
    val shortNameEn: String,
    val terminalDescAr: String,
    val terminalDescEn: String,
    val colorHex: Long
) {
    LINE_1(
        id = "line_1",
        nameAr = "الخط الأول (الأزرق)",
        nameEn = "Line 1 (Blue)",
        shortNameAr = "الخط 1",
        shortNameEn = "L1",
        terminalDescAr = "المرج الجديدة ↔ حلوان",
        terminalDescEn = "New El-Marg ↔ Helwan",
        colorHex = 0xFF0284C7
    ),
    LINE_2(
        id = "line_2",
        nameAr = "الخط الثاني (الأحمر)",
        nameEn = "Line 2 (Red)",
        shortNameAr = "الخط 2",
        shortNameEn = "L2",
        terminalDescAr = "شبرا الخيمة ↔ المنيب",
        terminalDescEn = "Shubra El-Kheima ↔ El-Mounib",
        colorHex = 0xFFDC2626
    ),
    LINE_3(
        id = "line_3",
        nameAr = "الخط الثالث (الأخضر)",
        nameEn = "Line 3 (Green)",
        shortNameAr = "الخط 3",
        shortNameEn = "L3",
        terminalDescAr = "عدلي منصور ↔ محور روض الفرج / جامعة القاهرة",
        terminalDescEn = "Adly Mansour ↔ Rod El-Farag / Cairo Univ.",
        colorHex = 0xFF059669
    );

    val composeColor: Color get() = Color(colorHex)
}

enum class TransitNodeCategory {
    RAIL_STATION,
    METRO_STATION
}

data class UnifiedStationOption(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val category: TransitNodeCategory,
    val metroLines: List<MetroLine> = emptyList(),
    val subtitleAr: String = "",
    val subtitleEn: String = ""
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

data class MetroStation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val lines: List<MetroLine>,
    val isInterchange: Boolean = lines.size > 1,
    val transferNoteAr: String? = null,
    val transferNoteEn: String? = null
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

sealed interface JourneyLeg {
    val durationMinutes: Int
    val fromNameAr: String
    val fromNameEn: String
    val toNameAr: String
    val toNameEn: String

    data class RailLeg(
        val trainId: String,
        val serviceSpeed: TrainServiceSpeed,
        val startStation: Station,
        val endStation: Station,
        val depTime24: String,
        val arrTime24: String,
        override val durationMinutes: Int,
        val stopCount: Int,
        val fareEgp: Int,
        val stationsPassed: List<Station>
    ) : JourneyLeg {
        override val fromNameAr: String get() = startStation.name
        override val fromNameEn: String get() = startStation.nameEn
        override val toNameAr: String get() = endStation.name
        override val toNameEn: String get() = endStation.nameEn
    }

    data class TransferLeg(
        val titleAr: String,
        val titleEn: String,
        val detailAr: String,
        val detailEn: String,
        override val durationMinutes: Int,
        override val fromNameAr: String,
        override val fromNameEn: String,
        override val toNameAr: String,
        override val toNameEn: String
    ) : JourneyLeg

    data class MetroLeg(
        val line: MetroLine,
        val directionLabelAr: String,
        val directionLabelEn: String,
        val startStation: MetroStation,
        val endStation: MetroStation,
        val stops: List<MetroStation>,
        val depTime24: String?,
        val arrTime24: String?,
        override val durationMinutes: Int
    ) : JourneyLeg {
        val stopCount: Int get() = (stops.size - 1).coerceAtLeast(0)
        override val fromNameAr: String get() = startStation.nameAr
        override val fromNameEn: String get() = startStation.nameEn
        override val toNameAr: String get() = endStation.nameAr
        override val toNameEn: String get() = endStation.nameEn
    }
}

data class MultimodalJourneyOption(
    val id: String,
    val originNameAr: String,
    val originNameEn: String,
    val destinationNameAr: String,
    val destinationNameEn: String,
    val depTime24: String,
    val arrTime24: String,
    val totalDurationMinutes: Int,
    val railFareEgp: Int,
    val metroFareEgp: Int,
    val totalFareEgp: Int,
    val totalMetroStops: Int,
    val transferCount: Int,
    val legs: List<JourneyLeg>,
    val isUpcomingToday: Boolean = true,
    val minutesUntilDeparture: Int = 0
)
