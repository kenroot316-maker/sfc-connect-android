package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.auth.AuthApi
import ph.edu.sfc.connect.data.remote.auth.LoginRequestDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.data.security.OfflineSessionStore
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import ph.edu.sfc.connect.domain.repository.AuthRepository
import retrofit2.HttpException

/** Authentication implementation for the verified I-LEARN API contract. */
class AuthRepositoryImpl(
    private val api: AuthApi,
    private val tokenStore: KeystoreTokenStore,
    private val offlineSessionStore: OfflineSessionStore? = null
) : AuthRepository {

    override suspend fun signIn(email: String, password: CharArray): Result<AuthenticatedUser> {
        return try {
            val normalizedEmail = email.trim().lowercase()
            require(normalizedEmail.isNotBlank()) { "Enter your email address." }
            require(password.isNotEmpty()) { "Enter your password." }
            val response = api.login(LoginRequestDto(normalizedEmail, String(password)))
            if (!response.isSuccessful) {
                return Result.failure(httpFailure(response.code()))
            }
            val body = response.body() ?: return Result.failure(AuthFailure.InvalidResponse)
            if (body.accessToken.isBlank()) return Result.failure(AuthFailure.InvalidResponse)
            tokenStore.write(body.accessToken)
            val user = body.user.toDomain().copy(isOfflineSession = false)
            runCatching { offlineSessionStore?.save(user) }
            Result.success(user)
        } catch (error: IOException) {
            Result.failure(AuthFailure.NetworkUnavailable)
        } catch (error: IllegalArgumentException) {
            Result.failure(error)
        } catch (_: Exception) {
            Result.failure(AuthFailure.Unexpected)
        } finally {
            password.fill('\u0000')
        }
    }

    override suspend fun currentUser(): Result<AuthenticatedUser?> {
        val token = try {
            tokenStore.read()
        } catch (_: Exception) {
            tokenStore.clear()
            offlineSessionStore?.clear()
            null
        } ?: return Result.success(null)

        return try {
            val response = api.currentUser("Bearer $token")
            when {
                response.code() == 401 -> {
                    tokenStore.clear()
                    offlineSessionStore?.clear()
                    Result.success(null)
                }
                response.code() == 403 -> Result.failure(AuthFailure.Forbidden)
                response.code() in 500..599 -> offlineOrFailure(AuthFailure.ServiceUnavailable)
                !response.isSuccessful -> Result.failure(httpFailure(response.code()))
                response.body() == null -> Result.failure(AuthFailure.InvalidResponse)
                else -> {
                    val user = response.body()!!.toDomain().copy(isOfflineSession = false)
                    runCatching { offlineSessionStore?.save(user) }
                    Result.success(user)
                }
            }
        } catch (_: IOException) {
            offlineOrFailure(AuthFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(AuthFailure.Unexpected)
        }
    }

    private fun offlineOrFailure(failure: AuthFailure): Result<AuthenticatedUser?> {
        val cachedUser = runCatching { offlineSessionStore?.read() }.getOrNull()
        return if (cachedUser != null) {
            Result.success(cachedUser.copy(isOfflineSession = true))
        } else {
            Result.failure(failure)
        }
    }

    /** Local sign-out only; the inspected API has no remote logout endpoint. */
    override suspend fun signOut(): Result<Unit> = try {
        tokenStore.clear()
        offlineSessionStore?.clear()
        Result.success(Unit)
    } catch (_: Exception) {
        Result.failure(AuthFailure.Unexpected)
    }

    private fun httpFailure(code: Int): AuthFailure = when (code) {
        401 -> AuthFailure.InvalidCredentials
        403 -> AuthFailure.Forbidden
        429 -> AuthFailure.TooManyAttempts
        in 500..599 -> AuthFailure.ServiceUnavailable
        else -> AuthFailure.RequestRejected
    }
}

sealed class AuthFailure(message: String) : Exception(message) {
    data object InvalidCredentials : AuthFailure("The email or password is incorrect.")
    data object Forbidden : AuthFailure("This account is not allowed to perform this action.")
    data object TooManyAttempts : AuthFailure("Too many attempts. Please wait before trying again.")
    data object ServiceUnavailable : AuthFailure("The service is temporarily unavailable.")
    data object NetworkUnavailable : AuthFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : AuthFailure("The server returned an invalid response.")
    data object RequestRejected : AuthFailure("The request could not be completed.")
    data object Unexpected : AuthFailure("Something went wrong. Please try again.")
}
