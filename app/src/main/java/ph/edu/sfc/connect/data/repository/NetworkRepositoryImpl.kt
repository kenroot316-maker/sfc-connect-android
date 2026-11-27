package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.network.NetworkApi
import ph.edu.sfc.connect.data.remote.network.NetworkSummaryDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.CampusMetrics
import ph.edu.sfc.connect.domain.model.NetworkSummary
import ph.edu.sfc.connect.domain.repository.NetworkRepository

/** Authenticated, read-only network summary adapter. The API enforces network RBAC. */
class NetworkRepositoryImpl(
    private val api: NetworkApi,
    private val tokenStore: KeystoreTokenStore,
    private val role: String
) : NetworkRepository {
    override suspend fun loadSummary(): Result<NetworkSummary> {
        if (!RoleAccessPolicy.canReadNetworkOverview(role)) {
            return Result.failure(NetworkFailure.Forbidden)
        }
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(NetworkFailure.SessionUnavailable)
        return try {
            val response = api.summary("Bearer $token")
            if (!response.isSuccessful) {
                return Result.failure(when (response.code()) {
                    401 -> NetworkFailure.SessionExpired
                    403 -> NetworkFailure.Forbidden
                    429 -> NetworkFailure.TooManyRequests
                    in 500..599 -> NetworkFailure.ServiceUnavailable
                    else -> NetworkFailure.RequestRejected
                })
            }
            val body = response.body() ?: return Result.failure(NetworkFailure.InvalidResponse)
            Result.success(body.toDomain())
        } catch (_: IOException) {
            Result.failure(NetworkFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(NetworkFailure.Unexpected)
        }
    }

    private fun NetworkSummaryDto.toDomain() = NetworkSummary(
        generatedAt = generatedAt,
        campuses = campuses.map { it.toDomain() },
        totals = totals.toDomain()
    )

    private fun ph.edu.sfc.connect.data.remote.network.CampusMetricsDto.toDomain() = CampusMetrics(
        id = id,
        name = name,
        slug = slug,
        levelTypes = levelTypes,
        academicYearCode = academicYear?.code,
        enrolled = enrolled,
        capacity = capacity,
        fillPct = fillPct,
        assessedTotal = assessedTotal,
        collectedTotal = collectedTotal,
        collectionRatePct = collectionRatePct,
        attendanceMarks = attendanceMarks,
        attendanceRatePct = attendanceRatePct,
        atRiskCount = atRiskCount
    )
}

sealed class NetworkFailure(message: String) : Exception(message) {
    data object SessionUnavailable : NetworkFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : NetworkFailure("Your session has expired. Sign in again.")
    data object Forbidden : NetworkFailure("Network overview is restricted to authorized network roles.")
    data object TooManyRequests : NetworkFailure("Too many requests. Please wait and try again.")
    data object ServiceUnavailable : NetworkFailure("The network service is temporarily unavailable.")
    data object NetworkUnavailable : NetworkFailure("Unable to connect. Check your internet connection.")
    data object RequestRejected : NetworkFailure("The network overview request was rejected.")
    data object InvalidResponse : NetworkFailure("The server returned an invalid network overview.")
    data object Unexpected : NetworkFailure("Unable to load the network overview right now.")
}
