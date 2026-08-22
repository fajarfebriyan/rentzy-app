package com.rentzy

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform