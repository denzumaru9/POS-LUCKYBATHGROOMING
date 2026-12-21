package com.luckybathgrooming.pos.security

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.BuildConfig
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AuthRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PosDatabase::class.java
        ).addCallback(PosDatabase.AUDIT_CALLBACK).allowMainThreadQueries().build()
        repository = AuthRepository(database.staffUserDao(), database.auditEventDao(), database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun adminActor() = (repository.login("admin", "rahasia1234".toCharArray(), 99L) as LoginResult.Success).user

    @Test
    fun firstAdminCanBeCreatedAndLoginSucceeds(): Unit = runBlocking {
        assertFalse(repository.hasAnyUser())
        val id = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        assertTrue(repository.hasAnyUser())

        val result = repository.login(" ADMIN ", "rahasia1234".toCharArray(), 2L)
        assertTrue(result is LoginResult.Success)
        assertEquals(id, (result as LoginResult.Success).user.userId)
        assertEquals(StaffRole.ADMIN, result.user.role)
    }

    @Test
    fun trustedSessionUsesExactLoginObjectAndIsInvalidatedOnLogout(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val login = repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success
        val session = login.user

        assertTrue(repository.isCurrentSession(session))
        assertFalse(repository.isCurrentSession(session.copy()))
        repository.logout()
        assertFalse(repository.isCurrentSession(session))
    }

    @Test
    fun firstAdminCannotBeCreatedTwice(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.createFirstAdmin("Admin Kedua", "admin2", "rahasia5678".toCharArray(), 2L) }
        }
        Unit
    }

    @Test
    fun inactiveAccountCannotLogin(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val admin = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user
        repository.createStaff(admin, "Kasir", "kasir-nonaktif", "kasir123456".toCharArray(), StaffRole.KASIR, 2L)
        val cashierId = database.staffUserDao().findByUsername("kasir-nonaktif")!!.userId
        repository.setUserActive(admin, cashierId, false, 4L)

        val result = repository.login("kasir-nonaktif", "kasir123456".toCharArray(), 5L)
        assertTrue(result is LoginResult.Rejected)
    }

    @Test
    fun lastActiveAdminCannotBeDeactivated(): Unit = runBlocking {
        val id = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val creatorId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Creator",
                username = "creator-test",
                role = StaffRole.CREATOR.name,
                passwordSalt = "test-salt",
                passwordHash = "test-hash",
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L
            )
        )
        val creator = AuthenticatedUser(creatorId, "Creator", "creator-test", StaffRole.CREATOR)
        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setUserActive(creator, id, false, 2L) }
        }
        assertTrue(error.message!!.contains("Akses pengelolaan akun ditolak"))
        assertTrue(repository.login("admin", "rahasia1234".toCharArray(), 3L) is LoginResult.Success)
    }

    @Test
    fun debugCreatorAccountCannotBeDeactivated(): Unit = runBlocking {
        val id = repository.ensureDebugCreatorAccount(1L)
        if (BuildConfig.CREATOR_USERNAME.isBlank() && BuildConfig.CREATOR_PASSWORD.isBlank()) {
            assertEquals(0L, id)
            assertFalse(repository.hasAnyUser())
            return@runBlocking
        }
        val creator = AuthenticatedUser(id, "Creator", BuildConfig.CREATOR_USERNAME, StaffRole.CREATOR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setUserActive(creator, id, false, 2L) }
        }
        assertTrue(repository.login(BuildConfig.CREATOR_USERNAME, BuildConfig.CREATOR_PASSWORD.toCharArray(), 3L) is LoginResult.Success)
    }

    @Test
    fun cashierCannotManageStaffAccounts(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val admin = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user
        repository.createStaff(admin, "Kasir", "kasir", "kasir123456".toCharArray(), StaffRole.KASIR, 2L)
        val login = repository.login("kasir", "kasir123456".toCharArray(), 3L) as LoginResult.Success
        val cashier = login.user
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repository.listStaff(cashier) } }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.createStaff(cashier, "Petugas", "petugas", "petugas123456".toCharArray(), StaffRole.KARYAWAN, 4L) }
        }
    }

    @Test
    fun passwordChangeRequiresCurrentPasswordAndReauthenticates(): Unit = runBlocking {
        val id = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val actor = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.changePassword(actor, id, "salah12345".toCharArray(), "baru12345678".toCharArray(), 2L)
            }
        }
        val refreshedActor = (repository.login("admin", "rahasia1234".toCharArray(), 3L) as LoginResult.Success).user

        repository.changePassword(refreshedActor, id, "rahasia1234".toCharArray(), "baru12345678".toCharArray(), 4L)
        assertTrue(repository.login("admin", "baru12345678".toCharArray(), 5L) is LoginResult.Success)
    }

    @Test
    fun inactiveActorCannotChangePassword(): Unit = runBlocking {
        val id = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val actor = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user
        database.staffUserDao().setActive(id, false, 2L)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.changePassword(actor, id, "rahasia1234".toCharArray(), "baru12345678".toCharArray(), 3L)
            }
        }
    }

    @Test
    fun thirdFailedLoginTemporarilyLocksAccount(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)

        repeat(2) { index ->
            assertTrue(repository.login("admin", "salah12345".toCharArray(), 10L + index) is LoginResult.Rejected)
        }
        val locked = repository.login("admin", "salah12345".toCharArray(), 20L)
        assertTrue(locked is LoginResult.Locked)
        assertTrue(repository.login("admin", "rahasia1234".toCharArray(), 21L) is LoginResult.Locked)
    }

    @Test
    fun staffCreationCannotGrantAdminOrCreatorRole(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        for (role in listOf(StaffRole.ADMIN, StaffRole.CREATOR)) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.createStaff(adminActor(), "Petugas", "staff${role.name.lowercase()}", "rahasia1234".toCharArray(), role, 2L)
                }
            }
        }
    }

    @Test
    fun authenticationAndStaffChangesAreRecordedInAppendOnlyAuditLog(): Unit = runBlocking {
        val adminId = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        repository.login("admin", "salah12345".toCharArray(), 2L)
        val admin = (repository.login("admin", "rahasia1234".toCharArray(), 3L) as LoginResult.Success).user
        val cashierId = repository.createStaff(admin, "Kasir", "kasir", "kasir123456".toCharArray(), StaffRole.KASIR, 4L)
        repository.setUserActive(admin, cashierId, false, 5L)

        val events = database.auditEventDao().latest(20)
        val types = events.map { it.eventType }
        assertTrue(types.contains("FIRST_ADMIN_CREATED"))
        assertTrue(types.contains("LOGIN_FAILED"))
        assertTrue(types.contains("LOGIN_SUCCESS"))
        assertTrue(types.contains("STAFF_ACCOUNT_CREATED"))
        assertTrue(types.contains("STAFF_ACCOUNT_DEACTIVATED"))
        assertFalse(events.any { it.details.contains("rahasia1234") || it.details.contains("kasir123456") })
    }

    @Test
    fun staffCreationAndAuditAreAtomicWhenAuditInsertFails(): Unit = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val admin = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_staff_account_audit
            BEFORE INSERT ON audit_events
            WHEN NEW.eventType = 'STAFF_ACCOUNT_CREATED'
            BEGIN
                SELECT RAISE(ABORT, 'forced audit insert failure');
            END
            """.trimIndent()
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking {
                repository.createStaff(
                    admin, "Kasir", "atomic.cashier", "kasir123456".toCharArray(),
                    StaffRole.KASIR, 3L
                )
            }
        }
        assertNull(database.staffUserDao().findByUsername("atomic.cashier"))
        assertEquals(1, database.staffUserDao().countUsers())
    }

    @Test
    fun debugCreatorBootstrapIsAuditedOnlyWhenAccountIsCreated(): Unit = runBlocking {
        val id = repository.ensureDebugCreatorAccount(1L)
        if (BuildConfig.CREATOR_USERNAME.isBlank() && BuildConfig.CREATOR_PASSWORD.isBlank()) {
            assertEquals(0L, id)
            assertEquals(0, database.auditEventDao().count())
            return@runBlocking
        }

        assertTrue(database.auditEventDao().latest(5).any {
            it.eventType == "DEBUG_CREATOR_BOOTSTRAPPED" && it.subjectUserId == id
        })
        repository.ensureDebugCreatorAccount(2L)
        assertEquals(1, database.auditEventDao().latest(10).count {
            it.eventType == "DEBUG_CREATOR_BOOTSTRAPPED"
        })
    }

    @Test
    fun auditEventsCannotBeUpdatedOrDeleted(): Unit = runBlocking {
        database.auditEventDao().insert(
            com.luckybathgrooming.pos.data.local.AuditEventEntity(
                actorUserId = null,
                subjectUserId = null,
                eventType = "TEST_EVENT",
                details = "immutable",
                occurredAtEpochMillis = 1L
            )
        )
        assertThrows(RuntimeException::class.java) {
            database.openHelper.writableDatabase.execSQL("UPDATE audit_events SET details = 'tampered' WHERE eventType = 'TEST_EVENT'")
        }
        assertThrows(RuntimeException::class.java) {
            database.openHelper.writableDatabase.execSQL("DELETE FROM audit_events WHERE eventType = 'TEST_EVENT'")
        }
        assertEquals("immutable", database.auditEventDao().latest(1).first().details)
    }

    @Test
    fun unknownUsernameLoginAttemptIsAuditedWithoutStoringCredentials() = runBlocking {
        repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val result = repository.login("not-a-user", "salah12345".toCharArray(), 2L)
        assertTrue(result is LoginResult.Rejected)
        val event = database.auditEventDao().latest(10).first { it.eventType == "LOGIN_FAILED_UNKNOWN_USERNAME" }
        assertEquals(null, event.actorUserId)
        assertEquals(null, event.subjectUserId)
        assertEquals("Unknown username login attempt", event.details)
        assertFalse(event.details.contains("not-a-user") || event.details.contains("salah12345"))
    }


    @Test
    fun adminCanResetStaffPasswordOnlyAfterReauthenticationAndAudit() = runBlocking {
        val adminId = repository.createFirstAdmin("Admin Utama", "admin", "rahasia1234".toCharArray(), 1L)
        val admin = (repository.login("admin", "rahasia1234".toCharArray(), 2L) as LoginResult.Success).user
        val cashierId = repository.createStaff(admin, "Kasir", "kasir.reset", "kasir123456".toCharArray(), StaffRole.KASIR, 2L)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.changePassword(admin, cashierId, "salah12345".toCharArray(), "baruKasir12345".toCharArray(), 3L)
            }
        }
        repository.changePassword(admin, cashierId, "rahasia1234".toCharArray(), "baruKasir12345".toCharArray(), 4L)
        assertTrue(repository.login("kasir.reset", "baruKasir12345".toCharArray(), 5L) is LoginResult.Success)
        val event = database.auditEventDao().latest(10).first { it.eventType == "PASSWORD_CHANGED" }
        assertEquals(adminId, event.actorUserId)
        assertEquals(cashierId, event.subjectUserId)
    }

}
