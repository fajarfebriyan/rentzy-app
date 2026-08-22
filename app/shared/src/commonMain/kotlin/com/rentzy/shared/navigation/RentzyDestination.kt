package com.rentzy.shared.navigation

/** Top-level navigation destinations shown in the bottom bar. */
enum class RentzyDestination(val route: String, val label: String) {
    DASHBOARD("dashboard", "Home"),
    PROPERTIES("properties", "Properties"),
    TENANTS("tenants", "Tenants"),
    BILLS("bills", "Bills"),
    MORE("more", "More");

    companion object {
        val topLevel: List<RentzyDestination> = entries
    }
}
