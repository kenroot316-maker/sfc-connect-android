package ph.edu.sfc.connect.data.remote.admissions

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

/**
 * Anonymous applicant portal contracts verified against AdmissionsPublicController.
 * Credentials are headers, never URL parameters. Do not configure this API for
 * production until a dedicated staging origin and test intake are approved.
 */
interface AdmissionsApi {
    @GET("v1/admissions/public/campuses/{code}")
    suspend fun resolveCampus(@Path("code") campusCode: String): Response<AdmissionLandingDto>

    @POST("v1/admissions/public/applications")
    suspend fun createDraft(@Body request: CreateApplicantDraftRequest): Response<CreateApplicantDraftResponse>

    @GET("v1/admissions/public/applications/{reference}")
    suspend fun draft(
        @Path("reference") reference: String,
        @Header("x-draft-token") draftToken: String
    ): Response<ApplicantDraftViewDto>

    @PATCH("v1/admissions/public/applications/{reference}")
    suspend fun saveDraft(
        @Path("reference") reference: String,
        @Header("x-draft-token") draftToken: String,
        @Body request: PatchApplicantDraftRequest
    ): Response<ApplicantDraftViewDto>

    @POST("v1/admissions/public/applications/{reference}/submit")
    suspend fun submit(
        @Path("reference") reference: String,
        @Header("x-draft-token") draftToken: String,
        @Body request: SubmitApplicantDraftRequest
    ): Response<SubmitApplicantDraftResponse>

    @POST("v1/admissions/public/lookup")
    suspend fun lookup(@Body request: ApplicantStatusLookupRequest): Response<ApplicantStatusLookupResponse>

    @GET("v1/admissions/public/applications/{reference}/status")
    suspend fun status(
        @Path("reference") reference: String,
        @Header("x-tracking-code") trackingCode: String
    ): Response<ApplicantStatusDto>

    @Multipart
    @POST("v1/admissions/public/applications/{reference}/documents/{requirementCode}")
    suspend fun uploadDocument(
        @Path("reference") reference: String,
        @Path("requirementCode") requirementCode: String,
        @Header("x-draft-token") draftToken: String?,
        @Header("x-tracking-code") trackingCode: String?,
        @Part file: MultipartBody.Part
    ): Response<ApplicantDocumentEnvelopeDto>

    @POST("v1/admissions/public/applications/{reference}/documents/{requirementCode}/defer")
    suspend fun deferDocument(
        @Path("reference") reference: String,
        @Path("requirementCode") requirementCode: String,
        @Header("x-draft-token") draftToken: String?,
        @Header("x-tracking-code") trackingCode: String?
    ): Response<ApplicantDocumentEnvelopeDto>

    @POST("v1/admissions/public/applications/{reference}/documents/{requirementCode}/declare")
    suspend fun declareDocument(
        @Path("reference") reference: String,
        @Path("requirementCode") requirementCode: String,
        @Header("x-draft-token") draftToken: String?,
        @Header("x-tracking-code") trackingCode: String?
    ): Response<ApplicantDocumentEnvelopeDto>
}
