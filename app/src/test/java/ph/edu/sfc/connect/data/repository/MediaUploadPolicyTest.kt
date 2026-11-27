package ph.edu.sfc.connect.data.repository

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.data.remote.media.MediaApi
import ph.edu.sfc.connect.data.remote.media.MediaAssetDto
import ph.edu.sfc.connect.data.security.SessionTokenStore
import okhttp3.MultipartBody
import retrofit2.Response

class MediaUploadPolicyTest {
    @Test
    fun everyNonStudentRoleIsRejectedBeforeAnUploadRequest() = runBlocking {
        RoleAccessPolicy.qaRoles.filter { it != "STUDENT" }.forEach { role ->
            val api = FakeMediaApi()
            val repository = MediaRepositoryImpl(api, FakeTokenStore("qa-token"), "campus-a", role)

            val result = repository.uploadTaskSubmissionImage("work.png", "image/png", byteArrayOf(1, 2, 3))

            assertSame("$role should be denied", MediaFailure.Forbidden, result.exceptionOrNull())
            assertEquals("$role must be blocked before network access", 0, api.calls)
        }
    }

    @Test
    fun studentUploadRequiresCampusTokenAndValidNonEmptyImage() = runBlocking {
        val missingCampus = MediaRepositoryImpl(FakeMediaApi(), FakeTokenStore("qa-token"), null, "STUDENT")
        assertSame(MediaFailure.CampusContextRequired,
            missingCampus.uploadTaskSubmissionImage("work.jpg", "image/jpeg", byteArrayOf(1)).exceptionOrNull())

        val missingToken = MediaRepositoryImpl(FakeMediaApi(), FakeTokenStore(null), "campus-a", "STUDENT")
        assertSame(MediaFailure.SessionUnavailable,
            missingToken.uploadTaskSubmissionImage("work.jpg", "image/jpeg", byteArrayOf(1)).exceptionOrNull())

        assertSame(MediaFailure.EmptyFile,
            validateTaskSubmissionImage("STUDENT", "campus-a", "image/jpeg", byteArrayOf()))
        assertSame(MediaFailure.UnsupportedType,
            validateTaskSubmissionImage("STUDENT", "campus-a", "application/pdf", byteArrayOf(1)))
        assertSame(MediaFailure.TooLarge,
            validateTaskSubmissionImage("STUDENT", "campus-a", "image/jpeg", ByteArray(5 * 1024 * 1024 + 1)))
    }

    @Test
    fun acceptsOnlyTheSupportedImageMimeTypesAndCanonicalizesParameters() {
        listOf(
            "image/jpeg" to "image/jpeg",
            "IMAGE/PNG; charset=binary" to "image/png",
            " image/webp ; quality=90" to "image/webp"
        ).forEach { (input, expected) ->
            assertNull(validateTaskSubmissionImage("STUDENT", "campus-a", input, byteArrayOf(9)))
            assertEquals(expected, canonicalTaskImageMimeType(input))
        }
        assertSame(
            MediaFailure.UnsupportedType,
            validateTaskSubmissionImage("STUDENT", "campus-a", "image/svg+xml", byteArrayOf(9))
        )
    }

    @Test
    fun uploadSendsBearerCampusAndTaskSubmissionKindOnlyOnce() = runBlocking {
        val api = FakeMediaApi()
        val repository = MediaRepositoryImpl(api, FakeTokenStore("qa-token"), "campus-jhs", "STUDENT")

        val result = repository.uploadTaskSubmissionImage(
            fileName = "C:\\private\\my work.png",
            mimeType = "IMAGE/PNG; charset=binary",
            bytes = byteArrayOf(1, 2, 3, 4)
        )

        assertTrue(result.isSuccess)
        assertEquals(1, api.calls)
        assertEquals("Bearer qa-token", api.lastBearerToken)
        assertEquals("campus-jhs", api.lastCampusId)
        assertEquals("TASK_SUBMISSION", api.lastKind)
        assertEquals("image/png", api.lastFile?.body()?.contentType()?.toString())
        assertTrue(api.lastFile?.headers()?.get("Content-Disposition")?.contains("mywork.png") == true)
    }

    @Test
    fun imageAtExactFiveMiBBoundaryIsAccepted() {
        assertNull(
            validateTaskSubmissionImage(
                "STUDENT",
                "campus-a",
                "image/jpeg",
                ByteArray(5 * 1024 * 1024)
            )
        )
    }

    @Test
    fun uploadHttpErrorsMapToActionableFailures() = runBlocking {
        val cases = listOf(
            400 to MediaFailure.InvalidImage,
            401 to MediaFailure.SessionExpired,
            403 to MediaFailure.Forbidden,
            413 to MediaFailure.TooLarge,
            429 to MediaFailure.TooManyRequests,
            503 to MediaFailure.ServiceUnavailable,
            422 to MediaFailure.RequestRejected
        )
        cases.forEach { (status, expected) ->
            val api = FakeMediaApi(response = errorResponse(status))
            val repository = MediaRepositoryImpl(api, FakeTokenStore("qa-token"), "campus-a", "STUDENT")

            assertSame("HTTP $status", expected, repository.uploadTaskSubmissionImage(
                "work.jpg", "image/jpeg", byteArrayOf(1)
            ).exceptionOrNull())
            assertEquals(1, api.calls)
        }
    }

    @Test
    fun disconnectedUploadReturnsNetworkFailureAndIsNotSilentlyRetried() = runBlocking {
        val api = FakeMediaApi(failure = IOException("connection lost"))
        val repository = MediaRepositoryImpl(api, FakeTokenStore("qa-token"), "campus-a", "STUDENT")

        val result = repository.uploadTaskSubmissionImage("work.jpg", "image/jpeg", byteArrayOf(1))

        assertSame(MediaFailure.NetworkUnavailable, result.exceptionOrNull())
        assertEquals("a potentially committed upload must not be replayed automatically", 1, api.calls)
    }

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(code, "test failure".toResponseBody("text/plain".toMediaType()))

    private class FakeTokenStore(var value: String?) : SessionTokenStore {
        override fun read(): String? = value
        override fun write(token: String) { value = token }
        override fun clear() { value = null }
    }

    private class FakeMediaApi(
        var response: Response<MediaAssetDto> = Response.success(
            MediaAssetDto(
                id = "asset-01",
                kind = "TASK_SUBMISSION",
                mimeType = "image/png",
                byteSize = 4,
                width = 1,
                height = 1,
                checksum = "test-checksum",
                storageKey = "qa/asset-01",
                createdAt = "2026-11-27T00:00:00Z"
            )
        ),
        var failure: IOException? = null
    ) : MediaApi {
        var calls = 0
        var lastBearerToken: String? = null
        var lastCampusId: String? = null
        var lastKind: String? = null
        var lastFile: MultipartBody.Part? = null

        override suspend fun upload(
            bearerToken: String,
            campusId: String,
            kind: String,
            file: MultipartBody.Part
        ): Response<MediaAssetDto> {
            calls += 1
            lastBearerToken = bearerToken
            lastCampusId = campusId
            lastKind = kind
            lastFile = file
            failure?.let { throw it }
            return response
        }
    }
}
