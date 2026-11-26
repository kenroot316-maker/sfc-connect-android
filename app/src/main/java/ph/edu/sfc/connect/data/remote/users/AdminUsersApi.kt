package ph.edu.sfc.connect.data.remote.users

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** User directory contracts; authorization and campus scoping are enforced by I-LEARN. */
interface AdminUsersApi {
    @GET("v1/users")
    suspend fun listUsers(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Query("q") query: String?,
        @Query("role") role: String?,
        @Query("active") active: String?,
        @Query("take") take: Int = 300,
        @Query("skip") skip: Int = 0
    ): Response<List<AdminUserDto>>

    @POST("v1/users")
    suspend fun createUser(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Body body: CreateAdminUserRequestDto
    ): Response<CreateAdminUserResponseDto>

    @PATCH("v1/users/{id}")
    suspend fun updateUser(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Path("id") userId: String,
        @Body body: UpdateAdminUserRequestDto
    ): Response<AdminUserDto>

    @PATCH("v1/users/{id}/password")
    suspend fun resetPassword(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Path("id") userId: String,
        @Body body: JsonObject
    ): Response<AdminPasswordResetResponseDto>

    @GET("v1/tenancy/campuses")
    suspend fun listCampuses(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?
    ): Response<List<AdminCampusDto>>
}

data class AdminUserDto(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "",
    val campusId: String? = null,
    val campusName: String? = null,
    val active: Boolean = false,
    val createdAt: String = ""
)

data class AdminCampusDto(
    val id: String = "",
    val name: String = "",
    val levelTypes: List<String> = emptyList()
)

data class CreateAdminUserRequestDto(
    val email: String,
    val name: String,
    val role: String,
    val campusId: String? = null
)

data class CreateAdminUserResponseDto(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "",
    val campusId: String? = null,
    val campusName: String? = null,
    val active: Boolean = false,
    val createdAt: String = "",
    val generatedPassword: String? = null
)

data class UpdateAdminUserRequestDto(
    val name: String? = null,
    val role: String? = null,
    val campusId: String? = null,
    val active: Boolean? = null
)

data class AdminPasswordResetResponseDto(
    val generatedPassword: String? = null
)
