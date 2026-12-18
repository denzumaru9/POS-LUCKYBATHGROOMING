package com.luckybathgrooming.pos

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardNavigationTest {
    @Test fun transactionShortcutOpensTransactionTab() {
        assertEquals(1, dashboardModuleDestination("Transaksi Baru", 4))
    }

    @Test fun customerShortcutOpensCustomerTab() {
        assertEquals(2, dashboardModuleDestination("Customer & Kucing", 4))
    }

    @Test fun boardingCalendarAndMoreOpenMoreTab() {
        assertEquals(3, dashboardModuleDestination("Kalender Penitipan", 4))
        assertEquals(3, dashboardModuleDestination("Menu lainnya", 4))
    }

    @Test fun unavailableOrUnknownShortcutFallsBackToHome() {
        assertEquals(0, dashboardModuleDestination("Transaksi Baru", 1))
        assertEquals(0, dashboardModuleDestination("Customer & Kucing", 2))
        assertEquals(0, dashboardModuleDestination("Tidak dikenal", 4))
    }

    @Test fun moduleNamesAreCaseInsensitive() {
        assertEquals(3, dashboardModuleDestination("kalender penitipan", 4))
    }
}
