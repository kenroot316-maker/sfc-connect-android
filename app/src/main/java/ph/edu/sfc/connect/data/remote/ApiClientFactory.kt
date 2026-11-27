package ph.edu.sfc.connect.data.remote

import okhttp3.OkHttpClient
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import ph.edu.sfc.connect.data.remote.auth.AuthApi
import ph.edu.sfc.connect.data.remote.academic.AcademicApi
import ph.edu.sfc.connect.data.remote.student.StudentPortalApi
import ph.edu.sfc.connect.data.remote.parent.ParentPortalApi
import ph.edu.sfc.connect.data.remote.elections.ElectionsApi
import ph.edu.sfc.connect.data.remote.elections.ElectionAdminApi
import ph.edu.sfc.connect.data.remote.communication.CommunicationApi
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsApi
import ph.edu.sfc.connect.data.remote.admissions.AdmissionsAdminApi
import ph.edu.sfc.connect.data.remote.tasks.TasksApi
import ph.edu.sfc.connect.data.remote.attendance.AttendanceApi
import ph.edu.sfc.connect.data.remote.grading.GradingApi
import ph.edu.sfc.connect.data.remote.excuses.ExcusesApi
import ph.edu.sfc.connect.data.remote.media.MediaApi
import ph.edu.sfc.connect.data.remote.finance.FinanceApi
import ph.edu.sfc.connect.data.remote.faith.FaithApi
import ph.edu.sfc.connect.data.remote.audit.AuditApi
import ph.edu.sfc.connect.data.remote.network.NetworkApi
import ph.edu.sfc.connect.data.remote.enrollment.EnrollmentApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Creates the API client only when the caller supplies an approved HTTPS origin.
 * No production host or credential is embedded in the Android application.
 */
