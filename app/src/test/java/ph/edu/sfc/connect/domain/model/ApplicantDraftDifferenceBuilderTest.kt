package ph.edu.sfc.connect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicantDraftDifferenceBuilderTest {
    @Test
    fun identicalDraftsHaveNoDifferences() {
        val values = ApplicantDraftValues(
            firstName = "Alex",
            lastName = "Sample",
            levelType = "JHS"
        )
        assertTrue(ApplicantDraftDifferenceBuilder.build(values, values).isEmpty())
    }

    @Test
    fun identifiesSingleFieldDifference() {
        val local = ApplicantDraftValues(firstName = "Alex")
        val server = ApplicantDraftValues(firstName = "Alexander")

        assertEquals(
            listOf(ApplicantDraftDifference("First name", "Alex", "Alexander")),
            ApplicantDraftDifferenceBuilder.build(local, server)
        )
    }

    @Test
    fun reportsBlankVersusPopulatedValuesExplicitly() {
        val local = ApplicantDraftValues(guardianEmail = "")
        val server = ApplicantDraftValues(guardianEmail = "guardian@example.edu")

        assertEquals(
            listOf(ApplicantDraftDifference("Guardian email", "", "guardian@example.edu")),
            ApplicantDraftDifferenceBuilder.build(local, server)
        )
    }

    @Test
    fun comparesEveryApplicantDraftFieldInStableOrder() {
        val local = ApplicantDraftValues(
            applicantType = "NEW_STUDENT",
            levelType = "JHS",
            gradeLevel = "G7",
            program = "Program",
            track = "Track",
            alternateProgram = "Alternate",
            department = "Department",
            priorStrand = "Prior strand",
            firstName = "First",
            middleName = "Middle",
            lastName = "Last",
            sex = "Female",
            birthDate = "2008-01-02",
            birthPlace = "Place",
            nationality = "Filipino",
            religion = "Optional",
            lrn = "LRN",
            addressStreet = "Street",
            addressBarangay = "Barangay",
            addressCity = "City",
            addressProvince = "Province",
            guardianName = "Guardian",
            guardianRelation = "Parent",
            guardianPhone = "09123456789",
            guardianEmail = "guardian@example.edu",
            previousSchool = "School",
            previousSchoolAddress = "School address",
            lastGradeCompleted = "Grade 6"
        )
        val server = ApplicantDraftValues()

        val differences = ApplicantDraftDifferenceBuilder.build(local, server)
        assertEquals(28, differences.size)
        assertEquals("Applicant type", differences.first().label)
        assertEquals("Last grade completed", differences.last().label)
    }
}
