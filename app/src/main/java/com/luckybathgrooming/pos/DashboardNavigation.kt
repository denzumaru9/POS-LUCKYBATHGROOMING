package com.luckybathgrooming.pos

/**
 * Resolves dashboard shortcuts to bottom-navigation destinations.
 * Returns Beranda (0) if the module is unknown or unavailable for the role.
 */
internal fun dashboardModuleDestination(moduleTitle: String, availableTabCount: Int): Int =
    when {
        moduleTitle.equals("Transaksi Baru", ignoreCase = true) && availableTabCount >= 2 -> 1
        moduleTitle.equals("Customer & Kucing", ignoreCase = true) && availableTabCount >= 3 -> 2
        (moduleTitle.equals("Kalender Penitipan", ignoreCase = true) ||
            moduleTitle.equals("Menu lainnya", ignoreCase = true)) && availableTabCount >= 4 -> 3
        else -> 0
    }
