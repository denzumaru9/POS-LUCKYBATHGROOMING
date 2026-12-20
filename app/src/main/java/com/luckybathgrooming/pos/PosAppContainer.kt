package com.luckybathgrooming.pos

import android.content.Context
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.backup.BackupWorkbookRepository
import com.luckybathgrooming.pos.data.backup.BackupWorkbookRestorer
import com.luckybathgrooming.pos.data.repository.BoardingReservationRepository
import com.luckybathgrooming.pos.data.repository.BoardingRateSettingsRepository
import com.luckybathgrooming.pos.data.repository.BoardingRoomRepository
import com.luckybathgrooming.pos.data.repository.BoardingStayRepository
import com.luckybathgrooming.pos.data.repository.CustomerCatRepository
import com.luckybathgrooming.pos.data.repository.TransactionRepository
import com.luckybathgrooming.pos.data.repository.FinanceEntryRepository
import com.luckybathgrooming.pos.data.repository.InventoryRepository
import com.luckybathgrooming.pos.data.repository.BusinessProfileRepository
import com.luckybathgrooming.pos.data.repository.PayrollRepository
import com.luckybathgrooming.pos.security.AuthRepository

/**
 * Application composition root for local-only dependencies.
 * Keeps one Room database instance and builds repositories from its DAOs.
 * No network, cloud, or remote service dependency is registered here.
 */
class PosAppContainer(context: Context) {
    val database: PosDatabase = PosDatabase.getInstance(context.applicationContext)
    val authRepository: AuthRepository =
        AuthRepository(database.staffUserDao(), database.auditEventDao(), database)
    val backupWorkbookRepository: BackupWorkbookRepository = BackupWorkbookRepository(context.applicationContext, database, database.backupJobDao()) { authRepository.isCurrentSession(it) }
    val backupWorkbookRestorer: BackupWorkbookRestorer = BackupWorkbookRestorer(context.applicationContext, database, authRepository)
    val customerCatRepository: CustomerCatRepository =
        CustomerCatRepository(database.customerCatDao(), database.auditEventDao(), { authRepository.isCurrentSession(it) }, enforceCurrentSession = true, database = database, onLocalMutation = { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) })
    val transactionRepository: TransactionRepository =
        TransactionRepository(database.transactionDao(), database.customerCatDao(), database.serviceCatalogDao(), database, { authRepository.isCurrentSession(it) }, enforceCurrentSession = true, onLocalMutation = { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }, inventoryDao = database.inventoryDao())
    val boardingRateSettingsRepository: BoardingRateSettingsRepository =
        BoardingRateSettingsRepository(database.boardingRateSettingsDao()) { authRepository.isCurrentSession(it) }
    val boardingRoomRepository: BoardingRoomRepository =
        BoardingRoomRepository(database.boardingRoomDao()) { authRepository.isCurrentSession(it) }
    val calendarOccupancyDao = database.calendarOccupancyDao()
    val payrollDao = database.payrollDao()
    val payrollRepository: PayrollRepository = PayrollRepository(database.payrollDao(), { authRepository.isCurrentSession(it) }) { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
    val financeReportDao = database.financeReportDao()
    val backupJobDao = database.backupJobDao()
    val financeEntryRepository: FinanceEntryRepository =
        FinanceEntryRepository(database.financeEntryDao(), { authRepository.isCurrentSession(it) }) { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
    val inventoryRepository: InventoryRepository = InventoryRepository(database.inventoryDao(), database.financeEntryDao(), database, { authRepository.isCurrentSession(it) }) { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
    val businessProfileRepository: BusinessProfileRepository = BusinessProfileRepository(database.businessProfileDao(), { authRepository.isCurrentSession(it) }) { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
    val boardingStayRepository: BoardingStayRepository =
        BoardingStayRepository(
            database.boardingStayDao(), database.customerCatDao(), database.boardingRateSettingsDao(),
            transactionRepository, database,
            isCurrentSession = { authRepository.isCurrentSession(it) },
            onLocalMutation = { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
        )
    val boardingReservationRepository: BoardingReservationRepository =
        BoardingReservationRepository(
            database.boardingReservationDao(), database.customerCatDao(), database.boardingRateSettingsDao(),
            database, boardingStayRepository,
            isCurrentSession = { authRepository.isCurrentSession(it) },
            onLocalMutation = { event, id -> backupWorkbookRepository.enqueueAfterMutation(event, id) }
        )
}
