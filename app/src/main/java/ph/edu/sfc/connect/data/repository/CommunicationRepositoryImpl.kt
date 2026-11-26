package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.communication.CommunicationApi
import ph.edu.sfc.connect.data.remote.communication.CreateAnnouncementRequestDto
import ph.edu.sfc.connect.data.remote.communication.CreateSuspensionAnnouncementRequestDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.Announcement
import ph.edu.sfc.connect.domain.repository.NotificationPage
import ph.edu.sfc.connect.domain.repository.SchoolDataRepository
import retrofit2.Response

/**
 * Uses the same encrypted session token as authentication. A campus ID is
 * supplied from the authenticated session; no campus is guessed on-device.
 */
class CommunicationRepositoryImpl(
    private val api: CommunicationApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?
) : SchoolDataRepository {

    override suspend fun notifications(limit: Int, offset: Int, unreadOnly: Boolean): Result<NotificationPage> =
        withCampusAndToken { bearer, campus ->
            api.notifications(
                bearerToken = bearer,
                campusId = campus,
                limit = limit.coerceIn(1, 50),
                offset = offset.coerceAtLeast(0),
                unreadOnly = if (unreadOnly) "true" else null
            ).checked { body ->
                NotificationPage(body.items.map { it.toDomain() }, body.total, body.unreadCount)
            }
        }

    override suspend fun unreadCount(): Result<Int> =
        withCampusAndToken { bearer, campus ->
            api.unreadCount(bearer, campus).checked { it }
        }

    override suspend fun markNotificationRead(id: String): Result<Int> {
        if (id.isBlank()) return Result.failure(CommunicationFailure.InvalidRequest)
        return withCampusAndToken { bearer, campus ->
            api.markRead(bearer, campus, id).checked { it.marked }
        }
    }

    override suspend fun markAllNotificationsRead(): Result<Int> =
        withCampusAndToken { bearer, campus ->
            api.markAllRead(bearer, campus).checked { it.marked }
        }

    override suspend fun announcements(limit: Int): Result<List<Announcement>> =
        withToken { bearer ->
            // Network-wide accounts may have no campus. The API deliberately
            // returns network-wide announcements without tenant context.
            api.announcements(
                bearerToken = bearer,
                campusId = campusId,
                limit = limit.coerceIn(1, 200)
            ).checked { rows -> rows.map { it.toDomain() } }
        }

    override suspend fun publishAnnouncement(
        title: String,
        body: String,
        audience: List<String>,
        pinned: Boolean
    ): Result<Announcement> = withToken { bearer ->
        api.createAnnouncement(
            bearerToken = bearer,
            campusId = campusId,
            body = CreateAnnouncementRequestDto(
                title = title,
                body = body,
                audience = audience,
                pinned = pinned,
                // This implementation intentionally supports network-wide
                // SUPER_ADMIN posts and own-campus posts. Campus admins are
                // always forced to their own tenant by the API.
                campusId = null
            )
        ).checked { it.toDomain() }
    }

    override suspend fun publishSuspension(
        date: String,
        reason: String,
        levels: List<String>?
    ): Result<Announcement> = withToken { bearer ->
        api.createSuspensionAnnouncement(
            bearerToken = bearer,
            campusId = campusId,
            body = CreateSuspensionAnnouncementRequestDto(
                date = date,
                reason = reason,
                levels = levels,
                campusId = null
            )
        ).checked { it.toDomain() }
    }

    private suspend fun <T> withCampusAndToken(
        block: suspend (String, String) -> Result<T>
    ): Result<T> {
        val campus = campusId?.takeIf { it.isNotBlank() }
            ?: return Result.failure(CommunicationFailure.CampusContextRequired)
        return withToken { bearer -> block(bearer, campus) }
    }

    private suspend fun <T> withToken(block: suspend (String) -> Result<T>): Result<T> {
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(CommunicationFailure.SessionUnavailable)
        return try {
            block("Bearer $token")
        } catch (_: IOException) {
            Result.failure(CommunicationFailure.NetworkUnavailable)
        } catch (_: Exception) {
            Result.failure(CommunicationFailure.Unexpected)
        }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> CommunicationFailure.SessionExpired
            403 -> CommunicationFailure.Forbidden
            429 -> CommunicationFailure.TooManyRequests
            in 500..599 -> CommunicationFailure.ServiceUnavailable
            else -> CommunicationFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(CommunicationFailure.InvalidResponse)
        return Result.success(map(body))
    }
}

sealed class CommunicationFailure(message: String) : Exception(message) {
    data object CampusContextRequired : CommunicationFailure("This inbox requires a campus account.")
    data object SessionUnavailable : CommunicationFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : CommunicationFailure("Your session has expired. Sign in again.")
    data object Forbidden : CommunicationFailure("You do not have access to this information.")
    data object TooManyRequests : CommunicationFailure("Please wait before trying again.")
    data object ServiceUnavailable : CommunicationFailure("The school service is temporarily unavailable.")
    data object NetworkUnavailable : CommunicationFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : CommunicationFailure("The school service returned an invalid response.")
    data object RequestRejected : CommunicationFailure("The request could not be completed.")
    data object InvalidRequest : CommunicationFailure("A valid notification is required.")
    data object Unexpected : CommunicationFailure("Something went wrong. Please try again.")
}
