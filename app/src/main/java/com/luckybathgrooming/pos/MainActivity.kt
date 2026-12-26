package com.luckybathgrooming.pos

import android.os.Bundle
import com.luckybathgrooming.pos.data.local.CatEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import com.luckybathgrooming.pos.data.local.TransactionDao
import com.luckybathgrooming.pos.data.local.DashboardDailySummary
import com.luckybathgrooming.pos.data.local.TransactionLineEntity
import com.luckybathgrooming.pos.data.local.ServiceCatalogCategory
import com.luckybathgrooming.pos.data.local.TransactionPaymentEntity
import com.luckybathgrooming.pos.data.local.TransactionRefundEntity
import com.luckybathgrooming.pos.data.local.TransactionRefundRequestEntity
import com.luckybathgrooming.pos.data.repository.CustomerCatRepository
import com.luckybathgrooming.pos.data.repository.NewTransactionLine
import com.luckybathgrooming.pos.data.repository.CatalogTransactionLine
import com.luckybathgrooming.pos.data.repository.InventoryTransactionLine
import com.luckybathgrooming.pos.data.repository.InventoryRepository
import com.luckybathgrooming.pos.data.repository.BusinessProfileRepository
import com.luckybathgrooming.pos.data.repository.TransactionRepository
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import java.util.Calendar
import java.util.Date
import java.text.SimpleDateFormat

private val Ink = Color(0xFF12345A)
private val Green = Color(0xFF0757B7)
private val CanvasColor = Color(0xFFF3F7FC)
private val Muted = Color(0xFF60758D)
private val Rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { PosApp() }
    }
}

private data class MainTab(val label: String, val icon: ImageVector)
private data class Module(val title: String, val subtitle: String, val icon: ImageVector)
private data class DraftLine(val category: String, val name: String, val qty: Int, val unitPrice: Long, val catId: Long? = null, val catalogItemId: Long? = null, val inventoryProductId: Long? = null) {
    val total: Long get() = Math.multiplyExact(qty.toLong(), unitPrice)
}

