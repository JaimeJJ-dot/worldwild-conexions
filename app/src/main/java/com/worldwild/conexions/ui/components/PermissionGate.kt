package com.worldwild.conexions.ui.components

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.worldwild.conexions.nearby.NearbyPermissions

sealed interface PermissionState {
    object Checking : PermissionState
    object NeedsRequest : PermissionState
    data class Denied(val rationaleNeeded: Boolean) : PermissionState
    object PermanentlyDenied : PermissionState
}

@Composable
fun PermissionGate(
    onGranted: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var missingPerms by remember { mutableStateOf(NearbyPermissions.missingPermissions(context)) }
    var bluetoothEnabled by remember { mutableStateOf(isBluetoothEnabled(context)) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }

    var hasRequestedAtLeastOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasRequestedAtLeastOnce = true
        missingPerms = NearbyPermissions.missingPermissions(context)
        bluetoothEnabled = isBluetoothEnabled(context)
        locationEnabled = isLocationEnabled(context)
    }

    fun recheck() {
        missingPerms = NearbyPermissions.missingPermissions(context)
        bluetoothEnabled = isBluetoothEnabled(context)
        locationEnabled = isLocationEnabled(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                recheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val allPermissionsGranted = missingPerms.isEmpty()
    val needsHardware = !bluetoothEnabled || (!locationEnabled && Build.VERSION.SDK_INT <= Build.VERSION_CODES.S)

    if (allPermissionsGranted && !needsHardware) {
        onGranted()
        return
    }

    val state = remember(missingPerms, hasRequestedAtLeastOnce) {
        if (missingPerms.isEmpty()) {
            PermissionState.Checking
        } else if (!hasRequestedAtLeastOnce) {
            PermissionState.NeedsRequest
        } else {
            val activity = context as? android.app.Activity
            val showRationale = activity != null && missingPerms.any {
                ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
            }
            if (showRationale) {
                PermissionState.Denied(rationaleNeeded = true)
            } else {
                PermissionState.PermanentlyDenied
            }
        }
    }

    LaunchedEffect(state) {
        if (state is PermissionState.NeedsRequest) {
            permissionLauncher.launch(NearbyPermissions.requiredPermissions().toTypedArray())
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                !bluetoothEnabled -> {
                    Text(
                        text = "Bluetooth is turned off",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "WorldWild Conexions requires Bluetooth to discover and connect with nearby peers.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                        try {
                            context.startActivity(enableBtIntent)
                        } catch (e: Exception) {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        }
                    }) {
                        Text("Enable Bluetooth")
                    }
                }
                !locationEnabled && Build.VERSION.SDK_INT <= Build.VERSION_CODES.S -> {
                    Text(
                        text = "Location Services Required",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Location must be enabled on Android 12 and below for nearby device discovery.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        context.startActivity(intent)
                    }) {
                        Text("Enable Location")
                    }
                }
                state is PermissionState.NeedsRequest || state is PermissionState.Checking -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Requesting permissions...")
                }
                state is PermissionState.Denied -> {
                    Text(
                        text = "Permissions Required",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Nearby Connections requires Bluetooth, Wi-Fi, and Location permissions to operate offline P2P chat.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        permissionLauncher.launch(NearbyPermissions.requiredPermissions().toTypedArray())
                    }) {
                        Text("Grant Permissions")
                    }
                }
                state is PermissionState.PermanentlyDenied -> {
                    Text(
                        text = "Permissions Denied Permanently",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "You have permanently denied required permissions. Please enable them in app settings to use Nearby Connections.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }) {
                        Text("Open App Settings")
                    }
                }
            }
        }
    }
}

private fun isBluetoothEnabled(context: Context): Boolean {
    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return bluetoothManager?.adapter?.isEnabled == true
}

private fun isLocationEnabled(context: Context): Boolean {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        locationManager?.isLocationEnabled == true
    } else {
        @Suppress("DEPRECATION")
        val gpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        @Suppress("DEPRECATION")
        val netEnabled = locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        gpsEnabled || netEnabled
    }
}
