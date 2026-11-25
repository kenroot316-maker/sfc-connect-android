package ph.edu.sfc.connect.domain.model

data class ApplicantReviewField(
    val label: String,
    val value: String
)

data class ApplicantReviewGroup(
    val title: String,
    val fields: List<ApplicantReviewField>
)

/**
 * Builds a complete, ordered review of every applicant field currently held
 * by the mobile draft model. Empty values are retained so applicants can see
 * exactly which answers they have not provided.
 */
object ApplicantReviewSummaryBuilder {
    fun build(values: ApplicantDraftValues): List<ApplicantReviewGroup> = listOf(
        ApplicantReviewGroup(
            title = "Academic placement",
            fields = listOf(
                field("Applicant type", values.applicantType),
                field("School level", values.levelType),
                field("Grade / year", values.gradeLevel),
                field("Program / strand", values.program),
                field("Track", values.track),
                field("Alternate program", values.alternateProgram),
                field("Department", values.department),
                field("Previous SHS strand", values.priorStrand)
            )
        ),
        ApplicantReviewGroup(
            title = "Learner details",
            fields = listOf(
                field("First name", values.firstName),
                field("Middle name", values.middleName),
                field("Last name", values.lastName),
                field("Sex", values.sex),
                field("Birth date", values.birthDate),
                field("Birth place", values.birthPlace),
                field("Nationality", values.nationality),
                field("Religion (optional)", values.religion),
                field("Learner reference number", values.lrn)
            )
        ),
        ApplicantReviewGroup(
            title = "Home address",
            fields = listOf(
                field("Street / sitio", values.addressStreet),
                field("Barangay", values.addressBarangay),
                field("City / municipality", values.addressCity),
                field("Province", values.addressProvince)
            )
        ),
        ApplicantReviewGroup(
            title = "Parent / guardian",
            fields = listOf(
                field("Name", values.guardianName),
                field("Relationship", values.guardianRelation),
                field("Phone", values.guardianPhone),
                field("Email", values.guardianEmail)
            )
        ),
        ApplicantReviewGroup(
            title = "Previous school",
            fields = listOf(
                field("School", values.previousSchool),
                field("Previous school address", values.previousSchoolAddress),
                field("Last grade completed", values.lastGradeCompleted)
            )
        )
    )

    private fun field(label: String, value: String) =
        ApplicantReviewField(label = label, value = value)
}