private fun requiresCat(category: String): Boolean = ServiceCatalogCategory.requiresCat(category)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosApp() {
    val context = LocalContext.current
    val appContainer = remember { PosAppContainer(context) }
    val database = appContainer.database
    val repository = appContainer.customerCatRepository
    val transactionRepository = appContainer.transactionRepository
    val authRepository = appContainer.authRepository
    var hasUsers by remember { mutableStateOf<Boolean?>(null) }
    var currentUser by remember { mutableStateOf<com.luckybathgrooming.pos.security.AuthenticatedUser?>(null) }
    LaunchedEffect(Unit) {
        if (BuildConfig.DEBUG) authRepository.ensureDebugCreatorAccount(System.currentTimeMillis())
        hasUsers = authRepository.hasAnyUser()
    }

    var selectedCustomerId by remember { mutableLongStateOf(0L) }
    var selectedCatId by remember { mutableLongStateOf(0L) }
    val allTabs = listOf(
        MainTab("Beranda", Icons.Default.Home),
        MainTab("Transaksi", Icons.Default.PointOfSale),
        MainTab("Customer", Icons.Default.People),
        MainTab("Lainnya", Icons.Default.MoreHoriz)
    )
    val tabs = when (currentUser?.role) {
        com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR -> allTabs
        com.luckybathgrooming.pos.security.StaffRole.KASIR -> allTabs
        else -> allTabs.take(1)
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showStaffManagement by remember { mutableStateOf(false) }
    var showPayroll by remember { mutableStateOf(false) }
    var showFinanceReport by remember { mutableStateOf(false) }
    var showFinanceManagement by remember { mutableStateOf(false) }
    var showBoardingCalendar by remember { mutableStateOf(false) }
    var showServiceCatalog by remember { mutableStateOf(false) }
    var showHppSettings by remember { mutableStateOf(false) }
    var showBoardingRates by remember { mutableStateOf(false) }
    var showBoardingStays by remember { mutableStateOf(false) }
    var showBoardingReservations by remember { mutableStateOf(false) }
    var showBackupManagement by remember { mutableStateOf(false) }
    var showInventoryManagement by remember { mutableStateOf(false) }
    var showBusinessProfile by remember { mutableStateOf(false) }
    LaunchedEffect(currentUser?.userId) { if (currentUser != null) runCatching { appContainer.backupWorkbookRepository.retryPending() } }
    LaunchedEffect(currentUser?.role) { selectedTab = 0; showStaffManagement = false; showServiceCatalog = false; showHppSettings = false; showBoardingRates = false; showBoardingStays = false; showPayroll = false; showFinanceReport = false; showFinanceManagement = false; showBoardingCalendar = false; showBoardingReservations = false; showBackupManagement = false; showInventoryManagement = false; showBusinessProfile = false }

    // System Back returns from an open module first, then from secondary tabs to Beranda.
    val hasOpenModule = showBusinessProfile || showInventoryManagement || showBackupManagement ||
        showBoardingReservations || showBoardingCalendar || showFinanceManagement || showFinanceReport ||
        showPayroll || showBoardingStays || showBoardingRates || showHppSettings || showServiceCatalog ||
        showStaffManagement
    BackHandler(enabled = currentUser != null && (hasOpenModule || selectedTab != 0)) {
        when {
            showBusinessProfile -> showBusinessProfile = false
            showInventoryManagement -> showInventoryManagement = false
            showBackupManagement -> showBackupManagement = false
            showBoardingReservations -> showBoardingReservations = false
            showBoardingCalendar -> showBoardingCalendar = false
            showFinanceManagement -> showFinanceManagement = false
            showFinanceReport -> showFinanceReport = false
            showPayroll -> showPayroll = false
            showBoardingStays -> showBoardingStays = false
            showBoardingRates -> showBoardingRates = false
            showHppSettings -> showHppSettings = false
            showServiceCatalog -> showServiceCatalog = false
            showStaffManagement -> showStaffManagement = false
            else -> selectedTab = 0
        }
    }

    MaterialTheme {
        if (hasUsers == null || (currentUser == null && hasUsers == null)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (currentUser == null) {
            com.luckybathgrooming.pos.security.AuthGateScreen(
                loading = false,
                hasUsers = hasUsers == true,
                authRepository = authRepository,
                onAuthenticated = { user ->
                    currentUser = user
                    hasUsers = true
                }
            )
        } else {
            Scaffold(
                containerColor = CanvasColor,
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.luckypet_logo),
                                    contentDescription = "Logo resmi LuckyPet POS",
                                    modifier = Modifier.width(94.dp).height(42.dp),
                                    contentScale = ContentScale.Fit
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    Text("LuckyPet POS", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("POINT OF SALE • PET CARE", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                                }
                            }
                        },
                        actions = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(currentUser?.displayName.orEmpty(), fontSize = 11.sp, color = Ink)
                                Text(currentUser?.role?.name.orEmpty(), fontSize = 9.sp, color = Muted)
                            }
                            TextButton(onClick = {
                                authRepository.logout()
                                currentUser = null
                                selectedCustomerId = 0L
                                selectedCatId = 0L
                                selectedTab = 0
                            }) { Text("Keluar") }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        tabs.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            ) { padding ->
                when (selectedTab) {
                    0 -> DashboardScreen(
                        modifier = Modifier.padding(padding),
                        transactionDao = database.transactionDao(),
                        showFinancials = currentUser?.role != com.luckybathgrooming.pos.security.StaffRole.KARYAWAN
                    ) { moduleTitle ->
                        selectedTab = dashboardModuleDestination(moduleTitle, tabs.size)
                    }
                    1 -> if (currentUser?.role != com.luckybathgrooming.pos.security.StaffRole.KARYAWAN) {
                        TransactionScreen(
                            Modifier.padding(padding),
                            repository,
                            transactionRepository,
                            appContainer.inventoryRepository,
                            appContainer.businessProfileRepository,
                            selectedCustomerId,
                            { selectedCustomerId = it; selectedCatId = 0L },
                            selectedCatId,
                            { selectedCatId = it },
                            currentUser!!
                        )
                    }
                    2 -> if (currentUser?.role != com.luckybathgrooming.pos.security.StaffRole.KARYAWAN) {
                        CustomerScreen(
                            Modifier.padding(padding),
                            repository,
                            selectedCustomerId,
                            { selectedCustomerId = it; selectedCatId = 0L },
                            currentUser!!
                        )
                    }
                    3 -> if (currentUser?.role in setOf(com.luckybathgrooming.pos.security.StaffRole.ADMIN, com.luckybathgrooming.pos.security.StaffRole.CREATOR, com.luckybathgrooming.pos.security.StaffRole.KASIR)) {
                        if (showBusinessProfile) {
                            BusinessProfileScreen(modifier = Modifier.padding(padding), actor = currentUser!!, repository = appContainer.businessProfileRepository, onBack = { showBusinessProfile = false })
                        } else if (showInventoryManagement) {
                            InventoryManagementScreen(modifier = Modifier.padding(padding), actor = currentUser!!, inventoryRepository = appContainer.inventoryRepository, onBack = { showInventoryManagement = false })
                        } else if (showBackupManagement) {
                            BackupManagementScreen(modifier = Modifier.padding(padding), actor = currentUser!!, repository = appContainer.backupWorkbookRepository, restorer = appContainer.backupWorkbookRestorer, onBack = { showBackupManagement = false }, onRestoreCompleted = { selectedCustomerId = 0L; selectedCatId = 0L; selectedTab = 0; showBackupManagement = false })
                        } else if (showBoardingReservations) {
                            BoardingReservationScreen(
                                modifier = Modifier.padding(padding),
                                actor = currentUser!!,
                                customerRepository = repository,
                                roomRepository = appContainer.boardingRoomRepository,
                                reservationRepository = appContainer.boardingReservationRepository,
                                onBack = { showBoardingReservations = false }
                            )
                        } else if (showBoardingCalendar) {
                            BoardingCalendarScreen(modifier = Modifier.padding(padding), dao = appContainer.calendarOccupancyDao, onBack = { showBoardingCalendar = false })
                        } else if (showFinanceManagement) {
                            FinanceManagementScreen(modifier = Modifier.padding(padding), actor = currentUser!!, repository = appContainer.financeEntryRepository, onBack = { showFinanceManagement = false })
                        } else if (showFinanceReport) {
                            FinanceReportScreen(modifier = Modifier.padding(padding), actor = currentUser!!, dao = appContainer.financeReportDao, onBack = { showFinanceReport = false })
                        } else if (showPayroll) {
                            PayrollManagementScreen(modifier = Modifier.padding(padding), actor = currentUser!!, repository = appContainer.payrollRepository, onBack = { showPayroll = false })
                        } else if (showBoardingStays) {
                            BoardingStayScreen(
                                modifier = Modifier.padding(padding),
                                actor = currentUser!!,
                                customerRepository = repository,
                                boardingRepository = appContainer.boardingStayRepository,
                                transactionRepository = transactionRepository,
                                roomRepository = appContainer.boardingRoomRepository,
                                onBack = { showBoardingStays = false }
                            )
                        } else if (currentUser?.role == com.luckybathgrooming.pos.security.StaffRole.KASIR) {
                            Column(Modifier.padding(padding).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CompactAction("Penitipan / Boarding", "Check-in, lihat stay aktif, checkout dan buat bill", Icons.Default.Pets) { showBoardingStays = true }
                                CompactAction("Reservasi penitipan", "Pesan kamar lebih awal dan cek bentrok jadwal", Icons.Default.EventAvailable) { showBoardingReservations = true }
                                CompactAction("Kalender penitipan", "Jadwal stay dan okupansi kamar bulanan", Icons.Default.DateRange) { showBoardingCalendar = true }
                                CompactAction("Catat pengeluaran", "Ajukan pengeluaran operasional untuk persetujuan Admin", Icons.Default.ReceiptLong) { showFinanceManagement = true }
                            }
                        } else if (showBoardingRates) {
                            BoardingRateSettingsScreen(modifier = Modifier.padding(padding), repository = appContainer.boardingRateSettingsRepository, actor = currentUser!!, onBack = { showBoardingRates = false })
                        } else if (showHppSettings) {
                            HppSettingsScreen(modifier = Modifier.padding(padding), dao = database.hppSettingsDao(), actor = currentUser!!, authRepository = authRepository, onBack = { showHppSettings = false })
                        } else if (showServiceCatalog) {
                            ServiceCatalogScreen(modifier = Modifier.padding(padding), dao = database.serviceCatalogDao(), actor = currentUser!!, authRepository = authRepository, onBack = { showServiceCatalog = false })
                        } else if (showStaffManagement && currentUser != null) {
                            com.luckybathgrooming.pos.StaffManagementScreen(
                                modifier = Modifier.padding(padding),
                                actor = currentUser!!,
                                authRepository = authRepository,
                                auditDao = database.auditEventDao(),
                                onBack = { showStaffManagement = false }
                            )
                        } else {
                            Column(
                                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CompactAction(
                                    "Master layanan & item",
                                    "Tambah, ubah harga, aktifkan atau nonaktifkan katalog",
                                    Icons.Default.Inventory2
                                ) { showServiceCatalog = true }
                                CompactAction(
                                    "Penitipan / Boarding",
                                    "Check-in, kelola stay aktif, checkout dan buat bill POS",
                                    Icons.Default.Settings
                                ) { showBoardingStays = true }
                                CompactAction(
                                    "Reservasi penitipan",
                                    "Buat reservasi tanggal mendatang dan cek kapasitas kamar",
                                    Icons.Default.EventAvailable
                                ) { showBoardingReservations = true }
                                CompactAction(
                                    "Kalender penitipan",
                                    "Jadwal stay dan okupansi kamar bulanan",
                                    Icons.Default.DateRange
                                ) { showBoardingCalendar = true }
                                CompactAction(
                                    "Tarif Penitipan VIP/Normal",
                                    "Atur tarif harian VIP/Normal lokal (Admin/Creator)",
                                    Icons.Default.Settings
                                ) { showBoardingRates = true }
                                CompactAction(
                                    "Pengaturan HPP Grooming",
                                    "Atur persentase HPP untuk transaksi baru; rate tersimpan lokal dan di-audit",
                                    Icons.Default.Settings
                                ) { showHppSettings = true }
                                CompactAction(
                                    "Pengelolaan staf & audit",
                                    "Akun Kasir/Karyawan dan riwayat aktivitas",
                                    Icons.Default.People
                                ) { showStaffManagement = true }
                                CompactAction(
                                    "Profil usaha & struk",
                                    "Nama, alamat, kontak, rekening dan catatan pada faktur",
                                    Icons.Default.Business
                                ) { showBusinessProfile = true }
                                CompactAction(
                                    "Stok & persediaan",
                                    "Product lot per harga modal, pembelian, sumber dana, stok dan mutasi",
                                    Icons.Default.Inventory
                                ) { showInventoryManagement = true }
                                CompactAction(
                                    "Pengupahan & kasbon karyawan",
                                    "Upah harian, komponen upah, pembayaran, kasbon dan cicilan",
                                    Icons.Default.Payments
                                ) { showPayroll = true }
                                CompactAction(
                                    "Keuangan & pengeluaran",
                                    "Catat biaya, modal, lihat buku kas dan setujui pengajuan Kasir",
                                    Icons.Default.ReceiptLong
                                ) { showFinanceManagement = true }
                                CompactAction(
                                    "Laporan kas & penerimaan",
                                    "Ringkasan harian, bulanan, tahunan; akses Admin/Creator",
                                    Icons.Default.Assessment
                                ) { showFinanceReport = true }
                                CompactAction(
                                    "Backup Excel workbook",
                                    "Ekspor otomatis Excel, retry, serta restore dengan backup-before-restore",
                                    Icons.Default.Backup
                                ) { showBackupManagement = true }
                                PendingStagesScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    modifier: Modifier = Modifier,
    transactionDao: TransactionDao,
    showFinancials: Boolean,
    onModuleClick: (String) -> Unit = {}
) {
    val dayRange = remember {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = start.timeInMillis
        start.add(Calendar.DAY_OF_YEAR, 1)
        startMillis to start.timeInMillis
    }
    val summaryFlow = remember(showFinancials, transactionDao, dayRange) {
        if (showFinancials) {
            transactionDao.observeDashboardDailySummary(dayRange.first, dayRange.second)
        } else {
            flowOf(DashboardDailySummary(0L, 0, 0L, 0L))
        }
    }
    val summary by summaryFlow.collectAsState(initial = DashboardDailySummary(0L, 0, 0L, 0L))

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Dashboard", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("Point of Sale • Pet Care Management", color = Muted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactMetric("Omzet bersih hari ini", if (showFinancials) Rupiah.format(summary.netOmzetRupiah) else "Terbatas", Modifier.weight(1f))
            CompactMetric("Transaksi", if (showFinancials) summary.transactionCount.toString() else "Terbatas", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactMetric("Grooming", if (showFinancials) Rupiah.format(summary.groomingRupiah) else "Terbatas", Modifier.weight(1f))
            CompactMetric("Penitipan", if (showFinancials) Rupiah.format(summary.boardingRupiah) else "Terbatas", Modifier.weight(1f))
            CompactMetric("Refund hari ini", if (showFinancials) Rupiah.format(summary.refundRupiah) else "Terbatas", Modifier.weight(1f))
        }
        CompactAction("Transaksi Baru", "Buat bill gabungan", Icons.Default.PointOfSale) { onModuleClick("Transaksi baru") }
        CompactAction("Customer & Kucing", "Cari atau daftarkan customer", Icons.Default.Pets) { onModuleClick("Customer & kucing") }
        CompactAction("Kalender Penitipan", "Check-in, check-out, kamar", Icons.Default.CalendarMonth) { onModuleClick("Kalender penitipan") }
        CompactAction("Lainnya", "Stok, upah, laporan, pengaturan", Icons.Default.MoreHoriz) { onModuleClick("Menu lainnya") }
        Text("Mode offline • Data disimpan di perangkat", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun CompactMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Color.White, shape = RoundedCornerShape(12.dp), tonalElevation = 1.dp) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = Muted, fontSize = 12.sp)
            Text(value, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CompactAction(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), color = Color.White, shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Green, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Buka", tint = Muted)
        }
    }
}

@Composable
private fun ModuleCard(module: Module, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), modifier = modifier.clickable(onClick = onClick)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(38.dp).background(Color(0xFFE7F1FF), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(module.icon, contentDescription = null, tint = Green)
            }
            Text(module.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(module.subtitle, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionScreen(
    modifier: Modifier = Modifier,
    repository: CustomerCatRepository,
    transactionRepository: TransactionRepository,
    inventoryRepository: InventoryRepository,
    businessProfileRepository: BusinessProfileRepository,
    selectedCustomerId: Long,
    onCustomerSelected: (Long) -> Unit,
    selectedCatId: Long,
    onCatSelected: (Long) -> Unit,
    actor: com.luckybathgrooming.pos.security.AuthenticatedUser
) {
    val customers by repository.observeCustomers().collectAsState(initial = emptyList())
    val savedTransactions by transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val catalogItems by transactionRepository.observeCatalogActive().collectAsState(initial = emptyList())
    val inventoryProducts by inventoryRepository.observeAvailableProducts(actor).collectAsState(initial = emptyList())
    val businessProfile by businessProfileRepository.observeProfile(actor).collectAsState(initial = null)
    val catsFlow = remember(selectedCustomerId) {
        if (selectedCustomerId > 0L) repository.observeCatsForCustomer(selectedCustomerId)
        else flowOf(emptyList<CatEntity>())
    }
    val cats by catsFlow.collectAsState(initial = emptyList())
    val lines = remember { mutableStateListOf<DraftLine>() }
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var selectedTransactionId by remember { mutableStateOf<Long?>(null) }
    var detailLines by remember { mutableStateOf<List<TransactionLineEntity>>(emptyList()) }
    var detailPayments by remember { mutableStateOf<List<TransactionPaymentEntity>>(emptyList()) }
    var detailRefunds by remember { mutableStateOf<List<TransactionRefundEntity>>(emptyList()) }
    var detailRefundRequests by remember { mutableStateOf<List<TransactionRefundRequestEntity>>(emptyList()) }
    var detailPaymentAmount by remember { mutableStateOf("") }
    var detailPaymentReference by remember { mutableStateOf("") }
    var detailPaymentMethod by remember { mutableStateOf("Tunai") }
    var detailMessage by remember { mutableStateOf("") }
    var detailLoading by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showRefundRequestDialog by remember { mutableStateOf(false) }
    var refundRequestAmount by remember { mutableStateOf("") }
    var refundRequestMethod by remember { mutableStateOf("Tunai") }
    var refundRequestReference by remember { mutableStateOf("") }
    var refundRequestReason by remember { mutableStateOf("") }
    var refundRequestCancelBill by remember { mutableStateOf(false) }
    var showRefundDecisionDialog by remember { mutableStateOf(false) }
    var selectedRefundRequestId by remember { mutableStateOf<Long?>(null) }
    var refundDecisionAction by remember { mutableStateOf("APPROVED") }
    var refundDecisionReason by remember { mutableStateOf("") }
    var refundAmount by remember { mutableStateOf("") }
    var refundMethod by remember { mutableStateOf("Tunai") }
    var refundReference by remember { mutableStateOf("") }
    var refundReason by remember { mutableStateOf("") }
    var showPaidCancelDialog by remember { mutableStateOf(false) }
    var paidCancelMethod by remember { mutableStateOf("Tunai") }
    var paidCancelReference by remember { mutableStateOf("") }
    var paidCancelReason by remember { mutableStateOf("") }
    var customerExpanded by remember { mutableStateOf(false) }
    var customerQuery by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf("") }
    var selectedCatalogItemId by remember { mutableLongStateOf(0L) }
    var catalogExpanded by remember { mutableStateOf(false) }
    var selectedInventoryProductId by remember { mutableLongStateOf(0L) }
    var inventoryExpanded by remember { mutableStateOf(false) }
    var quantity by remember { mutableStateOf("1") }
    var unitPrice by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Tunai") }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentReference by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf("") }
    val subtotalCalculation = runCatching {
        lines.fold(0L) { total, line -> Math.addExact(total, line.total) }
    }
    val subtotal = subtotalCalculation.getOrNull() ?: 0L
    val parsedPaymentAmount = paymentAmount.toLongOrNull()
    val paid = parsedPaymentAmount?.coerceAtLeast(0L) ?: 0L
    val remaining = (subtotal - paid).coerceAtLeast(0L)
    val excess = (paid - subtotal).coerceAtLeast(0L)
    val selectedInventoryProduct = inventoryProducts.firstOrNull { it.productId == selectedInventoryProductId }
    val selectedCustomer = customers.firstOrNull { it.customerId == selectedCustomerId }
    val selectedCat = cats.firstOrNull { it.catId == selectedCatId }
    LaunchedEffect(selectedCustomerId, customers) {
        if (selectedCustomerId > 0L) {
            customerQuery = customers.firstOrNull { it.customerId == selectedCustomerId }?.name.orEmpty()
        }
    }
    var previousCustomerId by remember { mutableLongStateOf(selectedCustomerId) }
    LaunchedEffect(selectedCustomerId) {
        if (previousCustomerId != selectedCustomerId) {
            lines.clear()
            paymentAmount = ""
            paymentReference = ""
            itemName = ""
            quantity = "1"
            unitPrice = ""
            selectedCatalogItemId = 0L
            selectedInventoryProductId = 0L
            previousCustomerId = selectedCustomerId
            validationMessage = "Customer berubah; draft item dan pembayaran direset agar tidak tertaut ke customer yang salah."
        }
    }

    LaunchedEffect(selectedTransactionId) {
        val id = selectedTransactionId
        if (id != null) {
            detailLoading = true
            try {
                detailLines = transactionRepository.getLines(id)
                detailPayments = transactionRepository.getPayments(id)
                detailRefunds = transactionRepository.getRefunds(id)
                detailRefundRequests = transactionRepository.getRefundRequests(id)
                detailMessage = ""
            } catch (error: Exception) {
                detailMessage = error.message ?: "Detail transaksi gagal dimuat."
            } finally {
                detailLoading = false
            }
        } else {
            detailLines = emptyList()
            detailPayments = emptyList()
            detailRefunds = emptyList()
            detailRefundRequests = emptyList()
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Transaksi baru", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Satu bill dapat berisi beberapa jenis layanan dan barang.", color = Muted, fontSize = 13.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FF)), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Green)
                Spacer(Modifier.width(8.dp))
                Text("Customer, kucing, transaksi, detail item, dan pembayaran disimpan lokal. Simpan transaksi tidak memerlukan internet.", color = Ink, fontSize = 12.sp)
            }
        }
        FormSection("1. Customer dan kucing") {
            if (customers.isEmpty()) {
                Text("Belum ada customer. Tambahkan melalui menu Customer terlebih dahulu.", color = Muted, fontSize = 13.sp)
            } else {
                Text("Pilih customer *", color = Muted, fontSize = 12.sp)
                val matchingCustomers = customers.filter {
                    customerQuery.isBlank() ||
                        it.name.contains(customerQuery, ignoreCase = true) ||
                        it.phone.contains(customerQuery, ignoreCase = true)
                }
                ExposedDropdownMenuBox(
                    expanded = customerExpanded,
                    onExpandedChange = { customerExpanded = it }
                ) {
                    OutlinedTextField(
                        value = customerQuery.ifBlank { selectedCustomer?.name.orEmpty() },
                        onValueChange = { query ->
                            customerQuery = query
                            if (query != selectedCustomer?.name) onCustomerSelected(0L)
                            customerExpanded = true
                        },
                        label = { Text("Cari nama / nomor telepon") },
                        singleLine = true,
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded) }
                    )
                    ExposedDropdownMenu(
                        expanded = customerExpanded,
                        onDismissRequest = { customerExpanded = false }
                    ) {
                        matchingCustomers.take(30).forEach { record ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(record.name)
                                        if (record.phone.isNotBlank()) {
                                            Text(record.phone, color = Muted, fontSize = 11.sp)
                                        }
                                    }
                                },
                                onClick = {
                                    customerQuery = record.name
                                    onCustomerSelected(record.customerId)
                                    customerExpanded = false
                                    validationMessage = ""
                                }
                            )
                        }
                        if (matchingCustomers.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Customer tidak ditemukan", color = Muted) },
                                onClick = { customerExpanded = false },
                                enabled = false
                            )
                        }
                    }
                }
                if (selectedCustomer != null) {
                    Text("Kucing default untuk item Grooming/Penitipan baru", color = Muted, fontSize = 12.sp)
                    if (cats.isEmpty()) {
                        Text("Customer ini belum memiliki data kucing.", color = Muted, fontSize = 12.sp)
                    } else {
                        cats.forEach { record ->
                            FilterChip(
                                selected = selectedCatId == record.catId,
                                onClick = { onCatSelected(record.catId) },
                                label = { Text(record.name) }
                            )
                        }
                    }
                    Text("Terpilih: ${selectedCustomer.name}" + (selectedCat?.let { " • ${it.name}" } ?: ""), color = Green, fontSize = 12.sp)
                }
            }
        }
        FormSection("2. Tambahkan item ke bill") {
            Text("Pilih layanan / barang dari master katalog", color = Muted, fontSize = 12.sp)
            val selectedCatalogItem = catalogItems.firstOrNull { it.itemId == selectedCatalogItemId }
            Box {
                OutlinedButton(onClick = { catalogExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedCatalogItem?.let { "${it.itemCode} • ${it.name}" } ?: "Pilih item katalog", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Pilih item katalog")
                }
                DropdownMenu(expanded = catalogExpanded, onDismissRequest = { catalogExpanded = false }) {
                    catalogItems.forEach { item ->
                        DropdownMenuItem(
                            text = { Text("${item.itemCode} • ${item.name} • ${Rupiah.format(item.priceRupiah)}") },
                            onClick = {
                                selectedCatalogItemId = item.itemId
                                selectedInventoryProductId = 0L
                                itemName = item.name
                                unitPrice = item.priceRupiah.toString()
                                catalogExpanded = false
                            }
                        )
                    }
                }
            }
            if (catalogItems.isEmpty()) {
                Text("Katalog aktif masih kosong. Admin perlu menambahkan layanan/barang dahulu.", color = Color(0xFFB34F48), fontSize = 12.sp)
            } else if (selectedCatalogItem != null) {
                Text("Harga master: ${Rupiah.format(selectedCatalogItem.priceRupiah)} • kategori: ${selectedCatalogItem.category}", color = Green, fontSize = 12.sp)
            }
            Text("Atau pilih barang dari stok berdasarkan product ID", color = Muted, fontSize = 12.sp)
            Box {
                OutlinedButton(onClick = { inventoryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedInventoryProduct?.let {
                        "#${it.productId} • ${it.displayName}"
                    } ?: "Pilih barang stok", modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Pilih barang stok")
                }
                DropdownMenu(expanded = inventoryExpanded, onDismissRequest = { inventoryExpanded = false }) {
                    inventoryProducts.forEach { product ->
                        DropdownMenuItem(
                            text = { Text("#${product.productId} • ${product.displayName} • stok ${product.stockQuantity} • jual ${Rupiah.format(product.salePriceRupiah)}") },
                            onClick = {
                                selectedInventoryProductId = product.productId
                                selectedCatalogItemId = 0L
                                itemName = product.displayName
                                unitPrice = product.salePriceRupiah.toString()
                                inventoryExpanded = false
                            }
                        )
                    }
                }
            }
            if (selectedInventoryProduct != null) {
                Text("Barang stok terpilih • ID #${selectedInventoryProduct.productId} • sisa ${selectedInventoryProduct.stockQuantity} ${selectedInventoryProduct.unit}", color = Green, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = quantity, onValueChange = { quantity = it.filter(Char::isDigit) }, label = { Text("Qty") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = unitPrice, onValueChange = {}, readOnly = true, label = { Text("Harga master (Rp)") }, modifier = Modifier.weight(2f), singleLine = true)
            }
            Button(
                onClick = {
                    val qty = quantity.toIntOrNull() ?: 0
                    val price = unitPrice.toLongOrNull() ?: -1L
                    val lineTotal = if (qty > 0 && price >= 0L) {
                        runCatching { Math.multiplyExact(qty.toLong(), price) }.getOrNull()
                    } else null
                    if ((selectedCatalogItem == null && selectedInventoryProduct == null) || itemName.isBlank() || qty < 1 || price < 0L) {
                        validationMessage = "Pilih layanan/barang, qty minimal 1, dan harga yang valid."
                    } else if (lineTotal == null) {
                        validationMessage = "Total item terlalu besar untuk diproses. Periksa qty dan harga."
                    } else if (selectedInventoryProduct != null && qty.toLong() > selectedInventoryProduct.stockQuantity) {
                        validationMessage = "Jumlah melebihi stok product ID #${selectedInventoryProduct.productId}."
                    } else if (selectedInventoryProduct == null && selectedCatalogItem != null && requiresCat(selectedCatalogItem.category) && selectedCat == null) {
                        validationMessage = "Pilih kucing terlebih dahulu untuk item Grooming atau Penitipan."
                    } else {
                        if (selectedInventoryProduct != null) {
                            lines.add(DraftLine("Lainnya", selectedInventoryProduct.displayName, qty, selectedInventoryProduct.salePriceRupiah, inventoryProductId = selectedInventoryProduct.productId))
                        } else {
                            lines.add(
                                DraftLine(
                                    selectedCatalogItem!!.category,
                                    selectedCatalogItem.name,
                                    qty,
                                    selectedCatalogItem.priceRupiah,
                                    selectedCatId.takeIf { requiresCat(selectedCatalogItem.category) },
                                    selectedCatalogItem.itemId
                                )
                            )
                        }
                        itemName = ""
                        quantity = "1"
                        unitPrice = ""
                        selectedCatalogItemId = 0L
                        selectedInventoryProductId = 0L
                        validationMessage = "Item ditambahkan ke draft bill."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Tambah item")
            }
        }
        FormSection("3. Rincian bill") {
            if (lines.isEmpty()) {
                Text("Belum ada item. Tambahkan layanan atau barang di atas.", color = Muted, fontSize = 13.sp)
            } else {
                lines.forEachIndexed { index, line ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text("${line.category} • ${line.qty} × ${Rupiah.format(line.unitPrice)}", color = Muted, fontSize = 11.sp)
                            line.inventoryProductId?.let { Text("Stok product ID #$it", color = Green, fontSize = 10.sp) }
                            if (requiresCat(line.category)) {
                                Text("Kucing untuk item ini:", color = Muted, fontSize = 10.sp)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    cats.forEach { cat ->
                                        FilterChip(
                                            selected = line.catId == cat.catId,
                                            onClick = { lines[index] = line.copy(catId = cat.catId) },
                                            label = { Text(cat.name, fontSize = 10.sp) }
                                        )
                                    }
                                }
                            }
                        }
                        Text(Rupiah.format(line.total), color = Ink, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { lines.removeAt(index) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus item", tint = Color(0xFFB34F48))
                        }
                    }
                    if (index != lines.lastIndex) HorizontalDivider(color = Color(0xFFE9EDEA))
                }
            }
            HorizontalDivider(color = Color(0xFFE0E6E1))
            SummaryRow("Subtotal", if (subtotalCalculation.isSuccess) Rupiah.format(subtotal) else "Nominal terlalu besar", true)
        }
        FormSection("4. Pembayaran") {
            Text("Metode pembayaran", color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                    FilterChip(selected = paymentMethod == method, onClick = { paymentMethod = method }, label = { Text(method) })
                }
            }
            OutlinedTextField(
                value = paymentAmount,
                onValueChange = { paymentAmount = it.filter(Char::isDigit) },
                label = { Text("Nominal dibayar / DP (Rp)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (paid > 0L) OutlinedTextField(value = paymentReference, onValueChange = { paymentReference = it }, label = { Text("Referensi pembayaran (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SummaryRow("Sudah dibayar", Rupiah.format(paid), false)
            if (paymentAmount.isNotBlank() && parsedPaymentAmount == null) {
                Text("Nominal pembayaran terlalu besar atau tidak valid.", color = Color(0xFFB34F48), fontSize = 12.sp)
            }
            if (subtotalCalculation.isFailure) {
                Text("Total bill melebihi batas nominal yang didukung.", color = Color(0xFFB34F48), fontSize = 12.sp)
            }
            SummaryRow("Sisa tagihan", Rupiah.format(remaining), true)
            if (excess > 0L) Text("Kelebihan pembayaran: ${Rupiah.format(excess)} — perlu keputusan Admin, tidak otomatis menjadi saldo customer.", color = Color(0xFF9A6426), fontSize = 12.sp)
            if (paid > 0L) Text("Metode pembayaran awal: $paymentMethod.", color = Muted, fontSize = 11.sp)
        }
        if (validationMessage.isNotBlank()) {
            Text(validationMessage, color = if (validationMessage.startsWith("Item")) Green else Color(0xFFB34F48), fontSize = 12.sp)
        }
        Button(
            onClick = {
                val problem = when {
                    selectedCustomer == null -> "Pilih customer terdaftar terlebih dahulu."
                    lines.isEmpty() -> "Bill minimal harus memiliki satu item."
                    subtotalCalculation.isFailure -> "Total bill melebihi batas nominal yang didukung."
                    paymentAmount.isNotBlank() && parsedPaymentAmount == null -> "Nominal pembayaran terlalu besar atau tidak valid."
                    lines.any { requiresCat(it.category) && it.catId == null } -> "Pilih kucing untuk setiap item Grooming atau Penitipan."
                    paid > subtotal -> "Pembayaran awal tidak boleh melebihi total bill. Kelebihan perlu keputusan Admin."
                    else -> ""
                }
                if (problem.isNotBlank()) {
                    validationMessage = problem
                } else {
                    saving = true
                    validationMessage = "Menyimpan transaksi lokal..."
                    scope.launch {
                        try {
                            transactionRepository.createBillFromCatalog(
                                customerId = selectedCustomerId,
                                catalogItems = lines.mapNotNull { line ->
                                    line.catalogItemId?.let { itemId ->
                                        CatalogTransactionLine(itemId = itemId, quantity = line.qty, catId = line.catId)
                                    }
                                },
                                inventoryItems = lines.mapNotNull { line ->
                                    line.inventoryProductId?.let { productId ->
                                        InventoryTransactionLine(productId = productId, quantity = line.qty)
                                    }
                                },
                                paymentAmount = paid,
                                paymentMethod = paymentMethod,
                                nowEpochMillis = System.currentTimeMillis(),
                                paymentReference = paymentReference,
                                actor = actor
                            )
                            lines.clear()
                            selectedCatalogItemId = 0L
                            selectedInventoryProductId = 0L
                            paymentAmount = ""
                            paymentReference = ""
                            itemName = ""
                            quantity = "1"
                            unitPrice = ""
                            validationMessage = "Transaksi berhasil disimpan. Pembayaran awal tercatat terpisah."
                        } catch (error: Exception) {
                            validationMessage = error.message ?: "Transaksi gagal disimpan."
                        } finally {
                            saving = false
                        }
                    }
                }
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Green)
        ) {
            if (saving) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Menyimpan...")
            } else {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Simpan transaksi")
            }
        }
        FormSection("Riwayat transaksi tersimpan") {
            if (savedTransactions.isEmpty()) {
                Text("Belum ada transaksi tersimpan.", color = Muted, fontSize = 13.sp)
            } else {
                savedTransactions.take(10).forEach { transaction ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(transaction.transactionCode, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(
                                when (transaction.status) {
                                    "PAID" -> "LUNAS"
                                    "PARTIAL" -> "DP / SEBAGIAN"
                                    "CANCELLED" -> "DIBATALKAN"
                                    else -> "BELUM BAYAR"
                                },
                                color = if (transaction.status == "CANCELLED") Color(0xFFB34F48) else Green,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        Text(transaction.customerNameSnapshot, color = Muted, fontSize = 12.sp)
                        Text(
                            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(transaction.createdAtEpochMillis)),
                            color = Muted,
                            fontSize = 11.sp
                        )
                        SummaryRow("Total", Rupiah.format(transaction.totalAmount), true)
                        OutlinedButton(
                            onClick = {
                                selectedTransactionId = if (selectedTransactionId == transaction.transactionId) null else transaction.transactionId
                                detailPaymentAmount = ""
                                detailPaymentReference = ""
                                detailMessage = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedTransactionId == transaction.transactionId) "Tutup detail" else "Detail & pembayaran")
                        }
                    }
                    if (transaction != savedTransactions.take(10).last()) HorizontalDivider(color = Color(0xFFE9EDEA))
                }
            }
        }
        val selectedTransaction = savedTransactions.firstOrNull { it.transactionId == selectedTransactionId }
        if (selectedTransaction != null) {
            FormSection("Detail transaksi ${selectedTransaction.transactionCode}") {
                if (detailLoading) {
                    CircularProgressIndicator(color = Green)
                } else {
                    Text("Customer: ${selectedTransaction.customerNameSnapshot}", color = Ink, fontWeight = FontWeight.SemiBold)
                    InvoicePdfExportButton(transaction = selectedTransaction, lines = detailLines, payments = detailPayments, refunds = detailRefunds, profile = businessProfile)
                    Text("Rincian item", color = Muted, fontSize = 12.sp)
                    detailLines.forEach { line ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(line.itemNameSnapshot, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${line.category} • ${line.quantity} × ${Rupiah.format(line.unitPriceSnapshot)}" +
                                    (line.catNameSnapshot?.let { " • Kucing: $it" } ?: ""),
                                color = Muted,
                                fontSize = 11.sp
                            )
                            SummaryRow("Jumlah", Rupiah.format(line.lineTotalSnapshot), false)
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE9EDEA))
                    SummaryRow("Total bill", Rupiah.format(selectedTransaction.totalAmount), true)
                    Text("Riwayat pembayaran", color = Muted, fontSize = 12.sp)
                    if (detailPayments.isEmpty()) {
                        Text("Belum ada pembayaran.", color = Muted, fontSize = 12.sp)
                    } else {
                        detailPayments.forEach { payment ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(payment.method, color = Ink, fontSize = 12.sp)
                                    if (payment.reference.isNotBlank()) Text("Ref: ${payment.reference}", color = Muted, fontSize = 10.sp)
                                    Text(SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(payment.receivedAtEpochMillis)), color = Muted, fontSize = 10.sp)
                                }
                                Text(Rupiah.format(payment.amount), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                    if (detailRefunds.isNotEmpty()) {
                        Text("Riwayat refund disetujui", color = Muted, fontSize = 12.sp)
                        detailRefunds.forEach { refund ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(refund.method, color = Ink, fontSize = 12.sp)
                                    Text("-${Rupiah.format(refund.amountRupiah)}", color = Color(0xFFB34F48), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                                Text(refund.reason, color = Muted, fontSize = 10.sp)
                                Text(SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(refund.occurredAtEpochMillis)), color = Muted, fontSize = 10.sp)
                            }
                        }
                    }

                    val canApproveRefund = actor.role in setOf(
                        com.luckybathgrooming.pos.security.StaffRole.ADMIN,
                        com.luckybathgrooming.pos.security.StaffRole.CREATOR
                    )
                    val hasPendingRefundRequest = detailRefundRequests.any { it.status == "PENDING" }
                    if (detailRefundRequests.isNotEmpty()) {
                        Text("Riwayat permintaan refund", color = Muted, fontSize = 12.sp)
                        detailRefundRequests.forEach { request ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Permintaan #${request.requestId} • ${request.status}", color = Ink, fontWeight = FontWeight.SemiBold)
                                    Text("Nominal: ${Rupiah.format(request.requestedAmountRupiah)} • ${request.method}", color = Muted, fontSize = 11.sp)
                                    Text(if (request.cancelBillAfterApproval) "Permintaan pembatalan bill + refund penuh" else "Permintaan refund sebagian/penuh", color = Muted, fontSize = 11.sp)
                                    Text("Alasan: ${request.reason}", color = Muted, fontSize = 11.sp)
                                    if (request.status == "PENDING" && canApproveRefund && request.requestedByUserId != actor.userId) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    selectedRefundRequestId = request.requestId
                                                    refundDecisionAction = "APPROVED"
                                                    refundDecisionReason = ""
                                                    showRefundDecisionDialog = true
                                                },
                                                enabled = !detailLoading,
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Setujui") }
                                            OutlinedButton(
                                                onClick = {
                                                    selectedRefundRequestId = request.requestId
                                                    refundDecisionAction = "REJECTED"
                                                    refundDecisionReason = ""
                                                    showRefundDecisionDialog = true
                                                },
                                                enabled = !detailLoading,
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Tolak") }
                                        }
                                    }
                                    if (request.status != "PENDING") {
                                        Text("Catatan keputusan: ${request.decisionReason}", color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                    val grossPaidForDetail = detailPayments.fold(0L) { total, payment -> Math.addExact(total, payment.amount) }
                    val totalRefundForDetail = detailRefunds.fold(0L) { total, refund -> Math.addExact(total, refund.amountRupiah) }
                    val paidForDetail = Math.subtractExact(grossPaidForDetail, totalRefundForDetail)
                    val outstanding = (selectedTransaction.totalAmount - paidForDetail).coerceAtLeast(0L)
                    SummaryRow("Total pembayaran masuk", Rupiah.format(grossPaidForDetail), false)
                    SummaryRow("Total refund", Rupiah.format(totalRefundForDetail), false)
                    SummaryRow("Pembayaran bersih diterima", Rupiah.format(paidForDetail), false)
                    SummaryRow("Sisa tagihan", Rupiah.format(outstanding), true)
                    if (outstanding > 0L && selectedTransaction.status != "CANCELLED") {
                        Text("Catat pembayaran lanjutan", color = Ink, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                                FilterChip(
                                    selected = detailPaymentMethod == method,
                                    onClick = { detailPaymentMethod = method },
                                    label = { Text(method, fontSize = 11.sp) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = detailPaymentAmount,
                            onValueChange = { detailPaymentAmount = it.filter(Char::isDigit) },
                            label = { Text("Nominal pembayaran (Rp)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = detailPaymentReference,
                            onValueChange = { detailPaymentReference = it },
                            label = { Text("Referensi pembayaran (opsional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                val amount = detailPaymentAmount.toLongOrNull()
                                if (amount == null || amount <= 0L) {
                                    detailMessage = "Masukkan nominal pembayaran lebih dari nol."
                                } else if (amount > outstanding) {
                                    detailMessage = "Nominal melebihi sisa tagihan."
                                } else {
                                    scope.launch {
                                        detailLoading = true
                                        try {
                                            transactionRepository.addPayment(
                                                transactionId = selectedTransaction.transactionId,
                                                amount = amount,
                                                method = detailPaymentMethod,
                                                receivedAtEpochMillis = System.currentTimeMillis(),
                                                reference = detailPaymentReference,
                                                actor = actor
                                            )
                                            detailPaymentAmount = ""
                                            detailPaymentReference = ""
                                            detailPayments = transactionRepository.getPayments(selectedTransaction.transactionId)
                                            detailRefunds = transactionRepository.getRefunds(selectedTransaction.transactionId)
                                            detailMessage = "Pembayaran berhasil dicatat."
                                        } catch (error: Exception) {
                                            detailMessage = error.message ?: "Pembayaran gagal dicatat."
                                        } finally {
                                            detailLoading = false
                                        }
                                    }
                                }
                            },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Green)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan pembayaran")
                        }
                    }
                    if (detailMessage.isNotBlank()) {
                        Text(detailMessage, color = if (detailMessage.contains("berhasil")) Green else Color(0xFFB34F48), fontSize = 12.sp)
                    }

                    if (actor.role == com.luckybathgrooming.pos.security.StaffRole.KASIR &&
                        selectedTransaction.status != "CANCELLED" && paidForDetail > 0L && !hasPendingRefundRequest
                    ) {
                        OutlinedButton(
                            onClick = {
                                refundRequestCancelBill = false
                                refundRequestAmount = ""
                                refundRequestReference = ""
                                refundRequestReason = ""
                                showRefundRequestDialog = true
                            },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ajukan refund ke Admin") }
                        OutlinedButton(
                            onClick = {
                                refundRequestCancelBill = true
                                refundRequestAmount = paidForDetail.toString()
                                refundRequestReference = ""
                                refundRequestReason = ""
                                showRefundRequestDialog = true
                            },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ajukan pembatalan bill + refund penuh") }
                    }
                    if (canApproveRefund && !hasPendingRefundRequest && selectedTransaction.status != "CANCELLED" && paidForDetail > 0L) {
                        OutlinedButton(
                            onClick = { showRefundDialog = true },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Setujui refund sebagian / penuh")
                        }
                    }
                    if (canApproveRefund && !hasPendingRefundRequest && selectedTransaction.status != "CANCELLED" &&
                        (grossPaidForDetail > 0L || detailRefunds.isNotEmpty())
                    ) {
                        OutlinedButton(
                            onClick = { showPaidCancelDialog = true },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Batalkan bill + refund seluruh pembayaran bersih")
                        }
                    }
                    if (canApproveRefund && selectedTransaction.status == "UNPAID" &&
                        detailPayments.isEmpty() && detailRefunds.isEmpty()
                    ) {
                        OutlinedButton(onClick = { showCancelDialog = true }, enabled = !detailLoading, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Cancel, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Batalkan bill tanpa pembayaran")
                        }
                    }
                }
            }
        }

        if (showRefundRequestDialog && selectedTransaction != null) {
            val netPaidForRequest = (detailPayments.sumOf { it.amount } - detailRefunds.sumOf { it.amountRupiah }).coerceAtLeast(0L)
            AlertDialog(
                onDismissRequest = { if (!detailLoading) showRefundRequestDialog = false },
                title = { Text(if (refundRequestCancelBill) "Ajukan pembatalan bill" else "Ajukan refund") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Permintaan akan masuk ke antrean Admin/Creator. Kasir tidak dapat menyetujui permintaannya sendiri.")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                                FilterChip(selected = refundRequestMethod == method, onClick = { refundRequestMethod = method }, label = { Text(method, fontSize = 11.sp) })
                            }
                        }
                        OutlinedTextField(
                            value = refundRequestAmount,
                            onValueChange = { refundRequestAmount = it.filter(Char::isDigit) },
                            label = { Text("Nominal refund (Rp)") },
                            enabled = !detailLoading && !refundRequestCancelBill,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (refundRequestCancelBill) Text("Nominal otomatis mengikuti seluruh pembayaran bersih: ${Rupiah.format(netPaidForRequest)}.")
                        OutlinedTextField(
                            value = refundRequestReference,
                            onValueChange = { refundRequestReference = it },
                            label = { Text("Referensi (opsional)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = refundRequestReason,
                            onValueChange = { refundRequestReason = it },
                            label = { Text("Alasan permintaan (wajib)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !detailLoading &&
                            refundRequestAmount.toLongOrNull()?.let {
                                it > 0L && it <= netPaidForRequest &&
                                    (!refundRequestCancelBill || it == netPaidForRequest)
                            } == true && refundRequestReason.isNotBlank(),
                        onClick = {
                            scope.launch {
                                detailLoading = true
                                try {
                                    val requestId = transactionRepository.requestRefund(
                                        transactionId = selectedTransaction.transactionId,
                                        actor = actor,
                                        amountRupiah = refundRequestAmount.toLong(),
                                        method = refundRequestMethod,
                                        reference = refundRequestReference,
                                        reason = refundRequestReason,
                                        cancelBillAfterApproval = refundRequestCancelBill,
                                        nowEpochMillis = System.currentTimeMillis()
                                    )
                                    detailRefundRequests = transactionRepository.getRefundRequests(selectedTransaction.transactionId)
                                    detailMessage = "Permintaan refund #$requestId menunggu persetujuan Admin/Creator."
                                    showRefundRequestDialog = false
                                    refundRequestAmount = ""
                                    refundRequestReference = ""
                                    refundRequestReason = ""
                                } catch (error: Exception) {
                                    detailMessage = error.message ?: "Permintaan refund gagal diajukan."
                                } finally { detailLoading = false }
                            }
                        }
                    ) { Text("Kirim permintaan") }
                },
                dismissButton = { TextButton(onClick = { if (!detailLoading) showRefundRequestDialog = false }) { Text("Tutup") } }
            )
        }
        val selectedRefundRequest = detailRefundRequests.firstOrNull { it.requestId == selectedRefundRequestId }
        if (showRefundDecisionDialog && selectedTransaction != null && selectedRefundRequest != null) {
            AlertDialog(
                onDismissRequest = { if (!detailLoading) showRefundDecisionDialog = false },
                title = { Text(if (refundDecisionAction == "APPROVED") "Setujui permintaan refund?" else "Tolak permintaan refund?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pemohon: Kasir #${selectedRefundRequest.requestedByUserId}")
                        Text("Nominal: ${Rupiah.format(selectedRefundRequest.requestedAmountRupiah)} • ${selectedRefundRequest.method}")
                        Text(selectedRefundRequest.reason)
                        OutlinedTextField(
                            value = refundDecisionReason,
                            onValueChange = { refundDecisionReason = it },
                            label = { Text(if (refundDecisionAction == "APPROVED") "Catatan persetujuan (wajib)" else "Alasan penolakan (wajib)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !detailLoading && refundDecisionReason.isNotBlank(),
                        onClick = {
                            scope.launch {
                                detailLoading = true
                                try {
                                    if (refundDecisionAction == "APPROVED") {
                                        transactionRepository.approveRefundRequest(
                                            requestId = selectedRefundRequest.requestId,
                                            actor = actor,
                                            decisionReason = refundDecisionReason,
                                            nowEpochMillis = System.currentTimeMillis()
                                        )
                                        detailMessage = "Permintaan refund #${selectedRefundRequest.requestId} disetujui."
                                    } else {
                                        transactionRepository.rejectRefundRequest(
                                            requestId = selectedRefundRequest.requestId,
                                            actor = actor,
                                            decisionReason = refundDecisionReason,
                                            nowEpochMillis = System.currentTimeMillis()
                                        )
                                        detailMessage = "Permintaan refund #${selectedRefundRequest.requestId} ditolak."
                                    }
                                    detailPayments = transactionRepository.getPayments(selectedTransaction.transactionId)
                                    detailRefunds = transactionRepository.getRefunds(selectedTransaction.transactionId)
                                    detailRefundRequests = transactionRepository.getRefundRequests(selectedTransaction.transactionId)
                                    showRefundDecisionDialog = false
                                    selectedRefundRequestId = null
                                    refundDecisionReason = ""
                                } catch (error: Exception) {
                                    detailMessage = error.message ?: "Keputusan permintaan refund gagal."
                                } finally { detailLoading = false }
                            }
                        }
                    ) { Text(if (refundDecisionAction == "APPROVED") "Setujui" else "Tolak") }
                },
                dismissButton = { TextButton(onClick = { if (!detailLoading) showRefundDecisionDialog = false }) { Text("Tutup") } }
            )
        }
        if (showRefundDialog && selectedTransaction != null) {
            AlertDialog(
                onDismissRequest = { if (!detailLoading) { showRefundDialog = false; refundAmount = ""; refundReference = ""; refundReason = "" } },
                title = { Text("Persetujuan refund") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Refund hanya dapat disetujui Admin/Creator. Maksimum yang dapat dikembalikan: ${Rupiah.format((detailPayments.sumOf { it.amount } - detailRefunds.sumOf { it.amountRupiah }).coerceAtLeast(0L))}.")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                                FilterChip(selected = refundMethod == method, onClick = { refundMethod = method }, label = { Text(method, fontSize = 11.sp) })
                            }
                        }
                        OutlinedTextField(
                            value = refundAmount,
                            onValueChange = { refundAmount = it.filter(Char::isDigit) },
                            label = { Text("Nominal refund (Rp)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = refundReference,
                            onValueChange = { refundReference = it },
                            label = { Text("Referensi refund (opsional)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = refundReason,
                            onValueChange = { refundReason = it },
                            label = { Text("Alasan refund (wajib)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !detailLoading && refundAmount.toLongOrNull()?.let { it > 0L && it <= (detailPayments.sumOf { p -> p.amount } - detailRefunds.sumOf { r -> r.amountRupiah }) } == true && refundReason.isNotBlank(),
                        onClick = {
                            scope.launch {
                                detailLoading = true
                                try {
                                    val refundId = transactionRepository.refundPayment(
                                        transactionId = selectedTransaction.transactionId,
                                        actor = actor,
                                        amountRupiah = refundAmount.toLong(),
                                        method = refundMethod,
                                        reference = refundReference,
                                        reason = refundReason,
                                        nowEpochMillis = System.currentTimeMillis()
                                    )
                                    detailPayments = transactionRepository.getPayments(selectedTransaction.transactionId)
                                    detailRefunds = transactionRepository.getRefunds(selectedTransaction.transactionId)
                                    detailRefundRequests = transactionRepository.getRefundRequests(selectedTransaction.transactionId)
                                    detailMessage = "Refund #$refundId disetujui dan dicatat."
                                    showRefundDialog = false
                                    refundAmount = ""
                                    refundReference = ""
                                    refundReason = ""
                                } catch (error: Exception) {
                                    detailMessage = error.message ?: "Refund gagal diproses."
                                } finally { detailLoading = false }
                            }
                        }
                    ) { Text("Setujui refund") }
                },
                dismissButton = { TextButton(onClick = { if (!detailLoading) showRefundDialog = false }) { Text("Tutup") } }
            )
        }
        if (showPaidCancelDialog && selectedTransaction != null) {
            AlertDialog(
                onDismissRequest = { if (!detailLoading) showPaidCancelDialog = false },
                title = { Text("Batalkan bill dan refund penuh?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val netPaid = (detailPayments.sumOf { it.amount } - detailRefunds.sumOf { it.amountRupiah }).coerceAtLeast(0L)
                        Text("Bill akan dibatalkan. Semua pembayaran bersih yang masih diterima (${Rupiah.format(netPaid)}) dikembalikan dan stok barang dari bill dipulihkan ke product ID asal.")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                                FilterChip(selected = paidCancelMethod == method, onClick = { paidCancelMethod = method }, label = { Text(method, fontSize = 11.sp) })
                            }
                        }
                        OutlinedTextField(
                            value = paidCancelReference,
                            onValueChange = { paidCancelReference = it },
                            label = { Text("Referensi refund (opsional)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = paidCancelReason,
                            onValueChange = { paidCancelReason = it },
                            label = { Text("Alasan pembatalan (wajib)") },
                            enabled = !detailLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !detailLoading && paidCancelReason.isNotBlank(),
                        onClick = {
                            scope.launch {
                                detailLoading = true
                                try {
                                    val amount = transactionRepository.cancelBillWithFullRefund(
                                        transactionId = selectedTransaction.transactionId,
                                        actor = actor,
                                        refundMethod = paidCancelMethod,
                                        refundReference = paidCancelReference,
                                        reason = paidCancelReason,
                                        nowEpochMillis = System.currentTimeMillis()
                                    )
                                    detailMessage = "Bill dibatalkan. Refund yang dicatat: ${Rupiah.format(amount)}."
                                    showPaidCancelDialog = false
                                    selectedTransactionId = null
                                    paidCancelReference = ""
                                    paidCancelReason = ""
                                } catch (error: Exception) {
                                    detailMessage = error.message ?: "Pembatalan dan refund gagal."
                                } finally { detailLoading = false }
                            }
                        }
                    ) { Text("Batalkan dan refund") }
                },
                dismissButton = { TextButton(onClick = { if (!detailLoading) showPaidCancelDialog = false }) { Text("Tutup") } }
            )
        }
        if (showCancelDialog && selectedTransaction != null) {
            AlertDialog(
                onDismissRequest = { if (!detailLoading) { showCancelDialog = false; cancelReason = "" } },
                title = { Text("Batalkan bill tanpa pembayaran?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Stok barang dari bill ini akan dikembalikan ke product ID asal. Pembatalan dicatat dalam audit.")
                        OutlinedTextField(
                            value = cancelReason,
                            onValueChange = { cancelReason = it },
                            label = { Text("Alasan pembatalan (wajib)") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !detailLoading
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !detailLoading && cancelReason.isNotBlank(),
                        onClick = {
                            scope.launch {
                                detailLoading = true
                                try {
                                    transactionRepository.cancelUnpaidBill(
                                        transactionId = selectedTransaction.transactionId,
                                        actor = actor,
                                        reason = cancelReason,
                                        nowEpochMillis = System.currentTimeMillis()
                                    )
                                    showCancelDialog = false
                                    selectedTransactionId = null
                                    cancelReason = ""
                                    detailMessage = "Bill dibatalkan dan stok barang dipulihkan."
                                } catch (error: Exception) {
                                    detailMessage = error.message ?: "Pembatalan bill gagal."
                                } finally {
                                    detailLoading = false
                                }
                            }
                        }
                    ) { Text(if (detailLoading) "Memproses..." else "Konfirmasi pembatalan") }
                },
                dismissButton = {
                    TextButton(onClick = { showCancelDialog = false; cancelReason = "" }, enabled = !detailLoading) {
                        Text("Kembali")
                    }
                }
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            content()
        })
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasized: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (emphasized) Ink else Muted, fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = Ink, fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium)
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerScreen(
    modifier: Modifier = Modifier,
    repository: CustomerCatRepository,
    selectedCustomerId: Long,
    onCustomerSelected: (Long) -> Unit,
    actor: com.luckybathgrooming.pos.security.AuthenticatedUser
) {
    val customers by repository.observeCustomers().collectAsState(initial = emptyList())
    val catsFlow = remember(selectedCustomerId) {
        if (selectedCustomerId > 0L) repository.observeCatsForCustomer(selectedCustomerId)
        else flowOf(emptyList<CatEntity>())
    }
    val cats by catsFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var customerSearch by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerNotes by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }
    var catBreed by remember { mutableStateOf("") }
    var catSex by remember { mutableStateOf("Betina") }
    var catSexMenuExpanded by remember { mutableStateOf(false) }
    var catBirthDate by remember { mutableStateOf("") }
    var catNotes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Customer & kucing", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Data disimpan secara lokal pada database Room.", color = Muted, fontSize = 13.sp)
        }
        FormSection("Daftar customer") {
            OutlinedTextField(customerSearch, { customerSearch = it }, label = { Text("Cari nama / nomor telepon") }, modifier = Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) })
            val catCounts = remember(customers) { mutableStateMapOf<Long, Int>() }
            LaunchedEffect(customers) {
                customers.forEach { customer ->
                    catCounts[customer.customerId] = repository.countCatsForCustomer(customer.customerId)
                }
            }
            val filteredCustomers = customers.filter {
                it.name.contains(customerSearch, ignoreCase = true) ||
                    it.phone.contains(customerSearch, ignoreCase = true)
            }
            if (customers.isEmpty()) {
                Text("Belum ada customer. Tambahkan melalui formulir di bawah.", color = Muted, fontSize = 13.sp)
            } else if (filteredCustomers.isEmpty()) {
                Text("Customer tidak ditemukan.", color = Muted, fontSize = 13.sp)
            } else {
                filteredCustomers.forEachIndexed { index, customer ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(customer.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${customer.phone.ifBlank { "Nomor telepon belum diisi" }} • ${catCounts[customer.customerId] ?: 0} kucing",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                        FilterChip(
                            selected = selectedCustomerId == customer.customerId,
                            onClick = { onCustomerSelected(customer.customerId); message = "" },
                            label = { Text(if (selectedCustomerId == customer.customerId) "Dipilih" else "Pilih") }
                        )
                    }
                    if (index < filteredCustomers.lastIndex) HorizontalDivider(color = Color(0xFFE9EDEA))
                }
            }
        }
        FormSection("Tambah customer") {
            OutlinedTextField(customerName, { customerName = it; message = "" }, label = { Text("Nama customer *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(customerPhone, { customerPhone = it }, label = { Text("Nomor telepon (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(customerAddress, { customerAddress = it }, label = { Text("Alamat (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(customerNotes, { customerNotes = it }, label = { Text("Catatan customer (opsional)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val id = repository.addCustomer(customerName, customerPhone, System.currentTimeMillis(), customerAddress, customerNotes, actor = actor)
                            onCustomerSelected(id)
                            customerName = ""
                            customerPhone = ""
                            customerAddress = ""
                            customerNotes = ""
                            message = "Customer berhasil disimpan di database lokal."
                        } catch (error: Exception) {
                            message = error.message ?: "Customer gagal disimpan."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) { Icon(Icons.Default.PersonAdd, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Simpan customer") }
        }
        FormSection("Kucing milik customer") {
            val selectedCustomer = customers.firstOrNull { it.customerId == selectedCustomerId }
            if (selectedCustomer == null) {
                Text("Pilih atau tambahkan customer terlebih dahulu.", color = Muted, fontSize = 13.sp)
            } else {
                Text("Customer: ${selectedCustomer.name}", color = Green, fontWeight = FontWeight.SemiBold)
                if (cats.isEmpty()) {
                    Text("Belum ada kucing terdaftar untuk customer ini.", color = Muted, fontSize = 13.sp)
                } else {
                    cats.forEach { cat ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Pets, contentDescription = null, tint = Green)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(cat.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                if (cat.notes.isNotBlank()) Text(cat.notes, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(catName, { catName = it; message = "" }, label = { Text("Nama kucing *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(catBreed, { catBreed = it }, label = { Text("Ras (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                ExposedDropdownMenuBox(expanded = catSexMenuExpanded, onExpandedChange = { catSexMenuExpanded = it }) {
                    OutlinedTextField(value = catSex, onValueChange = {}, readOnly = true, label = { Text("Jenis kelamin") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catSexMenuExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = catSexMenuExpanded, onDismissRequest = { catSexMenuExpanded = false }) {
                        listOf("Betina", "Jantan", "Belum diketahui").forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { catSex = option; catSexMenuExpanded = false })
                        }
                    }
                }
                OutlinedTextField(catBirthDate, { catBirthDate = it }, label = { Text("Tanggal lahir / usia (opsional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(catNotes, { catNotes = it }, label = { Text("Catatan kondisi/perawatan (opsional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            try {
                                repository.addCat(selectedCustomer.customerId, catName, catNotes, System.currentTimeMillis(), catBreed, catSex, catBirthDate, actor = actor)
                                catName = ""
                                catBreed = ""
                                catSex = "Betina"
                                catBirthDate = ""
                                catNotes = ""
                                message = "Kucing berhasil disimpan dan ditautkan ke customer."
                            } catch (error: Exception) {
                                message = error.message ?: "Kucing gagal disimpan."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Tambah kucing") }
            }
        }
        if (message.isNotBlank()) Text(message, color = if (message.contains("wajib") || message.contains("gagal")) Color(0xFFB34F48) else Green, fontSize = 12.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = Color(0xFFE7F1FF)) {
            Icon(Icons.Default.PointOfSale, contentDescription = null, tint = Green, modifier = Modifier.padding(20.dp).size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text("Kerangka layar — tahap implementasi berikutnya.", color = Green, fontSize = 12.sp)
    }
}
