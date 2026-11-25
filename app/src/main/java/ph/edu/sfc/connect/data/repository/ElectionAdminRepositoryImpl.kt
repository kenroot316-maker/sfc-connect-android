package ph.edu.sfc.connect.data.repository

import com.google.gson.JsonObject
import java.io.IOException
import ph.edu.sfc.connect.data.remote.elections.ElectionAdminApi
import ph.edu.sfc.connect.data.remote.elections.ElectionAdminSummaryDto
import ph.edu.sfc.connect.data.security.KeystoreTokenStore
import ph.edu.sfc.connect.domain.model.*
import ph.edu.sfc.connect.domain.repository.ElectionAdminRepository
import retrofit2.Response

class ElectionAdminRepositoryImpl(
    private val api: ElectionAdminApi, private val tokenStore: KeystoreTokenStore,
    private val campusId: String?
) : ElectionAdminRepository {
    override suspend fun list() = request { token, campus ->
        api.list(token, campus).checked { rows -> rows.map { it.toDomain() } }
    }
    override suspend fun detail(id: String) = request { token, campus ->
        api.detail(token, campus, id).checked { it.toOverview() }
    }
    override suspend fun roll(id: String) = request { token, campus ->
        api.roll(token, campus, id).checked { json ->
            ElectionRollOverview(json.bool("sealed"), json.int("total"), json.int("voted"),
                json.int("withoutLogin"), json.objectCounts("byRole"), json.objectCounts("byLevel"))
        }
    }
    override suspend fun reporting(id: String): Result<ElectionReportingOverview> {
        return request { token, campus ->
            val liveResponse = api.live(token, campus, id)
            val resultsResponse = api.results(token, campus, id)
            val chainResponse = api.chain(token, campus, id)
            if (!liveResponse.isSuccessful) return@request liveResponse.failure()
            if (!resultsResponse.isSuccessful) return@request resultsResponse.failure()
            if (!chainResponse.isSuccessful) return@request chainResponse.failure()
            val live = liveResponse.body() ?: return@request Result.failure(ElectionAdminFailure.InvalidResponse)
            val results = resultsResponse.body() ?: return@request Result.failure(ElectionAdminFailure.InvalidResponse)
            val chain = chainResponse.body() ?: return@request Result.failure(ElectionAdminFailure.InvalidResponse)
            try {
                val turnout = live.obj("turnout")
                val positions = results.getAsJsonArray("positions")?.map { item ->
                    val position = item.asJsonObject
                    ElectionPositionResult(position.string("positionId"), position.string("title"),
                        position.int("ballotsWithChoice"), position.int("abstentions"),
                        position.getAsJsonArray("candidates")?.map { c ->
                            val candidate = c.asJsonObject
                            ElectionCandidateResult(candidate.string("candidateId"), candidate.string("displayName"),
                                candidate.nullableString("party"), candidate.string("status"), candidate.int("votes"),
                                candidate.double("percent"), candidate.int("rank"))
                        }.orEmpty())
                }.orEmpty()
                val chainMatches = chain.get("matchesSealedHead")?.takeUnless { it.isJsonNull }?.asBoolean
                Result.success(ElectionReportingOverview(
                    ElectionTurnoutOverview(turnout.int("eligible"), turnout.int("voted"), turnout.double("percent"),
                        turnout.int("recentVotes"), turnout.int("windowMinutes"), turnout.double("ratePerMinute"),
                        live.getAsJsonArray("byRole").toCountMap("role"), live.getAsJsonArray("byLevel").toCountMap("levelType")),
                    ElectionResultsOverview(results.int("ballotsCounted"), results.int("ballotsCast"),
                        results.bool("chainMismatch"), positions),
                    ElectionChainOverview(chain.bool("valid"), chainMatches, chain.nullableString("sealedHead"),
                        chain.bool("valid") && chainMatches == true,
                        chain.int("ballotCount"), chain.string("recipe"),
                        chain.get("brokenAtSeq")?.takeUnless { it.isJsonNull }?.asInt,
                        chain.nullableString("reason"))
                ))
            } catch (_: Exception) { Result.failure(ElectionAdminFailure.InvalidResponse) }
        }
    }

    override suspend fun audit(id: String) = request { token, campus ->
        api.audit(token, campus, id).checked { json ->
            val consistency = json.obj("consistency")
            val privacy = json.obj("privacy")
            ElectionAuditOverview(json.string("status"), consistency.int("ballotsCast"),
                consistency.int("ballotsStored"), consistency.bool("agrees"), consistency.int("votedMarked"),
                consistency.int("eligibleWithoutLogin"), consistency.int("eligible"),
                json.string("recipe"), privacy.bool("ballotHasVoterColumn"))
        }
    }
    override suspend fun lifecycle(id: String, action: String) = request { token, campus ->
        val response = when (action) {
            "open" -> api.open(token, campus, id)
            "close" -> api.close(token, campus, id)
            "publish" -> api.publish(token, campus, id)
            "cancel" -> api.cancel(token, campus, id)
            else -> return@request Result.failure(ElectionAdminFailure.InvalidAction)
        }
        response.checked { it.toOverview() }
    }

    override suspend fun create(body: JsonObject) = request { token, campus ->
        api.create(token, campus, body).checked { it.toOverview() }
    }
    override suspend fun updateConfig(id: String, body: JsonObject) = request { token, campus ->
        api.updateConfig(token, campus, id, body).checked { it.toOverview() }
    }
    override suspend fun addPosition(id: String, body: JsonObject) = request { token, campus ->
        api.addPosition(token, campus, id, body).checked { Unit }
    }
    override suspend fun updatePosition(id: String, positionId: String, body: JsonObject) = request { token, campus ->
        api.updatePosition(token, campus, id, positionId, body).checked { Unit }
    }
    override suspend fun deletePosition(id: String, positionId: String) = request { token, campus ->
        api.deletePosition(token, campus, id, positionId).checked { Unit }
    }
    override suspend fun addCandidate(id: String, body: JsonObject) = request { token, campus ->
        api.addCandidate(token, campus, id, body).checked { Unit }
    }
    override suspend fun updateCandidate(id: String, candidateId: String, body: JsonObject) = request { token, campus ->
        api.updateCandidate(token, campus, id, candidateId, body).checked { Unit }
    }
    override suspend fun deleteCandidate(id: String, candidateId: String) = request { token, campus ->
        api.deleteCandidate(token, campus, id, candidateId).checked { Unit }
    }
    override suspend fun addOfficer(id: String, body: JsonObject) = request { token, campus ->
        api.addOfficer(token, campus, id, body).checked { Unit }
    }
    override suspend fun removeOfficer(id: String, officerId: String) = request { token, campus ->
        api.removeOfficer(token, campus, id, officerId).checked { Unit }
    }

    private suspend fun <T> request(block: suspend (String, String) -> Result<T>): Result<T> {
        val campus = campusId?.takeIf(String::isNotBlank)
            ?: return Result.failure(ElectionAdminFailure.CampusRequired)
        val token = try { tokenStore.read() } catch (_: Exception) { null }
            ?: return Result.failure(ElectionAdminFailure.SessionUnavailable)
        return try { block("Bearer $token", campus) }
        catch (_: IOException) { Result.failure(ElectionAdminFailure.NetworkUnavailable) }
        catch (e: ElectionAdminFailure) { Result.failure(e) }
        catch (_: Exception) { Result.failure(ElectionAdminFailure.Unexpected) }
    }

    private fun <T, R> Response<T>.checked(map: (T) -> R): Result<R> {
        if (!isSuccessful) return Result.failure(when (code()) {
            401 -> ElectionAdminFailure.SessionExpired
            403 -> ElectionAdminFailure.Forbidden
            404 -> ElectionAdminFailure.NotFound
            409 -> ElectionAdminFailure.Conflict
            429 -> ElectionAdminFailure.TooManyRequests
            in 500..599 -> ElectionAdminFailure.ServiceUnavailable
            else -> ElectionAdminFailure.RequestRejected
        })
        val body = body() ?: return Result.failure(ElectionAdminFailure.InvalidResponse)
        return try { Result.success(map(body)) } catch (_: Exception) { Result.failure(ElectionAdminFailure.InvalidResponse) }
    }

    private fun <T> Response<T>.failure(): Result<Nothing> = Result.failure(when (code()) {
        401 -> ElectionAdminFailure.SessionExpired
        403 -> ElectionAdminFailure.Forbidden
        404 -> ElectionAdminFailure.NotFound
        409 -> ElectionAdminFailure.Conflict
        429 -> ElectionAdminFailure.TooManyRequests
        in 500..599 -> ElectionAdminFailure.ServiceUnavailable
        else -> ElectionAdminFailure.RequestRejected
    })
    private fun com.google.gson.JsonArray?.toCountMap(key: String): Map<String, String> =
        this?.associate { element ->
            val item = element.asJsonObject
            val label = item.get(key)?.takeUnless { it.isJsonNull }?.asString ?: "Unspecified"
            val eligible = item.get("eligible")?.takeUnless { it.isJsonNull }?.asInt
            val voted = item.get("voted")?.takeUnless { it.isJsonNull }?.asInt
            val count = item.get("count")?.takeUnless { it.isJsonNull }?.asInt
            label to if (eligible != null && voted != null) "$voted / $eligible" else (count ?: 0).toString()
        } ?: emptyMap()

    private fun ElectionAdminSummaryDto.toDomain() = ElectionAdminSummary(id, title, kind, status,
        startsAt, endsAt, resultsVisibility, positions, candidates, eligible, voted, ballotsCast)

    private fun JsonObject.toOverview(): ElectionAdminOverview {
        val lifecycle = obj("lifecycle")
        val turnout = obj("turnout")
        return ElectionAdminOverview(string("id"), string("title"), string("status"), string("startsAt"),
            string("endsAt"), string("resultsVisibility"), arraySize("positions"), arrayCandidateCount(),
            turnout.int("eligible"), turnout.int("voted"), turnout.int("ballotsCast"),
            lifecycle.nullableString("rollSealedAt"), lifecycle.nullableString("openedAt"),
            lifecycle.nullableString("closedAt"), lifecycle.nullableString("publishedAt"),
            obj("eligibility").strings("roles"), obj("eligibility").strings("levelTypes"),
            obj("eligibility").strings("gradeLevels"), obj("eligibility").strings("programs"),
            string("description"), string("kind"),
            getAsJsonArray("positions")?.map { element ->
                val position = element.asJsonObject
                ElectionAdminPosition(position.string("id"), position.string("title"),
                    position.string("scope"), position.int("maxSelections"),
                    position.getAsJsonArray("candidates")?.map { c ->
                        val candidate = c.asJsonObject
                        ElectionAdminCandidate(candidate.string("id"), candidate.string("displayName"), candidate.string("status"), candidate.nullableString("party"), candidate.string("slogan"), candidate.string("bio"), candidate.int("order"))
                    }.orEmpty(), position.string("description"), position.nullableString("levelType"),
                    position.nullableString("gradeLevel"), position.nullableString("program"), position.int("order"))
            }.orEmpty(),
            getAsJsonArray("officers")?.map { element ->
                val officer = element.asJsonObject
                val user = officer.obj("user")
                ElectionAdminOfficer(officer.string("id"), officer.string("userId"),
                    user.string("name"), user.string("email"), officer.string("role"))
            }.orEmpty())
    }
    private fun JsonObject.arraySize(key: String) = getAsJsonArray(key)?.size() ?: 0
    private fun JsonObject.arrayCandidateCount() = getAsJsonArray("positions")?.sumOf { p ->
        p.asJsonObject.getAsJsonArray("candidates")?.size() ?: 0
    } ?: 0
    private fun JsonObject.obj(key: String) = getAsJsonObject(key) ?: JsonObject()
    private fun JsonObject.string(key: String) = get(key)?.takeUnless { it.isJsonNull }?.asString.orEmpty()
    private fun JsonObject.nullableString(key: String) = get(key)?.takeUnless { it.isJsonNull }?.asString
    private fun JsonObject.strings(key: String) = getAsJsonArray(key)?.map { it.asString }.orEmpty()
    private fun JsonObject.int(key: String) = get(key)?.takeUnless { it.isJsonNull }?.asInt ?: 0
    private fun JsonObject.double(key: String) = get(key)?.takeUnless { it.isJsonNull }?.asDouble ?: 0.0
    private fun JsonObject.bool(key: String) = get(key)?.takeUnless { it.isJsonNull }?.asBoolean ?: false
    private fun JsonObject.objectCounts(key: String): Map<String, Int> =
        getAsJsonArray(key)?.associate { element ->
            val item = element.asJsonObject
            val label = item.get("role")?.takeUnless { it.isJsonNull }?.asString
                ?: item.get("levelType")?.takeUnless { it.isJsonNull }?.asString
                ?: item.get("key")?.takeUnless { it.isJsonNull }?.asString.orEmpty()
            label to (item.get("count")?.takeUnless { it.isJsonNull }?.asInt ?: 0)
        } ?: emptyMap()
}

sealed class ElectionAdminFailure(message: String) : Exception(message) {
    data object CampusRequired : ElectionAdminFailure("A campus account is required.")
    data object SessionUnavailable : ElectionAdminFailure("Your session is unavailable. Sign in again.")
    data object SessionExpired : ElectionAdminFailure("Your session has expired. Sign in again.")
    data object Forbidden : ElectionAdminFailure("You are not authorized to manage this election.")
    data object NotFound : ElectionAdminFailure("The election was not found.")
    data object Conflict : ElectionAdminFailure("The election state does not allow this action.")
    data object TooManyRequests : ElectionAdminFailure("Please wait before trying again.")
    data object ServiceUnavailable : ElectionAdminFailure("The election service is temporarily unavailable.")
    data object NetworkUnavailable : ElectionAdminFailure("Unable to connect. Check your internet connection.")
    data object InvalidResponse : ElectionAdminFailure("The election service returned an invalid response.")
    data object RequestRejected : ElectionAdminFailure("The request could not be completed.")
    data object InvalidAction : ElectionAdminFailure("That election action is not supported.")
    data object Unexpected : ElectionAdminFailure("Something went wrong. Please try again.")
}
