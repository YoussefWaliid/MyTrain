package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.metro.MultimodalRoutePlanner
import com.example.data.repository.TimetableRepository
import com.example.model.JourneyLeg
import com.example.model.MetroLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("قطاري", appName)
    }

    @Test
    fun `timetable repository loads bundled json and searches trips`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TimetableRepository(context)
        val bundle = repo.timetable.value
        assertEquals(13, bundle.stations.size)
        assertEquals(28, bundle.trains.size)

        val trips = repo.searchTrips(
            startStationId = "july_23",
            endStationId = "shebeen_qanater",
            upcomingOnly = false
        )
        assertEquals(14, trips.size)
        assertTrue(trips.all { it.fareEgp == 10 })

        val abuZaabal = bundle.stations.first { it.id == "abu_zaabal_balad" }
        assertEquals(30.2497, abuZaabal.coords.lat, 0.005)
        assertEquals(31.3553, abuZaabal.coords.lng, 0.005)
    }

    @Test
    fun `stale override file is replaced when bundled version is newer`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val overrideFile = java.io.File(context.filesDir, "timetable_override.json")
        try {
            val bundledRaw = context.assets.open("timetable_v1.json").bufferedReader().use { it.readText() }
            val staleRaw = bundledRaw
                .replace("\"version\": \"1.2.0\"", "\"version\": \"1.0.0\"")
                .replace("31.3553", "31.4642")
            overrideFile.writeText(staleRaw)

            val repo = TimetableRepository(context)
            val abuZaabal = repo.timetable.value.stations.first { it.id == "abu_zaabal_balad" }
            assertEquals("1.2.0", repo.timetable.value.version)
            assertEquals(31.3553, abuZaabal.coords.lng, 0.001)
            assertTrue(!overrideFile.exists())
        } finally {
            overrideFile.delete()
        }
    }

    @Test
    fun `multimodal planner builds Abu Zaabal to Dokki and reverse routes accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TimetableRepository(context)

        // Official offline map PDF exists and is non-empty
        val pdfBytes = context.assets.open("cairo_metro_official_map.pdf").use { it.readBytes() }
        assertTrue("Official PDF map asset must be bundled", pdfBytes.size > 100_000)

        // Train -> Metro: Abu Zaabal -> Dokki
        val abuToDokki = MultimodalRoutePlanner.planJourney(
            originId = "abu_zaabal_balad",
            destinationId = "m_dokki",
            timetableRepo = repo,
            nowMinutes = 7 * 60,
            upcomingOnly = true
        )
        assertTrue(abuToDokki.isNotEmpty())
        val first = abuToDokki.first()
        assertTrue(first.legs.first() is JourneyLeg.RailLeg)
        assertTrue(first.legs.any { it is JourneyLeg.TransferLeg })
        val metroLegs = first.legs.filterIsInstance<JourneyLeg.MetroLeg>()
        assertEquals(2, metroLegs.size)
        assertEquals(MetroLine.LINE_1, metroLegs[0].line)
        assertEquals(MetroLine.LINE_2, metroLegs[1].line)
        assertTrue(metroLegs[0].endStation.id in setOf("m_shohadaa", "m_sadat"))
        assertEquals("m_dokki", metroLegs[1].endStation.id)
        assertEquals(15, first.metroFareEgp)
        assertTrue(first.totalDurationMinutes > 50)

        // Reverse: Dokki (Metro) -> Abu Zaabal (Train)
        val dokkiToAbu = MultimodalRoutePlanner.planJourney(
            originId = "m_dokki",
            destinationId = "abu_zaabal_balad",
            timetableRepo = repo,
            nowMinutes = 10 * 60,
            upcomingOnly = true
        )
        assertTrue(dokkiToAbu.isNotEmpty())
        assertTrue(dokkiToAbu.first().legs.first() is JourneyLeg.MetroLeg)
        assertTrue(dokkiToAbu.first().legs.last() is JourneyLeg.RailLeg)

        // Metro -> Metro across Line 3 branches via Kit Kat
        val branchTrip = MultimodalRoutePlanner.planJourney(
            originId = "m_imbaba",
            destinationId = "m_wadi_el_nile",
            timetableRepo = repo,
            nowMinutes = 9 * 60,
            upcomingOnly = true
        )
        assertTrue(branchTrip.isNotEmpty())
        assertEquals(8, branchTrip.first().metroFareEgp)
    }
}
