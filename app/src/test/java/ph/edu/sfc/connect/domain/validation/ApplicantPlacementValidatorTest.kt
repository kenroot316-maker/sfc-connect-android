package ph.edu.sfc.connect.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicantPlacementValidatorTest {
    @Test
    fun acceptsEverySupportedAcademicPlacement() {
        val placements = listOf(
            "JHS" to listOf("G7", "G8", "G9", "G10"),
            "SHS" to listOf("G11", "G12"),
            "COLLEGE" to listOf("1st Year", "2nd Year", "3rd Year", "4th Year")
        )
        placements.forEach { (level, grades) ->
            grades.forEach { grade ->
                assertTrue(
                    "$level / $grade should be accepted",
                    ApplicantPlacementValidator.validate("NEW_STUDENT", level, grade).isEmpty()
                )
            }
        }
    }

    @Test
    fun rejectsMissingOrUnknownApplicantType() {
        assertEquals(
            listOf("Choose an applicant type."),
            ApplicantPlacementValidator.validate("", "JHS", "G7")
        )
        assertEquals(
            listOf("Choose an applicant type."),
            ApplicantPlacementValidator.validate("UNKNOWN", "JHS", "G7")
        )
    }

    @Test
    fun rejectsGradeFromAnotherLevel() {
        assertEquals(
            listOf("Choose a grade level valid for JHS."),
            ApplicantPlacementValidator.validate("TRANSFEREE", "JHS", "G11")
        )
        assertEquals(
            listOf("Choose a grade level valid for SHS."),
            ApplicantPlacementValidator.validate("RETURNING", "SHS", "G10")
        )
    }

    @Test
    fun rejectsUnknownLevelAndMissingGrade() {
        assertEquals(
            listOf("Choose JHS, SHS, or College."),
            ApplicantPlacementValidator.validate("NEW_STUDENT", "UNKNOWN", "")
        )
        assertEquals(
            listOf("Choose a college year from 1st Year to 4th Year."),
            ApplicantPlacementValidator.validate("NEW_STUDENT", "COLLEGE", "")
        )
    }
}
