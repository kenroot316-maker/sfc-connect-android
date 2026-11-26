package ph.edu.sfc.connect.data.remote.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

/** Read-only, network-scoped metrics. I-LEARN enforces SUPER_ADMIN/HR_OFFICER RBAC. */
interface NetworkApi {
    @GET("v1/network/summary")
    suspend fun summary(
        @Header("Authorization") bearerToken: String
    ): Response<NetworkSummaryDto>
}
