// ui/screens/ComplianceScreen.kt
package com.tution.printrecipt.ui.screens

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tution.printrecipt.data.model.ServiceItem
import com.tution.printrecipt.data.model.ServiceStatus
import com.tution.printrecipt.ui.components.PrinterSelectionDialog
import com.tution.printrecipt.ui.components.ReceiptPreviewDialog
import com.tution.printrecipt.ui.components.ErrorSnackbar
import com.tution.printrecipt.utils.ConnectionState
import com.tution.printrecipt.utils.DeviceType
import com.tution.printrecipt.utils.rememberBluetoothPermissionsLauncher
import com.tution.printrecipt.viewmodel.ReceiptState
import com.tution.printrecipt.viewmodel.ReceiptViewModel

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplianceScreen(
    viewModel: ReceiptViewModel = viewModel()
) {
    val context = LocalContext.current
    val receiptState by viewModel.receiptState.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val foundDevices by viewModel.foundDevices.collectAsState()
    val showPrinterDialog by viewModel.showPrinterDialog.collectAsState()
    val permissionsGranted by viewModel.permissionsGranted.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val scrollState = rememberScrollState()

    // Handle permissions
    rememberBluetoothPermissionsLauncher(
        onPermissionsGranted = {
            viewModel.setPermissionsGranted(true)
        },
        onPermissionsDenied = {
            viewModel.setPermissionsGranted(false)
        }
    )

    // Initialize ViewModel
    LaunchedEffect(Unit) {
        viewModel.initialize(context)
    }

    // REMOVED THE CLEANUP DisposableEffect - this was causing the error
    // The ViewModel will handle cleanup automatically in onCleared()

    // Show error message if any
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            // You can show a snackbar or toast here
            println("Error: $it")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compliance Services") },
                actions = {
                    // Printer status indicator
                    IconButton(onClick = { viewModel.showPrinterSelection() }) {
                        when (connectionState) {
                            is ConnectionState.Connected -> {
                                Icon(
                                    Icons.Default.Print,
                                    contentDescription = "Printer Connected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Default.Print,
                                    contentDescription = "No Printer"
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Loading indicator
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Connection Status
            ConnectionStatusBar(
                connectionState = connectionState,
                onDisconnect = { viewModel.disconnectDevice() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Permissions Warning (if not granted)
            if (!permissionsGranted) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Bluetooth permissions are required to scan for devices",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Patient Info Card
            PatientInfoCard()

            Spacer(modifier = Modifier.height(16.dp))

            // Services List
            ServicesList()

            Spacer(modifier = Modifier.height(24.dp))

            // Print Button
            Button(
                onClick = { viewModel.printReceipt() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = receiptState !is ReceiptState.Loading && !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (receiptState is ReceiptState.Loading || isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Printing...")
                } else {
                    Icon(
                        Icons.Default.Print,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PRINT RECEIPT",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Receipt Preview Dialog
    when (val state = receiptState) {
        is ReceiptState.Success -> {
            ReceiptPreviewDialog(
                receiptData = state.receiptData,
                formattedReceipt = state.formattedReceipt,
                printerInfo = state.printerInfo,
                printSuccessful = state.printSuccessful,
                onDismiss = { viewModel.resetState() }
            )
        }
        is ReceiptState.Error -> {
            ErrorSnackbar(
                message = state.message,
                onDismiss = {
                    viewModel.resetState()
                    viewModel.clearError()
                }
            )
        }
        else -> {}
    }

    // Printer Selection Dialog
    PrinterSelectionDialog(
        isVisible = showPrinterDialog,
        scanState = scanState,
        connectionState = connectionState,
        foundDevices = foundDevices,
        onScanClick = {
            if (permissionsGranted) {
                viewModel.startScan()
            } else {
                // Show permission request
            }
        },
        onStopScanClick = { viewModel.stopScan() },
        onDeviceClick = { device ->
            if (device.type == DeviceType.PRINTER) {
                viewModel.connectToDevice(device)
            } else {
                // Show message that only printers can be used
                viewModel.printReceipt() // This will show preview
            }
        },
        onDismiss = { viewModel.hidePrinterSelection() }
    )
}

@Composable
fun ConnectionStatusBar(
    connectionState: ConnectionState,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (connectionState) {
                is ConnectionState.Connected -> MaterialTheme.colorScheme.primaryContainer
                is ConnectionState.Error -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (connectionState) {
                    is ConnectionState.Connected -> {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Connected to: ${connectionState.device.name}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = connectionState.device.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is ConnectionState.Connecting -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting to ${connectionState.deviceName}...")
                    }
                    is ConnectionState.Error -> {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = connectionState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> {
                        Icon(
                            Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("No printer connected")
                    }
                }
            }

            if (connectionState is ConnectionState.Connected) {
                TextButton(
                    onClick = onDisconnect
                ) {
                    Text("Disconnect")
                }
            }
        }
    }
}

@Composable
fun PatientInfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Patient Information",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Name: Fatima Ali Khan",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "EMR: 0012345678",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun ServicesList() {
    val sampleServices = listOf(
        ServiceItem("Antenatal Care-1", 2000.0, ServiceStatus.COMPLETED),
        ServiceItem("Antenatal Care-2", 2000.0, ServiceStatus.COMPLETED),
        ServiceItem("Antenatal Care-3", 4500.0, ServiceStatus.MISSED),
        ServiceItem("Safe Delivery", 5000.0, ServiceStatus.COMPLETED),
        ServiceItem("Postnatal Care-1", 2500.0, ServiceStatus.MISSED),
        ServiceItem("Postnatal Care-2", 1500.0, ServiceStatus.DUE),
        ServiceItem("EPI (6 weeks)", 2000.0, ServiceStatus.DUE)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Services",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))

            sampleServices.forEachIndexed { index, service ->
                ServiceRow(service)
                if (index < sampleServices.size - 1) {
                    Divider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total Amount:",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Rs ${sampleServices.sumOf { it.price }}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ServiceRow(service: ServiceItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = service.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "Status: ${service.status.getDisplayName()}",
                color = service.status.getColor(),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            text = "Rs ${service.price}",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}