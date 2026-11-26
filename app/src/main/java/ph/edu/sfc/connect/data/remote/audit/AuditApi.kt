package ph.edu.sfc.connect.data.remote.audit

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface AuditApi {
    @GET("v1/audit")
    suspend fun list(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("q") query: String? = null,
        @Query("entity") entity: String? = null,
        @Query("action") action: String? = null,
        @Query("campusId") filterCampusId: String? = null,
        @Query("limit") limit: Int = 200
    ): Response<List<AuditRecordDto>>
}

data class AuditRecordDto(
    val id: String,
    val campusId: String?,
    val actorName: String,
    val action: String,
    val entity: String,
    val entityId: String?,
    val meta: Map<String, Any?>?,
    val createdAt: String
)
