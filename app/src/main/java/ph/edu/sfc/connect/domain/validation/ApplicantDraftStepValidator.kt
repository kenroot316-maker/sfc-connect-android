package ph.edu.sfc.connect.domain.validation

import ph.edu.sfc.connect.domain.model.ApplicantDraftValues
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/**
 * Mirrors the optional-field constraints in I-LEARN ApplicationDataDto.
 * Blank values remain valid because the API transforms empty strings to undefined.
 */
object ApplicantDraftStepValidator {
    private data class FieldRule(val key: String, val label: String, val maxLength: Int)

    private val rulesByStep = mapOf(
        0 to listOf(
            FieldRule("gradeLevel", "Grade / year", 40),
            FieldRule("program", "Program / strand", 120),
            FieldRule("track", "Track", 120),
            FieldRule("alternateProgram", "Alternate program", 120),
            FieldRule("department", "Department", 120),
            FieldRule("priorStrand", "Previous SHS strand", 120)
        ),
        1 to listOf(
            FieldRule("firstName", "First name", 80),
            FieldRule("lastName", "Last name", 80),
            FieldRule("middleName", "Middle name", 80),
            FieldRule("sex", "Sex", 16),
            FieldRule("birthPlace", "Birth place", 160),
            FieldRule("nationality", "Nationality", 64),
            FieldRule("religion", "Religion", 120),
            FieldRule("lrn", "Learner reference number", 20)
        ),
        2 to listOf(
            FieldRule("addressStreet", "Street / sitio", 160),
            FieldRule("addressBarangay", "Barangay", 120),
            FieldRule("addressCity", "City / municipality", 120),
            FieldRule("addressProvince", "Province", 120)
        ),
        3 to listOf(
            FieldRule("guardianName", "Parent / guardian name", 160),
            FieldRule("guardianRelation", "Relationship", 80),
            FieldRule("guardianPhone", "Guardian phone", 40),
            FieldRule("guardianEmail", "Guardian email", 160),
            FieldRule("previousSchool", "Previous school", 200),
            FieldRule("previousSchoolAddress", "Previous school address", 240),
            FieldRule("lastGradeCompleted", "Last grade completed", 60)
        )
    )

    fun validate(values: ApplicantDraftValues, step: Int): List<String> {
        if (step !in 0..3) return emptyList()
        val errors = mutableListOf<String>()

        if (step == 0) {
            errors += ApplicantPlacementValidator.validate(
                values.applicantType,
                values.levelType,
                values.gradeLevel
            )
        }

        rulesByStep[step].orEmpty().forEach { rule ->
            val value = valueFor(values, rule.key)
            if (value.length > rule.maxLength) {
                errors += "${rule.label} must be ${rule.maxLength} characters or fewer."
            }
        }

        if (step == 1 && values.birthDate.isNotBlank() && !isIso8601Date(values.birthDate)) {
            errors += "Enter a valid birth date."
        }
        if (step == 3 && values.guardianEmail.isNotBlank() && !isValidEmail(values.guardianEmail)) {
            errors += "Enter a valid guardian email address, or leave it blank."
        }
        return errors
    }

    private fun valueFor(values: ApplicantDraftValues, key: String): String = when (key) {
        "gradeLevel" -> values.gradeLevel
        "program" -> values.program
        "track" -> values.track
        "alternateProgram" -> values.alternateProgram
        "department" -> values.department
        "priorStrand" -> values.priorStrand
        "firstName" -> values.firstName
        "lastName" -> values.lastName
        "middleName" -> values.middleName
        "sex" -> values.sex
        "birthPlace" -> values.birthPlace
        "nationality" -> values.nationality
        "religion" -> values.religion
        "lrn" -> values.lrn
        "addressStreet" -> values.addressStreet
        "addressBarangay" -> values.addressBarangay
        "addressCity" -> values.addressCity
        "addressProvince" -> values.addressProvince
        "guardianName" -> values.guardianName
        "guardianRelation" -> values.guardianRelation
        "guardianPhone" -> values.guardianPhone
        "guardianEmail" -> values.guardianEmail
        "previousSchool" -> values.previousSchool
        "previousSchoolAddress" -> values.previousSchoolAddress
        "lastGradeCompleted" -> values.lastGradeCompleted
        else -> ""
    }

    private fun isIso8601Date(value: String): Boolean {
        return try {
            LocalDate.parse(value)
            true
        } catch (_: DateTimeParseException) {
            try {
                OffsetDateTime.parse(value)
                true
            } catch (_: DateTimeParseException) {
                false
            }
        }
    }

    private fun isValidEmail(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.length > 160 || trimmed.any(Char::isWhitespace)) return false
        val at = trimmed.lastIndexOf('@')
        if (at <= 0 || at != trimmed.indexOf('@') || at == trimmed.lastIndex) return false
        val local = trimmed.substring(0, at)
        val domain = trimmed.substring(at + 1)
        return local.length <= 64 &&
            !local.startsWith(".") && !local.endsWith(".") && ".." !in local &&
            domain.contains('.') && domain.split('.').all { label ->
                label.isNotEmpty() && !label.startsWith("-") && !label.endsWith("-") &&
                    label.all { it.isLetterOrDigit() || it == '-' }
            }
    }
}
