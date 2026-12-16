package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: PosTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLines(lines: List<TransactionLineEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: TransactionPaymentEntity)

    @Transaction
    suspend fun insertCompleteBill(
        transaction: PosTransactionEntity,
        lines: List<TransactionLineEntity>,
        payment: TransactionPaymentEntity?
    ): Long {
        val transactionId = insertTransaction(transaction)
        insertLines(lines.map { it.copy(transactionId = transactionId) })
        if (payment != null) insertPayment(payment.copy(transactionId = transactionId))
        return transactionId
    }

    @Query("SELECT * FROM pos_transactions ORDER BY createdAtEpochMillis DESC")
    fun observeTransactions(): Flow<List<PosTransactionEntity>>

    @Query("SELECT * FROM transaction_lines WHERE transactionId = :transactionId ORDER BY lineId")
    suspend fun getLines(transactionId: Long): List<TransactionLineEntity>

    @Query("SELECT * FROM transaction_payments WHERE transactionId = :transactionId ORDER BY receivedAtEpochMillis")
    suspend fun getPayments(transactionId: Long): List<TransactionPaymentEntity>
}
