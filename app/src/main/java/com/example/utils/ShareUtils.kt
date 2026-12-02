package com.example.utils

import android.content.Context
import android.content.Intent
import com.example.model.JourneyLeg
import com.example.model.MultimodalJourneyOption
import com.example.model.TrainServiceSpeed
import com.example.model.TripSearchResult

object ShareUtils {

    fun buildTripShareText(trip: TripSearchResult, isArabic: Boolean): String {
        val depFormatted = TimeUtils.formatTo12Hour(trip.depTime, isArabic)
        val arrFormatted = TimeUtils.formatTo12Hour(trip.arrTime, isArabic)
        val durationFormatted = TimeUtils.formatDuration(trip.durationMinutes, isArabic)
        return if (isArabic) {
            val speedLabel = if (trip.serviceSpeed == TrainServiceSpeed.EXPRESS) "سريع" else "عادي"
            """
            🚂 قطاري - دليل خط 23 يوليو / شبين القناطر
            
            رحلة من ${trip.startStation.name} إلى ${trip.endStation.name}
            • قطار رقم: ${trip.trainId} ($speedLabel)
            • القيام: $depFormatted
            • الوصول: $arrFormatted
            • المدة: $durationFormatted (${trip.stopCount} محطات)
            • التذكرة التقديرية: ${trip.fareEgp} جنيه
            """.trimIndent()
        } else {
            val speedLabel = if (trip.serviceSpeed == TrainServiceSpeed.EXPRESS) "Express" else "Local"
            """
            🚂 Qitari - 23 July / Shebeen El-Qanater Line
            
            Trip: ${trip.startStation.nameEn} → ${trip.endStation.nameEn}
            • Train #${trip.trainId} ($speedLabel)
            • Departure: $depFormatted
            • Arrival: $arrFormatted
            • Duration: $durationFormatted (${trip.stopCount} stops)
            • Est. Fare: ${trip.fareEgp} EGP
            """.trimIndent()
        }
    }

    fun buildMultimodalShareText(journey: MultimodalJourneyOption, isArabic: Boolean): String {
        val depFormatted = TimeUtils.formatTo12Hour(journey.depTime24, isArabic)
        val arrFormatted = TimeUtils.formatTo12Hour(journey.arrTime24, isArabic)
        val durFormatted = TimeUtils.formatDuration(journey.totalDurationMinutes, isArabic)
        val stepsText = journey.legs.mapIndexed { idx, leg ->
            when (leg) {
                is JourneyLeg.RailLeg -> if (isArabic) {
                    "${idx + 1}. 🚂 قطار ${leg.trainId}: من ${leg.startStation.name} إلى ${leg.endStation.name} (${TimeUtils.formatTo12Hour(leg.depTime24, true)} ← ${TimeUtils.formatTo12Hour(leg.arrTime24, true)} • ${leg.durationMinutes} د)"
                } else {
                    "${idx + 1}. 🚂 Train #${leg.trainId}: ${leg.startStation.nameEn} → ${leg.endStation.nameEn} (${TimeUtils.formatTo12Hour(leg.depTime24, false)} → ${TimeUtils.formatTo12Hour(leg.arrTime24, false)} • ${leg.durationMinutes}m)"
                }
                is JourneyLeg.TransferLeg -> if (isArabic) {
                    "${idx + 1}. 🔄 ${leg.titleAr} (~${leg.durationMinutes} د)"
                } else {
                    "${idx + 1}. 🔄 ${leg.titleEn} (~${leg.durationMinutes}m)"
                }
                is JourneyLeg.MetroLeg -> if (isArabic) {
                    "${idx + 1}. 🚇 ${leg.line.nameAr}: من ${leg.startStation.nameAr} إلى ${leg.endStation.nameAr} (${leg.stopCount} محطة • ${leg.durationMinutes} د)"
                } else {
                    "${idx + 1}. 🚇 ${leg.line.nameEn}: ${leg.startStation.nameEn} → ${leg.endStation.nameEn} (${leg.stopCount} stops • ${leg.durationMinutes}m)"
                }
            }
        }.joinToString("\n")

        return if (isArabic) {
            """
            🚇 قطاري - خطة رحلة القطار والمترو
            من ${journey.originNameAr} إلى ${journey.destinationNameAr}
            • القيام: $depFormatted | الوصول: $arrFormatted
            • إجمالي الوقت: $durFormatted
            • إجمالي التذاكر: ${journey.totalFareEgp} ج.م
            
            الخطوات:
            $stepsText
            """.trimIndent()
        } else {
            """
            🚇 Qitari - Train & Metro Journey Plan
            ${journey.originNameEn} → ${journey.destinationNameEn}
            • Departure: $depFormatted | Arrival: $arrFormatted
            • Total Time: $durFormatted
            • Est. Total Fare: ${journey.totalFareEgp} EGP
            
            Steps:
            $stepsText
            """.trimIndent()
        }
    }

    fun shareTrip(context: Context, trip: TripSearchResult, isArabic: Boolean, preferWhatsApp: Boolean = false) {
        sharePlainText(context, buildTripShareText(trip, isArabic), isArabic, preferWhatsApp)
    }

    fun shareMultimodalJourney(context: Context, journey: MultimodalJourneyOption, isArabic: Boolean) {
        sharePlainText(context, buildMultimodalShareText(journey, isArabic), isArabic, preferWhatsApp = false)
    }

    private fun sharePlainText(context: Context, text: String, isArabic: Boolean, preferWhatsApp: Boolean) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
        }
        try {
            if (preferWhatsApp) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(
                    intent,
                    if (isArabic) "مشاركة تفاصيل الرحلة" else "Share Trip Details"
                )
                context.startActivity(chooser)
            }
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(
                Intent.createChooser(
                    fallback,
                    if (isArabic) "مشاركة تفاصيل الرحلة" else "Share Trip Details"
                )
            )
        }
    }
}
