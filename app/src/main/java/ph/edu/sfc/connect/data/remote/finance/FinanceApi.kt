package ph.edu.sfc.connect.data.remote.finance

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Read-only finance contracts exposed by I-LEARN.
 *
 * Mutating finance operations (record, confirm, refund, void, and assessment
 * creation) are intentionally excluded from this first mobile slice. The
 * server remains authoritative for tenant scope and statement access.
 */
interface FinanceApi {
    @GET("v1/finance/overview")
    suspend fun overview(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("day") day: String? = null
    ): Response<FinanceOverviewDto>

    @GET("v1/finance/students/{studentId}/statement")
    suspend fun studentStatement(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Path("studentId") studentId: String
    ): Response<StudentStatementDto>

    @GET("v1/finance/reports/collections")
    suspend fun collections(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("day") day: String? = null,
        @Query("orFrom") orFrom: String? = null,
        @Query("orTo") orTo: String? = null
    ): Response<CollectionsReportDto>

    @GET("v1/finance/reports/aging")
    suspend fun aging(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<AgingReportDto>
}
