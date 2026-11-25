package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicantReviewSummaryBuilderTest {
    @Test
    fun buildsAllFiveReviewGroupsInStableOrder() {
        val groups = ApplicantReviewSummaryBuilder.build(ApplicantDraftValues())
        assertEquals(
            listOf(
                "Academic placement",
                "Learner details",
                "Home address",
                "Parent / guardian",
                "Previous school"
            ),
            groups.map { it.title }
        )
    }

    @Test
    fun includesEveryDraftFieldAndPreservesBlankValues() {
        val values = ApplicantDraftValues(
            applicantType = "NEW_STUDENT",
            levelType = "JHS",
            gradeLevel = "G7",
            program = "Program",
            track = "Track",
            alternateProgram = "Alternate",
            department = "Department",
            priorStrand = "Prior strand",
            firstName = "First",
            lastName = "Last",
            middleName = "Middle",
            sex = "Female",
            birthDate = "2008-01-02",
            birthPlace = "Birth place",
            nationality = "Filipino",
            religion = "",
            lrn = "123456789012",
            addressStreet = "Street",
            addressBarangay = "Barangay",
            addressCity = "City",
            addressProvince = "Province",
            guardianName = "Guardian",
            guardianRelation = "Parent",
            guardianPhone = "09123456789",
            guardianEmail = "guardian@example.edu",
            previousSchool = "Previous school",
            previousSchoolAddress = "School address",
            lastGradeCompleted = "Grade 6"
        )

        val groups = ApplicantReviewSummaryBuilder.build(values)
        val fields = groups.flatMap { it.fields }
        assertEquals(28, fields.size)
        assertTrue(fields.any { it.label == "Religion (optional)" && it.value.isEmpty() })
        assertTrue(fields.any { it.label == "First name" && it.value == "First" })
        assertTrue(fields.any { it.label == "Previous school address" && it.value == "School address" })
    }
}
