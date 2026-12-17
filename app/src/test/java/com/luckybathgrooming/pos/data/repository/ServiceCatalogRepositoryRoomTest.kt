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
}
