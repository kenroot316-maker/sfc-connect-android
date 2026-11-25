package ph.edu.sfc.connect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.data.remote.admissions.AdmissionApplicationPageDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionApplicationSummaryDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionWindowAdminDto

class AdmissionAdminDtoMappingTest {
    @Test
    fun queueMapsServerCountsAndApplicantIdentity() {
        val page = AdmissionApplicationPageDto(
            total = 18,
            items = listOf(
                AdmissionApplicationSummaryDto(
                    id = "app-1",
                    applicationNo = "AASS-2026-000001",
                    firstName = "Jamie",
                    lastName = "Reyes",
                    levelType = "SHS",
                    gradeLevel = "G11",
                    program = "STEM",
                    applicantType = "NEW_STUDENT",
                    status = "UNDER_REVIEW",
                    submittedAt = "2026-11-24T03:00:00.000Z",
                    docsReceived = 2,
                    docsTotal = 4
                )
            )
        ).toDomain()

        assertEquals(18, page.total)
        assertEquals("AASS-2026-000001", page.items.single().applicationNo)
        assertEquals(2, page.items.single().docsReceived)
        assertEquals(4, page.items.single().docsTotal)
    }

    @Test
    fun windowKeepsNullSubmissionCapAsUncapped() {
        val window = AdmissionWindowAdminDto(
            id = "window-1",
            name = "SY 2027-2028 Intake",
            status = "OPEN",
            opensAt = "2026-11-01T00:00:00.000Z",
            closesAt = "2027-01-31T23:59:00.000Z",
            levelTypes = listOf("JHS", "SHS", "COLLEGE"),
            academicYearId = null,
            academicYearCode = null,
            blurb = null,
            submissionCap = null,
            submissions = 0,
            privacyNoticeVersion = "v1",
            documentsDeleteAfterDays = 30,
            campusCode = "SFC-CODE"
        ).toDomain()

        assertNull(window.submissionCap)
        assertEquals("SFC-CODE", window.campusCode)
        assertEquals(0, window.submissions)
    }
}
