package ph.edu.sfc.connect.ui.admin.governance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminGovernanceViewModelTest {
    @Test
    fun superAdminCanViewNetworkCampusesAndAuditAndEditCampus() {
        val vm = AdminGovernanceViewModel(repository = null, role = "SUPER_ADMIN", ownCampusId = null)

        assertTrue(vm.canViewNetwork)
        assertTrue(vm.canViewCampusDirectory)
        assertTrue(vm.canEditCampus)
        assertTrue(vm.canViewAudit)
        assertTrue(vm.canFilterAuditByCampus)
    }

    @Test
    fun hrOfficerHasNetworkReadAccessButCannotEditCampus() {
        val vm = AdminGovernanceViewModel(repository = null, role = "HR_OFFICER", ownCampusId = null)

        assertTrue(vm.canViewNetwork)
        assertTrue(vm.canViewCampusDirectory)
        assertFalse(vm.canEditCampus)
        assertTrue(vm.canViewAudit)
    }

    @Test
    fun campusAdminIsLimitedToOwnCampusAndCannotUseNetworkSummary() {
        val vm = AdminGovernanceViewModel(repository = null, role = "CAMPUS_ADMIN", ownCampusId = "campus-7")

        assertFalse(vm.canViewNetwork)
        assertFalse(vm.canViewCampusDirectory)
        assertTrue(vm.canViewOwnCampus)
        assertFalse(vm.canEditCampus)
        assertTrue(vm.canViewAudit)
        assertFalse(vm.canFilterAuditByCampus)

        vm.openCampus("campus-8")
        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun principalGetsAuditAccessOnly() {
        val vm = AdminGovernanceViewModel(repository = null, role = "PRINCIPAL", ownCampusId = "campus-7")

        assertFalse(vm.canViewNetwork)
        assertFalse(vm.canViewCampusDirectory)
        assertFalse(vm.canViewOwnCampus)
        assertFalse(vm.canEditCampus)
        assertTrue(vm.canViewAudit)
    }

    @Test
    fun unsupportedRoleCannotOpenGovernanceData() {
        val vm = AdminGovernanceViewModel(repository = null, role = "STUDENT", ownCampusId = null)

        assertFalse(vm.canViewNetwork)
        assertFalse(vm.canViewCampusDirectory)
        assertFalse(vm.canViewAudit)
        vm.refresh()
        assertNotNull(vm.uiState.value.errorMessage)
    }
}
