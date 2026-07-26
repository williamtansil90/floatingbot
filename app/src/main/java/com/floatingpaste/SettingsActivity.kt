package com.floatingpaste

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.floatingpaste.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings_title)

        loadTexts()

        binding.btnSave.setOnClickListener {
            saveTexts()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadTexts() {
        binding.editButton1.setText(PrefsManager.getButtonText(this, PrefsManager.KEY_BUTTON_1))
        binding.editButton2.setText(PrefsManager.getButtonText(this, PrefsManager.KEY_BUTTON_2))
        binding.editButton3.setText(PrefsManager.getButtonText(this, PrefsManager.KEY_BUTTON_3))
    }

    private fun saveTexts() {
        PrefsManager.setButtonText(
            this,
            PrefsManager.KEY_BUTTON_1,
            binding.editButton1.text.toString()
        )
        PrefsManager.setButtonText(
            this,
            PrefsManager.KEY_BUTTON_2,
            binding.editButton2.text.toString()
        )
        PrefsManager.setButtonText(
            this,
            PrefsManager.KEY_BUTTON_3,
            binding.editButton3.text.toString()
        )

        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()

        // Refresh overlay button labels if service is running
        startService(Intent(this, FloatingOverlayService::class.java))
        finish()
    }
}
