package ph.edu.sfc.connect.domain.model

data class AdminUser(
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val campusId: String?,
    val campusName: String?,
    val active: Boolean,
    val createdAt: String
)

data class AdminCampus(
    val id: String,
    val name: String,
    val levelTypes: List<String>
)

data class CreatedAdminUser(
    val user: AdminUser,
    val generatedPassword: String?
)
