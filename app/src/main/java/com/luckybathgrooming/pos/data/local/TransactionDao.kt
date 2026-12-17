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
        require(lines.isNotEmpty()) { "Bill minimal harus memiliki satu item." }
        require(transaction.subtotal >= 0L && transaction.totalAmount >= 0L) {
            "Total transaksi tidak valid."
        }
        require(transaction.subtotal == transaction.totalAmount) {
            "Subtotal dan total transaksi tidak sesuai."
        }
        val calculatedTotal = lines.fold(0L) { total, line ->
            require(line.itemNameSnapshot.isNotBlank()) { "Nama item wajib diisi." }
            require(line.quantity > 0) { "Kuantitas harus lebih dari nol." }
            require(line.unitPriceSnapshot >= 0L) { "Harga item tidak valid." }
            if (line.category == "Grooming" || line.category == "Penitipan") {
                require(line.catId != null) { "Item Grooming/Penitipan harus terhubung ke kucing." }
            }
            if (line.catId != null) {
                require(getCatCustomerId(line.catId) == transaction.customerId) {
                    "Kucing tidak terdaftar pada customer transaksi ini."
                }
            }
            val calculatedLineTotal = Math.multiplyExact(line.quantity.toLong(), line.unitPriceSnapshot)
            require(line.lineTotalSnapshot == calculatedLineTotal) {
                "Subtotal item tidak sesuai dengan kuantitas dan harga."
            }
            Math.addExact(total, calculatedLineTotal)
        }
        require(calculatedTotal == transaction.totalAmount) {
            "Total bill tidak sesuai dengan rincian item."
        }
        if (payment != null) {
            require(payment.amount > 0L) { "Nominal pembayaran harus lebih dari nol." }
            require(payment.method.isNotBlank()) { "Metode pembayaran wajib dipilih." }
            require(payment.amount <= transaction.totalAmount) {
                "Pembayaran awal tidak boleh melebihi total bill."
            }
        }
        val expectedStatus = when {
            payment == null -> "UNPAID"
            payment.amount == transaction.totalAmount -> "PAID"
            else -> "PARTIAL"
        }
        require(transaction.status == expectedStatus) { "Status transaksi tidak sesuai dengan pembayaran awal." }
        val transactionId = insertTransaction(transaction)
        insertLines(lines.map { it.copy(transactionId = transactionId) })
        if (payment != null) insertPayment(payment.copy(transactionId = transactionId))
        return transactionId
    }

    @Query("SELECT * FROM pos_transactions WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getTransaction(transactionId: Long): PosTransactionEntity?

    @Query("SELECT customerId FROM cats WHERE catId = :catId LIMIT 1")
    suspend fun getCatCustomerId(catId: Long): Long?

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