object ApiClientFactory {
    fun createAuthApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AuthApi {
        val uri = URI(baseUrl)
        require(uri.scheme?.equals("https", ignoreCase = true) == true) { "The API must use HTTPS." }
        require(!uri.host.isNullOrBlank()) { "A valid API host is required." }
        require(uri.rawUserInfo == null) { "Credentials must not be embedded in the API URL." }
        require(uri.query == null && uri.fragment == null) { "The API base URL cannot contain a query or fragment." }
        require(baseUrl.endsWith("/")) { "The API base URL must end with '/'." }

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApi::class.java)
    }

    fun createCommunicationApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): CommunicationApi {
        val uri = URI(baseUrl)
        require(uri.scheme?.equals("https", ignoreCase = true) == true) { "The API must use HTTPS." }
        require(!uri.host.isNullOrBlank()) { "A valid API host is required." }
        require(uri.rawUserInfo == null) { "Credentials must not be embedded in the API URL." }
        require(uri.query == null && uri.fragment == null) { "The API base URL cannot contain a query or fragment." }
        require(baseUrl.endsWith("/")) { "The API base URL must end with '/'." }

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CommunicationApi::class.java)
    }


    fun createAdmissionsApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AdmissionsApi {
        val uri = URI(baseUrl)
        require(uri.scheme?.equals("https", ignoreCase = true) == true) { "The API must use HTTPS." }
        require(!uri.host.isNullOrBlank()) { "A valid API host is required." }
        require(uri.rawUserInfo == null) { "Credentials must not be embedded in the API URL." }
        require(uri.query == null && uri.fragment == null) { "The API base URL cannot contain a query or fragment." }
        require(baseUrl.endsWith("/")) { "The API base URL must end with '/'." }

        // Admissions has non-idempotent writes; avoid silently replaying POST requests.
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient.newBuilder().retryOnConnectionFailure(false).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AdmissionsApi::class.java)
    }


    fun createAdmissionsAdminApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AdmissionsAdminApi {
        val uri = URI(baseUrl)
        require(uri.scheme?.equals("https", ignoreCase = true) == true) { "The API must use HTTPS." }
        require(!uri.host.isNullOrBlank()) { "A valid API host is required." }
        require(uri.rawUserInfo == null) { "Credentials must not be embedded in the API URL." }
        require(uri.query == null && uri.fragment == null) { "The API base URL cannot contain a query or fragment." }
        require(baseUrl.endsWith("/")) { "The API base URL must end with '/'." }

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient.newBuilder().retryOnConnectionFailure(false).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AdmissionsAdminApi::class.java)
    }

    fun createAcademicApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AcademicApi =
        createValidatedRetrofit(baseUrl, httpClient).create(AcademicApi::class.java)

    fun createStudentPortalApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): StudentPortalApi =
        createValidatedRetrofit(baseUrl, httpClient).create(StudentPortalApi::class.java)

    fun createParentPortalApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): ParentPortalApi =
        // Portal payment initiation/confirmation are non-idempotent writes; never transparently replay them.
        createValidatedRetrofit(baseUrl, httpClient.newBuilder().retryOnConnectionFailure(false).build())
            .create(ParentPortalApi::class.java)

    fun createElectionsApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): ElectionsApi =
        createValidatedRetrofit(baseUrl, httpClient).create(ElectionsApi::class.java)

    fun createElectionAdminApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): ElectionAdminApi =
        createValidatedRetrofit(baseUrl, httpClient).create(ElectionAdminApi::class.java)

    fun createTasksApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): TasksApi =
        createValidatedRetrofit(baseUrl, httpClient).create(TasksApi::class.java)

    fun createAttendanceApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AttendanceApi =
        createValidatedRetrofit(baseUrl, httpClient.newBuilder().retryOnConnectionFailure(false).build()).create(AttendanceApi::class.java)

    fun createGradingApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): GradingApi =
        createValidatedRetrofit(
            baseUrl,
            httpClient.newBuilder().retryOnConnectionFailure(false).build(),
            GsonBuilder().serializeNulls().create()
        ).create(GradingApi::class.java)

    fun createExcusesApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): ExcusesApi =
        createValidatedRetrofit(
            baseUrl,
            httpClient.newBuilder().retryOnConnectionFailure(false).build()
        ).create(ExcusesApi::class.java)

    fun createFinanceApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): FinanceApi =
        // Never transparently replay payment, refund, void or other financial writes.
        createValidatedRetrofit(
            baseUrl,
            httpClient.newBuilder().retryOnConnectionFailure(false).build(),
            GsonBuilder().serializeNulls().create()
        ).create(FinanceApi::class.java)

    fun createFaithApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): FaithApi =
        createValidatedRetrofit(baseUrl, httpClient).create(FaithApi::class.java)

    fun createAuditApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): AuditApi =
        createValidatedRetrofit(baseUrl, httpClient).create(AuditApi::class.java)

    fun createNetworkApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): NetworkApi =
        createValidatedRetrofit(baseUrl, httpClient).create(NetworkApi::class.java)

    fun createEnrollmentApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): EnrollmentApi =
        createValidatedRetrofit(baseUrl, httpClient.newBuilder().retryOnConnectionFailure(false).build()).create(EnrollmentApi::class.java)

    fun createMediaApi(baseUrl: String, httpClient: OkHttpClient = defaultHttpClient()): MediaApi =
        createValidatedRetrofit(
            baseUrl,
            // Uploads create a MediaAsset row; do not replay a POST after an uncertain connection.
            httpClient.newBuilder().retryOnConnectionFailure(false).build()
        ).create(MediaApi::class.java)

    private fun createValidatedRetrofit(
        baseUrl: String,
        httpClient: OkHttpClient,
        gson: Gson = Gson()
    ): Retrofit {
        val uri = URI(baseUrl)
        require(uri.scheme?.equals("https", ignoreCase = true) == true) { "The API must use HTTPS." }
        require(!uri.host.isNullOrBlank()) { "A valid API host is required." }
        require(uri.rawUserInfo == null) { "Credentials must not be embedded in the API URL." }
        require(uri.query == null && uri.fragment == null) { "The API base URL cannot contain a query or fragment." }
        require(baseUrl.endsWith("/")) { "The API base URL must end with '/'." }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()
}
