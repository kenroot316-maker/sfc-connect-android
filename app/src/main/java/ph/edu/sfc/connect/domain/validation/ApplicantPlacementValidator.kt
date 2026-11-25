package ph.edu.sfc.connect.domain.validation

/**
 * Validates only the applicant placement choices whose option sets are
 * explicitly defined by the admissions API contract.
 */
object ApplicantPlacementValidator {
    private val applicantTypes = setOf("NEW_STUDENT", "TRANSFEREE", "RETURNING")
    private val gradesByLevel = mapOf(
        "JHS" to setOf("G7", "G8", "G9", "G10"),
        "SHS" to setOf("G11", "G12"),
        "COLLEGE" to setOf("1st Year", "2nd Year", "3rd Year", "4th Year")
    )

    fun validate(applicantType: String, levelType: String, gradeLevel: String): List<String> {
        val errors = mutableListOf<String>()
        if (applicantType !in applicantTypes) errors += "Choose an applicant type."
        val validGrades = gradesByLevel[levelType]
        if (validGrades == null) {
            errors += "Choose JHS, SHS, or College."
        } else if (gradeLevel !in validGrades) {
            errors += if (levelType == "COLLEGE") {
                "Choose a college year from 1st Year to 4th Year."
            } else {
                "Choose a grade level valid for $levelType."
            }
        }
        return errors
    }
}
