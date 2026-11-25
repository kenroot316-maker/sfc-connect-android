package ph.edu.sfc.connect

import org.junit.Assert.assertEquals
import org.junit.Test
import ph.edu.sfc.connect.data.remote.auth.CurrentUserDto
import ph.edu.sfc.connect.data.remote.auth.LoginUserDto

class AuthDtoMappingTest {
    @Test
    fun loginUser_mapsOnlyServerProvidedIdentityAndRole() {
        val user = LoginUserDto(
            id = "user-123",
            email = "student@example.edu",
            role = "STUDENT",
            campusId = "campus-1",
            name = "Sample Student"
        ).toDomain()

        assertEquals("user-123", user.userId)
        assertEquals("student@example.edu", user.email)
        assertEquals("STUDENT", user.role)
        assertEquals("campus-1", user.campusId)
        assertEquals("Sample Student", user.displayName)
    }

    @Test
    fun currentUser_mapsJwtSubjectToDomainUserId() {
        val user = CurrentUserDto(
            sub = "user-456",
            email = "faculty@example.edu",
            role = "FACULTY",
            campusId = null,
            name = null
        ).toDomain()

        assertEquals("user-456", user.userId)
        assertEquals("FACULTY", user.role)
        assertEquals(null, user.campusId)
        assertEquals(null, user.displayName)
    }
}
