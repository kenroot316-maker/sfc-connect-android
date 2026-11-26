package ph.edu.sfc.connect.data.remote.media

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

/** Authenticated image upload contract for the I-LEARN media pipeline. */
interface MediaApi {
    @Multipart
    @POST("v1/media")
    suspend fun upload(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("kind") kind: String,
        @Part file: MultipartBody.Part
    ): Response<MediaAssetDto>
}

data class MediaAssetDto(
    val id: String,
    val kind: String,
    val mimeType: String,
    val byteSize: Int,
    val width: Int? = null,
    val height: Int? = null,
    val checksum: String,
    val storageKey: String,
    val createdAt: String
)
