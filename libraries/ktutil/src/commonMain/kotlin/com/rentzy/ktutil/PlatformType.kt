package com.rentzy.ktutil

enum class PlatformType { ANDROID, IOS }

/** The platform the app is currently running on. */
expect fun currentPlatform(): PlatformType
