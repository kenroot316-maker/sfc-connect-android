package ph.edu.sfc.connect.data.remote.academic

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Read-only academic contracts verified against the I-LEARN AcademicController.
 * These routes are role-restricted by the server and require campus tenant scope.
 * Never call them until an approved non-production API is configured.
 */
interface AcademicApi {
    @GET("v1/academic/years")
    suspend fun academicYears(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<AcademicYearsDto>

    @GET("v1/academic/sections")
    suspend fun sections(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("academicYearId") academicYearId: String? = null,
        @Query("levelType") levelType: String? = null,
        @Query("gradeLevel") gradeLevel: String? = null
    ): Response<List<AcademicSectionDto>>

    @GET("v1/academic/subjects")
    suspend fun subjects(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("levelType") levelType: String? = null,
        @Query("gradeLevel") gradeLevel: String? = null,
        @Query("q") search: String? = null
    ): Response<List<AcademicSubjectDto>>

    @GET("v1/academic/faculty")
    suspend fun faculty(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String
    ): Response<List<AcademicFacultyDto>>

    @GET("v1/academic/loads")
    suspend fun loads(
        @Header("Authorization") bearerToken: String,
        @Header("x-tenant-id") campusId: String,
        @Query("termId") termId: String? = null,
        @Query("sectionId") sectionId: String? = null,
        @Query("facultyId") facultyId: String? = null,
        @Query("levelType") levelType: String? = null,
        @Query("mine") mine: Boolean? = null,
        @Query("today") today: Boolean? = null
    ): Response<AcademicLoadsDto>
}
