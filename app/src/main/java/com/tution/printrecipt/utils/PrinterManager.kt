// utils/PrinterManager.kt
package com.tution.printrecipt.utils

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PrinterManager(private val context: Context) {

    // Simulated printer state
    private val _printerState = MutableStateFlow<PrinterState>(PrinterState.Disconnected)
    val printerState: StateFlow<PrinterState> = _printerState.asStateFlow()

    private val _pairedPrinters = MutableStateFlow<List<PrinterDevice>>(emptyList())
    val pairedPrinters: StateFlow<List<PrinterDevice>> = _pairedPrinters.asStateFlow()

    private var selectedPrinter: PrinterDevice? = null

    // Sample simulated printers
    private val simulatedPrinters = listOf(
        PrinterDevice(
            name = "Thermal Printer (58mm)",
            address = "00:11:22:33:44:55",
            type = PrinterType.THERMAL_58MM
        ),
        PrinterDevice(
            name = "POS Printer (80mm)",
            address = "AA:BB:CC:DD:EE:FF",
            type = PrinterType.THERMAL_80MM
        ),
        PrinterDevice(
            name = "Bluetooth Receipt Printer",
            address = "12:34:56:78:90:AB",
            type = PrinterType.THERMAL_58MM
        )
    )

    // Scan for printers (simulated)
    suspend fun scanForPrinters(): List<PrinterDevice> {
        _printerState.value = PrinterState.Scanning

        // Simulate scanning delay
        delay(2000)

        // Check if Bluetooth is enabled (simulated)
        val isBluetoothEnabled = simulateBluetoothCheck()
        if (!isBluetoothEnabled) {
            _printerState.value = PrinterState.BluetoothOff
            return emptyList()
        }

        // Return simulated printers
        _pairedPrinters.value = simulatedPrinters
        _printerState.value = PrinterState.Idle
        return simulatedPrinters
    }

    // Connect to printer (simulated)
    suspend fun connectToPrinter(printer: PrinterDevice): Result<Boolean> {
        _printerState.value = PrinterState.Connecting(printer.name)

        // Simulate connection delay
        delay(1500)

        // Simulate successful connection
        selectedPrinter = printer
        _printerState.value = PrinterState.Connected(printer)

        return Result.success(true)
    }

    // Disconnect printer (simulated)
    fun disconnectPrinter() {
        selectedPrinter = null
        _printerState.value = PrinterState.Disconnected
    }

    // Print receipt (simulated - shows preview instead of actually printing)
    fun printReceipt(receiptText: String): Result<Boolean> {
        return try {
            // In demo mode, we don't actually print
            // We just return success and let the UI show the preview
            println("📤 SIMULATED PRINTING to ${selectedPrinter?.name ?: "No Printer"}:")
            println(receiptText)

            // Simulate successful print job
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Simulate Bluetooth check
    private fun simulateBluetoothCheck(): Boolean {
        // For demo, always return true (Bluetooth is on)
        // You can modify this to randomly return false to test error states
        return true
    }

    // Check printer status
    fun getPrinterStatus(): PrinterState {
        return _printerState.value
    }

    // Get selected printer
    fun getSelectedPrinter(): PrinterDevice? = selectedPrinter
}

// Data classes for printer
data class PrinterDevice(
    val name: String,
    val address: String,
    val type: PrinterType,
    val isPaired: Boolean = true
)

enum class PrinterType {
    THERMAL_58MM,
    THERMAL_80MM;

    fun getDisplayName(): String = when(this) {
        THERMAL_58MM -> "58mm Thermal Printer"
        THERMAL_80MM -> "80mm Thermal Printer"
    }

    fun getPaperWidth(): Int = when(this) {
        THERMAL_58MM -> 48 // characters per line
        THERMAL_80MM -> 64 // characters per line
    }
}

sealed class PrinterState {
    object Idle : PrinterState()
    object Scanning : PrinterState()
    object Disconnected : PrinterState()
    object BluetoothOff : PrinterState()
    data class Connecting(val printerName: String) : PrinterState()
    data class Connected(val printer: PrinterDevice) : PrinterState()
    data class Error(val message: String) : PrinterState()
}