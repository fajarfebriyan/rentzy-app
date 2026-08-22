package com.rentzy.shared.navigation

/** Top-level navigation destinations shown in the bottom bar. */
enum class RentzyDestination(val route: String) {
    BERANDA("beranda"),
    PROPERTI("properti"),
    TAGIHAN("tagihan"),
    KEUANGAN("keuangan"),
    LAINNYA("lainnya");

    companion object {
        val topLevel: List<RentzyDestination> = entries
    }
}
