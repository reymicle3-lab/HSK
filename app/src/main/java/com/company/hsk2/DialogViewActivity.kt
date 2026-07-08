package com.company.hsk2

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.button.MaterialButton
import java.util.Locale
import android.graphics.Color
import android.text.style.ForegroundColorSpan

class DialogViewActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private enum class SpeechState { STOPPED, PLAYING, PAUSED }

    private lateinit var tts: TextToSpeech
    private lateinit var sbSpeechSpeed: SeekBar
    private lateinit var btnSpeak: ImageButton

    private val currentDialogLines = mutableListOf<String>()
    private var currentSpeechIndex = 0
    private var speechState = SpeechState.STOPPED

    private var chapterDialogs: List<DialogEntry> = emptyList()
    private var bubbleOnLeft = true

    private val hsk1ChapterPinyinMap = mapOf(
        1 to "Nǐ hǎo",
        2 to "Xièxie nǐ",
        3 to "Nǐ jiào shénme míngzi",
        4 to "Tā shì wǒ de Hànyǔ lǎoshī",
        5 to "Tā nǚ'ér jīnnián èrshí suì",
        6 to "Wǒ huì shuō Hànyǔ",
        7 to "Jīntiān jǐ hào",
        8 to "Wǒ xiǎng hē chá",
        9 to "Nǐ érzi zài nǎr gōngzuò",
        10 to "Wǒ néng zuò zhèr ma",
        11 to "Xiànzài jǐ diǎn",
        12 to "Míngtiān tiānqì zěnmeyàng",
        13 to "Tā zài chī yào ne",
        14 to "Tā mǎile bùshǎo yīfu",
        15 to "Wǒ shì zuò chūzūchē lái de"
    )

    private val hsk2ChapterPinyinMap = mapOf(
        1 to "Jiǔyuè qù Běijīng lǚyóu zuì hǎo",
        2 to "Wǒ měitiān liù diǎn qǐchuáng",
        3 to "Zuǒbian nàge hóngsè de shì wǒ de",
        4 to "Zhège gōngzuò shì tā bāng wǒ jièshào de",
        5 to "Jiù mǎi zhè jiàn ba",
        6 to "Nǐ zěnme bù chī le",
        7 to "Nǐ jiā lí gōngsī yuǎn ma",
        8 to "Ràng wǒ xiǎngxiang zài gàosu nǐ",
        9 to "Tí tài duō, wǒ méi zuòwán",
        10 to "Bié zhǎo le, shǒujī zài zhuōzi shang ne",
        11 to "Tā bǐ wǒ dà sān suì",
        12 to "Nǐ chuān de tài shǎo le",
        13 to "Mén kāi zhe ne",
        14 to "Nǐ kànguo nàge diànyǐng ma",
        15 to "Xīnnián jiùyào dào le"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dialog_view)

        tts = TextToSpeech(this, this)
        tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                runOnUiThread {
                    if (speechState == SpeechState.PLAYING) {
                        speakNextLine()
                    }
                }
            }

            override fun onError(utteranceId: String?) {}
        })

        setupVideoBackground()

        val tvTitle = findViewById<TextView>(R.id.tvDisplayChapterTitle)
        btnSpeak = findViewById(R.id.btnSpeakDialog)
        sbSpeechSpeed = findViewById(R.id.sbSpeechSpeed)

        btnSpeak.setOnClickListener { handleSpeechControlClick() }

        val hskLevel = intent.getIntExtra("HSK_LEVEL", 2)
        val chapterNum = intent.getIntExtra("CHAPTER_NUM", 1)

        val root = DialogRepository.loadRoot(this)
        val levelChapters = if (hskLevel == 1) root.hsk1 else root.hsk2
        val chapter = levelChapters.firstOrNull { it.chapter == chapterNum }

        chapterDialogs = chapter?.dialogs ?: emptyList()

        setStyledChapterTitle(
            tvTitle = tvTitle,
            chapterNum = chapterNum,
            isHsk1 = hskLevel == 1
        )

        val buttonContainer = findViewById<FlexboxLayout>(R.id.chapterButtonsContainer)
        buttonContainer.removeAllViews()

        for (i in chapterDialogs.indices) {
            val width = (80 * resources.displayMetrics.density).toInt()
            val height = (50 * resources.displayMetrics.density).toInt()

            val btn = MaterialButton(this).apply {
                text = "Dialog ${i + 1}"
                layoutParams = FlexboxLayout.LayoutParams(width, height).apply {
                    setMargins(8, 8, 8, 8)
                }
                cornerRadius = 18
                isAllCaps = false
                textSize = 13f
                setPadding(20, 0, 20, 0)
                setBackgroundColor(0x66FFFFFF)
                setTextColor(0xFFFFFFFF.toInt())
                setOnClickListener { showDialogContent(i) }
            }
            buttonContainer.addView(btn)
        }

        if (chapterDialogs.isNotEmpty()) {
            showDialogContent(0)
        }
    }

    private fun setupVideoBackground() {
        val videoView = findViewById<com.company.hsk2.FixedVideoView>(R.id.videoBackground)

        val isNightMode =
            (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES

        val videoRes = if (isNightMode) R.raw.background_night else R.raw.background_day
        val videoPath = "android.resource://$packageName/$videoRes"
        videoView.setVideoPath(videoPath)

        videoView.setOnPreparedListener { mediaPlayer ->
            mediaPlayer.isLooping = true
            videoView.start()
        }
    }

    private fun setStyledChapterTitle(
        tvTitle: TextView,
        chapterNum: Int,
        isHsk1: Boolean
    ) {
        val chapterLabel = "Chapter $chapterNum:"
        val pinyin = if (isHsk1) {
            hsk1ChapterPinyinMap[chapterNum].orEmpty()
        } else {
            hsk2ChapterPinyinMap[chapterNum].orEmpty()
        }

        val english = if (isHsk1) {
            when (chapterNum) {
                1 -> "Hello"
                2 -> "Thank you"
                3 -> "What's your name?"
                4 -> "She is my Chinese teacher"
                5 -> "Her daughter is 20 this year"
                6 -> "I can speak Chinese"
                7 -> "What's the date today?"
                8 -> "I'd like some tea"
                9 -> "Where does your son work?"
                10 -> "Can I sit here?"
                11 -> "What time is it now?"
                12 -> "What will the weather be like tomorrow?"
                13 -> "He is taking medicine"
                14 -> "She has bought quite a few clothes"
                15 -> "I came by taxi"
                else -> ""
            }
        } else {
            when (chapterNum) {
                1 -> "September is the best time to visit Beijing"
                2 -> "I get up at six every day"
                3 -> "The red one on the left is mine"
                4 -> "He recommended me for this job"
                5 -> "Just buy this one"
                6 -> "Why don't you eat anymore?"
                7 -> "Is your house far from the company?"
                8 -> "Let me think about it and then tell you"
                9 -> "There were too many questions, I didn't finish them all"
                10 -> "Stop looking for it, the phone is on the table"
                11 -> "He is three years older than me"
                12 -> "You are wearing too little"
                13 -> "The door is open"
                14 -> "Have you seen that movie?"
                15 -> "The New Year is coming"
                else -> ""
            }
        }

        val chinese = if (isHsk1) {
            when (chapterNum) {
                1 -> "你好"
                2 -> "谢谢你"
                3 -> "你叫什么名字"
                4 -> "她是我的汉语老师"
                5 -> "她女儿今年二十岁"
                6 -> "我会说汉语"
                7 -> "今天几号"
                8 -> "我想喝茶"
                9 -> "你儿子在哪儿工作"
                10 -> "我能坐这儿吗"
                11 -> "现在几点"
                12 -> "明天天气怎么样"
                13 -> "他在吃药呢"
                14 -> "她买了不少衣服"
                15 -> "我是坐出租车来的"
                else -> ""
            }
        } else {
            when (chapterNum) {
                1 -> "九月去北京旅游最好"
                2 -> "我每天六点起床"
                3 -> "左边那个红色的是我的"
                4 -> "这个工作是他帮我介绍的"
                5 -> "就买这件吧"
                6 -> "你怎么不吃了"
                7 -> "你家离公司远吗"
                8 -> "让我想想再告诉你"
                9 -> "题太多，我没做完"
                10 -> "别找了，手机在桌子上呢"
                11 -> "他比我大三岁"
                12 -> "你穿得太少了"
                13 -> "门开着呢"
                14 -> "你看过那个电影吗"
                15 -> "新年就要到了"
                else -> ""
            }
        }

        val builder = SpannableStringBuilder()
        builder.append(chapterLabel)

        // Pinyin text formatting (Largest, Green)
        if (pinyin.isNotBlank()) {
            builder.append("\n")
            val start = builder.length
            builder.append(pinyin)
            builder.setSpan(
                RelativeSizeSpan(1.2f),
                start,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            builder.setSpan(
                ForegroundColorSpan(Color.parseColor("#4CAF50")),
                start,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        // English text formatting (Smaller)
        if (english.isNotBlank()) {
            builder.append("\n")
            val start = builder.length
            builder.append(english)
            builder.setSpan(
                RelativeSizeSpan(0.85f),
                start,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        // Chinese text formatting (Smaller, matching English size)
        if (chinese.isNotBlank()) {
            builder.append("\n")
            val start = builder.length
            builder.append(chinese)
            builder.setSpan(
                RelativeSizeSpan(0.85f),
                start,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        tvTitle.text = builder
    }


    private fun showDialogContent(dialogIndex: Int) {
        val container = findViewById<LinearLayout>(R.id.dialogContainer)
        container.removeAllViews()
        currentDialogLines.clear()
        bubbleOnLeft = true

        val dialog = chapterDialogs.getOrNull(dialogIndex) ?: return

        for (exchange in dialog.exchanges) {
            currentDialogLines.add(exchange.pinyin)
            currentDialogLines.add(exchange.english)
            currentDialogLines.add(exchange.hanzi)

            addChatBubble(
                parent = container,
                speaker = exchange.speaker,
                pinyin = exchange.pinyin,
                english = exchange.english,
                chinese = exchange.hanzi,
                alignLeft = bubbleOnLeft
            )

            bubbleOnLeft = !bubbleOnLeft
        }
    }

    private fun addChatBubble(
        parent: LinearLayout,
        speaker: String,
        pinyin: String,
        english: String,
        chinese: String,
        alignLeft: Boolean
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
            gravity = if (alignLeft) Gravity.START else Gravity.END
        }

        val avatar = android.widget.ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(88, 88).apply {
                marginEnd = 12
            }
            scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            setImageResource(if (speaker == "A") R.drawable.avatar_a else R.drawable.avatar_b)
            elevation = 8f
            translationZ = 8f
        }

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                if (alignLeft) marginEnd = 64 else marginStart = 64
            }
            setPadding(28, 20, 28, 20)
            setBackgroundResource(if (alignLeft) R.drawable.bubble_gray else R.drawable.bubble_blue)
        }

        val limit = (resources.displayMetrics.widthPixels * 0.62f).toInt()

        val tvPinyin = TextView(this).apply {
            text = pinyin
            setTextColor(0xFF3B82F6.toInt())
            textSize = 15f
            maxWidth = limit
        }

        val tvEnglish = TextView(this).apply {
            text = english
            setTextColor(0xFF9CA3AF.toInt())
            textSize = 15f
            maxWidth = limit
        }

        val tvChinese = TextView(this).apply {
            text = chinese
            setTextColor(0xFF9CA3AF.toInt())
            textSize = 15f
            maxWidth = limit
        }

        bubble.addView(tvPinyin)
        bubble.addView(tvEnglish)
        bubble.addView(tvChinese)

        if (alignLeft) {
            row.addView(avatar)
            row.addView(bubble)
        } else {
            row.addView(bubble)
            row.addView(avatar)
        }

        parent.addView(row)
    }

    private fun handleSpeechControlClick() {
        if (currentDialogLines.isEmpty()) return

        when (speechState) {
            SpeechState.STOPPED -> {
                speechState = SpeechState.PLAYING
                btnSpeak.setImageResource(R.drawable.ic_pause)
                currentSpeechIndex = 0
                updateSpeechRate()
                speakNextLine()
            }

            SpeechState.PLAYING -> {
                speechState = SpeechState.PAUSED
                btnSpeak.setImageResource(R.drawable.ic_play)
                tts.stop()
            }

            SpeechState.PAUSED -> {
                speechState = SpeechState.PLAYING
                btnSpeak.setImageResource(R.drawable.ic_pause)
                updateSpeechRate()
                speakNextLine()
            }
        }
    }

    private fun updateSpeechRate() {
        val speedRate = sbSpeechSpeed.progress / 10f
        val cleanSpeed = if (speedRate < 0.2f) 0.2f else speedRate
        tts.setSpeechRate(cleanSpeed)
    }

    private fun speakNextLine() {
        if (currentSpeechIndex >= currentDialogLines.size) {
            speechState = SpeechState.STOPPED
            btnSpeak.setImageResource(R.drawable.ic_play)
            currentSpeechIndex = 0
            return
        }

        val lineInGroup = currentSpeechIndex % 3
        val currentLine = currentDialogLines[currentSpeechIndex]

        when (lineInGroup) {
            0 -> {
                tts.setLanguage(Locale.CHINESE)
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "PINYIN_$currentSpeechIndex")
                }
                tts.speak(currentLine, TextToSpeech.QUEUE_FLUSH, params, "PINYIN_$currentSpeechIndex")
            }

            1 -> {
                tts.setLanguage(Locale.US)
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "ENGLISH_$currentSpeechIndex")
                }
                tts.speak(currentLine, TextToSpeech.QUEUE_FLUSH, params, "ENGLISH_$currentSpeechIndex")
            }

            2 -> {
                tts.setLanguage(Locale.CHINESE)
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "CHINESE_$currentSpeechIndex")
                }
                tts.speak(currentLine, TextToSpeech.QUEUE_FLUSH, params, "CHINESE_$currentSpeechIndex")
            }
        }

        currentSpeechIndex++
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(Locale.CHINESE)
        } else {
            Toast.makeText(this, "TTS Initialization Failed!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}