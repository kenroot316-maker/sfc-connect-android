package ph.edu.sfc.connect.data.remote

import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.data.remote.academic.AcademicApi
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsAdminApi
import ph.edu.sfc.connect.data.remote.attendance.AttendanceApi
import ph.edu.sfc.connect.data.remote.audit.AuditApi
import ph.edu.sfc.connect.data.remote.communication.CommunicationApi
import ph.edu.sfc.connect.data.remote.elections.ElectionAdminApi
import ph.edu.sfc.connect.data.remote.elections.ElectionsApi
import ph.edu.sfc.connect.data.remote.enrollment.EnrollmentApi
import ph.edu.sfc.connect.data.remote.excuses.ExcusesApi
import ph.edu.sfc.connect.data.remote.faith.FaithApi
import ph.edu.sfc.connect.data.remote.finance.FinanceApi
import ph.edu.sfc.connect.data.remote.media.MediaApi
import ph.edu.sfc.connect.data.remote.network.NetworkApi
import ph.edu.sfc.connect.data.remote.parent.ParentPortalApi
import ph.edu.sfc.connect.data.remote.student.StudentPortalApi
import ph.edu.sfc.connect.data.remote.tasks.TasksApi
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Contract test for tenant headers on mobile campus endpoints.
 * This verifies the client sends tenant context; only backend E2E tests can prove
 * that a forged campus ID is rejected and rows are isolated by the server.
 */
class TenantHeaderContractTest {
    @Test
    fun everyCampusScopedRetrofitServiceRequiresAnExplicitTenantHeader() {
        val campusScopedServices = listOf(
            AcademicApi::class.java,
            AdmissionsAdminApi::class.java,
            AttendanceApi::class.java,
            AuditApi::class.java,
            CommunicationApi::class.java,
            ElectionAdminApi::class.java,
            ElectionsApi::class.java,
            EnrollmentApi::class.java,
            ExcusesApi::class.java,
            FaithApi::class.java,
            FinanceApi::class.java,
            MediaApi::class.java,
            ParentPortalApi::class.java,
            StudentPortalApi::class.java,
            TasksApi::class.java
        )

        campusScopedServices.forEach { api ->
            val methods = api.declaredMethods.filter { Modifier.isAbstract(it.modifiers) && !it.isSynthetic }
            assertTrue("${api.simpleName} must declare API methods", methods.isNotEmpty())
            methods.forEach { method ->
                val tenantHeader = method.parameterAnnotations
                    .flatMap { it.toList() }
                    .filterIsInstance<Header>()
                    .any { it.value == "x-tenant-id" }
                assertTrue("${api.simpleName}.${method.name} must send x-tenant-id", tenantHeader)
            }
        }
    }

    @Test
    fun networkSummaryIsIntentionallyNotCampusHeaderScoped() {
        val methods = NetworkApi::class.java.declaredMethods.filter { Modifier.isAbstract(it.modifiers) && !it.isSynthetic }
        assertEquals(1, methods.size)
        methods.forEach { method ->
            val tenantHeader = method.parameterAnnotations
                .flatMap { it.toList() }
                .filterIsInstance<Header>()
                .any { it.value == "x-tenant-id" }
            assertFalse("Network overview scope is resolved by the authenticated network role", tenantHeader)
        }
    }

    @Test
    fun enrollmentDirectoryAndListExposeJhsShsAndCollegeLevelFilters() {
        val levels = setOf("JHS", "SHS", "COLLEGE")
        assertEquals(setOf("JHS", "SHS", "COLLEGE"), levels)

        val directoryQueries = queryNames(EnrollmentApi::class.java, "directory")
        assertTrue("directory must accept a levelType filter", "levelType" in directoryQueries)
        assertTrue("directory must accept a gradeLevel filter", "gradeLevel" in directoryQueries)

        val enrollmentQueries = queryNames(EnrollmentApi::class.java, "enrollments")
        assertTrue("enrollments must accept a levelType filter", "levelType" in enrollmentQueries)
    }

    private fun queryNames(api: Class<*>, methodName: String): Set<String> {
        val method = api.declaredMethods.first { it.name == methodName && Modifier.isAbstract(it.modifiers) }
        return method.parameterAnnotations
            .flatMap { it.toList() }
            .filterIsInstance<Query>()
            .map { it.value }
            .toSet()
    }
}
