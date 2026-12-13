package com.rentzy.platform

/**
 * Bridges the POST_NOTIFICATIONS runtime prompt (which needs an Activity) to
 * [AndroidNotifier] (which lives in Koin and has only a Context). The launcher
 * activity attaches itself as the [Host] while it exists; with no host attached
 * the notifier reports the current status instead of prompting.
 */
class NotificationPermissionGateway {

    interface Host {
        /** Shows the system prompt; [onResult] is called once, on the main thread. */
        fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit)

        /** True when Android would still show the prompt again after an earlier denial. */
        fun shouldShowNotificationRationale(): Boolean
    }

    @Volatile
    private var host: Host? = null

    fun attach(host: Host) {
        this.host = host
    }

    fun detach(host: Host) {
        if (this.host === host) this.host = null
    }

    internal fun currentHost(): Host? = host
}
