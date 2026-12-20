package com.gesturescrollbd

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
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
    private var cameraGranted by mutableStateOf(false)
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted = it
        Toast.makeText(this, if (it) "ক্যামেরার অনুমতি পাওয়া গেছে" else "ক্যামেরার অনুমতি প্রয়োজন", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(18.dp))
                        Text("Gesture Scroll BD", style = MaterialTheme.typography.headlineMedium)
                        Text("TikTok বা অন্য ভিডিও অ্যাপে হাত ওপরে তুললে পরের ভিডিওতে যাবে। হাত নিচে নামালে কোনো স্ক্রল হবে না।")
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ব্যবহারের নিয়ম", style = MaterialTheme.typography.titleMedium)
                                Text("১. ক্যামেরার অনুমতি দিন।")
                                Text("২. Accessibility সেটিংসে Gesture Scroll BD চালু করুন।")
                                Text("৩. এই অ্যাপে ফিরে Start চাপুন।")
                                Text("৪. নোটিফিকেশন দেখা গেলে TikTok খুলুন।")
                                Text("বন্ধ করতে এই অ্যাপে ফিরে Stop চাপুন অথবা নোটিফিকেশন থেকে বন্ধ করুন।")
                            }
                        }
                        Button(onClick = {
                            if (cameraGranted) {
                                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            } else cameraPermission.launch(Manifest.permission.CAMERA)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (cameraGranted) "Accessibility চালু করুন" else "ক্যামেরার অনুমতি দিন")
                        }
                        Button(onClick = { startGestureService() }, modifier = Modifier.fillMaxWidth()) {
                            Text("▶ Start Gesture Scroll")
                        }
                        OutlinedButton(onClick = {
                            stopService(Intent(this@MainActivity, HandGestureCameraService::class.java))
                            Toast.makeText(this@MainActivity, "Gesture Scroll বন্ধ করা হয়েছে", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text("■ Stop") }
                        Text("শুধু সামনের ক্যামেরা ব্যবহার হয়। ক্যামেরা চালু থাকলে স্থায়ী নোটিফিকেশন থাকবে।", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    private fun startGestureService() {
        if (!cameraGranted) {
            cameraPermission.launch(Manifest.permission.CAMERA)
            return
        }
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        if (!enabled.contains(packageName)) {
            Toast.makeText(this, "আগে Accessibility সেটিংসে Gesture Scroll BD চালু করুন", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        val intent = Intent(this, HandGestureCameraService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
            Toast.makeText(this, "Gesture Scroll চালু হচ্ছে", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "চালু করা যায়নি: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
