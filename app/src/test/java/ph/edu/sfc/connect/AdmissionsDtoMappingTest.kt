package ph.edu.sfc.connect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ph.edu.sfc.connect.data.remote.admissions.AdmissionCampusDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionStatusDocumentDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionLandingDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionNextWindowDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionRequirementDto
import ph.edu.sfc.connect.data.remote.admissions.AdmissionWindowDto
import ph.edu.sfc.connect.data.remote.admissions.ApplicantLearnerDto
import ph.edu.sfc.connect.data.remote.admissions.ApplicantStatusDto

class AdmissionsDtoMappingTest {
    @Test
    fun landingMapsCampusWindowAndRequirementsWithoutInventingDates() {
        val landing = AdmissionLandingDto(
            campus = AdmissionCampusDto(
                name = "Saint Francis College",
                code = "SFC-OPEN",
                slug = "sfc",
                intro = null,
                levelTypes = listOf("JHS", "SHS", "COLLEGE"),
                bannerUrl = null
            ),
            window = AdmissionWindowDto(
                id = "window-1",
                name = "2027 Intake",
                state = "OPEN",
                opensAt = "2026-11-01T00:00:00.000Z",
                closesAt = "2027-01-31T23:59:00.000Z",
                blurb = "Applications are open.",
                bannerUrl = null,
                levelTypes = listOf("JHS", "SHS", "COLLEGE"),
                privacyNoticeVersion = "1",
                documentsDeleteAfterDays = 365
            ),
            nextWindow = AdmissionNextWindowDto("Next Intake", "2027-06-01T00:00:00.000Z"),
            requirements = listOf(
                AdmissionRequirementDto(
                    code = "BIRTH_CERT",
                    label = "Birth certificate",
                    description = null,
                    guidance = "Upload a clear scan.",
                    mode = "UPLOAD",
                    required = true,
                    order = 1,
                    levelTypes = listOf("JHS"),
                    applicantTypes = emptyList()
                )
            )
        ).toDomain()

        assertEquals("Saint Francis College", landing.campus.name)
        assertEquals(listOf("JHS", "SHS", "COLLEGE"), landing.campus.levelTypes)
        assertEquals("OPEN", landing.window?.state)
        assertEquals("2027-01-31T23:59:00.000Z", landing.window?.closesAt)
        assertEquals("Birth certificate", landing.requirements.single().label)
        assertEquals("Next Intake", landing.nextWindowName)
    }

    @Test
    fun applicantStatusMapsServerNextActionAndPrivateReviewNote() {
        val status = ApplicantStatusDto(
            reference = "AASS-2026-000001",
            applicationNo = "AASS-2026-000001",
            status = "NEEDS_DOCUMENTS",
            levelType = "SHS",
            gradeLevel = "G11",
            program = "STEM",
            track = "ACADEMIC",
            applicantType = "NEW_STUDENT",
            learner = ApplicantLearnerDto(
                fullName = "Sample Applicant",
                levelType = "SHS",
                gradeLevel = "G11",
                program = "STEM",
                applicantType = "NEW_STUDENT"
            ),
            submittedAt = "2026-11-20T10:00:00.000Z",
            decisionNote = null,
            campus = ph.edu.sfc.connect.data.remote.admissions.AdmissionApplicantCampusDto(
                name = "Saint Francis College",
                code = "SFC-OPEN"
            ),
            documentsDeleteAfter = null,
            documents = listOf(
                AdmissionStatusDocumentDto(
                    code = "REPORT_CARD",
                    label = "Report card",
                    description = null,
                    mode = "UPLOAD",
                    required = true,
                    guidance = null,
                    order = 1,
                    status = "REJECTED",
                    deferredUntil = null,
                    reviewerNote = "Please upload a clearer copy.",
                    filename = "report.pdf",
                    byteSize = 1024L,
                    documentUrl = "https://signed.example.test/document",
                    id = "document-1",
                    requirementId = "requirement-1",
                    receivedAt = "2026-11-20T09:00:00.000Z"
                )
            ),
            nextAction = "Upload or defer the requested document.",
            exam = null
        ).toDomain()

        assertEquals("AASS-2026-000001", status.reference)
        assertEquals("Sample Applicant", status.learnerName)
        assertEquals("NEEDS_DOCUMENTS", status.status)
        assertEquals("Upload or defer the requested document.", status.nextAction)
        assertEquals("Please upload a clearer copy.", status.documents.single().reviewerNote)
        assertEquals("report.pdf", status.documents.single().fileName)
        assertEquals(1024L, status.documents.single().byteSize)
        assertEquals("2026-11-20T09:00:00.000Z", status.documents.single().receivedAt)
    }
}
