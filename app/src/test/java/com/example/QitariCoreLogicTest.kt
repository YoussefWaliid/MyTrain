package com.example

import com.example.data.repository.AppUpdateRepository
import com.example.model.Coords
import com.example.model.Station
import com.example.utils.ArabicTextUtils
import com.example.utils.GeoUtils
import com.example.utils.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QitariCoreLogicTest {

    @Test
    fun appUpdateVersionComparison_handlesIncrementalTags() {
        assertEquals(0, AppUpdateRepository.compareVersions("v1", "1.0"))
        assertTrue(AppUpdateRepository.compareVersions("v1.1", "1.0") > 0)
        assertTrue(AppUpdateRepository.compareVersions("v1.2", "1.1") > 0)
        assertTrue(AppUpdateRepository.compareVersions("v1.10", "1.2") > 0)
        assertTrue(AppUpdateRepository.compareVersions("v1.1", "1.2") < 0)
    }

    @Test
    fun arabicFuzzyMatch_ignoresTashkeelAndHamzaAndTehMarbuta() {
        assertTrue(ArabicTextUtils.fuzzyMatchStation("ابو زعبل", "أبو زعبل البلد", "Abu Zaabal"))
        assertTrue(ArabicTextUtils.fuzzyMatchStation("الخانكه", "الخانكة", "El-Khanka"))
        assertTrue(ArabicTextUtils.fuzzyMatchStation("منيه شبين", "منية شبين", "Minyat Shebeen"))
        assertTrue(ArabicTextUtils.fuzzyMatchStation("الْخَانْكَة", "الخانكة", "El-Khanka"))
        assertFalse(ArabicTextUtils.fuzzyMatchStation("طنطا", "شبين القناطر", "Shebeen"))
    }

    @Test
    fun sanitizeExternalText_stripsHtmlTags() {
        val dirty = "<script>alert('xss')</script>محطة <b>الخانكة</b>"
        assertEquals("alert('xss')محطة الخانكة", ArabicTextUtils.sanitizeExternalText(dirty))
    }

    @Test
    fun haversine_findsNearestStationAndGeofence() {
        val khanka = Station(
            id = "khanka",
            name = "الخانكة",
            nameEn = "El-Khanka",
            coords = Coords(30.2136, 31.4278),
            geofenceRadiusM = 190
        )
        val july23 = Station(
            id = "july_23",
            name = "23 يوليو",
            nameEn = "23 July",
            coords = Coords(30.1706, 31.3653),
            geofenceRadiusM = 180
        )

        val nearest = GeoUtils.findNearestStation(30.2140, 31.4280, listOf(july23, khanka))
        assertEquals("khanka", nearest?.station?.id)
        assertTrue(GeoUtils.isInsideGeofence(30.2140, 31.4280, khanka))
        assertFalse(GeoUtils.isInsideGeofence(30.2140, 31.4280, july23))
    }

    @Test
    fun timeUtils_durationAndFormatting() {
        assertEquals(75, TimeUtils.calculateDurationMinutes("05:45", "07:00"))
        assertEquals("1:15 م", TimeUtils.formatTo12Hour("13:15", isArabic = true))
        assertEquals("12:00 ص", TimeUtils.formatTo12Hour("00:00", isArabic = true))
    }
}
