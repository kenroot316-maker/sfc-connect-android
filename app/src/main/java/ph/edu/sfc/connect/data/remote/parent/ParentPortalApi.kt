package ph.edu.sfc.connect.data.remote.parent

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

/** Parent routes verified in I-LEARN PortalController; child IDs are server-checked against GuardianStudent. */
interface ParentPortalApi {
    @GET("v1/portal/children")
    suspend fun children(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String): Response<ParentChildrenDto>

    @GET("v1/portal/children/{id}")
    suspend fun child(@Header("Authorization") bearerToken: String, @Header("x-tenant-id") campusId: String, @Path("id") childId: String): Response<ParentChildDetailDto>
}
