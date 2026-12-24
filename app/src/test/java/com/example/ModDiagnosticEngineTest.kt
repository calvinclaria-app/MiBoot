package com.example

import com.example.core.model.VerificationStatus
import com.example.diagnostics.ModDiagnosticEngine
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ModDiagnosticEngineTest {

    @Test
    fun wofmixmC10AnalysisDoesNotFabricateDefinitiveCause() {
        val engine = ModDiagnosticEngine(RuntimeEnvironment.getApplication())
        val findings = engine.analyzeQuery("3.0.305.0.WOFMIXM.C10")
        assertTrue(findings.isNotEmpty())
        assertTrue(findings.any { it.status == VerificationStatus.UNKNOWN })
        assertTrue(findings.none { it.status == VerificationStatus.VERIFIED })
        assertTrue(findings.any { it.detail.contains("obsidian") || it.detail.contains("WOFMIXM.C10") })
    }

    @Test
    fun antiRollbackAndRemoteFailPatternsDetected() {
        val engine = ModDiagnosticEngine(RuntimeEnvironment.getApplication())
        val findings = engine.analyzeQuery("FAILED (remote: anti rollback check fail)")
        assertTrue(findings.any { it.title.contains("Anti-Rollback") })
        assertTrue(findings.any { it.title.contains("FAIL") })
    }
}
