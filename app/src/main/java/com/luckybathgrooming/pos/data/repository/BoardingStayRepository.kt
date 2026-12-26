package com.luckybathgrooming.pos.data.repository

import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.BoardingRateSettingsDao
import com.luckybathgrooming.pos.data.local.BoardingStayDao
import com.luckybathgrooming.pos.data.local.BoardingStayEntity
import com.luckybathgrooming.pos.data.local.CustomerCatDao
import com.luckybathgrooming.pos.data.local.PosDatabase
import androidx.room.withTransaction
import com.luckybathgrooming.pos.domain.BoardingDurationCalculator
import com.luckybathgrooming.pos.security.AuthenticatedUser
import kotlinx.coroutines.flow.Flow

enum class BoardingClass(val storedValue: String) {
    VIP("VIP"),
    NORMAL("NORMAL")
}

data class BoardingCheckoutQuote(
    val stayId: Long,
    val checkOutEpochMillis: Long,
    val billableDays: Long,
    val dailyRateSnapshotRupiah: Long,
    val totalAmountRupiah: Long
)

/**
 * Local boarding domain boundary. Session validation is performed here and the
 * active-account, stay mutation and audit are rechecked/written atomically in Room.
 * Checkout and POS billing can be committed together so failed bill creation
 * rolls back the stay checkout and audit as one local Room transaction.
 */
