package ph.edu.sfc.connect.data.repository

import java.io.IOException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ph.edu.sfc.connect.data.remote.media.MediaApi
import ph.edu.sfc.connect.data.remote.media.MediaAssetDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.repository.MediaRepository
import retrofit2.Response

/** Uploads only the learner's own coursework images through the authenticated media API. */
class MediaRepositoryImpl(
    private val api: MediaApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : MediaRepository {

    override suspend fun uploadTaskSubmissionImage(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<MediaAssetDto> {
        if (!RoleAccessPolicy.canUploadTaskAttachment(role)) return Result.failure(MediaFailure.Forbidden)
        if (campusId.isNullOrBlank()) return Result.failure(MediaFailure.CampusContextRequired)
        if (bytes.isEmpty()) return Result.failure(MediaFailure.EmptyFile)
        if (bytes.size > MAX_IMAGE_BYTES) return Result.failure(MediaFailure.TooLarge)
        val canonicalMime = mimeType.lowercase().substringBefore(';').trim()
        if (canonicalMime !in ALLOWED_IMAGE_MIMES) return Result.failure(MediaFailure.UnsupportedType)
        val token = try {
            tokenStore.read()
        } catch (_: Exception) {
            null
        } ?: return Result.failure(MediaFailure.SessionUnavailable)

        val safeName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .filter { it.isLetterOrDigit() || it in "._-" }
            .take(120)
            .ifBlank { "task-submission-image" }
        val requestBody = bytes.toRequestBody(canonicalMime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", safeName, requestBody)

        return try {
            val response = api.upload(
                bearerToken = "Bearer $token",
                campusId = campusId,
                kind = "TASK_SUBMISSION",
                file = part
            )
            response.checked()
        } catch (_: IOException) {
            Result.failure(MediaFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(MediaFailure.Unexpected)
        }
    }

    private fun Response<MediaAssetDto>.checked(): Result<MediaAssetDto> {
        if (!isSuccessful) {
            return Result.failure(when (code()) {
                400 -> MediaFailure.InvalidImage
                401 -> MediaFailure.SessionExpired
                403 -> MediaFailure.Forbidden
                413 -> MediaFailure.TooLarge
                429 -> MediaFailure.TooManyRequests
                in 500..599 -> MediaFailure.ServiceUnavailable
                else -> MediaFailure.RequestRejected
            })
        }
        return body()?.let { Result.success(it) } ?: Result.failure(MediaFailure.InvalidResponse)
    }

    companion object {
        private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024
        private val ALLOWED_IMAGE_MIMES = setOf("image/jpeg", "image/png", "image/webp")
    }
}

sealed class MediaFailure(message: String) : Exception(message) {
    data object CampusContextRequired : MediaFailure("Your school account does not have a campus context.")
    data object SessionUnavailable : MediaFailure("Your sign-in session is unavailable. Sign in again.")
    data object SessionExpired : MediaFailure("Your session has expired. Sign in again.")
    data object Forbidden : MediaFailure("Your account is not allowed to upload this image.")
    data object EmptyFile : MediaFailure("The selected image is empty.")
    data object TooLarge : MediaFailure("Images must be 5 MB or smaller.")
    data object UnsupportedType : MediaFailure("Choose a JPEG, PNG or WebP image.")
    data object InvalidImage : MediaFailure("The server rejected this image. Choose a valid JPEG, PNG or WebP file under 5 MB.")
    data object TooManyRequests : MediaFailure("Please wait a moment before uploading another image.")
    data object ServiceUnavailable : MediaFailure("The school media service is temporarily unavailable.")
    data object NetworkUnavailable : MediaFailure("Unable to upload the image. Check your connection and try again.")
    data object InvalidResponse : MediaFailure("The school media service returned an invalid upload response.")
    data object RequestRejected : MediaFailure("The image upload could not be completed.")
    data object Unexpected : MediaFailure("Something went wrong while uploading the image.")
}
