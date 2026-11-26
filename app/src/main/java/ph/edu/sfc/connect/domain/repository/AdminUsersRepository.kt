package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AdminCampus
import ph.edu.sfc.connect.domain.model.AdminUser
import ph.edu.sfc.connect.domain.model.CreatedAdminUser

interface AdminUsersRepository {
    suspend fun listUsers(
        query: String? = null,
        role: String? = null,
        active: Boolean? = null,
        take: Int = 300,
        skip: Int = 0
    ): Result<List<AdminUser>>

    suspend fun listCampuses(): Result<List<AdminCampus>>

    suspend fun createUser(
        email: String,
        name: String,
        role: String,
        campusId: String?
    ): Result<CreatedAdminUser>

    suspend fun updateUser(
        userId: String,
        name: String,
        role: String,
        campusId: String?,
        active: Boolean
    ): Result<AdminUser>

    /** Requests a backend-generated password that is returned once and never stored by the app. */
    suspend fun resetPassword(userId: String): Result<String>
}