class BoardingStayRepository(
    private val stayDao: BoardingStayDao,
    private val customerCatDao: CustomerCatDao,
    private val rateDao: BoardingRateSettingsDao,
    private val transactionRepository: TransactionRepository,
    private val database: PosDatabase,
    private val isCurrentSession: (AuthenticatedUser) -> Boolean,
    private val onLocalMutation: suspend (String, Long) -> Unit = { _, _ -> }
) {
    fun observeStays(): Flow<List<BoardingStayEntity>> = stayDao.observeAll()

    suspend fun checkIn(
        actor: AuthenticatedUser,
        customerId: Long,
        catId: Long,
        boardingClass: BoardingClass,
        nowEpochMillis: Long,
        roomId: Long? = null,
        rateSnapshotOverride: Long? = null
    ): Long {
        // Let the DAO transaction commit its denial audit before surfacing the
        // validation error. Throwing inside this outer transaction would roll
        // back the audit event written by checkInAuthorized.
        val id = database.withTransaction {
            requireCurrentSession(actor)
            require(customerId > 0L && catId > 0L) { "Customer dan kucing wajib dipilih." }
            require(nowEpochMillis >= 0L) { "Waktu check-in tidak valid." }
            val customer = customerCatDao.getCustomer(customerId)
                ?: throw IllegalArgumentException("Customer tidak ditemukan.")
            val cat = customerCatDao.getCat(catId)
                ?: throw IllegalArgumentException("Kucing tidak ditemukan.")
            require(cat.customerId == customer.customerId) {
                "Kucing yang dipilih bukan milik customer ini."
            }
            val rates = rateDao.getCurrent()
            val configuredRate = when (boardingClass) {
                BoardingClass.VIP -> rates?.vipRateRupiahPerDay ?: 0L
                BoardingClass.NORMAL -> rates?.normalRateRupiahPerDay ?: 0L
            }
            val rate = rateSnapshotOverride ?: configuredRate
            require(rateSnapshotOverride == null || rateSnapshotOverride > 0L) { "Snapshot tarif reservasi tidak valid." }
            require(rate > 0L) { "Tarif kelas penitipan belum dikonfigurasi Admin/Creator." }
            stayDao.checkInAuthorized(
                actorId = actor.userId,
                expectedRole = actor.role.name,
                stay = BoardingStayEntity(
                    customerId = customerId,
                    catId = catId,
                    roomId = roomId,
                    boardingClass = boardingClass.storedValue,
                    checkInEpochMillis = nowEpochMillis,
                    dailyRateSnapshotRupiah = rate,
                    createdByUserId = actor.userId
                ),
                audit = AuditEventEntity(
                    actorUserId = actor.userId,
                    subjectUserId = null,
                    eventType = "BOARDING_CHECKIN",
                    details = "check-in request",
                    occurredAtEpochMillis = nowEpochMillis
                )
            )
        }
        require(id > 0L) {
            "Check-in ditolak: sesi tidak aktif, kucing sudah memiliki stay aktif, atau kamar penuh/tidak aktif."
        }
        runCatching { onLocalMutation("BOARDING_CHECKIN", id) }
        return id
    }

    suspend fun checkout(
        actor: AuthenticatedUser,
        stayId: Long,
        checkOutEpochMillis: Long
    ): BoardingCheckoutQuote {
        requireCurrentSession(actor)
        require(stayId > 0L) { "ID stay tidak valid." }
        require(checkOutEpochMillis >= 0L) { "Waktu checkout tidak valid." }
        val stay = stayDao.getById(stayId)
            ?: throw IllegalArgumentException("Data penitipan tidak ditemukan.")
        require(stay.status == "ACTIVE") { "Stay sudah checkout atau tidak aktif." }
        val days = BoardingDurationCalculator.billableDays(stay.checkInEpochMillis, checkOutEpochMillis)
        val total = Math.multiplyExact(days, stay.dailyRateSnapshotRupiah)
        val saved = stayDao.checkoutAuthorized(
            actorId = actor.userId,
            expectedRole = actor.role.name,
            stayId = stayId,
            checkoutAt = checkOutEpochMillis,
            billableDays = days,
            totalAmount = total,
            audit = AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = null,
                eventType = "BOARDING_CHECKOUT",
                details = "checkout request",
                occurredAtEpochMillis = checkOutEpochMillis
            )
        )
        require(saved) { "Checkout ditolak: sesi tidak aktif atau stay sudah diproses." }
        runCatching { onLocalMutation("BOARDING_CHECKOUT", stayId) }
        return BoardingCheckoutQuote(
            stayId = stayId,
            checkOutEpochMillis = checkOutEpochMillis,
            billableDays = days,
            dailyRateSnapshotRupiah = stay.dailyRateSnapshotRupiah,
            totalAmountRupiah = total
        )
    }


    /** Checks out a stay and creates its Penitipan POS bill line atomically. */
    suspend fun checkoutAndCreateBill(
        actor: AuthenticatedUser,
        stayId: Long,
        checkOutEpochMillis: Long
    ): Pair<BoardingCheckoutQuote, Long> {
        val result = database.withTransaction {
        val stay = stayDao.getById(stayId)
            ?: throw IllegalArgumentException("Data penitipan tidak ditemukan.")
        require(stay.status == "ACTIVE" && stay.transactionId == null) {
            "Stay sudah checkout atau sudah ditagihkan."
        }
        val quote = checkout(actor, stayId, checkOutEpochMillis)
        val cat = customerCatDao.getCat(stay.catId)
            ?: throw IllegalArgumentException("Data kucing penitipan tidak ditemukan.")
        val boardingHppRate = database.hppSettingsDao().getCurrent()?.boardingRatePercent ?: 0
        val transactionId = transactionRepository.createBoardingBill(
            actor = actor,
            customerId = stay.customerId,
            lines = listOf(NewTransactionLine(
                category = "Penitipan",
                itemName = "Penitipan ${cat.name} (${quote.billableDays} hari)",
                quantity = 1,
                unitPrice = quote.totalAmountRupiah,
                catId = stay.catId,
                hppEligibleSnapshot = true,
                hppRateSnapshot = boardingHppRate,
                hppBasisSnapshot = quote.totalAmountRupiah,
                hppAmountNumeratorSnapshot = Math.multiplyExact(quote.totalAmountRupiah, boardingHppRate.toLong())
            )),
            paymentAmount = 0L,
            paymentMethod = "",
            nowEpochMillis = checkOutEpochMillis
        )
        require(stayDao.linkBillOnce(stayId, transactionId) == 1) {
            "Stay gagal ditautkan ke bill; transaksi dibatalkan."
        }
        quote to transactionId
        }
        runCatching { onLocalMutation("BOARDING_CHECKOUT_BILL", stayId) }
        return result
    }

    /** Check out a stay and append its charge to an existing bill for the same customer. */
    suspend fun checkoutAndAppendToBill(
        actor: AuthenticatedUser,
        stayId: Long,
        transactionId: Long,
        checkOutEpochMillis: Long
    ): BoardingCheckoutQuote {
        val quote = database.withTransaction {
        requireCurrentSession(actor)
        require(stayId > 0L && transactionId > 0L) { "ID penitipan atau transaksi tidak valid." }
        val stay = stayDao.getById(stayId)
            ?: throw IllegalArgumentException("Data penitipan tidak ditemukan.")
        require(stay.status == "ACTIVE" && stay.transactionId == null) {
            "Stay sudah checkout atau sudah ditagihkan."
        }
        val targetBill = transactionRepository.getTransaction(transactionId)
            ?: throw IllegalArgumentException("Bill tujuan tidak ditemukan.")
        require(targetBill.customerId == stay.customerId) {
            "Bill tujuan harus milik customer penitipan yang sama."
        }
        require(targetBill.status != "PAID") {
            "Bill tujuan sudah lunas; pilih bill yang belum lunas atau buat bill baru."
        }
        val quote = checkout(actor, stayId, checkOutEpochMillis)
        val cat = customerCatDao.getCat(stay.catId)
            ?: throw IllegalArgumentException("Data kucing penitipan tidak ditemukan.")
        val boardingHppRate = database.hppSettingsDao().getCurrent()?.boardingRatePercent ?: 0
        transactionRepository.appendLinesToBill(
            transactionId = transactionId,
            lines = listOf(NewTransactionLine(
                category = "Penitipan",
                itemName = "Penitipan ${cat.name} (${quote.billableDays} hari)",
                quantity = 1,
                unitPrice = quote.totalAmountRupiah,
                catId = stay.catId,
                hppEligibleSnapshot = true,
                hppRateSnapshot = boardingHppRate,
                hppBasisSnapshot = quote.totalAmountRupiah,
                hppAmountNumeratorSnapshot = Math.multiplyExact(quote.totalAmountRupiah, boardingHppRate.toLong())
            )),
            actor = actor,
            nowEpochMillis = checkOutEpochMillis
        )
        require(stayDao.linkBillOnce(stayId, transactionId) == 1) {
            "Stay gagal ditautkan ke bill; transaksi dibatalkan."
        }
        stayDao.insertAudit(
            AuditEventEntity(
                actorUserId = actor.userId,
                subjectUserId = transactionId,
                eventType = "BOARDING_BILL_LINKED",
                details = "stayId=$stayId; transactionId=$transactionId",
                occurredAtEpochMillis = checkOutEpochMillis
            )
        )
        quote
        }
        runCatching { onLocalMutation("BOARDING_CHECKOUT_APPEND", stayId) }
        return quote
    }

    private fun requireCurrentSession(actor: AuthenticatedUser) {
        require(isCurrentSession(actor)) {
            "Sesi tidak valid atau sudah berakhir. Silakan login kembali."
        }
        require(actor.role in setOf(
            com.luckybathgrooming.pos.security.StaffRole.CREATOR,
            com.luckybathgrooming.pos.security.StaffRole.ADMIN,
            com.luckybathgrooming.pos.security.StaffRole.KASIR
        )) {
            "Role Karyawan tidak diizinkan mengelola penitipan."
        }
    }
}
