// viewmodel/ReceiptViewModel.kt
package com.tution.printrecipt.viewmodel

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tution.printrecipt.data.model.ReceiptData
import com.tution.printrecipt.data.model.ServiceItem
import com.tution.printrecipt.data.model.ServiceStatus
import com.tution.printrecipt.utils.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReceiptViewModel : ViewModel() {

    // Lateinit because it needs Context for initialization
    private lateinit var bluetoothManager: RealBluetoothPrinterManager

    // Receipt States
    private val _receiptState = MutableStateFlow<ReceiptState>(ReceiptState.Idle)
    val receiptState: StateFlow<ReceiptState> = _receiptState.asStateFlow()

    // Bluetooth Scan States
    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    // Connection States
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    // Discovered Devices
    private val _foundDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val foundDevices: StateFlow<List<BluetoothDeviceInfo>> = _foundDevices.asStateFlow()

    // UI States
    private val _showPrinterDialog = MutableStateFlow(false)
    val showPrinterDialog: StateFlow<Boolean> = _showPrinterDialog.asStateFlow()

    private val _permissionsGranted = MutableStateFlow(false)
    val permissionsGranted: StateFlow<Boolean> = _permissionsGranted.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val receiptFormatter = ReceiptFormatter()

    /**
     * Initialize ViewModel with Context
     * This must be called before using any Bluetooth functionality
     */
    fun initialize(context: Context) {
        if (!::bluetoothManager.isInitialized) {
            bluetoothManager = RealBluetoothPrinterManager(context.applicationContext)

            // Collect states from Bluetooth manager
            collectBluetoothStates()
        }
    }

    /**
     * Collect all Bluetooth states as flows
     */
    private fun collectBluetoothStates() {
        // Collect scan state
        viewModelScope.launch {
            bluetoothManager.scanState.collect { state ->
                _scanState.value = state
                // Update loading state based on scan
                _isLoading.value = state is ScanState.Scanning
            }
        }

        // Collect connection state
        viewModelScope.launch {
            bluetoothManager.connectionState.collect { state ->
                _connectionState.value = state
            }
        }

        // Collect discovered devices
        viewModelScope.launch {
            bluetoothManager.foundDevices.collect { devices ->
                _foundDevices.value = devices
            }
        }
    }

    /**
     * Update permissions granted state
     */
    fun setPermissionsGranted(granted: Boolean) {
        _permissionsGranted.value = granted
    }

    /**
     * Show printer selection dialog
     */
    fun showPrinterSelection() {
        _showPrinterDialog.value = true
        if (permissionsGranted.value) {
            startScan()
        }
    }

    /**
     * Hide printer selection dialog
     */
    fun hidePrinterSelection() {
        _showPrinterDialog.value = false
        stopScan()
    }

    /**
     * Start scanning for Bluetooth devices
     */
    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun startScan() {
        viewModelScope.launch {
            try {
                if (!bluetoothManager.isBluetoothEnabled()) {
                    // Try to enable Bluetooth
                    val enabled = bluetoothManager.enableBluetooth()
                    if (enabled) {
                        // Wait for Bluetooth to turn on
                        delay(1500)
                        bluetoothManager.startScan()
                    } else {
                        _errorMessage.value = "Please enable Bluetooth manually"
                    }
                } else {
                    bluetoothManager.startScan()
                }
            } catch (e: SecurityException) {
                _errorMessage.value = "Bluetooth permission denied"
            } catch (e: Exception) {
                _errorMessage.value = "Failed to start scan: ${e.message}"
            }
        }
    }

    /**
     * Stop scanning for devices
     */
    fun stopScan() {
        try {
            bluetoothManager.stopScan()
        } catch (e: Exception) {
            // Ignore stop scan errors
        }
    }

    /**
     * Connect to a selected Bluetooth device
     */
    fun connectToDevice(device: BluetoothDeviceInfo) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = bluetoothManager.connectToDevice(device)
                if (result) {
                    hidePrinterSelection()
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Failed to connect to ${device.name}"
                }
            } catch (e: SecurityException) {
                _errorMessage.value = "Bluetooth connection permission denied"
            } catch (e: Exception) {
                _errorMessage.value = "Connection error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Disconnect from current device
     */
    fun disconnectDevice() {
        viewModelScope.launch {
            try {
                bluetoothManager.disconnect()
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Disconnect error: ${e.message}"
            }
        }
    }



    /**
     * Print receipt - either to real printer or show preview
     */
    fun printReceipt() {
        viewModelScope.launch {
            _receiptState.value = ReceiptState.Loading
            _isLoading.value = true

            try {
                // Get receipt data
                val receiptData = getSampleReceiptData()
                val formattedReceipt = receiptFormatter.formatReceipt(receiptData)

                // Check connection state
                val connectionState = bluetoothManager.connectionState.value

                when (connectionState) {
                    is ConnectionState.Connected -> {
                        // We have a real printer connected!
                        attemptRealPrinting(receiptData, formattedReceipt, connectionState)
                    }
                    is ConnectionState.Connecting -> {
                        // Printer is connecting
                        _receiptState.value = ReceiptState.Success(
                            receiptData = receiptData,
                            formattedReceipt = formattedReceipt,
                            printerInfo = "⏳ Printer is connecting... Showing preview",
                            printSuccessful = false
                        )
                    }
                    else -> {
                        // No printer connected - show preview only
                        _receiptState.value = ReceiptState.Success(
                            receiptData = receiptData,
                            formattedReceipt = formattedReceipt,
                            printerInfo = "🔷 Preview Mode - No printer connected",
                            printSuccessful = false
                        )
                    }
                }
            } catch (e: Exception) {
                _receiptState.value = ReceiptState.Error("Print error: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Attempt to print to real Bluetooth printer
     */
    private suspend fun attemptRealPrinting(
        receiptData: ReceiptData,
        formattedReceipt: String,
        connectionState: ConnectionState.Connected
    ) {
        try {
            // Try to print to real printer
            val printResult = bluetoothManager.printReceiptReal(formattedReceipt)

            if (printResult.isSuccess) {
                _receiptState.value = ReceiptState.Success(
                    receiptData = receiptData,
                    formattedReceipt = formattedReceipt,
                    printerInfo = "✅ Printed successfully to: ${connectionState.device.name}",
                    printSuccessful = true
                )
            } else {
                // Print failed - show preview
                _receiptState.value = ReceiptState.Success(
                    receiptData = receiptData,
                    formattedReceipt = formattedReceipt,
                    printerInfo = "⚠️ Print failed - Showing preview\nError: ${printResult.exceptionOrNull()?.message}",
                    printSuccessful = false
                )
            }
        } catch (e: Exception) {
            _receiptState.value = ReceiptState.Success(
                receiptData = receiptData,
                formattedReceipt = formattedReceipt,
                printerInfo = "⚠️ Print error - Showing preview\n${e.message}",
                printSuccessful = false
            )
        }
    }

    /**
     * Reset receipt state
     */
    fun resetState() {
        _receiptState.value = ReceiptState.Idle
        _errorMessage.value = null
    }

    /**
     * Clear any error message
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Clean up resources when ViewModel is destroyed
     */
    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    override fun onCleared() {
        super.onCleared()
        try {
            if (::bluetoothManager.isInitialized) {
                viewModelScope.launch {
                    bluetoothManager.cleanup()
                }
            }
        } catch (e: Exception) {
            // Ignore cleanup errors
        }
    }

    /**
     * Get sample receipt data for demo
     */
    private fun getSampleReceiptData(): ReceiptData {
        val services = listOf(
            ServiceItem("Antenatal Care-1", 2000.0, ServiceStatus.COMPLETED),
            ServiceItem("Antenatal Care-2", 2000.0, ServiceStatus.COMPLETED),
            ServiceItem("Antenatal Care-3", 4500.0, ServiceStatus.MISSED),
            ServiceItem("Safe Delivery", 5000.0, ServiceStatus.COMPLETED),
            ServiceItem("Postnatal Care-1", 2500.0, ServiceStatus.MISSED),
            ServiceItem("Postnatal Care-2", 1500.0, ServiceStatus.DUE),
            ServiceItem("EPI (6 weeks)", 2000.0, ServiceStatus.DUE)
        )

        val total = services.sumOf { it.price }

        return ReceiptData(
            patientName = "Fatima Ali Khan",
            emrNumber = "0012345678",
            services = services,
            totalAmount = total
        )
    }

    /**
     * Get only printer devices from found devices
     */
    fun getNearbyPrinters(): List<BluetoothDeviceInfo> {
        return _foundDevices.value.filter { it.type == DeviceType.PRINTER }
    }

    /**
     * Check if any device is currently connected
     */
    fun isConnected(): Boolean {
        return _connectionState.value is ConnectionState.Connected
    }

    /**
     * Get connected device name if any
     */
    fun getConnectedDeviceName(): String? {
        return (_connectionState.value as? ConnectionState.Connected)?.device?.name
    }
}

/**
 * Sealed class representing receipt printing states
 */
sealed class ReceiptState {
    object Idle : ReceiptState()
    object Loading : ReceiptState()
    data class Success(
        val receiptData: ReceiptData,
        val formattedReceipt: String,
        val printerInfo: String,
        val printSuccessful: Boolean
    ) : ReceiptState()
    data class Error(val message: String) : ReceiptState()
}

/**
 * Extension function to check if Bluetooth is available on device
 */
fun Context.isBluetoothAvailable(): Boolean {
    val bluetoothManager = this.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
    return bluetoothManager?.adapter != null
}

/**
 * Extension function to get Bluetooth version info
 */
fun Context.getBluetoothVersion(): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        "Bluetooth 5.2+"
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        "Bluetooth 5.0"
    } else {
        "Bluetooth 4.0"
    }
}