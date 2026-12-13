package com.rentzy

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.rentzy.ads.AndroidAds
import com.rentzy.platform.NotificationPermissionGateway
import com.rentzy.shared.ui.RentzyApp
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity(), NotificationPermissionGateway.Host {

    private val permissionGateway: NotificationPermissionGateway by inject()
    private val ads: AndroidAds by inject()

    private var pendingPermissionResult: ((Boolean) -> Unit)? = null

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pendingPermissionResult?.invoke(granted)
            pendingPermissionResult = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        permissionGateway.attach(this)
        ads.attach(this) // ad consent (UMP) + Mobile Ads SDK start
        setContent {
            RentzyApp()
        }
    }

    override fun onDestroy() {
        permissionGateway.detach(this)
        ads.detach(this)
        // A prompt still open while the activity is destroyed resolves as "not granted".
        pendingPermissionResult?.invoke(false)
        pendingPermissionResult = null
        super.onDestroy()
    }

    override fun requestNotificationPermission(onResult: (granted: Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResult(true)
            return
        }
        pendingPermissionResult?.invoke(false)
        pendingPermissionResult = onResult
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun shouldShowNotificationRationale(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
}
