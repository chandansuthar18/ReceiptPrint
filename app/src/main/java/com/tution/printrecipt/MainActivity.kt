// MainActivity.kt
package com.tution.printrecipt  // Make sure this matches your package name


import ReceiptPrintDemoTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tution.printrecipt.ui.screens.ComplianceScreen
import com.tution.printrecipt.ui.screens.ComplianceScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ReceiptPrintDemoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ComplianceScreen()
                }
            }
        }
    }
}