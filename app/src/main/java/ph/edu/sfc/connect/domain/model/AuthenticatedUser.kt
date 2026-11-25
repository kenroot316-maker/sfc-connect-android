package ph.edu.sfc.connect.domain.model

/**
 * Identity and access data returned by the authoritative I-LEARN API.
 * Role and permission values are preserved as server-provided identifiers;
 * the Android client must never grant access by inventing or assuming them.
 */
data class AuthenticatedUser(
    val userId: String,
    val displayName: String,
    val roles: Set<String>,
    val permissions: Set<String>
)
