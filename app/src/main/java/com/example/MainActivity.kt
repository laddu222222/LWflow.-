package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.remote.initializeFirebaseSafely
import com.example.ui.LwflowAppRoot

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    try {
      initializeFirebaseSafely(applicationContext)
    } catch (_: Exception) {
    }
    enableEdgeToEdge()
    setContent { LwflowAppRoot() }
  }
}
