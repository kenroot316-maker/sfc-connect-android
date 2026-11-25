package ph.edu.sfc.connect.domain.repository

import ph.edu.sfc.connect.domain.model.AuthenticatedUser

/**
 * Domain contract for the existing I-LEARN authentication service.
 * The implementation will be added only after the API contract is verified.
 */
interface AuthRepository {
    suspend fun signIn(username: String, password: CharArray): Result<AuthenticatedUser>
    suspend fun currentUser(): Result<AuthenticatedUser?>
    suspend fun signOut(): Result<Unit>
}
