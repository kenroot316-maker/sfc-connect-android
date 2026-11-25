package ph.edu.sfc.connect.data.remote

import org.junit.Assert.assertThrows
import org.junit.Test

class ApiClientFactoryTest {
    @Test
    fun rejectsCleartextHttp() {
        assertThrows(IllegalArgumentException::class.java) {
            ApiClientFactory.createAuthApi("http://staging.example.edu/")
        }
    }

    @Test
    fun requiresTrailingSlash() {
        assertThrows(IllegalArgumentException::class.java) {
            ApiClientFactory.createAuthApi("https://staging.example.edu")
        }
    }

    @Test
    fun rejectsCredentialsInUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            ApiClientFactory.createAuthApi("https://user:password@staging.example.edu/")
        }
    }

    @Test
    fun acceptsSecureApplicantAdmissionsApiOrigin() {
        val api = ApiClientFactory.createAdmissionsApi("https://staging.example.edu/")
        org.junit.Assert.assertNotNull(api)
    }

    @Test
    fun rejectsCleartextApplicantAdmissionsApiOrigin() {
        assertThrows(IllegalArgumentException::class.java) {
            ApiClientFactory.createAdmissionsApi("http://staging.example.edu/")
        }
    }

    @Test
    fun acceptsHttpsNonProductionStyleOrigin() {
        val api = ApiClientFactory.createAuthApi("https://staging.example.edu/")
        org.junit.Assert.assertNotNull(api)
    }
}
