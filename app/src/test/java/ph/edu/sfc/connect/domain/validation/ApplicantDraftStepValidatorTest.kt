package ph.edu.sfc.connect.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.domain.model.ApplicantDraftValues

class ApplicantDraftStepValidatorTest {
    @Test
    fun blankOptionalFieldsRemainValid() {
        (1..3).forEach { step ->
            assertTrue(ApplicantDraftStepValidator.validate(ApplicantDraftValues(), step).isEmpty())
        }
    }

    @Test
    fun enforcesVerifiedMaximumLengthsByStep() {
        val learnerErrors = ApplicantDraftStepValidator.validate(
            ApplicantDraftValues(firstName = "A".repeat(81), lrn = "1".repeat(21)),
            1
        )
        assertEquals(
            listOf(
                "First name must be 80 characters or fewer.",
                "Learner reference number must be 20 characters or fewer."
            ),
            learnerErrors
        )

        val addressErrors = ApplicantDraftStepValidator.validate(
            ApplicantDraftValues(addressStreet = "S".repeat(161)),
            2
        )
        assertEquals(listOf("Street / sitio must be 160 characters or fewer."), addressErrors)

        val guardianErrors = ApplicantDraftStepValidator.validate(
            ApplicantDraftValues(guardianPhone = "1".repeat(41), previousSchoolAddress = "A".repeat(241)),
            3
        )
        assertEquals(
            listOf(
                "Guardian phone must be 40 characters or fewer.",
                "Previous school address must be 240 characters or fewer."
            ),
            guardianErrors
        )
    }

    @Test
    fun validatesGuardianEmailOnlyWhenProvided() {
        assertTrue(
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(guardianEmail = ""),
                3
            ).isEmpty()
        )
        assertEquals(
            listOf("Enter a valid guardian email address, or leave it blank."),
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(guardianEmail = "not-an-email"),
                3
            )
        )
        assertTrue(
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(guardianEmail = "guardian@example.edu"),
                3
            ).isEmpty()
        )
    }

    @Test
    fun validatesIsoBirthDateWithoutRequiringIt() {
        assertTrue(
            ApplicantDraftStepValidator.validate(ApplicantDraftValues(birthDate = ""), 1).isEmpty()
        )
        assertTrue(
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(birthDate = "2008-02-29"),
                1
            ).isEmpty()
        )
        assertEquals(
            listOf("Enter a valid birth date."),
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(birthDate = "2008-02-30"),
                1
            )
        )
    }

    @Test
    fun placementRulesRemainPartOfFirstStepValidation() {
        assertEquals(
            listOf("Choose an applicant type."),
            ApplicantDraftStepValidator.validate(
                ApplicantDraftValues(levelType = "JHS", gradeLevel = "G7"),
                0
            )
        )
    }

    @Test
    fun ignoresValidationForReviewStepAndUnknownSteps() {
        assertTrue(ApplicantDraftStepValidator.validate(ApplicantDraftValues(), 4).isEmpty())
        assertTrue(ApplicantDraftStepValidator.validate(ApplicantDraftValues(), 9).isEmpty())
    }
}
