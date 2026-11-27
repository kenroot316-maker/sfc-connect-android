package ph.edu.sfc.connect.data.repository

import java.io.IOException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ph.edu.sfc.connect.data.remote.media.MediaApi
import ph.edu.sfc.connect.data.remote.media.MediaAssetDto
import ph.edu.sfc.connect.data.security.SessionTokenStore
import ph.edu.sfc.connect.domain.repository.MediaRepository
import retrofit2.Response

/** Uploads only the learner's own coursework images through the authenticated media API. */
class MediaRepositoryImpl(
    private val api: MediaApi,
    private val tokenStore: SessionTokenStore,
    private val campusId: String?,
    private val role: String
) : MediaRepository {

    override suspend fun uploadTaskSubmissionImage(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<MediaAssetDto> {
        validateTaskSubmissionImage(role, campusId, mimeType, bytes)?.let { return Result.failure(it) }
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(MediaFailure.CampusContextRequired)
        val canonicalMime = canonicalTaskImageMimeType(mimeType)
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
                campusId = campus,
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
            return Result.failure(mediaUploadHttpFailure(code()))
        }
        return body()?.let { Result.success(it) } ?: Result.failure(MediaFailure.InvalidResponse)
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

/** Pure guard shared by the upload path and deterministic QA tests. */
internal fun validateTaskSubmissionImage(
    role: String,
    campusId: String?,
    mimeType: String,
    bytes: ByteArray
): MediaFailure? {
    if (!RoleAccessPolicy.canUploadTaskAttachment(role)) return MediaFailure.Forbidden
    if (campusId.isNullOrBlank()) return MediaFailure.CampusContextRequired
    if (bytes.isEmpty()) return MediaFailure.EmptyFile
    if (bytes.size > 5 * 1024 * 1024) return MediaFailure.TooLarge
    val mime = canonicalTaskImageMimeType(mimeType)
    if (mime !in setOf("image/jpeg", "image/png", "image/webp")) return MediaFailure.UnsupportedType
    return null
}

internal fun canonicalTaskImageMimeType(mimeType: String): String =
    mimeType.lowercase().substringBefore(';').trim()

internal fun mediaUploadHttpFailure(code: Int): MediaFailure = when (code) {
    400 -> MediaFailure.InvalidImage
    401 -> MediaFailure.SessionExpired
    403 -> MediaFailure.Forbidden
    413 -> MediaFailure.TooLarge
    429 -> MediaFailure.TooManyRequests
    in 500..599 -> MediaFailure.ServiceUnavailable
    else -> MediaFailure.RequestRejected
}
