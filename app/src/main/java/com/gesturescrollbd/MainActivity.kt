package com.gesturescrollbd

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "ক্যামেরার অনুমতি পাওয়া গেছে" else "ক্যামেরার অনুমতি প্রয়োজন"
    }
    private var status by mutableStateOf("শুরু করতে প্রয়োজনীয় অনুমতি দিন")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(28.dp))
                        Text("Gesture Scroll BD", style = MaterialTheme.typography.headlineMedium)
                        Text("সামনের ক্যামেরা দিয়ে হাতের ওপরের দিকে ওঠা শনাক্ত করে পরের ভিডিওতে স্ক্রল করার জন্য।")
                        Text("নিচের দিকে হাত নামালে কোনো স্ক্রল হবে না।", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {
                            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                status = "ক্যামেরার অনুমতি আগে থেকেই চালু আছে"
                            } else cameraPermission.launch(Manifest.permission.CAMERA)
                        }, modifier = Modifier.fillMaxWidth()) { Text("১. ক্যামেরার অনুমতি দিন") }
                        OutlinedButton(onClick = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }, modifier = Modifier.fillMaxWidth()) { Text("২. Accessibility চালু করুন") }
                        Text(status)
                        Text("এই প্রাথমিক সংস্করণে ক্যামেরা-ভিত্তিক হাত শনাক্তকরণ ও Start/Stop নিয়ন্ত্রণ এখনো সংযুক্ত করা হয়নি।", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
