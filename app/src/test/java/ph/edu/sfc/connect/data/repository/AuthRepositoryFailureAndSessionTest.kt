package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.data.remote.auth.AuthApi
import ph.edu.sfc.connect.data.remote.auth.CurrentUserDto
import ph.edu.sfc.connect.data.remote.auth.LoginRequestDto
import ph.edu.sfc.connect.data.remote.auth.LoginResponseDto
import ph.edu.sfc.connect.data.remote.auth.LoginUserDto
import ph.edu.sfc.connect.data.security.OfflineSessionCache
import ph.edu.sfc.connect.data.security.SessionTokenStore
import ph.edu.sfc.connect.domain.model.AuthenticatedUser
import retrofit2.Response

class AuthRepositoryFailureAndSessionTest {
    @Test
    fun expiredServerSessionClearsTokenAndOfflineIdentity() = runBlocking {
        val token = FakeTokenStore("expired-token")
        val offline = FakeOfflineSessionCache(user())
        val api = FakeAuthApi(currentResponse = errorResponse(401))
        val repository = AuthRepositoryImpl(api, token, offline)

        val result = repository.currentUser()

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
        assertNull(token.value)
        assertNull(offline.value)
        assertEquals("Bearer expired-token", api.lastBearerToken)
    }

    @Test
    fun networkFailureUsesCachedIdentityAsReadOnlyOfflineSession() = runBlocking {
        val cached = user()
        val token = FakeTokenStore("still-stored-token")
        val offline = FakeOfflineSessionCache(cached)
        val repository = AuthRepositoryImpl(FakeAuthApi(currentFailure = IOException("offline")), token, offline)

        val result = repository.currentUser()

        assertTrue(result.isSuccess)
        assertEquals(cached.copy(isOfflineSession = true), result.getOrNull())
        assertEquals("still-stored-token", token.value)
    }

    @Test
    fun networkFailureWithoutCachedIdentityIsReported() = runBlocking {
        val repository = AuthRepositoryImpl(
            FakeAuthApi(currentFailure = IOException("offline")),
            FakeTokenStore("token"),
            FakeOfflineSessionCache(null)
        )

        val result = repository.currentUser()

        assertSame(AuthFailure.NetworkUnavailable, result.exceptionOrNull())
    }

    @Test
    fun forbiddenSessionDoesNotFallBackToCachedIdentity() = runBlocking {
        val token = FakeTokenStore("token")
        val offline = FakeOfflineSessionCache(user())
        val repository = AuthRepositoryImpl(FakeAuthApi(currentResponse = errorResponse(403)), token, offline)

        val result = repository.currentUser()

        assertSame(AuthFailure.Forbidden, result.exceptionOrNull())
        assertEquals("token", token.value)
        assertTrue(offline.value != null)
    }

    @Test
    fun serviceUnavailableUsesCachedIdentityButDoesNotTreatItAsOnline() = runBlocking {
        val cached = user()
        val repository = AuthRepositoryImpl(
            FakeAuthApi(currentResponse = errorResponse(503)),
            FakeTokenStore("token"),
            FakeOfflineSessionCache(cached)
        )

        val result = repository.currentUser()

        assertEquals(cached.copy(isOfflineSession = true), result.getOrNull())
    }

    @Test
    fun serviceUnavailableWithoutCacheIsReported() = runBlocking {
        val repository = AuthRepositoryImpl(
            FakeAuthApi(currentResponse = errorResponse(503)),
            FakeTokenStore("token"),
            FakeOfflineSessionCache(null)
        )

        assertSame(AuthFailure.ServiceUnavailable, repository.currentUser().exceptionOrNull())
    }

    @Test
    fun signOutClearsBothTokenAndOfflineIdentity() = runBlocking {
        val token = FakeTokenStore("token")
        val offline = FakeOfflineSessionCache(user())
        val repository = AuthRepositoryImpl(FakeAuthApi(), token, offline)

        val result = repository.signOut()

        assertTrue(result.isSuccess)
        assertNull(token.value)
        assertNull(offline.value)
    }

    @Test
    fun signInNormalizesEmailPersistsJwtAndZeroesCallerPasswordBuffer() = runBlocking {
        val token = FakeTokenStore()
        val offline = FakeOfflineSessionCache(null)
        val api = FakeAuthApi(
            loginResponse = Response.success(
                LoginResponseDto(
                    accessToken = "qa-jwt",
                    user = LoginUserDto("user-01", "student@example.test", "STUDENT", "campus-a", "QA Student")
                )
            )
        )
        val repository = AuthRepositoryImpl(api, token, offline)
        val password = "temporary-password".toCharArray()

        val result = repository.signIn("  STUDENT@EXAMPLE.TEST ", password)

        assertTrue(result.isSuccess)
        assertEquals("student@example.test", api.lastLogin?.email)
        assertEquals("temporary-password", api.lastLogin?.password)
        assertTrue(password.all { it == '\u0000' })
        assertEquals("qa-jwt", token.value)
        assertFalse(result.getOrThrow().isOfflineSession)
        assertEquals(result.getOrThrow(), offline.value)
    }

    private fun user() = AuthenticatedUser(
        userId = "qa-student-01",
        email = "student@example.test",
        role = "STUDENT",
        campusId = "campus-a",
        displayName = "QA Student"
    )

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(code, "test failure".toResponseBody("text/plain".toMediaType()))

    private class FakeTokenStore(var value: String? = null) : SessionTokenStore {
        override fun read(): String? = value
        override fun write(token: String) { value = token }
        override fun clear() { value = null }
    }

    private class FakeOfflineSessionCache(var value: AuthenticatedUser? = null) : OfflineSessionCache {
        override fun save(user: AuthenticatedUser) { value = user.copy(isOfflineSession = false) }
        override fun read(): AuthenticatedUser? = value?.copy(isOfflineSession = true)
        override fun clear() { value = null }
    }

    private class FakeAuthApi(
        var loginResponse: Response<LoginResponseDto> = Response.success(
            LoginResponseDto("unused", LoginUserDto("unused", "unused@example.test", "STUDENT", "campus-a", null))
        ),
        var currentResponse: Response<CurrentUserDto> = Response.success(
            CurrentUserDto("qa-student-01", "student@example.test", "STUDENT", "campus-a", "QA Student")
        ),
        var currentFailure: Exception? = null
    ) : AuthApi {
        var lastLogin: LoginRequestDto? = null
        var lastBearerToken: String? = null

        override suspend fun login(request: LoginRequestDto): Response<LoginResponseDto> {
            lastLogin = request
            return loginResponse
        }

        override suspend fun currentUser(bearerToken: String): Response<CurrentUserDto> {
            lastBearerToken = bearerToken
            currentFailure?.let { throw it }
            return currentResponse
        }
    }
}
