package ph.edu.sfc.connect.data.remote.governance

import com.google.gson.JsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface NetworkApi {
    @GET("v1/network/summary")
    suspend fun networkSummary(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?
    ): Response<NetworkSummaryDto>
}

interface AdminGovernanceApi {
    @GET("v1/tenancy/campuses")
    suspend fun campuses(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?
    ): Response<List<CampusDto>>

    @GET("v1/tenancy/campuses/{id}")
    suspend fun campusDetail(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Path("id") requestedCampusId: String
    ): Response<CampusDetailDto>

    @PATCH("v1/tenancy/campuses/{id}")
    suspend fun updateCampus(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Path("id") requestedCampusId: String,
        @Body body: UpdateCampusRequestDto
    ): Response<CampusDto>

    @GET("v1/audit")
    suspend fun auditEntries(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Query("q") query: String?,
        @Query("entity") entity: String?,
        @Query("action") action: String?,
        @Query("campusId") filterCampusId: String?,
        @Query("limit") limit: Int
    ): Response<List<AuditEntryDto>>

    @Streaming
    @GET("v1/audit/export")
    suspend fun exportAuditCsv(
        @Header("Authorization") bearer: String,
        @Header("x-tenant-id") campusId: String?,
        @Query("q") query: String?,
        @Query("entity") entity: String?,
        @Query("action") action: String?,
        @Query("campusId") filterCampusId: String?
    ): Response<ResponseBody>
}

data class NetworkSummaryDto(
    val generatedAt: String = "",
    val campuses: List<CampusMetricsDto> = emptyList(),
    val totals: CampusMetricsDto? = null
)

data class CampusMetricsDto(
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val levelTypes: List<String> = emptyList(),
    val academicYear: AcademicYearSummaryDto? = null,
    val enrolled: Int = 0,
    val capacity: Int = 0,
    val fillPct: Int = 0,
    val assessedTotal: Double = 0.0,
    val collectedTotal: Double = 0.0,
    val collectionRatePct: Int = 0,
    val attendanceMarks: Int = 0,
    val attendanceRatePct: Int? = null,
    val atRiskCount: Int = 0
)

data class AcademicYearSummaryDto(
    val id: String = "",
    val code: String = ""
)

data class CampusDto(
    val id: String = "",
    val organizationId: String = "",
    val name: String = "",
    val slug: String = "",
    val levelTypes: List<String> = emptyList(),
    val faithFormationEnabled: Boolean = false,
    val featureFlags: JsonObject? = null
)

data class CampusCountsDto(
    val students: Int = 0,
    val academicYears: Int = 0,
    val sections: Int = 0,
    val users: Int = 0
)

data class CampusDetailDto(
    val id: String = "",
    val organizationId: String = "",
    val name: String = "",
    val slug: String = "",
    val levelTypes: List<String> = emptyList(),
    val faithFormationEnabled: Boolean = false,
    val featureFlags: JsonObject? = null,
    val counts: CampusCountsDto? = null
)

data class UpdateCampusRequestDto(
    val name: String? = null,
    val faithFormationEnabled: Boolean? = null,
    val featureFlags: JsonObject? = null,
    val levelTypes: List<String>? = null
)

data class AuditEntryDto(
    val id: String = "",
    val campusId: String? = null,
    val actorName: String = "",
    val action: String = "",
    val entity: String = "",
    val entityId: String? = null,
    val meta: JsonObject? = null,
    val createdAt: String = ""
)
