package com.tution.printrecipt.data.model

data class ReceiptData(
    val patientName: String,
    val emrNumber: String,
    val facilityName: String = "SSPA Program",
    val services: List<ServiceItem>,
    val totalAmount: Double,
    val printDate: Long = System.currentTimeMillis()
)
