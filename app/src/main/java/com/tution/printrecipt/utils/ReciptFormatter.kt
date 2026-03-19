// utils/ReceiptFormatter.kt
package com.tution.printrecipt.utils

import com.tution.printrecipt.data.model.ReceiptData
import java.text.SimpleDateFormat
import java.util.*

class ReceiptFormatter {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun formatReceipt(receiptData: ReceiptData, printer: PrinterDevice? = null): String {
        val paperWidth = printer?.type?.getPaperWidth() ?: 48 // Default to 48 chars

        return buildString {
            appendLine("=".repeat(paperWidth))
            appendLine(receiptData.facilityName.center(paperWidth))
            appendLine("=".repeat(paperWidth))
            appendLine()
            appendLine("Date: ${dateFormat.format(Date(receiptData.printDate))}")
            appendLine("Patient: ${receiptData.patientName}")
            appendLine("EMR: ${receiptData.emrNumber}")

            if (printer != null) {
                appendLine("Printer: ${printer.name}")
                appendLine("Type: ${printer.type.getDisplayName()}")
            } else {
                appendLine("Printer: Demo Mode (No Printer)")
            }

            appendLine("-".repeat(paperWidth))

            // Add services
            receiptData.services.forEach { service ->
                val line = String.format("%-${paperWidth-15}s %10.2f",
                    service.name.take(paperWidth-15), service.price)
                appendLine(line)
                appendLine(String.format("  Status: %s", service.status.getDisplayName()))
            }

            appendLine("-".repeat(paperWidth))
            val totalLine = String.format("%-${paperWidth-15}s %10.2f", "TOTAL:", receiptData.totalAmount)
            appendLine(totalLine)
            appendLine("=".repeat(paperWidth))
            appendLine("Thank You!".center(paperWidth))
            appendLine("=".repeat(paperWidth))
            appendLine()
            appendLine("Demo Mode - No actual Bluetooth printing")
            appendLine("This is a simulated receipt preview")
        }
    }

    private fun String.center(width: Int): String {
        val padding = width - this.length
        if (padding <= 0) return this
        val leftPadding = padding / 2
        val rightPadding = padding - leftPadding
        return " ".repeat(leftPadding) + this + " ".repeat(rightPadding)
    }
}