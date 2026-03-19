package com.tution.printrecipt.utils

import android.Manifest
import android.annotation.SuppressLint
import kotlinx.coroutines.delay


import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.annotation.RequiresPermission
import kotlinx.coroutines.flow.*
import java.io.IOException
import java.util.UUID

class RealBluetoothPrinterManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _foundDevices = MutableStateFlow<List<BluetoothDeviceInfo>>(emptyList())
    val foundDevices: StateFlow<List<BluetoothDeviceInfo>> = _foundDevices.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var bluetoothSocket: BluetoothSocket? = null
    private var selectedDevice: BluetoothDevice? = null

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? =
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)

                    device?.let {
                        // Add device to list
                        val deviceInfo = BluetoothDeviceInfo(
                            name = it.name ?: "Unknown Device",
                            address = it.address,
                            type = getDeviceType(it),
                            isPaired = it.bondState == BluetoothDevice.BOND_BONDED,
                            signalStrength = rssi.toInt()
                        )

                        _foundDevices.update { currentList ->
                            val exists = currentList.any { d -> d.address == deviceInfo.address }
                            if (!exists) {
                                currentList + deviceInfo
                            } else {
                                currentList
                            }
                        }
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _scanState.value = ScanState.Idle
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device: BluetoothDevice? =
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)

                    device?.let {
                        _foundDevices.update { currentList ->
                            currentList.map { d ->
                                if (d.address == it.address) {
                                    d.copy(isPaired = bondState == BluetoothDevice.BOND_BONDED)
                                } else {
                                    d
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun cleanup() {
        context.unregisterReceiver(receiver)
        stopScan()
        disconnect()
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun enableBluetooth(): Boolean {
        return bluetoothAdapter?.enable() == true
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun startScan() {
        if (!isBluetoothEnabled()) {
            _scanState.value = ScanState.BluetoothOff
            return
        }

        // Check permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Permissions should be handled by the UI layer
        }

        // Clear previous results
        _foundDevices.value = emptyList()
        _scanState.value = ScanState.Scanning

        // Start discovery
        bluetoothAdapter?.startDiscovery()
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun stopScan() {
        bluetoothAdapter?.cancelDiscovery()
        _scanState.value = ScanState.Idle
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToDevice(deviceInfo: BluetoothDeviceInfo): Boolean = flow {
        _connectionState.value = ConnectionState.Connecting(deviceInfo.name)

        val device = bluetoothAdapter?.getRemoteDevice(deviceInfo.address)
            ?: throw IOException("Device not found")

        // Pair if not paired
        if (device.bondState != BluetoothDevice.BOND_BONDED) {
            device.createBond()
            // Wait for bonding to complete
            var attempts = 0
            while (device.bondState != BluetoothDevice.BOND_BONDED && attempts < 10) {
                delay(500)
                attempts++
            }
        }

        // Connect to device
        val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB") // Standard SPP UUID
        bluetoothSocket = device.createRfcommSocketToServiceRecord(uuid)
        bluetoothSocket?.connect()

        selectedDevice = device
        _connectionState.value = ConnectionState.Connected(deviceInfo)

        emit(true)
    }.catch { e ->
        _connectionState.value = ConnectionState.Error(e.message ?: "Connection failed")
        emit(false)
    }.first()

    fun disconnect() {
        try {
            bluetoothSocket?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        bluetoothSocket = null
        selectedDevice = null
        _connectionState.value = ConnectionState.Disconnected
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun printReceipt(receiptText: String): Result<Boolean> {
        return try {
            if (bluetoothSocket?.isConnected == true) {
                // In real implementation, you would send ESC/POS commands here
                // For demo, we'll just log
                println("Printing to ${selectedDevice?.name}: $receiptText")

                // Simulate successful print
                Result.success(true)
            } else {
                Result.failure(IOException("Printer not connected"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Add this method to RealBluetoothPrinterManager.kt

    /**
     * ACTUAL PRINTING METHOD - Sends ESC/POS commands to printer
     * This will work when a real Bluetooth printer is connected
     */
    fun printReceiptReal(receiptText: String): Result<Boolean> {
        return try {
            // Check if we have a connected socket
            if (bluetoothSocket == null || !bluetoothSocket!!.isConnected) {
                return Result.failure(IOException("Printer not connected"))
            }

            // Get the output stream to send data to printer
            val outputStream = bluetoothSocket?.outputStream
                ?: return Result.failure(IOException("No output stream"))

            // Convert receipt text to ESC/POS commands
            val escPosCommands = convertToEscPos(receiptText)

            // Send the commands to printer
            outputStream.write(escPosCommands)
            outputStream.flush()

            // Wait a moment for printing to complete
            Thread.sleep(500)

            // Optional: Cut paper
            outputStream.write(byteArrayOf(0x1D, 0x56, 0x41, 0x10)) // Cut command

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Convert text to ESC/POS commands
     */
    private fun convertToEscPos(text: String): ByteArray {
        val output = mutableListOf<Byte>()

        // Initialize printer
        output.addAll(byteArrayOf(0x1B, 0x40).toList()) // ESC @ - Initialize

        // Center align
        output.addAll(byteArrayOf(0x1B, 0x61, 0x01).toList()) // ESC a 1 - Center

        // Bold text
        output.addAll(byteArrayOf(0x1B, 0x45, 0x01).toList()) // ESC E 1 - Bold on

        // Add text with proper encoding
        val textBytes = text.toByteArray(charset("CP437")) // Thermal printers use CP437
        output.addAll(textBytes.toList())

        // Bold off
        output.addAll(byteArrayOf(0x1B, 0x45, 0x00).toList()) // ESC E 0 - Bold off

        // Line feed
        output.addAll(byteArrayOf(0x0A).toList()) // LF

        return output.toByteArray()
    }

    /**
     * Print with formatting (bold, size, alignment)
     */
    fun printFormattedReceipt(
        patientName: String,
        services: List<Pair<String, Double>>,
        total: Double
    ): Result<Boolean> {
        return try {
            val outputStream = bluetoothSocket?.outputStream
                ?: return Result.failure(IOException("Not connected"))

            // Build ESC/POS commands
            val commands = mutableListOf<Byte>()

            // Initialize
            commands.addAll(byteArrayOf(0x1B, 0x40).toList())

            // Center align and large text for header
            commands.addAll(byteArrayOf(0x1B, 0x61, 0x01).toList()) // Center
            commands.addAll(byteArrayOf(0x1D, 0x21, 0x11).toList()) // Double height + width

            // Header
            commands.addAll("SSPA PROGRAM\n".toByteArray(Charsets.UTF_8).toList())

            // Reset text size
            commands.addAll(byteArrayOf(0x1D, 0x21, 0x00).toList())

            // Divider
            commands.addAll("================\n".toByteArray(Charsets.UTF_8).toList())

            // Left align for content
            commands.addAll(byteArrayOf(0x1B, 0x61, 0x00).toList()) // Left align

            // Patient info
            commands.addAll("Patient: $patientName\n".toByteArray(Charsets.UTF_8).toList())

            // Services
            services.forEach { (name, price) ->
                val line = String.format("%-20s Rs.%8.2f\n", name, price)
                commands.addAll(line.toByteArray(Charsets.UTF_8).toList())
            }

            // Total
            commands.addAll("----------------\n".toByteArray(Charsets.UTF_8).toList())
            commands.addAll(String.format("TOTAL: Rs.%8.2f\n", total).toByteArray(Charsets.UTF_8).toList())

            // Footer
            commands.addAll(byteArrayOf(0x1B, 0x61, 0x01).toList()) // Center
            commands.addAll("Thank You!\n".toByteArray(Charsets.UTF_8).toList())
            commands.addAll("\n\n\n".toByteArray(Charsets.UTF_8).toList())

            // Cut paper
            commands.addAll(byteArrayOf(0x1D, 0x56, 0x41, 0x10).toList())

            // Send to printer
            outputStream.write(commands.toByteArray())
            outputStream.flush()

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun getDeviceType(device: BluetoothDevice): DeviceType {
        return when {
            device.name?.contains("printer", ignoreCase = true) == true ||
                    device.name?.contains("pos", ignoreCase = true) == true ||
                    device.name?.contains("thermal", ignoreCase = true) == true ||
                    device.name?.contains("epson", ignoreCase = true) == true ||
                    device.name?.contains("bixolon", ignoreCase = true) == true -> DeviceType.PRINTER

            device.name?.contains("headphone", ignoreCase = true) == true ||
                    device.name?.contains("earbud", ignoreCase = true) == true ||
                    device.name?.contains("speaker", ignoreCase = true) == true -> DeviceType.AUDIO

            device.name?.contains("watch", ignoreCase = true) == true ||
                    device.name?.contains("band", ignoreCase = true) == true -> DeviceType.WEARABLE

            device.name?.contains("keyboard", ignoreCase = true) == true -> DeviceType.KEYBOARD

            device.name?.contains("mouse", ignoreCase = true) == true -> DeviceType.MOUSE

            device.name?.contains("phone", ignoreCase = true) == true ||
                    device.name?.contains("mobile", ignoreCase = true) == true -> DeviceType.PHONE

            else -> DeviceType.UNKNOWN
        }
    }

    fun getNearbyPrinters(): List<BluetoothDeviceInfo> {
        return _foundDevices.value.filter { it.type == DeviceType.PRINTER }
    }
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val type: DeviceType,
    val isPaired: Boolean,
    val signalStrength: Int
)

enum class DeviceType {
    PRINTER,
    PHONE,
    TABLET,
    AUDIO,
    WEARABLE,
    KEYBOARD,
    MOUSE,
    UNKNOWN
}

sealed class ScanState {
    object Idle : ScanState()
    object Scanning : ScanState()
    object BluetoothOff : ScanState()
    data class Error(val message: String) : ScanState()
}

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    data class Connecting(val deviceName: String) : ConnectionState()
    data class Connected(val device: BluetoothDeviceInfo) : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}