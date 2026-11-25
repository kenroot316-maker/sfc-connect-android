package ph.edu.sfc.connect.domain.model

/**
 * Session identity resolved by the I-LEARN API.
 * The current backend returns one canonical role string per account.
 * Do not infer extra roles or permissions on the device.
 *
 * isOfflineSession is a local-only marker. It is never sent to the API and
 * restricts the app to previously cached, read-only information.
 */
data class AuthenticatedUser(
    val userId: String,
    val email: String,
    val role: String,
    val campusId: String?,
    val displayName: String?,
    val isOfflineSession: Boolean = false
)
