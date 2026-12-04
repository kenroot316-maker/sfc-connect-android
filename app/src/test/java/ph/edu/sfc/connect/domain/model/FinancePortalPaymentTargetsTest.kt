package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancePortalPaymentTargetsTest {
    @Test
    fun groupsLinesByAssessmentAndSumsOutstanding() {
        val targets = financePortalPaymentTargets(
            listOf(
                FinanceStatementItem("i1", "2026-2027", "Tuition", 1000.0, 200.0, 800.0, "a1"),
                FinanceStatementItem("i2", "2026-2027", "Miscellaneous", 300.0, 100.0, 200.0, "a1"),
                FinanceStatementItem("i3", "2025-2026", "Old fee", 500.0, 500.0, 0.0, "a2")
            )
        )
        assertEquals(1, targets.size)
        assertEquals("a1", targets.single().assessmentId)
        assertEquals("SY 2026-2027", targets.single().label)
        assertEquals(1000.0, targets.single().balance, 0.001)
    }

    @Test
    fun ignoresSettledAndUnlinkedLines() {
        val targets = financePortalPaymentTargets(
            listOf(
                FinanceStatementItem("i1", "2026-2027", "Settled", 100.0, 100.0, 0.0, "a1"),
                FinanceStatementItem("i2", "2026-2027", "Unlinked", 100.0, 0.0, 100.0, "")
            )
        )
        assertTrue(targets.isEmpty())
    }
}
