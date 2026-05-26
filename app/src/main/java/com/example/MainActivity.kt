package com.example

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.screens.MainContainerScreen
import com.example.ui.theme.CarthagicTheme
import com.example.ui.viewmodels.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup raw edge to edge translucent device bars
        enableEdgeToEdge()
        
        // Handle runtime media permissions safely on launcher start
        checkAndRequestMediaPermissions()

        setContent {
            val playerTheme by viewModel.playerTheme.collectAsState()
            CarthagicTheme(playerTheme = playerTheme) {
                MainContainerScreen(viewModel = viewModel)
            }
        }
    }

    private fun checkAndRequestMediaPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(android.Manifest.permission.READ_MEDIA_AUDIO)
            permissions.add("android.permission.POST_NOTIFICATIONS")
        } else {
            permissions.add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 99)
        }
    }

    override fun onResume() {
        super.onResume()
        // Proactively scan database entries matching active content folders!
        viewModel.triggerMediaScan()
    }
}
