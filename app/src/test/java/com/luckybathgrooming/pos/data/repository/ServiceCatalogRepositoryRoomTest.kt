package com.luckybathgrooming.pos.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckybathgrooming.pos.data.local.PosDatabase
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

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PosDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = ServiceCatalogRepository(database.serviceCatalogDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun addNormalizesCodeAndStoresCatalogItem() = runBlocking {
        val id = repository.add(" gr-001 ", "  Grooming Basic ", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)
        assertEquals("GR-001", saved?.itemCode)
        assertEquals("Grooming Basic", saved?.name)
        assertEquals(85000L, saved?.priceRupiah)
        assertTrue(saved?.active == true)
    }

    @Test
    fun duplicateItemCodeIsRejectedCaseInsensitively() = runBlocking {
        repository.add("GR-001", "Grooming Basic", "Grooming", "ekor", 85000L, 10L)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add("gr-001", "Grooming Plus", "Grooming", "ekor", 100000L, 11L) }
        }
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun invalidNameAndNegativePriceAreRejected() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add("GR-001", "   ", "Grooming", "ekor", 85000L, 10L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.add("GR-002", "Grooming", "Grooming", "ekor", -1L, 10L) }
        }
        assertEquals(0, database.serviceCatalogDao().observeAll().first().size)
    }

    @Test
    fun deactivateKeepsCatalogHistoryAndHidesFromActiveList() = runBlocking {
        val id = repository.add("GR-001", "Grooming Basic", "Grooming", "ekor", 85000L, 10L)
        assertEquals(1, repository.setActive(id, false, 20L))
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
        assertEquals(0, database.serviceCatalogDao().observeActive().first().size)
    }

    @Test
    fun updateAllowsSameCodeAndNormalizesFieldsAndTimestamp() = runBlocking {
        val id = repository.add("GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertEquals(
            1,
            repository.update(saved.copy(itemCode = " gr-001 ", name = " Premium ", priceRupiah = 0L), 30L)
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
        repository.add("GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val secondId = repository.add("GR-002", "Premium", "Grooming", "ekor", 100000L, 10L)
        val second = database.serviceCatalogDao().findById(secondId)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(second.copy(itemCode = "gr-001"), 20L) }
        }
        assertEquals("GR-002", database.serviceCatalogDao().findById(secondId)?.itemCode)
    }

    @Test
    fun inactiveItemCanBeReactivatedWithoutCreatingAnotherRow() = runBlocking {
        val id = repository.add("GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        assertEquals(1, repository.setActive(id, false, 20L))
        assertEquals(1, repository.setActive(id, true, 30L))
        assertEquals(1, database.serviceCatalogDao().observeAll().first().size)
        assertEquals(1, database.serviceCatalogDao().observeActive().first().size)
        assertEquals(30L, database.serviceCatalogDao().findById(id)?.updatedAtEpochMillis)
    }
    @Test
    fun updateRejectsBlankRequiredFieldsAndNegativePrice() = runBlocking {
        val id = repository.add("GR-001", "Basic", "Grooming", "ekor", 85000L, 10L)
        val saved = database.serviceCatalogDao().findById(id)!!
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(saved.copy(category = "  "), 20L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(saved.copy(unit = ""), 20L) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.update(saved.copy(priceRupiah = -5L), 20L) }
        }
        assertEquals("Grooming", database.serviceCatalogDao().findById(id)?.category)
        assertEquals(85000L, database.serviceCatalogDao().findById(id)?.priceRupiah)
    }

    @Test
    fun setActiveRejectsInvalidId(): Unit = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setActive(0L, false, 10L) }
        }
    }

}
