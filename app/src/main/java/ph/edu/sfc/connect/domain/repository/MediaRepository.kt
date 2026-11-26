package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.data.remote.media.MediaAssetDto

interface MediaRepository {
    /** Uploads a JPEG, PNG or WebP image for the authenticated learner's own task submission. */
    suspend fun uploadTaskSubmissionImage(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<MediaAssetDto>
}
