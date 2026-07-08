package com.company.hsk2

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.cardview.widget.CardView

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

        findViewById<ImageButton>(R.id.btnThemeToggle).setOnClickListener {
            val nextNight = AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_YES
            prefs.edit().putBoolean("night", nextNight).apply()
            recreate()
        }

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
        findViewById<ImageButton>(R.id.btnWriting).setOnClickListener {
            startActivity(Intent(this, WritingActivity::class.java))
        }
    }
}