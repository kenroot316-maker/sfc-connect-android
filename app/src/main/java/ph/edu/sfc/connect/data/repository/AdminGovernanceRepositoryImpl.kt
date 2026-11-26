package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.governance.AdminGovernanceApi
import ph.edu.sfc.connect.data.remote.governance.AuditEntryDto
import ph.edu.sfc.connect.data.remote.governance.CampusDetailDto
import ph.edu.sfc.connect.data.remote.governance.CampusDto
import ph.edu.sfc.connect.data.remote.governance.CampusMetricsDto
import ph.edu.sfc.connect.data.remote.governance.NetworkApi
import ph.edu.sfc.connect.data.remote.governance.NetworkSummaryDto
import ph.edu.sfc.connect.data.remote.governance.UpdateCampusRequestDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.AuditEntry
import ph.edu.sfc.connect.domain.model.CampusCounts
import ph.edu.sfc.connect.domain.model.CampusMetrics
import ph.edu.sfc.connect.domain.model.GovernedCampus
import ph.edu.sfc.connect.domain.model.NetworkSummary
import ph.edu.sfc.connect.domain.repository.AdminGovernanceRepository
import retrofit2.Response

class AdminGovernanceRepositoryImpl(
    private val networkApi: NetworkApi,
    private val governanceApi: AdminGovernanceApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : AdminGovernanceRepository {
    private val canViewNetwork = role in setOf("SUPER_ADMIN", "HR_OFFICER")
    private val canViewCampusDirectory = role in setOf("SUPER_ADMIN", "HR_OFFICER")
    private val canEditCampus = role == "SUPER_ADMIN"
    private val canReadAudit = role in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN", "PRINCIPAL")

    override suspend fun loadNetworkSummary(): Result<NetworkSummary> {
        if (!canViewNetwork) return Result.failure(GovernanceFailure.Forbidden)
        return request { bearer, tenant ->
            networkApi.networkSummary(bearer, tenant).checked { dto ->
                NetworkSummary(
                    generatedAt = dto.generatedAt,
                    campuses = dto.campuses.map(CampusMetricsDto::toDomain),
                    totals = dto.totals?.toDomain()
                )
            }
        }
    }

    override suspend fun listCampuses(): Result<List<GovernedCampus>> {
        if (!canViewCampusDirectory) return Result.failure(GovernanceFailure.Forbidden)
        return request { bearer, tenant ->
            governanceApi.campuses(bearer, tenant).checked { rows ->
                rows.map { it.toDomain(null) }
            }
        }
    }

    override suspend fun loadCampusDetail(campusId: String): Result<GovernedCampus> {
        if (campusId.isBlank()) return Result.failure(GovernanceFailure.InvalidRequest)
        if (role == "CAMPUS_ADMIN" && campusId != this.campusId) {
            return Result.failure(GovernanceFailure.Forbidden)
        }
        if (role !in setOf("SUPER_ADMIN", "HR_OFFICER", "CAMPUS_ADMIN")) {
            return Result.failure(GovernanceFailure.Forbidden)
        }
        return request { bearer, tenant ->
            governanceApi.campusDetail(bearer, tenant, campusId).checked { it.toDomain() }
        }
    }

    override suspend fun updateCampus(
        campusId: String,
        name: String,
        faithFormationEnabled: Boolean,
        levelTypes: List<String>
    ): Result<GovernedCampus> {
        if (!canEditCampus) return Result.failure(GovernanceFailure.Forbidden)
        val cleanName = name.trim()
        val allowedLevels = setOf("JHS", "SHS", "COLLEGE")
        val normalizedLevels = levelTypes.distinct()
        if (campusId.isBlank() || cleanName.isBlank() || cleanName.length > 120 ||
            normalizedLevels.any { it !in allowedLevels }
        ) return Result.failure(GovernanceFailure.InvalidRequest)

        return request { bearer, tenant ->
            governanceApi.updateCampus(
                bearer,
                tenant,
                campusId,
                UpdateCampusRequestDto(
                    name = cleanName,
                    faithFormationEnabled = faithFormationEnabled,
                    levelTypes = normalizedLevels
                )
            ).checked { it.toDomain(null) }
        }
    }

    override suspend fun listAudit(
        query: String?,
        entity: String?,
        action: String?,
        campusId: String?,
        limit: Int
    ): Result<List<AuditEntry>> {
        if (!canReadAudit) return Result.failure(GovernanceFailure.Forbidden)
        return request { bearer, tenant ->
            governanceApi.auditEntries(
                bearer,
                tenant,
                query.clean(),
                entity.clean(),
                action.clean(),
                // Campus Admin and Principal are always constrained by the server
                // to their own campus. Do not present a network selector to them.
                if (role in setOf("SUPER_ADMIN", "HR_OFFICER")) campusId.clean() else null,
                limit.coerceIn(1, 500)
            ).checked { rows -> rows.map { it.toDomain() } }
        }
    }

    override suspend fun exportAuditCsv(
        query: String?,
        entity: String?,
        action: String?,
        campusId: String?
    ): Result<String> {
        if (!canReadAudit) return Result.failure(GovernanceFailure.Forbidden)
        return request { bearer, tenant ->
            val response = governanceApi.exportAuditCsv(
                bearer,
                tenant,
                query.clean(),
                entity.clean(),
                action.clean(),
                if (role in setOf("SUPER_ADMIN", "HR_OFFICER")) campusId.clean() else null
            )
            response.checked { body ->
                body.use { csv ->
                    val result = csv.string()
                    if (result.isBlank() || result.length > MAX_CSV_CHARS) {
                        throw GovernanceFailure.InvalidResponse
                    }
                    result
                }
            }
        }
    }

    private suspend fun <T> request(
        call: suspend (String, String?) -> Result<T>
    ): Result<T> {
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(GovernanceFailure.SessionUnavailable)
        return try {
            call("Bearer $token", campusId?.takeIf(String::isNotBlank))
        } catch (_: IOException) {
            Result.failure(GovernanceFailure.NetworkUnavailable)
        } catch (error: GovernanceFailure) {
            Result.failure(error)
        } catch (_: Exception) {
            Result.failure(GovernanceFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            400 -> GovernanceFailure.InvalidRequest
            401 -> GovernanceFailure.SessionExpired
            403 -> GovernanceFailure.Forbidden
            404 -> GovernanceFailure.NotFound
            429 -> GovernanceFailure.TooManyRequests
            in 500..599 -> GovernanceFailure.ServiceUnavailable
            else -> GovernanceFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(GovernanceFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (error: GovernanceFailure) {
            Result.failure(error)
        } catch (_: Exception) {
            Result.failure(GovernanceFailure.InvalidResponse)
        }
    }

    private fun CampusMetricsDto.toDomain() = CampusMetrics(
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

    private fun CampusDto.toDomain(counts: ph.edu.sfc.connect.data.remote.governance.CampusCountsDto? = null) =
        GovernedCampus(
            id = id,
            organizationId = organizationId,
            name = name,
            slug = slug,
            levelTypes = levelTypes,
            faithFormationEnabled = faithFormationEnabled,
            counts = counts?.let { CampusCounts(it.students, it.academicYears, it.sections, it.users) }
        )

    private fun CampusDetailDto.toDomain() = GovernedCampus(
        id = id,
        organizationId = organizationId,
        name = name,
        slug = slug,
        levelTypes = levelTypes,
        faithFormationEnabled = faithFormationEnabled,
        counts = counts?.let { CampusCounts(it.students, it.academicYears, it.sections, it.users) }
    )

    private fun AuditEntryDto.toDomain() = AuditEntry(
        id = id,
        campusId = campusId,
        actorName = actorName,
        action = action,
        entity = entity,
        entityId = entityId,
        metaJson = meta?.toString(),
        createdAt = createdAt
    )

    private fun String?.clean() = this?.trim()?.takeIf(String::isNotEmpty)

    companion object {
        private const val MAX_CSV_CHARS = 5_000_000
    }
}

sealed class GovernanceFailure(message: String) : Exception(message) {
    data object SessionUnavailable : GovernanceFailure("Your secure session is unavailable. Sign in again.")
    data object SessionExpired : GovernanceFailure("Your session has expired. Sign in again.")
    data object Forbidden : GovernanceFailure("Your signed-in role cannot access this administration feature.")
    data object NotFound : GovernanceFailure("The requested campus record was not found.")
    data object TooManyRequests : GovernanceFailure("Too many requests. Wait before trying again.")
    data object ServiceUnavailable : GovernanceFailure("The school governance service is temporarily unavailable.")
    data object NetworkUnavailable : GovernanceFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : GovernanceFailure("The school governance service returned an invalid response.")
    data object InvalidRequest : GovernanceFailure("Check the filters or campus settings and try again.")
    data object RequestRejected : GovernanceFailure("The school governance service rejected this request.")
    data object Unexpected : GovernanceFailure("Something went wrong. Please try again.")
}
