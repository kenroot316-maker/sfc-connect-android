package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.audit.AuditApi
import ph.edu.sfc.connect.data.remote.audit.AuditRecordDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.AuditFilters
import ph.edu.sfc.connect.domain.model.AuditRecord
import ph.edu.sfc.connect.domain.repository.AuditRepository

class AuditRepositoryImpl(
    private val api: AuditApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : AuditRepository {
    private val allowedRoles = setOf("SUPER_ADMIN", "CAMPUS_ADMIN", "HR_OFFICER", "PRINCIPAL")

    override suspend fun load(filters: AuditFilters, limit: Int): Result<List<AuditRecord>> {
        if (role !in allowedRoles) return Result.failure(AuditFailure.Forbidden)
        if (limit !in 1..500) return Result.failure(AuditFailure.InvalidLimit)
        val campus = campusId?.takeIf(String::isNotBlank)
        if (role in setOf("CAMPUS_ADMIN", "PRINCIPAL") && campus == null) {
            return Result.failure(AuditFailure.CampusRequired)
        }
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(AuditFailure.SessionUnavailable)
        return try {
            val response = api.list(
                bearerToken = "Bearer $token",
                campusId = campus.orEmpty(),
                query = filters.query.trim().ifEmpty { null },
                entity = filters.entity.trim().ifEmpty { null },
                action = filters.action.trim().ifEmpty { null },
                filterCampusId = filters.campusId.trim().ifEmpty { null },
                limit = limit
            )
            if (!response.isSuccessful) return Result.failure(when (response.code()) {
                401 -> AuditFailure.SessionExpired
                403 -> AuditFailure.Forbidden
                429 -> AuditFailure.TooManyRequests
                in 500..599 -> AuditFailure.ServiceUnavailable
                else -> AuditFailure.RequestRejected
            })
            val rows = response.body() ?: return Result.failure(AuditFailure.InvalidResponse)
            Result.success(rows.map(AuditRecordDto::toDomain))
        } catch (_: IOException) {
            Result.failure(AuditFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(AuditFailure.Unexpected)
        }
    }

    private fun AuditRecordDto.toDomain() = AuditRecord(
        id, campusId, actorName, action, entity, entityId, meta, createdAt
    )
}

sealed class AuditFailure(message: String) : Exception(message) {
    data object Forbidden : AuditFailure("Audit logs are not available to this role.")
    data object CampusRequired : AuditFailure("A campus context is required for this account.")
    data object InvalidLimit : AuditFailure("Audit page size must be between 1 and 500.")
    data object SessionUnavailable : AuditFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : AuditFailure("Your session has expired. Sign in again.")
    data object TooManyRequests : AuditFailure("Please wait before trying again.")
    data object ServiceUnavailable : AuditFailure("Audit service is temporarily unavailable.")
    data object RequestRejected : AuditFailure("The audit request was rejected.")
    data object InvalidResponse : AuditFailure("The audit service returned an invalid response.")
    data object NetworkUnavailable : AuditFailure("Unable to connect. Check your internet connection.")
    data object Unexpected : AuditFailure("Something went wrong. Please try again.")
}
