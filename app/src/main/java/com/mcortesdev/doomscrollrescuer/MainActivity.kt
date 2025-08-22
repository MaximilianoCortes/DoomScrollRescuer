package com.mcortesdev.doomscrollrescuer.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.mcortesdev.doomscrollrescuer.R
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Apply system window insets as padding to avoid overlap with status/nav bars
        val root = findViewById<View>(R.id.root_layout)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sysInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = sysInsets.top + v.paddingTop, bottom = sysInsets.bottom + v.paddingBottom)
            insets
        }

        prefs = getSharedPreferences("blocker_prefs", Context.MODE_PRIVATE)

        val instagramSwitch = findViewById<SwitchMaterial>(R.id.switch_instagram)
        val youtubeSwitch = findViewById<SwitchMaterial>(R.id.switch_youtube)
        val tiktokSwitch = findViewById<SwitchMaterial>(R.id.switch_tiktok)
        val settingsButton = findViewById<Button>(R.id.button_open_settings)

        instagramSwitch.isChecked = prefs.getBoolean("block_instagram", false)
        youtubeSwitch.isChecked = prefs.getBoolean("block_youtube", false)
        tiktokSwitch.isChecked = prefs.getBoolean("block_tiktok", false)

        instagramSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("block_instagram", isChecked).apply()
        }
        youtubeSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("block_youtube", isChecked).apply()
        }
        tiktokSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("block_tiktok", isChecked).apply()
        }

        settingsButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }
    }
}
