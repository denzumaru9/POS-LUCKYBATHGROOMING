package com.luckybathgrooming.pos.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "employees", indices = [Index(value = ["employeeCode"], unique = true), Index("active")])
data class EmployeeEntity(
 @PrimaryKey(autoGenerate = true) val employeeId: Long = 0,
 val employeeCode: String,
 val displayName: String,
 val active: Boolean = true,
 val createdAtEpochMillis: Long,
 val updatedAtEpochMillis: Long,
 @ColumnInfo(defaultValue = "0") val dailyWageRupiah: Long = 0L
)

@Entity(tableName = "wage_ledger", indices = [Index("employeeId"), Index("sourceTransactionId"), Index("occurredAtEpochMillis")])
data class WageLedgerEntity(
 @PrimaryKey(autoGenerate = true) val wageEntryId: Long = 0,
 val employeeId: Long,
 val sourceTransactionId: Long?,
 val componentType: String,
 val amountRupiah: Long,
 val description: String,
 val occurredAtEpochMillis: Long,
 val recordedByUserId: Long
)

@Entity(tableName = "wage_payouts", indices = [Index("employeeId"), Index("paidAtEpochMillis")])
data class WagePayoutEntity(
 @PrimaryKey(autoGenerate = true) val payoutId: Long = 0,
 val employeeId: Long,
 val amountRupiah: Long,
 val paymentMethod: String,
 val reference: String,
 val paidAtEpochMillis: Long,
 val recordedByUserId: Long
)


@Entity(tableName = "employee_advances", indices = [Index("employeeId"), Index("createdAtEpochMillis")])
data class EmployeeAdvanceEntity(
 @PrimaryKey(autoGenerate = true) val advanceId: Long = 0,
 val employeeId: Long,
 val amountRupiah: Long,
 val description: String,
 val createdAtEpochMillis: Long,
 val createdByUserId: Long,
 val approvedByUserId: Long
)

@Entity(tableName = "employee_advance_repayments", indices = [Index("employeeId"), Index("advanceId"), Index("paidAtEpochMillis")])
data class EmployeeAdvanceRepaymentEntity(
 @PrimaryKey(autoGenerate = true) val repaymentId: Long = 0,
 val advanceId: Long,
 val employeeId: Long,
 val amountRupiah: Long,
 val paymentMethod: String,
 val reference: String,
 val paidAtEpochMillis: Long,
 val recordedByUserId: Long
)
