package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.NetworkSummary

/** Network-wide overview is available only to network-scoped roles. */
interface NetworkRepository {
    suspend fun loadSummary(): Result<NetworkSummary>
}
