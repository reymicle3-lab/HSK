package com.company.hsk2

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import java.util.Locale

/**
 * Listening quiz: plays a Chinese line via TTS, user picks the matching
 * English translation out of 4 choices.
 *
 * Question content comes from DialogRepository (assets/dialogs.json) —
 * the same dialogue data shown in DialogViewActivity. There is no separate
 * hardcoded word list here anymore.
 */
class ListeningActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    data class SentenceItem(
        val hanzi: String,
        val pinyin: String,
        val english: String,
        val chapterKey: String
    )

    data class Question(
        val audioText: String,
        val displayQuestion: String,
        val options: List<String>,
        val correctIndex: Int,
        val hintText: String
    )

    private lateinit var tts: TextToSpeech
    private var isTtsReady = false

    private lateinit var btnSettings: ImageView
    private lateinit var btnPlayAudio: CardView
    private lateinit var tvQuestionText: TextView
    private lateinit var btnShowHint: Button

    private lateinit var cardA: CardView
    private lateinit var cardB: CardView
    private lateinit var cardC: CardView
    private lateinit var cardD: CardView

    private lateinit var tvA: TextView
    private lateinit var tvB: TextView
    private lateinit var tvC: TextView
    private lateinit var tvD: TextView

    private val PREFS_NAME = "ListeningPrefs"
    private val KEY_DIFFICULTY = "difficulty"
    private val KEY_SPEED = "speed"
    private val KEY_VOICE = "voice"
    private val KEY_CHAPTERS = "selected_chapters"

    private var activeQuestion: Question? = null
    private var hasAnsweredCorrectly = false

    private val sentenceRotationQueue = ArrayList<SentenceItem>()

    // Loaded once from assets/dialogs.json via DialogRepository.
    private val allSentences: List<SentenceItem> by lazy {
        DialogRepository.loadAllLines(this).map {
            SentenceItem(it.hanzi, it.pinyin, it.english, it.chapterKey)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_listening)

        tts = TextToSpeech(this, this)

        btnSettings = findViewById(R.id.btnSettings)
        btnPlayAudio = findViewById(R.id.btnPlayAudio)
        tvQuestionText = findViewById(R.id.tvQuestionText)

        cardA = findViewById(R.id.cardOptionA)
        cardB = findViewById(R.id.cardOptionB)
        cardC = findViewById(R.id.cardOptionC)
        cardD = findViewById(R.id.cardOptionD)

        tvA = findViewById(R.id.tvOptionA)
        tvB = findViewById(R.id.tvOptionB)
        tvC = findViewById(R.id.tvOptionC)
        tvD = findViewById(R.id.tvOptionD)

        setupHintButton()

        btnSettings.setOnClickListener { showSettingsDialog() }
        btnPlayAudio.setOnClickListener { playCurrentAudio() }

        setupSelectionListeners()
        generateRandomQuestion(autoPlay = false)
    }

    private fun setupHintButton() {
        btnShowHint = Button(this).apply {
            text = "💡 Show Hint (Pinyin)"
            setTextColor(Color.parseColor("#AAB0B6"))
            setBackgroundColor(Color.TRANSPARENT)
            textSize = 14f
            isAllCaps = false
            setOnClickListener {
                activeQuestion?.let { q ->
                    Toast.makeText(this@ListeningActivity, q.hintText, Toast.LENGTH_LONG).show()
                }
            }
        }

        val rootLayout = btnPlayAudio.parent as? LinearLayout
        val index = rootLayout?.indexOfChild(btnPlayAudio) ?: -1
        if (rootLayout != null && index != -1) {
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = 15
            }
            rootLayout.addView(btnShowHint, index + 1, params)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.SIMPLIFIED_CHINESE
            isTtsReady = true
            applySystemSpeechSettings()
        }
    }

    private fun clearQueuePool() {
        sentenceRotationQueue.clear()
    }

    private fun generateRandomQuestion(autoPlay: Boolean) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val difficulty = prefs.getString(KEY_DIFFICULTY, "Easy") ?: "Easy"
        val selectedChapters = prefs.getStringSet(KEY_CHAPTERS, emptySet()) ?: emptySet()

        if (sentenceRotationQueue.isEmpty()) {
            val pool = allSentences.filter { item ->
                selectedChapters.isEmpty() || selectedChapters.contains(item.chapterKey)
            }

            if (pool.isEmpty()) {
                tvQuestionText.text = "No sentences found for selected configuration filters!"
                tvA.text = ""; tvB.text = ""; tvC.text = ""; tvD.text = ""
                return
            }

            sentenceRotationQueue.addAll(pool.shuffled())
        }

        val currentTargetItem = sentenceRotationQueue.removeAt(0)
        hasAnsweredCorrectly = false
        resetCardBackgrounds()

        val wrongChoicesPool = allSentences.filter { it.english != currentTargetItem.english }.shuffled()
        val correctString = currentTargetItem.english
        val wrongChoices = wrongChoicesPool.take(3).map { it.english }
        val choices = (listOf(correctString) + wrongChoices).shuffled()

        val promptText = when (difficulty) {
            "Easy" -> "Listen and choose the matching English translation:"
            "Medium" -> "Select the matching translation of the sentence line:"
            else -> "Listen to the dialogue line and choose the matching English response:"
        }

        activeQuestion = Question(
            audioText = currentTargetItem.hanzi,
            displayQuestion = promptText,
            options = choices,
            correctIndex = choices.indexOf(correctString),
            hintText = "Spoken: ${currentTargetItem.hanzi}\n[${currentTargetItem.pinyin}]"
        )

        activeQuestion?.let {
            tvQuestionText.text = it.displayQuestion
            tvA.text = "A. ${it.options[0]}"
            tvB.text = "B. ${it.options[1]}"
            tvC.text = "C. ${it.options[2]}"
            tvD.text = "D. ${it.options[3]}"
        }

        if (autoPlay) {
            Handler(Looper.getMainLooper()).postDelayed({
                playCurrentAudio()
            }, 300)
        }
    }

    private fun playCurrentAudio() {
        if (!isTtsReady || activeQuestion == null) return
        applySystemSpeechSettings()
        tts.speak(activeQuestion?.audioText, TextToSpeech.QUEUE_FLUSH, null, "ListeningPracticeUID")
    }

    private fun applySystemSpeechSettings() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val speedProgress = prefs.getInt(KEY_SPEED, 50)
        tts.setSpeechRate(0.5f + (speedProgress / 100f) * 1.5f)

        val voicePref = prefs.getString(KEY_VOICE, "Voice I") ?: "Voice I"
        val availableVoices = tts.voices

        if (!availableVoices.isNullOrEmpty()) {
            val chineseVoices = availableVoices.filter {
                it.locale.language.startsWith("zh") || it.locale.language.startsWith("cmn")
            }.sortedBy { it.name }

            if (chineseVoices.isNotEmpty()) {
                val idx = when (voicePref) {
                    "Voice I" -> 0
                    "Voice II" -> 1
                    "Voice III" -> 2
                    "Voice IV" -> 3
                    else -> 0
                }
                tts.voice = chineseVoices[if (idx < chineseVoices.size) idx else 0]
            }
        }
    }

    private fun setupSelectionListeners() {
        val clickListener = { index: Int, card: CardView ->
            activeQuestion?.let { q ->
                if (!hasAnsweredCorrectly) {
                    if (index == q.correctIndex) {
                        card.setCardBackgroundColor(Color.parseColor("#30D158"))
                        hasAnsweredCorrectly = true

                        Handler(Looper.getMainLooper()).postDelayed({
                            generateRandomQuestion(autoPlay = true)
                        }, 1200)
                    } else {
                        card.setCardBackgroundColor(Color.parseColor("#FF453A"))
                    }
                }
            }
        }
        cardA.setOnClickListener { clickListener(0, cardA) }
        cardB.setOnClickListener { clickListener(1, cardB) }
        cardC.setOnClickListener { clickListener(2, cardC) }
        cardD.setOnClickListener { clickListener(3, cardD) }
    }

    private fun resetCardBackgrounds() {
        val baseColor = Color.parseColor("#1C1C1E")
        cardA.setCardBackgroundColor(baseColor)
        cardB.setCardBackgroundColor(baseColor)
        cardC.setCardBackgroundColor(baseColor)
        cardD.setCardBackgroundColor(baseColor)
    }

    private fun showSettingsDialog() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val builder = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        builder.setTitle("Practice Setup Configuration")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 30, 40, 30)
        }

        val tvDiff = TextView(this).apply { text = "Difficulty Level:"; setTextColor(Color.WHITE) }
        val spinDiff = Spinner(this)
        val diffAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("Easy", "Medium", "Hard"))
        spinDiff.adapter = diffAdapter
        spinDiff.setSelection(diffAdapter.getPosition(prefs.getString(KEY_DIFFICULTY, "Easy")))

        val tvSpeed = TextView(this).apply { text = "Voice Speech Speed:"; setTextColor(Color.WHITE); setPadding(0, 20, 0, 5) }
        val seekSpeed = SeekBar(this).apply { max = 100; progress = prefs.getInt(KEY_SPEED, 50) }

        val tvVoice = TextView(this).apply { text = "Preferred Speaker Voice:"; setTextColor(Color.WHITE); setPadding(0, 20, 0, 5) }
        val spinVoice = Spinner(this)
        val voiceAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("Voice I", "Voice II", "Voice III", "Voice IV"))
        spinVoice.adapter = voiceAdapter
        spinVoice.setSelection(voiceAdapter.getPosition(prefs.getString(KEY_VOICE, "Voice I")))

        val tvChapters = TextView(this).apply {
            text = "Include Chapters Selection:"
            setTextColor(Color.WHITE)
            setPadding(0, 30, 0, 10)
            setTypeface(null, Typeface.BOLD)
        }

        val scrollChapterView = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 350) }
        val chaptersCheckContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val savedChapters = prefs.getStringSet(KEY_CHAPTERS, emptySet()) ?: emptySet()
        val checkBoxMap = HashMap<String, CheckBox>()

        for (lvl in 1..2) {
            for (ch in 1..15) {
                val keyId = "hsk${lvl} ch.$ch"
                val cb = CheckBox(this).apply {
                    text = "HSK $lvl - Chapter $ch"
                    setTextColor(Color.LTGRAY)
                    isChecked = savedChapters.contains(keyId)
                }
                checkBoxMap[keyId] = cb
                chaptersCheckContainer.addView(cb)
            }
        }
        scrollChapterView.addView(chaptersCheckContainer)

        mainContainer.addView(tvDiff)
        mainContainer.addView(spinDiff)
        mainContainer.addView(tvSpeed)
        mainContainer.addView(seekSpeed)
        mainContainer.addView(tvVoice)
        mainContainer.addView(spinVoice)
        mainContainer.addView(tvChapters)
        mainContainer.addView(scrollChapterView)

        builder.setView(mainContainer)
        builder.setPositiveButton("Apply Changes") { dialog, _ ->
            val updatedChapters = HashSet<String>()
            for ((key, cb) in checkBoxMap) {
                if (cb.isChecked) updatedChapters.add(key)
            }

            prefs.edit().apply {
                putString(KEY_DIFFICULTY, spinDiff.selectedItem.toString())
                putInt(KEY_SPEED, seekSpeed.progress)
                putString(KEY_VOICE, spinVoice.selectedItem.toString())
                putStringSet(KEY_CHAPTERS, updatedChapters)
                apply()
            }

            Toast.makeText(this, "Settings Applied Successfully!", Toast.LENGTH_SHORT).show()

            clearQueuePool()
            generateRandomQuestion(autoPlay = false)
            dialog.dismiss()
        }
        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
        builder.show()
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
