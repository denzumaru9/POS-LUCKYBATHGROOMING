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
    suspend fun insertPayment(payment: TransactionPaymentEntity): Long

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

    @Query("SELECT * FROM pos_transactions WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getTransaction(transactionId: Long): PosTransactionEntity?

    @Query("UPDATE pos_transactions SET status = :status WHERE transactionId = :transactionId")
    suspend fun updateStatus(transactionId: Long, status: String)

    @Transaction
    suspend fun appendPayment(
        transactionId: Long,
        amount: Long,
        method: String,
        receivedAtEpochMillis: Long,
        reference: String
    ): Long {
        require(amount > 0L) { "Nominal pembayaran harus lebih dari nol." }
        require(method.isNotBlank()) { "Metode pembayaran wajib dipilih." }
        val transaction = getTransaction(transactionId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        val alreadyPaid = getPayments(transactionId).fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
        val newPaid = Math.addExact(alreadyPaid, amount)
        require(newPaid <= transaction.totalAmount) {
            "Pembayaran melebihi sisa tagihan."
        }
        val paymentId = insertPayment(
            TransactionPaymentEntity(
                transactionId = transactionId,
                amount = amount,
                method = method,
                receivedAtEpochMillis = receivedAtEpochMillis,
                reference = reference
            )
        )
        val newStatus = when {
            newPaid == 0L -> "UNPAID"
            newPaid == transaction.totalAmount -> "PAID"
            else -> "PARTIAL"
        }
        updateStatus(transactionId, newStatus)
        return paymentId
    }

    @Query("SELECT * FROM pos_transactions ORDER BY createdAtEpochMillis DESC")
    fun observeTransactions(): Flow<List<PosTransactionEntity>>

    @Query("SELECT * FROM transaction_lines WHERE transactionId = :transactionId ORDER BY lineId")
    suspend fun getLines(transactionId: Long): List<TransactionLineEntity>

    @Query("SELECT * FROM transaction_payments WHERE transactionId = :transactionId ORDER BY receivedAtEpochMillis")
    suspend fun getPayments(transactionId: Long): List<TransactionPaymentEntity>
}
