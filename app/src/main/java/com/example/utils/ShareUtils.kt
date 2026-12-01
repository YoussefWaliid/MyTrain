package com.example.utils

import android.content.Context
import android.content.Intent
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

    fun shareTrip(context: Context, trip: TripSearchResult, isArabic: Boolean, preferWhatsApp: Boolean = false) {
        val text = buildTripShareText(trip, isArabic)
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
            // Fallback to generic chooser if WhatsApp is not installed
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
