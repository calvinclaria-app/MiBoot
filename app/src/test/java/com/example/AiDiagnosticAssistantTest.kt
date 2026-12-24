package com.example

import com.example.diagnostics.DiagnosticSymptom
import com.example.diagnostics.LocalDiagnosticAssistant
import com.example.diagnostics.MiFlashErrorCode
import com.example.diagnostics.RemoteAiDiagnosticAssistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDiagnosticAssistantTest {

    private val local = LocalDiagnosticAssistant()

    @Test
    fun coversAllThirteenSymptomsHonestly() {
        assertEquals(13, DiagnosticSymptom.entries.size)
        DiagnosticSymptom.entries.forEach { symptom ->
            val res = local.analyzeSymptom(symptom)
            assertFalse(res.isRemoteLlm)
            assertFalse(res.canOverrideSafetyGates())
            assertTrue(res.possibleCauses.isNotEmpty())
            assertTrue(res.safeUserChecks.isNotEmpty())
            assertTrue(res.riskyActionsToAvoid.isNotEmpty())
        }
    }

    @Test
    fun coversAllSixteenMiFlashErrorCodesAndCannotOverrideGates() {
        assertEquals(16, MiFlashErrorCode.entries.size)
        MiFlashErrorCode.entries.forEach { code ->
            val res = local.analyzeMiFlashError(code.code, "raw detail")
            assertFalse(res.isRemoteLlm)
            assertFalse(res.canOverrideSafetyGates())
            assertTrue(res.symptomTitle.contains(code.code))
        }
    }

    @Test
    fun displaySensorAndFingerprintIncludeCalibrationLimitationNotice() {
        listOf(
            DiagnosticSymptom.TOUCH_DEAD_ZONES,
            DiagnosticSymptom.GHOST_TOUCH,
            DiagnosticSymptom.DISPLAY_COLOR_UNIFORMITY,
            DiagnosticSymptom.PROXIMITY_SENSOR,
            DiagnosticSymptom.MOTION_SENSORS,
            DiagnosticSymptom.FINGERPRINT
        ).forEach { symptom ->
            val res = local.analyzeSymptom(symptom)
            assertNotNull(res.calibrationNotice)
            assertTrue(res.calibrationNotice!!.contains("kalibrasyon", ignoreCase = true))
        }
    }

    @Test
    fun remoteAdapterFallsBackHonestlyWhenUnconfigured() {
        val remote = RemoteAiDiagnosticAssistant(endpointConfigured = false)
        assertFalse(remote.isRemoteProviderConfigured)
        assertTrue(remote.statusBannerTr.contains("bağlı değil", ignoreCase = true))
        val res = remote.analyzeSymptom(DiagnosticSymptom.USB_OTG)
        assertFalse(res.isRemoteLlm)
        assertFalse(res.canOverrideSafetyGates())
    }
}
