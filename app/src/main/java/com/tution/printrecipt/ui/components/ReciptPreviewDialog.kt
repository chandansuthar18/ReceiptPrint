// ui/components/ReceiptPreviewDialog.kt
package com.tution.printrecipt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tution.printrecipt.data.model.ReceiptData

@Composable
fun ReceiptPreviewDialog(
    receiptData: ReceiptData,
    formattedReceipt: String,
    printerInfo: String,
    printSuccessful: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(600.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Receipt Preview",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = printerInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                // Print Status
                if (printSuccessful) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "✓ Print job sent to printer",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Preview only - No printer connected",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Receipt Content
                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        ReceiptPaper(receiptData)
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OK")
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptPaper(receiptData: ReceiptData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = receiptData.facilityName,
            fontSize = 18.sp,
            color = Color.Black
        )
        Text(
            text = "========================",
            fontSize = 14.sp,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Patient Info
        Text(
            text = "Patient: ${receiptData.patientName}",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "EMR: ${receiptData.emrNumber}",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "------------------------",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        // Services
        receiptData.services.forEach { service ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = service.name.take(20),
                    fontSize = 12.sp
                )
                Text(
                    text = "Rs ${service.price}",
                    fontSize = 12.sp
                )
            }
            Text(
                text = "  Status: ${service.status.getDisplayName()}",
                fontSize = 10.sp,
                color = service.status.getColor(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = "------------------------",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        // Total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TOTAL:",
                fontSize = 14.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Text(
                text = "Rs ${receiptData.totalAmount}",
                fontSize = 14.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }

        Text(
            text = "========================",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Thank You!",
            fontSize = 14.sp
        )

        Text(
            text = "========================",
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}