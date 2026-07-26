package com.floatingpaste

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.floatingpaste.databinding.OverlayFloatingBinding

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var binding: OverlayFloatingBinding? = null

    private var layoutParams: WindowManager.LayoutParams? = null
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, createNotification())
        showOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        refreshButtonLabels()
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    private fun showOverlay() {
        if (overlayView != null) return

        binding = OverlayFloatingBinding.inflate(LayoutInflater.from(this))
        overlayView = binding!!.root

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 200
        }

        setupDragHandle()
        setupButtons()
        refreshButtonLabels()

        windowManager.addView(overlayView, layoutParams)
    }

    private fun setupDragHandle() {
        binding?.dragHandle?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams?.x ?: 0
                    initialY = layoutParams?.y ?: 0
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams?.x = initialX + (event.rawX - initialTouchX).toInt()
                    layoutParams?.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(overlayView, layoutParams)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupButtons() {
        binding?.btnPaste1?.setOnClickListener {
            pasteFromButton(PrefsManager.KEY_BUTTON_1)
        }
        binding?.btnPaste2?.setOnClickListener {
            pasteFromButton(PrefsManager.KEY_BUTTON_2)
        }
        binding?.btnPaste3?.setOnClickListener {
            pasteFromButton(PrefsManager.KEY_BUTTON_3)
        }
        binding?.btnSettings?.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
        binding?.btnClose?.setOnClickListener {
            stopSelf()
        }
    }

    private fun pasteFromButton(key: String) {
        if (!PasteAccessibilityService.isEnabled()) {
            Toast.makeText(
                this,
                getString(R.string.enable_accessibility_first),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val text = PrefsManager.getButtonText(this, key)
        val success = PasteAccessibilityService.pasteText(this, text)
        if (!success) {
            Toast.makeText(
                this,
                getString(R.string.paste_failed),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun refreshButtonLabels() {
        binding?.btnPaste1?.text = PrefsManager.getButtonLabel(this, PrefsManager.KEY_BUTTON_1)
        binding?.btnPaste2?.text = PrefsManager.getButtonLabel(this, PrefsManager.KEY_BUTTON_2)
        binding?.btnPaste3?.text = PrefsManager.getButtonLabel(this, PrefsManager.KEY_BUTTON_3)
    }

    private fun removeOverlay() {
        overlayView?.let {
            windowManager.removeView(it)
            overlayView = null
            binding = null
        }
    }

    private fun createNotification(): Notification {
        createNotificationChannel()

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "floating_overlay_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
