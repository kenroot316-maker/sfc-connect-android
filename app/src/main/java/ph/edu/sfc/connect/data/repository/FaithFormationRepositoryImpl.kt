package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.faith.FaithApi
import ph.edu.sfc.connect.data.remote.faith.FaithEventDto
import ph.edu.sfc.connect.data.remote.faith.FaithOverviewDto
import ph.edu.sfc.connect.data.remote.faith.FaithSacramentDto
import ph.edu.sfc.connect.data.remote.faith.FaithServiceLogDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.FaithFormationRepository
import retrofit2.Response

/** Read-only Faith Formation access for FFC and campus administrators. */
class FaithFormationRepositoryImpl(
    private val api: FaithApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : FaithFormationRepository {
    private val allowedRoles = setOf("FFC", "SUPER_ADMIN", "CAMPUS_ADMIN")

    override suspend fun loadOverview(): Result<FaithFormationOverview> =
        request { token, campus -> api.overview(token, campus).checked { it.toDomain() } }

    override suspend fun loadEvents(): Result<List<FaithFormationEvent>> =
        request { token, campus -> api.events(token, campus).checked { rows -> rows.map(FaithEventDto::toDomain) } }

    override suspend fun loadSacraments(): Result<List<FaithSacramentRecord>> =
        request { token, campus -> api.sacraments(token, campus).checked { rows -> rows.map(FaithSacramentDto::toDomain) } }

    override suspend fun loadServiceLogs(): Result<List<FaithServiceHourLog>> =
        request { token, campus -> api.serviceLogs(token, campus).checked { rows -> rows.map(FaithServiceLogDto::toDomain) } }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (role !in allowedRoles) return Result.failure(FaithFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(FaithFailure.CampusRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(FaithFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(FaithFailure.NetworkUnavailable) }
        catch (e: FaithFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(FaithFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> FaithFailure.SessionExpired
            403 -> FaithFailure.DisabledOrForbidden
            404 -> FaithFailure.NotFound
            429 -> FaithFailure.TooManyRequests
            in 500..599 -> FaithFailure.ServiceUnavailable
            else -> FaithFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(FaithFailure.InvalidResponse)
        return try { Result.success(map(body)) }
        catch (_: Exception) { Result.failure(FaithFailure.InvalidResponse) }
    }

    private fun FaithOverviewDto.toDomain() = FaithFormationOverview(
        upcomingEvents, totalEvents, sacraments,
        sacramentsByType.map { FaithSacramentCount(it.type, it.count) },
        pendingServiceLogs, approvedHours
    )

    private fun FaithEventDto.toDomain() = FaithFormationEvent(
        id, title, kind, startsAt, endsAt, location, description, upcoming, attendanceCount
    )

    private fun FaithSacramentDto.toDomain() = FaithSacramentRecord(
        id = id,
        studentName = listOf(student.person.firstName, student.person.lastName).filter(String::isNotBlank).joinToString(" "),
        lrn = student.lrn,
        type = type,
        churchName = churchName,
        date = date,
        officiant = officiant,
        notes = notes
    )

    private fun FaithServiceLogDto.toDomain() = FaithServiceHourLog(
        id = id,
        studentName = listOf(student.person.firstName, student.person.lastName).filter(String::isNotBlank).joinToString(" "),
        lrn = student.lrn,
        date = date,
        hours = hours,
        description = description,
        status = status,
        reviewNote = reviewNote,
        reviewerName = reviewedBy?.name
    )
}

sealed class FaithFailure(message: String) : Exception(message) {
    data object CampusRequired : FaithFailure("A campus account is required.")
    data object SessionUnavailable : FaithFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : FaithFailure("Your session has expired. Sign in again.")
    data object Forbidden : FaithFailure("Faith Formation is not available to this role.")
    data object DisabledOrForbidden : FaithFailure("Faith Formation is disabled for this campus or your role is not authorized.")
    data object NotFound : FaithFailure("The requested Faith Formation record was not found.")
    data object TooManyRequests : FaithFailure("Please wait before trying again.")
    data object ServiceUnavailable : FaithFailure("Faith Formation is temporarily unavailable.")
    data object NetworkUnavailable : FaithFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : FaithFailure("The Faith Formation service returned an invalid response.")
    data object RequestRejected : FaithFailure("The request could not be completed.")
    data object Unexpected : FaithFailure("Something went wrong. Please try again.")
}
