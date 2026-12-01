package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.TimetableRepository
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
    }
}
