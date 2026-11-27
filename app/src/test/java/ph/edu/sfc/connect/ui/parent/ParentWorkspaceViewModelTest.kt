package ph.edu.sfc.connect.ui.parent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.domain.model.ParentAssessment
import ph.edu.sfc.connect.domain.model.ParentAssessmentItem

class ParentWorkspaceViewModelTest {
    @Test fun unconfiguredParentDoesNotInventChildren() {
        val vm = ParentWorkspaceViewModel(repository = null, role = "PARENT")
        vm.refresh()
        val state = vm.uiState.value
        assertFalse(state.isConfigured)
        assertTrue(state.children.isEmpty())
        assertTrue(state.selectedChild == null)
        assertTrue(state.errorMessage?.contains("approved school API") == true)
    }

    @Test fun nonParentCannotUseFamilyWorkspace() {
        val vm = ParentWorkspaceViewModel(repository = null, role = "STUDENT")
        vm.refresh()
        assertTrue(vm.uiState.value.children.isEmpty())
        assertTrue(vm.uiState.value.errorMessage?.contains("only to parent") == true)
    }

    @Test fun paymentInputRequiresAValidAssessmentAmountAndDemoMethod() {
        val assessment = ParentAssessment(
            academicYearCode = "AY 2026-2027",
            total = 1000.0,
            paid = 250.0,
            balance = 750.0,
            items = listOf(ParentAssessmentItem("Tuition", 1000.0)),
            id = "assessment-1"
        )
        assertTrue(validateParentPaymentInput(assessment, "100.00", "GCASH") == null)
        assertTrue(validateParentPaymentInput(assessment, "750.01", "MAYA") != null)
        assertTrue(validateParentPaymentInput(assessment, "0", "GCASH") != null)
        assertTrue(validateParentPaymentInput(assessment, "10.001", "GCASH") != null)
        assertTrue(validateParentPaymentInput(assessment, "10", "CASH") != null)
        assertTrue(validateParentPaymentInput(assessment.copy(id = null), "10", "GCASH") != null)
    }
}
