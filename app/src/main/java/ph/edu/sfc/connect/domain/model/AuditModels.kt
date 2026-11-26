package ph.edu.sfc.connect.domain.model

data class AuditRecord(
    val id: String,
    val campusId: String?,
    val actorName: String,
    val action: String,
    val entity: String,
    val entityId: String?,
    val metadata: Map<String, Any?>?,
    val createdAt: String
)

data class AuditFilters(
    val query: String = "",
    val entity: String = "",
    val action: String = "",
    val campusId: String = ""
)
