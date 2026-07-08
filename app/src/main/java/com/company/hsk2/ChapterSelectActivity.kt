package com.company.hsk2

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class ChapterSelectActivity : AppCompatActivity() {

    data class ChapterData(val titleEng: String, val titleChi: String)

    private val hsk1Chapters = listOf(
        ChapterData("Hello", "你好"),
        ChapterData("Thank you", "谢谢你"),
        ChapterData("What's your name?", "你叫什么名字"),
        ChapterData("She is my Chinese teacher", "她是我的汉语老师"),
        ChapterData("Her daughter is 20 this year", "她女儿今年二十岁"),
        ChapterData("I can speak Chinese", "我会说汉语"),
        ChapterData("What's the date today?", "今天几号"),
        ChapterData("I'd like some tea", "我想喝茶"),
        ChapterData("Where does your son work?", "你儿子在哪儿工作"),
        ChapterData("Can I sit here?", "我能坐这儿吗"),
        ChapterData("What's the time now?", "现在几点"),
        ChapterData("What will the weather be like tomorrow?", "明天天气怎么样"),
        ChapterData("He is feeding on medicine", "他在吃药呢"),
        ChapterData("She has bought a lot of clothes", "她买了不少衣服"),
        ChapterData("I came by taxi", "我是坐出租车来的")
    )

    private val hsk2Chapters = listOf(
        ChapterData("September is the best time to visit Beijing", "九月去北京旅游最好"),
        ChapterData("I get up at six every day", "我每天六点起床"),
        ChapterData("The red one on the left is mine", "左边那个红色的是我的"),
        ChapterData("He recommended me for this job", "这个工作是他帮我介绍的"),
        ChapterData("Just buy this one", "就买这件吧"),
        ChapterData("Why don't you eat more", "你怎么不吃了"),
        ChapterData("Is your home far from the company", "你家离公司远吗"),
        ChapterData("Let me think about it and then tell you", "让我想想再告诉你"),
        ChapterData("There were too many questions, I didn't finish", "题太多，我没做完"),
        ChapterData("Stop looking, the phone is on the table", "别找了，手机在桌子上呢"),
        ChapterData("He is three years older than me", "他比我大三岁"),
        ChapterData("You wear too little", "你穿得太少了"),
        ChapterData("The door is open", "门开着呢"),
        ChapterData("Have you seen that movie", "你看过那个电影吗"),
        ChapterData("The New Year is coming", "新年就要到了")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chapter_select)

        // 1. Setup Video Background
        setupVideoBackground()

        // 2. Data Logic
        val hskLevel = intent.getIntExtra("HSK_LEVEL", 2)
        findViewById<TextView>(R.id.tvHeaderTitle).text = "HSK $hskLevel Chapters"
        val container = findViewById<LinearLayout>(R.id.chapterContainer)
        val chaptersToShow = if (hskLevel == 1) hsk1Chapters else hsk2Chapters

        // 3. UI Generation
        chaptersToShow.forEachIndexed { index, chapter ->
            val cardView = CardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, if (index == 0) 24 else 12, 0, 0) }
                radius = 12f * resources.displayMetrics.density
                cardElevation = 0f
                setCardBackgroundColor(0xB01C1C1E.toInt()) // Semi-transparent
                isClickable = true

                // Ripple Effect
                val attrs = intArrayOf(android.R.attr.selectableItemBackground)
                val typedArray = context.obtainStyledAttributes(attrs)
                foreground = typedArray.getDrawable(0)
                typedArray.recycle()
            }

            val innerLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val p = (16 * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
            }

            innerLayout.addView(TextView(this).apply {
                text = "Chapter ${index + 1}"
                setTextColor(Color.WHITE)
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            innerLayout.addView(TextView(this).apply {
                text = chapter.titleEng
                setTextColor(0xFF0A84FF.toInt())
                textSize = 13f
            })
            innerLayout.addView(TextView(this).apply {
                text = chapter.titleChi
                setTextColor(0xFF8E8E93.toInt())
                textSize = 14f
            })

            cardView.addView(innerLayout)
            cardView.setOnClickListener { launchViewer(hskLevel, index + 1) }
            container.addView(cardView)
        }
    }

    private fun setupVideoBackground() {
        val videoView = findViewById<FixedVideoView>(R.id.videoBackground)

        // Check if the current theme is night mode
        val isNightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

        // Select the video based on the mode
        val videoRes = if (isNightMode) R.raw.background_night else R.raw.background_day

        val videoPath = "android.resource://$packageName/$videoRes"
        videoView.setVideoPath(videoPath)

        videoView.setOnPreparedListener { mediaPlayer ->
            mediaPlayer.isLooping = true
            videoView.start()
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<FixedVideoView>(R.id.videoBackground).start()
    }

    private fun launchViewer(hskLevel: Int, chapterNum: Int) {
        val intent = Intent(this, DialogViewActivity::class.java).apply {
            putExtra("HSK_LEVEL", hskLevel)
            putExtra("CHAPTER_NUM", chapterNum)
        }
        startActivity(intent)
    }
}