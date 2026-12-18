package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PayrollDao {
 @Query("SELECT * FROM employees ORDER BY displayName")
 fun observeEmployees(): Flow<List<EmployeeEntity>>
 @Query("SELECT * FROM wage_ledger WHERE employeeId = :employeeId ORDER BY occurredAtEpochMillis DESC")
 fun observeWageLedger(employeeId: Long): Flow<List<WageLedgerEntity>>
 @Query("SELECT * FROM wage_payouts WHERE employeeId = :employeeId ORDER BY paidAtEpochMillis DESC")
 fun observePayouts(employeeId: Long): Flow<List<WagePayoutEntity>>
 @Insert
 suspend fun insertEmployee(employee: EmployeeEntity): Long
 @Insert
 suspend fun insertWage(entry: WageLedgerEntity): Long
 @Insert
 suspend fun insertPayout(payout: WagePayoutEntity): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM wage_ledger WHERE employeeId = :employeeId")
 suspend fun totalEarned(employeeId: Long): Long
 @Query("SELECT COALESCE(SUM(amountRupiah), 0) FROM wage_payouts WHERE employeeId = :employeeId")
 suspend fun totalPaid(employeeId: Long): Long
}
