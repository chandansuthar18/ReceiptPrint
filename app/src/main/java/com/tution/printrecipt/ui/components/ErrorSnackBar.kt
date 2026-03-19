package com.tution.printrecipt.ui.components

// ui/components/ErrorSnackbar.kt
import androidx.compose.material3.*
import androidx.compose.runtime.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorSnackbar(
    message: String,
    onDismiss: () -> Unit
) {
    SnackbarHost(
        hostState = remember { SnackbarHostState() }
    ) {
        Snackbar(
            action = {
                TextButton(onClick = onDismiss) {
                    Text("OK")
                }
            }
        ) {
            Text(message)
        }
    }
}