package ph.edu.sfc.connect.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ph.edu.sfc.connect.domain.model.AuthenticatedUser

class OfflineSessionStoreTest {
    @Test
    fun twentyFourHourBoundaryIsInclusiveAndOlderOrFutureSnapshotsAreRejected() {
        val now = 1_800_000_000_000L
        val maxAge = 24L * 60L * 60L * 1000L

        assertTrue(isOfflineSnapshotFresh(now - maxAge, now, maxAge))
        assertTrue(isOfflineSnapshotFresh(now - maxAge + 1, now, maxAge))
        assertFalse(isOfflineSnapshotFresh(now - maxAge - 1, now, maxAge))
        assertFalse(isOfflineSnapshotFresh(now + 1, now, maxAge))
        assertFalse(isOfflineSnapshotFresh(0L, now, maxAge))
        assertFalse(isOfflineSnapshotFresh(now - 1, now, 0L))
    }

    @Test
    fun sessionSnapshotIsReadWithTheTwentyFourHourOfflineLimit() {
        val storage = FakeOfflineDataStore()
        val sessions = OfflineSessionStore(storage)
        sessions.save(user("student-a", "STUDENT"))

        val offline = sessions.read()

        assertEquals(24L * 60L * 60L * 1000L, storage.lastReadMaxAgeMillis)
        assertEquals(user("student-a", "STUDENT").copy(isOfflineSession = true), offline)
        assertFalse(storage.entries.getValue("last-authenticated-session").json.contains("\"isOfflineSession\":true"))
    }

    @Test
    fun switchingAccountsClearsThePreviousUsersEncryptedSnapshotNamespace() {
        val storage = FakeOfflineDataStore()
        val sessions = OfflineSessionStore(storage)
        sessions.save(user("student-a", "STUDENT"))
        storage.write("account:student-a:grades", "{\"grade\":\"A\"}")
        storage.write("account:student-a:attendance", "{\"present\":10}")
        storage.write("account:student-b:grades", "{\"grade\":\"B\"}")

        sessions.save(user("parent-b", "PARENT"))

        assertFalse(storage.entries.keys.any { it.startsWith("account:student-a:") })
        assertTrue(storage.entries.containsKey("account:student-b:grades"))
        assertEquals(
            user("parent-b", "PARENT").copy(isOfflineSession = true),
            sessions.read()
        )
    }

    @Test
    fun signOutRemovesCachedIdentityAndAllSnapshotsForThatAccount() {
        val storage = FakeOfflineDataStore()
        val sessions = OfflineSessionStore(storage)
        sessions.save(user("student-a", "STUDENT"))
        storage.write("account:student-a:grades", "{\"grade\":\"A\"}")
        storage.write("account:student-a:tasks", "{\"tasks\":[]}")

        sessions.clear()

        assertNull(storage.entries["last-authenticated-session"])
        assertFalse(storage.entries.keys.any { it.startsWith("account:student-a:") })
        assertNull(sessions.read())
    }

    private fun user(id: String, role: String) = AuthenticatedUser(
        userId = id,
        email = "$id@qa.example.test",
        role = role,
        campusId = "qa-campus-a",
        displayName = id
    )

    private class FakeOfflineDataStore : OfflineDataStore {
        val entries = linkedMapOf<String, OfflineJsonSnapshot>()
        var nowMillis = 1_800_000_000_000L
        var lastReadMaxAgeMillis: Long? = null

        override fun write(namespace: String, json: String) {
            entries[namespace] = OfflineJsonSnapshot(json, nowMillis)
        }

        override fun read(namespace: String, maxAgeMillis: Long): OfflineJsonSnapshot? {
            lastReadMaxAgeMillis = maxAgeMillis
            val snapshot = entries[namespace] ?: return null
            if (!isOfflineSnapshotFresh(snapshot.savedAtMillis, nowMillis, maxAgeMillis)) {
                remove(namespace)
                return null
            }
            return snapshot
        }

        override fun remove(namespace: String) {
            entries.remove(namespace)
        }

        override fun clearAccount(userId: String) {
            val prefix = "account:$userId:"
            entries.keys.filter { it.startsWith(prefix) }.toList().forEach(::remove)
        }
    }
}
