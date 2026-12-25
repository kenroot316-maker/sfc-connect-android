package ph.edu.sfc.connect.data.repository

import com.google.gson.JsonObject
import java.io.IOException
import ph.edu.sfc.connect.data.remote.users.AdminUsersApi
import ph.edu.sfc.connect.data.remote.users.AdminUserDto
import ph.edu.sfc.connect.data.remote.users.CreateAdminUserResponseDto
import ph.edu.sfc.connect.data.remote.users.CreateAdminUserRequestDto
import ph.edu.sfc.connect.data.remote.users.UpdateAdminUserRequestDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.AdminCampus
import ph.edu.sfc.connect.domain.model.AdminUser
import ph.edu.sfc.connect.domain.model.CreatedAdminUser
import ph.edu.sfc.connect.domain.repository.AdminUsersRepository
import retrofit2.Response

class AdminUsersRepositoryImpl(
    private val api: AdminUsersApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String,
    private val currentUserId: String
) : AdminUsersRepository {
    private val canRead = role in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN")
    private val canCreateOrUpdate = role in setOf("SUPER_ADMIN", "CAMPUS_ADMIN")
    private val canReset = role in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN")

    override suspend fun listUsers(
        query: String?,
        role: String?,
        active: Boolean?,
        take: Int,
        skip: Int
    ): Result<List<AdminUser>> {
        if (!canRead) return Result.failure(AdminUsersFailure.Forbidden)
        return request { bearer, campus ->
            api.listUsers(
                bearer,
                campus,
                query.clean(),
                role.clean(),
                active?.toString(),
                take.coerceIn(1, 300),
                skip.coerceIn(0, 100000)
            ).checked { rows -> rows.map { it.toDomain() } }
        }
    }

    override suspend fun listCampuses(): Result<List<AdminCampus>> {
        if (this.role != "SUPER_ADMIN") return Result.failure(AdminUsersFailure.Forbidden)
        return request { bearer, campus ->
            api.listCampuses(bearer, campus).checked { rows ->
                rows.map { AdminCampus(it.id, it.name, it.levelTypes) }
            }
        }
    }

    override suspend fun createUser(
        email: String,
        name: String,
        role: String,
        campusId: String?
    ): Result<CreatedAdminUser> {
        if (!canCreateOrUpdate) return Result.failure(AdminUsersFailure.Forbidden)
        if (email.isBlank() || name.isBlank() || role !in adminAssignableRoles(this.role)) {
            return Result.failure(AdminUsersFailure.InvalidRequest)
        }
        if (this.role == "CAMPUS_ADMIN" && role in NETWORK_ADMIN_ROLES) {
            return Result.failure(AdminUsersFailure.Forbidden)
        }
        return request { bearer, campus ->
            api.createUser(
                bearer,
                campus,
                CreateAdminUserRequestDto(
                    email = email.trim().lowercase(),
                    name = name.trim(),
                    role = role,
                    // Campus admins are forced to their own campus by the API.
                    campusId = if (role in NETWORK_ADMIN_ROLES) null else campusId
                )
            ).checked { created ->
                CreatedAdminUser(created.toDomain(), created.generatedPassword)
            }
        }
    }

    override suspend fun updateUser(
        userId: String,
        name: String,
        role: String,
        campusId: String?,
        active: Boolean
    ): Result<AdminUser> {
        if (!canCreateOrUpdate) return Result.failure(AdminUsersFailure.Forbidden)
        if (userId.isBlank() || userId == currentUserId || name.isBlank()) {
            return Result.failure(AdminUsersFailure.InvalidRequest)
        }
        if (role !in adminAssignableRoles(this.role)) {
            return Result.failure(AdminUsersFailure.Forbidden)
        }
        if (this.role == "CAMPUS_ADMIN" && role in NETWORK_ADMIN_ROLES) {
            return Result.failure(AdminUsersFailure.Forbidden)
        }
        return request { bearer, campus ->
            api.updateUser(
                bearer,
                campus,
                userId,
                UpdateAdminUserRequestDto(
                    name = name.trim(),
                    role = role,
                    campusId = if (role in NETWORK_ADMIN_ROLES) null else campusId,
                    active = active
                )
            ).checked { it.toDomain() }
        }
    }

    override suspend fun resetPassword(userId: String): Result<String> {
        if (!canReset) return Result.failure(AdminUsersFailure.Forbidden)
        if (userId.isBlank() || userId == currentUserId) {
            return Result.failure(AdminUsersFailure.InvalidRequest)
        }
        return request { bearer, campus ->
            // An empty object asks the API to generate a new one-time password.
            // The plaintext is held only in the immediate Result/UI state.
            api.resetPassword(bearer, campus, userId, JsonObject()).checked { result ->
                result.generatedPassword?.takeIf(String::isNotBlank)
                    ?: throw AdminUsersFailure.InvalidResponse
            }
        }
    }

    private suspend fun <T> request(
        block: suspend (String, String?) -> Result<T>
    ): Result<T> {
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AdminUsersFailure.SessionUnavailable)
        return try {
            block("Bearer $token", campusId?.takeIf(String::isNotBlank))
        } catch (_: IOException) {
            Result.failure(AdminUsersFailure.NetworkUnavailable)
        } catch (e: AdminUsersFailure) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(AdminUsersFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            400 -> AdminUsersFailure.InvalidRequest
            401 -> AdminUsersFailure.SessionExpired
            403 -> AdminUsersFailure.Forbidden
            404 -> AdminUsersFailure.NotFound
            409 -> AdminUsersFailure.Conflict
            429 -> AdminUsersFailure.TooManyRequests
            in 500..599 -> AdminUsersFailure.ServiceUnavailable
            else -> AdminUsersFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(AdminUsersFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (e: AdminUsersFailure) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(AdminUsersFailure.InvalidResponse)
        }
    }

    private fun AdminUserDto.toDomain() = AdminUser(
        id = id,
        email = email,
        name = name,
        role = role,
        campusId = campusId,
        campusName = campusName,
        active = active,
        createdAt = createdAt
    )

    private fun CreateAdminUserResponseDto.toDomain() = AdminUser(
        id = id,
        email = email,
        name = name,
        role = role,
        campusId = campusId,
        campusName = campusName,
        active = active,
        createdAt = createdAt
    )

    private fun String?.clean() = this?.trim()?.takeIf(String::isNotEmpty)

    private fun adminAssignableRoles(actorRole: String): Set<String> {
        val campusRoles = setOf(
            "CAMPUS_ADMIN", "REGISTRAR", "PRINCIPAL", "DEAN", "FACULTY",
            "STUDENT", "PARENT", "ACCOUNTING", "FFC"
        )
        return if (actorRole == "SUPER_ADMIN") campusRoles + NETWORK_ADMIN_ROLES + "HR_OFFICER"
        else campusRoles
    }

    companion object {
        private val NETWORK_ADMIN_ROLES = setOf("SUPER_ADMIN", "HR_OFFICER")
    }
}

sealed class AdminUsersFailure(message: String) : Exception(message) {
    data object SessionUnavailable : AdminUsersFailure("Your secure session is unavailable. Sign in again.")
    data object SessionExpired : AdminUsersFailure("Your session has expired. Sign in again.")
    data object Forbidden : AdminUsersFailure("Your account is not permitted to perform this account action.")
    data object NotFound : AdminUsersFailure("The account or campus was not found.")
    data object Conflict : AdminUsersFailure("The account could not be saved. Check for a duplicate email or a conflicting change.")
    data object TooManyRequests : AdminUsersFailure("Too many account actions. Wait before trying again.")
    data object ServiceUnavailable : AdminUsersFailure("The school account service is temporarily unavailable.")
    data object NetworkUnavailable : AdminUsersFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AdminUsersFailure("The school account service returned an invalid response.")
    data object InvalidRequest : AdminUsersFailure("Check the account details and try again.")
    data object RequestRejected : AdminUsersFailure("The account action was rejected.")
    data object Unexpected : AdminUsersFailure("Something went wrong. Please try again.")
}
