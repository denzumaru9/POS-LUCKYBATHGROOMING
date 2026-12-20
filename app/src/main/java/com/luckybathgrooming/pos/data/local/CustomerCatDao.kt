package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerCatDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM cats WHERE customerId = :customerId ORDER BY name COLLATE NOCASE")
    fun observeCatsForCustomer(customerId: Long): Flow<List<CatEntity>>

    @Query("SELECT * FROM cats ORDER BY name COLLATE NOCASE")
    fun observeAllCats(): Flow<List<CatEntity>>

    @Query("SELECT COUNT(*) FROM cats WHERE customerId = :customerId")
    suspend fun countCatsForCustomer(customerId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCat(cat: CatEntity): Long

    @Query("SELECT * FROM customers WHERE customerId = :customerId LIMIT 1")
    suspend fun getCustomer(customerId: Long): CustomerEntity?

    @Query("SELECT * FROM cats WHERE catId = :catId LIMIT 1")
    suspend fun getCat(catId: Long): CatEntity?
}
