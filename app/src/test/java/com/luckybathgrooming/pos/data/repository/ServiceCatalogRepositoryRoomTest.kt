package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ServiceCatalogRepositoryRoomTest {
    private lateinit var database: PosDatabase
    private lateinit var repository: ServiceCatalogRepository
    private lateinit var admin: AuthenticatedUser

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PosDatabase::class.java
        ).allowMainThreadQueries().build()
        val adminId = runBlocking {
            database.staffUserDao().insert(
                StaffUserEntity(
                    displayName = "Admin Test",
                    username = "admin.test",
                    role = StaffRole.ADMIN.name,
                    passwordSalt = "salt",
                    passwordHash = "hash",
                    createdAtEpochMillis = 1L,
                    updatedAtEpochMillis = 1L
                )
            )
        }
        admin = AuthenticatedUser(adminId, "Admin Test", "admin.test", StaffRole.ADMIN)
        repository = ServiceCatalogRepository(database.serviceCatalogDao()) { true }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun addNormalizesCodeAndStoresCatalogItem() = runBlocking {
        val id = repository.add(admin, " gr-001 ", "  Grooming Basic ", " gRoOmInG ", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)
        assertEquals("GR-001", saved?.itemCode)
        assertEquals("Grooming Basic", saved?.name)
        assertEquals(85000L, saved?.priceRupiah)
        assertEquals("Grooming", saved?.category)
        assertTrue(saved?.active == true)
        assertEquals("SERVICE_CATALOG_CREATED", database.auditEventDao().latest(1).first().eventType)
    }

    @Test
    fun catalogInsertRollsBackWhenAuditInsertFails() = runBlocking {
        database.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER fail_catalog_audit
                BEFORE INSERT ON audit_events
                WHEN NEW.eventType = 'SERVICE_CATALOG_CREATED'
                BEGIN
                    SELECT RAISE(ABORT, 'forced audit failure');
                END"""
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking {
                repository.add(admin, "GR-FAIL", "Grooming Failure", "Grooming", "sesi", 50000L, 15L)
            }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
        assertEquals(0, database.auditEventDao().count())
    }

    @Test
    fun catalogUpdateRollsBackWhenAuditInsertFails() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        database.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER fail_catalog_update_audit
                BEFORE INSERT ON audit_events
                WHEN NEW.eventType = 'SERVICE_CATALOG_UPDATED'
                BEGIN
                    SELECT RAISE(ABORT, 'forced audit failure');
                END"""
        )

        val original = database.serviceCatalogDao().findById(id)!!
        assertThrows(RuntimeException::class.java) {
            runBlocking { repository.update(admin, original.copy(name = "Changed"), 20L) }
        }
        assertEquals("Basic", database.serviceCatalogDao().findById(id)?.name)
        assertEquals(1, database.auditEventDao().count())
    }

    @Test
    fun catalogActivationRollsBackWhenAuditInsertFails() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        repository.setActive(admin, id, false, 15L)
        database.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER fail_catalog_activation_audit
                BEFORE INSERT ON audit_events
                WHEN NEW.eventType = 'SERVICE_CATALOG_ACTIVATED'
                BEGIN
                    SELECT RAISE(ABORT, 'forced audit failure');
                END"""
        )

        assertThrows(RuntimeException::class.java) {
            runBlocking { repository.setActive(admin, id, true, 20L) }
        }
        assertEquals(false, database.serviceCatalogDao().findById(id)?.active)
        assertEquals(2, database.auditEventDao().count())
    }

    @Test
    fun duplicateItemCodeIsRejectedCaseInsensitively() = runBlocking {
        repository.add(admin, "GR-001", "Grooming Basic", "Grooming", "ekor", 85000L, 10L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "gr-001", "Grooming Plus", "Grooming", "ekor", 100000L, 11L) }
        }
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun invalidNameAndNegativePriceAreRejected() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "GR-001", "   ", "Grooming", "ekor", 85000L, 10L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "GR-002", "Grooming", "Grooming", "ekor", -1L, 10L) }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun deactivateKeepsCatalogHistoryAndHidesFromActiveList() = runBlocking {
        val id = repository.add(admin, "GR-001", "Grooming Basic", "Grooming", "ekor", 85000L, 10L)
        assertEquals(1, repository.setActive(admin, id, false, 20L))
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
        assertEquals(0, database.serviceCatalogDao().observeActive().first().size)
    }

    @Test
    fun updateAllowsSameCodeAndNormalizesFieldsAndTimestamp() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertEquals(
            1,
            repository.update(admin, saved.copy(itemCode = " gr-001 ", name = " Premium ", priceRupiah = 0L), 30L)
        )
        val updated = database.serviceCatalogDao().findById(id)!!
        assertEquals("GR-001", updated.itemCode)
        assertEquals("Premium", updated.name)
        assertEquals(0L, updated.priceRupiah)
        assertEquals(10L, updated.createdAtEpochMillis)
        assertEquals(30L, updated.updatedAtEpochMillis)
    }

    @Test
    fun updateRejectsCodeOwnedByAnotherCatalogItem() = runBlocking {
        repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val secondId = repository.add(admin, "GR-002", "Premium", "Grooming", "ekor", 100000L, 10L)
        val second = database.serviceCatalogDao().findById(secondId)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, second.copy(itemCode = "gr-001"), 20L) }
        }
        assertEquals("GR-002", database.serviceCatalogDao().findById(secondId)?.itemCode)
    }

    @Test
    fun inactiveItemCanBeReactivatedWithoutCreatingAnotherRow() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        assertEquals(1, repository.setActive(admin, id, false, 20L))
        assertEquals(1, repository.setActive(admin, id, true, 30L))
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
        assertEquals(1, database.serviceCatalogDao().observeActive().first().size)
        assertEquals(30L, database.serviceCatalogDao().findById(id)?.updatedAtEpochMillis)
    }
    @Test
    fun updateRejectsBlankRequiredFieldsAndNegativePrice() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, saved.copy(category = "  "), 20L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, saved.copy(unit = ""), 20L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, saved.copy(priceRupiah = -5L), 20L) }
        }
        assertEquals("Grooming", database.serviceCatalogDao().findById(id)?.category)
        assertEquals(85000L, database.serviceCatalogDao().findById(id)?.priceRupiah)
    }


    @Test
    fun invalidCategoryIsRejectedOnCreateAndUpdate() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "BAD-001", "Unknown", "Groomming", "pcs", 1000L, 10L) }
        }
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 11L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, saved.copy(category = "Boarding"), 12L) }
        }
        assertEquals("Grooming", database.serviceCatalogDao().findById(id)?.category)
    }

    @Test
    fun creatorCanPerformEveryCatalogMutation() = runBlocking {
        val creatorId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Creator Test", username = "creator.test", role = StaffRole.CREATOR.name,
                passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
            )
        )
        val creator = AuthenticatedUser(creatorId, "Creator Test", "creator.test", StaffRole.CREATOR)
        val id = repository.add(creator, "CR-001", "Catalog Item", "Lainnya", "pcs", 12000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertEquals(1, repository.update(creator, saved.copy(name = "Updated Item"), 11L))
        assertEquals(1, repository.setActive(creator, id, false, 12L))
        assertEquals(1, repository.setActive(creator, id, true, 13L))
        assertEquals("Updated Item", database.serviceCatalogDao().findById(id)?.name)
        assertEquals(true, database.serviceCatalogDao().findById(id)?.active)
        assertEquals(4, database.auditEventDao().count())
    }

    @Test
    fun cashierAndEmployeeCannotUpdateOrChangeCatalogActivation() = runBlocking {
        val itemId = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(itemId)!!
        for (role in listOf(StaffRole.KASIR, StaffRole.KARYAWAN)) {
            val username = role.name.lowercase()
            val userId = database.staffUserDao().insert(
                StaffUserEntity(
                    displayName = role.name, username = username, role = role.name,
                    passwordSalt = "salt", passwordHash = "hash", createdAtEpochMillis = 1L, updatedAtEpochMillis = 1L
                )
            )
            val actor = AuthenticatedUser(userId, role.name, username, role)
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repository.update(actor, saved.copy(name = "Unauthorized"), 20L) }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repository.setActive(actor, itemId, false, 21L) }
            }
        }
        assertEquals("Basic", database.serviceCatalogDao().findById(itemId)?.name)
        assertEquals(true, database.serviceCatalogDao().findById(itemId)?.active)
    }

    @Test
    fun cashierCannotMutateCatalogAndDeniedAttemptIsAudited() = runBlocking {
        val cashierId = database.staffUserDao().insert(
            StaffUserEntity(
                displayName = "Kasir Test",
                username = "kasir.test",
                role = StaffRole.KASIR.name,
                passwordSalt = "salt",
                passwordHash = "hash",
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L
            )
        )
        val cashier = AuthenticatedUser(cashierId, "Kasir Test", "kasir.test", StaffRole.KASIR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(cashier, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L) }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
        assertEquals("SERVICE_CATALOG_ACCESS_DENIED", database.auditEventDao().latest(1).first().eventType)
    }

    @Test
    fun deactivatedAdminSessionCannotMutateCatalog() = runBlocking {
        database.staffUserDao().setActive(admin.userId, false, 20L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 30L) }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun forgedOrExpiredSessionObjectCannotMutateCatalog() = runBlocking {
        val trustedRepository = ServiceCatalogRepository(database.serviceCatalogDao()) { supplied ->
            supplied === admin
        }
        val forgedCopy = admin.copy()
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                trustedRepository.add(forgedCopy, "FORGED-001", "Forged", "Lainnya", "pcs", 1000L, 50L)
            }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
        trustedRepository.add(admin, "REAL-001", "Trusted", "Lainnya", "pcs", 1000L, 51L)
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun setActiveRejectsInvalidId(): Unit = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setActive(admin, 0L, false, 10L) }
        }
    }


    @Test
    fun sessionRoleMismatchCannotMutateCatalog() = runBlocking {
        val forgedSession = admin.copy(role = StaffRole.KASIR)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(forgedSession, "GR-001", "Basic", "Grooming", "ekor", 85000L, 40L) }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
        assertEquals("SERVICE_CATALOG_ACCESS_DENIED", database.auditEventDao().latest(1).first().eventType)
    }


    @Test
    fun hppEligibilityCanBeEnabledOnlyForCoreGroomingCategory() = runBlocking {
        val id = repository.add(admin, "GR-CORE", "Grooming Core", "Grooming", "ekor", 85000L, 10L, true)
        assertEquals(true, database.serviceCatalogDao().findById(id)?.hppEligible)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "PT-001", "Penitipan", "Penitipan", "hari", 50000L, 11L, true) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add(admin, "LN-001", "Add-on", "Lainnya", "pcs", 10000L, 12L, true) }
        }

        val saved = database.serviceCatalogDao().findById(id)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(admin, saved.copy(category = "Lainnya"), 13L) }
        }
        assertEquals("Grooming", database.serviceCatalogDao().findById(id)?.category)
        assertEquals(true, database.serviceCatalogDao().findById(id)?.hppEligible)
    }

    @Test
    fun hppEligibilityDefaultsToFalseForExistingCatalogCreation() = runBlocking {
        val id = repository.add(admin, "GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        assertEquals(false, database.serviceCatalogDao().findById(id)?.hppEligible)
    }
}
