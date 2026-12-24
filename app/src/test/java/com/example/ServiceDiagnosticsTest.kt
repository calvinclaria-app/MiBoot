package com.example

import com.example.core.AppConstants
import com.example.services.ServiceCategoryId
import com.example.services.ServiceStatusMapper
import com.example.services.ServiceTestResult
import com.example.services.ServiceTestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ServiceDiagnosticsTest {

    @Test
    fun servicesHubDefinesAllThirteenCategories() {
        assertEquals(13, ServiceCategoryId.entries.size)
        assertEquals(13, ServiceCategoryId.entries.map { it.routeSlug }.toSet().size)
    }

    @Test
    fun statusMapperNeverConvertsUnknownToPass() {
        assertEquals(
            ServiceTestStatus.UNKNOWN,
            ServiceStatusMapper.statusFromNullableMeasurement(hasRealMeasurement = false, isHealthy = true)
        )
        assertNotEquals(
            ServiceTestStatus.PASS,
            ServiceStatusMapper.statusFromNullableMeasurement(hasRealMeasurement = false, isHealthy = null)
        )
        assertEquals(
            ServiceTestStatus.WARNING,
            ServiceStatusMapper.statusFromNullableMeasurement(hasRealMeasurement = true, isHealthy = null)
        )
        assertEquals(
            ServiceTestStatus.PASS,
            ServiceStatusMapper.statusFromNullableMeasurement(hasRealMeasurement = true, isHealthy = true)
        )
        assertEquals(
            ServiceTestStatus.FAIL,
            ServiceStatusMapper.statusFromNullableMeasurement(hasRealMeasurement = true, isHealthy = false)
        )
    }

    @Test
    fun summaryCountsMatchEachStatusBucket() {
        val sample = listOf(
            ServiceTestResult("1", ServiceCategoryId.OFFLINE_REPORT, "A", ServiceTestStatus.PASS, 1, "src", "ok", "none"),
            ServiceTestResult("2", ServiceCategoryId.SIM_NETWORK, "B", ServiceTestStatus.WARNING, 1, "src", "warn", "check"),
            ServiceTestResult("3", ServiceCategoryId.PLAY_SERVICES, "C", ServiceTestStatus.FAIL, 1, "src", "fail", "fix"),
            ServiceTestResult("4", ServiceCategoryId.WIFI_ADB, "D", ServiceTestStatus.UNKNOWN, 1, "src", "unk", "retry")
        )
        val summary = ServiceStatusMapper.summarize(sample)
        assertEquals(1, summary.passCount)
        assertEquals(1, summary.warningCount)
        assertEquals(1, summary.failCount)
        assertEquals(1, summary.unknownCount)
        assertEquals(4, summary.total)
    }

    @Test
    fun appDisplayNameReflectsServiceSuiteBranding() {
        assertEquals("MiGoat Service Suite", AppConstants.APP_DISPLAY_NAME)
        assertEquals("https://github.com/calvinclaria-app/MiBoot", AppConstants.OPEN_SOURCE_REPO_URL)
    }
}
