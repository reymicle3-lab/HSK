package com.company.hsk2

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("theme", Context.MODE_PRIVATE)
        val isNight = prefs.getBoolean("night", true)
        AppCompatDelegate.setDefaultNightMode(if (isNight) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)

        setContentView(R.layout.activity_main)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        val videoView = findViewById<FixedVideoView>(R.id.videoBackground)
        val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val videoRes = if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) R.raw.background_night else R.raw.background_day

        videoView.setVideoURI(Uri.parse("android.resource://$packageName/$videoRes"))
        videoView.setOnPreparedListener { mp ->
            mp.isLooping = true
            mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
            mp.start()
        }

        // Drawer Setup
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawerLayout)
        drawerLayout.setScrimColor(Color.TRANSPARENT) // Keeps video visible under glass panel

        findViewById<ImageButton>(R.id.btnMenu).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<ImageButton>(R.id.btnThemeToggle).setOnClickListener {
            val nextNight = AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_YES
            prefs.edit().putBoolean("night", nextNight).apply()
            recreate()
        }

        findViewById<TextView>(R.id.btnSettings).setOnClickListener {
            // Target settings activity here later
        }

        // --- Personalization Feature Logic ---
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val userPrefs = getSharedPreferences("user_profile", Context.MODE_PRIVATE)
        val userName = userPrefs.getString("user_name", null)

        if (userName == null) {
            // First time installation layout behavior
            showFirstTimeNameDialog(userPrefs, tvWelcome)
        } else {
            // Subsequent launches setup text (Name forced to uppercase)
            tvWelcome.text = "Welcome, ${userName.uppercase()}!"
        }

        // Main Navigation Content Actions
        findViewById<ImageButton>(R.id.btnDialogHsk1).setOnClickListener {
            startActivity(Intent(this, ChapterSelectActivity::class.java).putExtra("HSK_LEVEL", 1))
        }
        findViewById<ImageButton>(R.id.btnDialogHsk2).setOnClickListener {
            startActivity(Intent(this, ChapterSelectActivity::class.java).putExtra("HSK_LEVEL", 2))
        }
        findViewById<ImageButton>(R.id.btnDictionary).setOnClickListener {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }
        findViewById<ImageButton>(R.id.btnListening).setOnClickListener {
            startActivity(Intent(this, ListeningActivity::class.java))
        }
        findViewById<ImageButton>(R.id.btnSpeaking).setOnClickListener { }
        findViewById<ImageButton>(R.id.btnWriting).setOnClickListener {
            startActivity(Intent(this, WritingActivity::class.java))
        }
    }

    private fun showFirstTimeNameDialog(userPrefs: SharedPreferences, tvWelcome: TextView) {
        val inputField = EditText(this).apply {
            hint = "Your name"
            maxLines = 1
            isSingleLine = true
        }

        val container = FrameLayout(this)
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = 64
            rightMargin = 64
            topMargin = 16
            bottomMargin = 16
        }
        inputField.layoutParams = params
        container.addView(inputField)

        AlertDialog.Builder(this)
            .setTitle("Welcome!")
            .setMessage("What is your name?")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("Get Started") { dialog, _ ->
                val enteredName = inputField.text.toString().trim()
                val finalName = if (enteredName.isNotEmpty()) enteredName else "Explorer"

                // Save name to device storage locally
                userPrefs.edit().putString("user_name", finalName).apply()

                // Dynamically update view state with uppercase name
                tvWelcome.text = "Welcome, ${finalName.uppercase()}!"
                dialog.dismiss()
            }
            .show()
    }
}