package ph.edu.sfc.connect.data.remote.auth

import ph.edu.sfc.connect.domain.model.AuthenticatedUser

/** POST /v1/auth/login request body. */
data class LoginRequestDto(
    val email: String,
    val password: String
)

/** User object nested inside the successful login response. */
data class LoginUserDto(
    val id: String,
    val email: String,
    val role: String,
    val campusId: String?,
    val name: String?
) {
    fun toDomain(): AuthenticatedUser = AuthenticatedUser(
        userId = id,
        email = email,
        role = role,
        campusId = campusId,
        displayName = name
    )
}

/** POST /v1/auth/login response body. */
data class LoginResponseDto(
    val accessToken: String,
    val user: LoginUserDto
)

/** GET /v1/auth/me response body. */
data class CurrentUserDto(
    val sub: String,
    val email: String,
    val role: String,
    val campusId: String?,
    val name: String?
) {
    fun toDomain(): AuthenticatedUser = AuthenticatedUser(
        userId = sub,
        email = email,
        role = role,
        campusId = campusId,
        displayName = name
    )
}
