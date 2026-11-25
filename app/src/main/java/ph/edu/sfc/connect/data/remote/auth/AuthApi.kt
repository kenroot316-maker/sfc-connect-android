package ph.edu.sfc.connect.data.remote.auth

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * HTTP contract for the existing I-LEARN API.
 *
 * The Retrofit instance must use a verified non-production HTTPS base URL.
 * Do not add credentials, tokens, or production URLs to source control.
 */
interface AuthApi {
    @POST("v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @GET("v1/auth/me")
    suspend fun currentUser(@Header("Authorization") bearerToken: String): Response<CurrentUserDto>
}
