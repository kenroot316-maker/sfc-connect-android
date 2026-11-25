package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.ElectionBallot
import ph.edu.sfc.connect.domain.model.ElectionReceipt
import ph.edu.sfc.connect.domain.model.ElectionSummary
import ph.edu.sfc.connect.domain.model.VerifiedElectionBallot

interface ElectionsRepository {
    suspend fun mine(): Result<List<ElectionSummary>>
    suspend fun ballot(electionId: String): Result<ElectionBallot>
    suspend fun cast(electionId: String, selections: Map<String, List<String>>): Result<ElectionReceipt>
    suspend fun verify(electionId: String, receipt: String): Result<VerifiedElectionBallot>
}
