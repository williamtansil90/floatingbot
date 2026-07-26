package com.floatingpaste

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.floatingpaste.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var overlayRunning = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnOverlayPermission.setOnClickListener {
            requestOverlayPermission()
        }

        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.btnToggleOverlay.setOnClickListener {
            toggleOverlay()
        }

        requestNotificationPermissionIfNeeded()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAccessibility = PasteAccessibilityService.isEnabled()

        binding.statusOverlay.text = if (hasOverlay) {
            getString(R.string.status_granted)
        } else {
            getString(R.string.status_denied)
        }

        binding.statusAccessibility.text = if (hasAccessibility) {
            getString(R.string.status_granted)
        } else {
            getString(R.string.status_denied)
        }

        binding.btnToggleOverlay.isEnabled = hasOverlay && hasAccessibility
        binding.btnToggleOverlay.text = if (overlayRunning) {
            getString(R.string.stop_floating)
        } else {
            getString(R.string.start_floating)
        }
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.overlay_already_granted, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun toggleOverlay() {
        if (!Settings.canDrawOverlays(this) || !PasteAccessibilityService.isEnabled()) {
            Toast.makeText(this, R.string.permissions_required, Toast.LENGTH_LONG).show()
            return
        }

        if (overlayRunning) {
            stopService(Intent(this, FloatingOverlayService::class.java))
            overlayRunning = false
        } else {
            val intent = Intent(this, FloatingOverlayService::class.java)
            ContextCompat.startForegroundService(this, intent)
            overlayRunning = true
        }
        updateStatus()
    }

    override fun onStart() {
        super.onStart()
        overlayRunning = isServiceRunning(FloatingOverlayService::class.java)
    }

    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        @Suppress("DEPRECATION")
        return manager.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == serviceClass.name }
    }
}
