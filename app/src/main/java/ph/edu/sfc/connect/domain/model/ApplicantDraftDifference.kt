package ph.edu.sfc.connect.domain.model

data class ApplicantDraftDifference(
    val label: String,
    val localValue: String,
    val serverValue: String
)

/** Compares applicant form values without mutating either version. */
object ApplicantDraftDifferenceBuilder {
    fun build(
        localValues: ApplicantDraftValues,
        serverValues: ApplicantDraftValues
    ): List<ApplicantDraftDifference> {
        val fields = listOf(
            "Applicant type" to (localValues.applicantType to serverValues.applicantType),
            "School level" to (localValues.levelType to serverValues.levelType),
            "Grade / year" to (localValues.gradeLevel to serverValues.gradeLevel),
            "Program / strand" to (localValues.program to serverValues.program),
            "Track" to (localValues.track to serverValues.track),
            "Alternate program" to (localValues.alternateProgram to serverValues.alternateProgram),
            "Department" to (localValues.department to serverValues.department),
            "Previous SHS strand" to (localValues.priorStrand to serverValues.priorStrand),
            "First name" to (localValues.firstName to serverValues.firstName),
            "Middle name" to (localValues.middleName to serverValues.middleName),
            "Last name" to (localValues.lastName to serverValues.lastName),
            "Sex" to (localValues.sex to serverValues.sex),
            "Birth date" to (localValues.birthDate to serverValues.birthDate),
            "Birth place" to (localValues.birthPlace to serverValues.birthPlace),
            "Nationality" to (localValues.nationality to serverValues.nationality),
            "Religion (optional)" to (localValues.religion to serverValues.religion),
            "Learner reference number" to (localValues.lrn to serverValues.lrn),
            "Street / sitio" to (localValues.addressStreet to serverValues.addressStreet),
            "Barangay" to (localValues.addressBarangay to serverValues.addressBarangay),
            "City / municipality" to (localValues.addressCity to serverValues.addressCity),
            "Province" to (localValues.addressProvince to serverValues.addressProvince),
            "Guardian name" to (localValues.guardianName to serverValues.guardianName),
            "Guardian relationship" to (localValues.guardianRelation to serverValues.guardianRelation),
            "Guardian phone" to (localValues.guardianPhone to serverValues.guardianPhone),
            "Guardian email" to (localValues.guardianEmail to serverValues.guardianEmail),
            "Previous school" to (localValues.previousSchool to serverValues.previousSchool),
            "Previous school address" to (localValues.previousSchoolAddress to serverValues.previousSchoolAddress),
            "Last grade completed" to (localValues.lastGradeCompleted to serverValues.lastGradeCompleted)
        )

        return fields.mapNotNull { (label, values) ->
            val (local, server) = values
            if (local == server) null else {
                ApplicantDraftDifference(
                    label = label,
                    localValue = local,
                    serverValue = server
                )
            }
        }
    }
}
