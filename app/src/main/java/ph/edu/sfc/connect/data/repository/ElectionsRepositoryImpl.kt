package ph.edu.sfc.connect.data.repository

import java.io.IOException
import ph.edu.sfc.connect.data.remote.elections.*
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.ElectionsRepository
import retrofit2.Response

class ElectionsRepositoryImpl(
    private val api: ElectionsApi,
    private val tokenStore: KeystoreTokenStore,
    private val campusId: String?,
    private val role: String
) : ElectionsRepository {
    private val voterRole = role in setOf("STUDENT", "FACULTY", "PARENT")

    override suspend fun mine() = request { token, campus ->
        api.mine(token, campus).checked { rows -> rows.map {
            ElectionSummary(it.id, it.title, it.description, it.status, it.startsAt, it.endsAt, it.hasVoted, it.resultsPublic)
        } }
    }

    override suspend fun ballot(electionId: String) = request { token, campus ->
        api.ballot(token, campus, electionId).checked { dto ->
            ElectionBallot(dto.election.id, dto.election.title, dto.election.status, dto.election.startsAt,
                dto.election.endsAt, dto.open, dto.hasVoted, dto.positions.map { p ->
                    val scope = listOfNotNull(p.levelType, p.gradeLevel, p.program).filter(String::isNotBlank).joinToString(" • ").ifBlank { null }
                    ElectionPosition(p.id, p.title, p.description, p.maxSelections, scope,
                        p.candidates.map { c -> ElectionCandidate(c.id, c.displayName, c.party, c.slogan, c.bio) })
                })
        }
    }

    override suspend fun cast(electionId: String, selections: Map<String, List<String>>) = request { token, campus ->
        api.cast(token, campus, electionId, CastBallotRequest(selections.map { (position, ids) ->
            BallotSelectionRequest(position, ids)
        })).checked { dto ->
            if (!dto.ok || dto.receipt.isBlank()) throw ElectionsFailure.InvalidResponse
            ElectionReceipt(electionId, dto.receipt, dto.seq, dto.castDay, dto.receiptNote)
        }
    }

    override suspend fun verify(electionId: String, receipt: String) = request { token, campus ->
        api.verify(token, campus, electionId, VerifyBallotRequest(receipt)).checked { dto ->
            VerifiedElectionBallot(dto.seq, dto.castDay, dto.selections.map {
                VerifiedElectionSelection(it.position, it.candidates.map(VerifiedCandidateDto::name), it.abstained)
            })
        }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        if (!voterRole) return Result.failure(ElectionsFailure.Forbidden)
        val campus = campusId?.takeIf(String::isNotBlank) ?: return Result.failure(ElectionsFailure.CampusRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(ElectionsFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(ElectionsFailure.NetworkUnavailable) }
        catch (e: ElectionsFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(ElectionsFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> ElectionsFailure.SessionExpired
            403 -> ElectionsFailure.Forbidden
            404 -> ElectionsFailure.NotFound
            409 -> ElectionsFailure.Conflict
            429 -> ElectionsFailure.TooManyRequests
            in 500..599 -> ElectionsFailure.ServiceUnavailable
            else -> ElectionsFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(ElectionsFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (e: ElectionsFailure) { Result.failure(e) }
    }
}

sealed class ElectionsFailure(message: String) : Exception(message) {
    data object CampusRequired : ElectionsFailure("A campus account is required for elections.")
    data object SessionUnavailable : ElectionsFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : ElectionsFailure("Your session has expired. Sign in again.")
    data object Forbidden : ElectionsFailure("Your account is not eligible for this election action.")
    data object NotFound : ElectionsFailure("This election is not available to your account.")
    data object Conflict : ElectionsFailure("This election is not open for voting, or a ballot was already submitted.")
    data object TooManyRequests : ElectionsFailure("Please wait before trying again.")
    data object ServiceUnavailable : ElectionsFailure("The election service is temporarily unavailable.")
    data object NetworkUnavailable : ElectionsFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : ElectionsFailure("The election service returned an invalid response.")
    data object RequestRejected : ElectionsFailure("The election request could not be completed.")
    data object Unexpected : ElectionsFailure("Something went wrong. Please try again.")
}
