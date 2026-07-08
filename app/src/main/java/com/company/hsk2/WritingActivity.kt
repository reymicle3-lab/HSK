package com.company.hsk2

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

/**
 * Writing practice with 4 difficulty modes. All content is sourced from
 * DialogRepository (assets/dialogs.json) — the same dialogues shown in
 * DialogViewActivity. There is no separate hardcoded word/sentence list here.
 */
class WritingActivity : AppCompatActivity() {

    data class WritingQuestion(
        val promptTitle: String,
        val displayPrompt: String,
        val correctAnswer: String,
        val hintText: String
    )

    private lateinit var btnSettings: ImageView
    private lateinit var tvPromptTitle: TextView
    private lateinit var tvDisplayPrompt: TextView
    private lateinit var etAnswerInput: EditText
    private lateinit var btnClearInput: Button
    private lateinit var btnSubmitAnswer: Button
    private lateinit var btnShowHint: Button

    private lateinit var llMediumButtonsContainer: LinearLayout

    private val PREFS_NAME = "WritingPrefs"
    private val KEY_DIFFICULTY = "difficulty_writing"
    private val KEY_CHAPTERS = "selected_chapters_writing"
    private val KEY_IGNORE_TONES = "ignore_tones_writing"

    private var activeQuestion: WritingQuestion? = null
    private val questionRotationQueue = mutableListOf<DialogLine>()

    // ---- Shared dialog data, loaded once from assets/dialogs.json ----
    private val allLines: List<DialogLine> by lazy { DialogRepository.loadAllLines(this) }
    private val allPairs: List<DialogPair> by lazy { DialogRepository.loadAllPairs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildProgrammaticUI()

        btnSettings.setOnClickListener { showSettingsDialog() }
        btnSubmitAnswer.setOnClickListener { verifySubmittedAnswer() }

        generateWritingQuestion()
    }

    private fun generateWritingQuestion() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val difficulty = prefs.getString(KEY_DIFFICULTY, "Easy") ?: "Easy"
        val selectedChapters = prefs.getStringSet(KEY_CHAPTERS, emptySet()) ?: emptySet()

        llMediumButtonsContainer.removeAllViews()
        etAnswerInput.isEnabled = true

        fun matchesChapter(chapterKey: String) =
            selectedChapters.isEmpty() || selectedChapters.contains(chapterKey)

        when (difficulty) {
            "Medium" -> {
                if (questionRotationQueue.isEmpty()) {
                    val targetedList = allLines.filter { matchesChapter(it.chapterKey) }.shuffled()

                    if (targetedList.isEmpty()) {
                        tvPromptTitle.text = "Configuration Warning"
                        tvDisplayPrompt.text = "No dialog sentences match your chapter filters!"
                        return
                    }
                    questionRotationQueue.addAll(targetedList)
                }

                val lineItem = questionRotationQueue.removeAt(0)
                etAnswerInput.text.clear()
                etAnswerInput.isEnabled = false
                etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

                activeQuestion = WritingQuestion(
                    promptTitle = "Arrange the parts in the correct order to form the sentence:",
                    displayPrompt = lineItem.english,
                    correctAnswer = lineItem.pinyin.trim(),
                    hintText = lineItem.pinyin.trim()
                )

                llMediumButtonsContainer.removeAllViews()

                val allWords = lineItem.pinyin.toLowerCase(java.util.Locale.ROOT).split(" ")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val sentenceParts = mutableListOf<String>()
                val totalWords = allWords.size

                if (totalWords <= 4) {
                    sentenceParts.addAll(allWords)
                } else {
                    val baseSize = totalWords / 4
                    val extraWords = totalWords % 4
                    var currentWordIndex = 0

                    for (i in 0 until 4) {
                        val wordsInThisChunk = baseSize + (if (i < extraWords) 1 else 0)
                        val chunkWords = allWords.subList(currentWordIndex, currentWordIndex + wordsInThisChunk)
                        sentenceParts.add(chunkWords.joinToString(" "))
                        currentWordIndex += wordsInThisChunk
                    }
                }

                val cleanedSentenceParts = sentenceParts.map { chunk ->
                    chunk.replace("[.,?!。？！]".toRegex(), "").trim()
                }

                val shuffledParts = cleanedSentenceParts.shuffled()

                for (part in shuffledParts) {
                    val partBtn = Button(this).apply {
                        text = part
                        setTextColor(Color.WHITE)
                        setBackgroundColor(Color.parseColor("#3A3A3C"))
                        textSize = 15f
                        isAllCaps = false
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            setMargins(10, 0, 10, 0)
                        }
                        setOnClickListener {
                            val currentText = etAnswerInput.text.toString()
                            if (currentText.isEmpty()) {
                                etAnswerInput.setText(text.toString())
                            } else {
                                etAnswerInput.setText("$currentText ${text.toString()}")
                            }
                            isEnabled = false
                            setBackgroundColor(Color.parseColor("#1C1C1E"))
                        }
                    }
                    llMediumButtonsContainer.addView(partBtn)
                }
            }

            "Hard" -> {
                val targetedPairs = allPairs.filter { matchesChapter(it.chapterKey) }
                if (targetedPairs.isEmpty()) {
                    tvPromptTitle.text = "Configuration Warning"
                    tvDisplayPrompt.text = "No dialog pairs match your chapter filters!"
                    return
                }
                val pair = targetedPairs.random()
                etAnswerInput.text.clear()
                etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

                val asksForAnswer = java.util.Random().nextBoolean()
                activeQuestion = if (asksForAnswer) {
                    WritingQuestion(
                        promptTitle = "Complete the dialogue reply sentence line in Pinyin:",
                        displayPrompt = "${pair.question.speaker}: ${pair.question.hanzi}\n[${pair.question.pinyin}]\n\nEnglish context: ${pair.answer.english}",
                        correctAnswer = pair.answer.pinyin,
                        hintText = pair.answer.pinyin
                    )
                } else {
                    WritingQuestion(
                        promptTitle = "Complete the dialogue setup question line in Pinyin:",
                        displayPrompt = "${pair.answer.speaker}: ${pair.answer.hanzi}\n[${pair.answer.pinyin}]\n\nEnglish context: ${pair.question.english}",
                        correctAnswer = pair.question.pinyin,
                        hintText = pair.question.pinyin
                    )
                }
            }

            "Scrambled Words" -> {
                val targetedLines = allLines.filter { matchesChapter(it.chapterKey) }
                val finalSelectionList = if (targetedLines.isEmpty()) allLines else targetedLines
                val lineItem = finalSelectionList.random()
                etAnswerInput.text.clear()
                etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

                val cleanedCharacters = lineItem.hanzi.filter { it.isLetterOrDigit() || it.code in 0x4E00..0x9FA5 }
                val scrambledSequence = cleanedCharacters.map { it.toString() }.shuffled().joinToString("   ")

                activeQuestion = WritingQuestion(
                    promptTitle = "Arrange these scrambled characters into the correct order (Hanzi):",
                    displayPrompt = "Scrambling: $scrambledSequence\n\n(Context Meaning: ${lineItem.english})",
                    correctAnswer = cleanedCharacters,
                    hintText = lineItem.hanzi
                )
            }

            else -> { // Easy: translate English -> Pinyin
                val targetedLines = allLines.filter { matchesChapter(it.chapterKey) }
                val finalSelectionList = if (targetedLines.isEmpty()) allLines else targetedLines
                val lineItem = finalSelectionList.random()
                etAnswerInput.text.clear()
                etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

                activeQuestion = WritingQuestion(
                    promptTitle = "Translate the English sentence into correct Pinyin:",
                    displayPrompt = lineItem.english,
                    correctAnswer = lineItem.pinyin,
                    hintText = lineItem.pinyin
                )
            }
        }

        activeQuestion?.let {
            tvPromptTitle.text = it.promptTitle
            tvDisplayPrompt.text = it.displayPrompt
            when (difficulty) {
                "Scrambled Words" -> etAnswerInput.hint = "Type the full combined Hanzi sequence..."
                "Medium" -> etAnswerInput.hint = "Tap blocks below to arrange..."
                else -> etAnswerInput.hint = "Type exact Pinyin target string here..."
            }
        }
    }

    private fun stripToneMarks(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        val pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+")
        return pattern.matcher(normalized).replaceAll("").replace("v", "u")
    }

    private fun verifySubmittedAnswer() {
        val target = activeQuestion ?: return
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val difficulty = prefs.getString(KEY_DIFFICULTY, "Easy") ?: "Easy"
        val ignoreTones = prefs.getBoolean(KEY_IGNORE_TONES, false)

        var cleanUserInput = etAnswerInput.text.toString().trim()
        var cleanCorrectAnswer = target.correctAnswer.trim()

        if (cleanUserInput.isEmpty()) {
            Toast.makeText(this, "Please enter an input answer first!", Toast.LENGTH_SHORT).show()
            return
        }

        cleanUserInput = cleanUserInput.toLowerCase(java.util.Locale.ROOT)
        cleanCorrectAnswer = cleanCorrectAnswer.toLowerCase(java.util.Locale.ROOT)

        val punctuationRegex = "[.,?!。？！]".toRegex()
        cleanUserInput = cleanUserInput.replace(punctuationRegex, "").trim()
        cleanCorrectAnswer = cleanCorrectAnswer.replace(punctuationRegex, "").trim()

        if (ignoreTones) {
            cleanUserInput = stripToneMarks(cleanUserInput)
            cleanCorrectAnswer = stripToneMarks(cleanCorrectAnswer)
        }

        if (difficulty == "Medium" || difficulty == "Scrambled Words") {
            val squashedUserInput = cleanUserInput.replace("\\s+".toRegex(), " ")
            val squashedCorrectAnswer = cleanCorrectAnswer.replace("\\s+".toRegex(), " ")

            if (squashedUserInput == squashedCorrectAnswer) {
                markAsCorrect()
            } else {
                markAsIncorrect(difficulty, ignoreTones)
            }
        } else {
            if (cleanUserInput == cleanCorrectAnswer) {
                markAsCorrect()
            } else {
                markAsIncorrect(difficulty, ignoreTones)
            }
        }
    }

    private fun markAsCorrect() {
        etAnswerInput.setBackgroundColor(Color.parseColor("#1E3D26"))
        Toast.makeText(this, "✨ Excellent! Correct.", Toast.LENGTH_SHORT).show()
        Handler(Looper.getMainLooper()).postDelayed({
            generateWritingQuestion()
        }, 1500)
    }

    private fun markAsIncorrect(difficulty: String, ignoreTones: Boolean) {
        etAnswerInput.setBackgroundColor(Color.parseColor("#3D1E1E"))
        val failedMessage = when {
            difficulty == "Scrambled Words" || difficulty == "Medium" -> "Incorrect sequence. Check your element selections!"
            ignoreTones -> "Incorrect answer. Try again!"
            else -> "Incorrect. Try looking closely at tone marks!"
        }
        Toast.makeText(this, failedMessage, Toast.LENGTH_SHORT).show()

        if (difficulty == "Medium") {
            Handler(Looper.getMainLooper()).postDelayed({
                etAnswerInput.text.clear()
                for (i in 0 until llMediumButtonsContainer.childCount) {
                    val btn = llMediumButtonsContainer.getChildAt(i) as? Button
                    btn?.isEnabled = true
                    btn?.setBackgroundColor(Color.parseColor("#3A3A3C"))
                }
                etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))
            }, 1200)
        }
    }

    private fun buildProgrammaticUI() {
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(35, 30, 35, 30)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
        }

        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 40)
        }

        btnSettings = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_preferences)
            setColorFilter(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(75, 75)
        }
        btnSettings.setOnClickListener { showSettingsDialog() }

        val tvTitle = TextView(this).apply {
            text = "Writing Practice"
            setTextColor(Color.WHITE)
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        headerLayout.addView(btnSettings)
        headerLayout.addView(tvTitle)

        tvPromptTitle = TextView(this).apply {
            text = "Identify and enter the missing line:"
            setTextColor(Color.LTGRAY)
            textSize = 15f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 20, 0, 15)
        }

        val cardContainer = CardView(this).apply {
            setCardBackgroundColor(Color.parseColor("#1C1C1E"))
            radius = 16f
            setPadding(30, 40, 30, 40)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 40
            }
        }

        tvDisplayPrompt = TextView(this).apply {
            text = "Loading data item..."
            setTextColor(Color.WHITE)
            textSize = 19f
            gravity = Gravity.CENTER
            setPadding(20, 40, 20, 40)
        }
        cardContainer.addView(tvDisplayPrompt)

        val inputRowLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 20
            }
        }

        etAnswerInput = EditText(this).apply {
            hint = "Tap blocks below to arrange..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            inputType = InputType.TYPE_CLASS_TEXT
            gravity = Gravity.CENTER
            setPadding(25, 35, 25, 35)
            setBackgroundColor(Color.parseColor("#2C2C2E"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        btnClearInput = Button(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#444446"))
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            ).apply {
                leftMargin = 15
            }

            setOnClickListener {
                etAnswerInput.text.clear()
                for (i in 0 until llMediumButtonsContainer.childCount) {
                    val child = llMediumButtonsContainer.getChildAt(i)
                    if (child is Button) {
                        child.isEnabled = true
                        child.setBackgroundColor(Color.parseColor("#3A3A3C"))
                    }
                }
            }
        }

        inputRowLayout.addView(etAnswerInput)
        inputRowLayout.addView(btnClearInput)

        llMediumButtonsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 30
            }
        }

        btnSubmitAnswer = Button(this).apply {
            text = "Submit Entry"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#008080"))
            textSize = 16f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        btnShowHint = Button(this).apply {
            text = "💡 Reveal Answer"
            setTextColor(Color.parseColor("#AAB0B6"))
            setBackgroundColor(Color.TRANSPARENT)
            textSize = 14f
            isAllCaps = false
            setOnClickListener {
                activeQuestion?.let { q ->
                    Toast.makeText(this@WritingActivity, "Answer: ${q.hintText}", Toast.LENGTH_LONG).show()
                }
            }
        }

        rootLayout.addView(headerLayout)
        rootLayout.addView(tvPromptTitle)
        rootLayout.addView(cardContainer)
        rootLayout.addView(inputRowLayout)
        rootLayout.addView(llMediumButtonsContainer)
        rootLayout.addView(btnSubmitAnswer)
        rootLayout.addView(btnShowHint)

        setContentView(rootLayout)
    }

    private fun showSettingsDialog() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val builder = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        builder.setTitle("Writing Configuration Options")

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(45, 30, 45, 30)
        }

        val tvDiff = TextView(this).apply { text = "Writing Practice Level:"; setTextColor(Color.WHITE) }
        val spinDiff = Spinner(this)

        val diffAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayOf("Easy", "Medium", "Hard", "Scrambled Words"))
        spinDiff.adapter = diffAdapter
        spinDiff.setSelection(diffAdapter.getPosition(prefs.getString(KEY_DIFFICULTY, "Easy")))

        val cbIgnoreTones = CheckBox(this).apply {
            text = "Ignore Tone Marks (e.g. 'wǒ' -> 'wo')"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean(KEY_IGNORE_TONES, false)
            setPadding(0, 20, 0, 20)
        }

        val tvChapters = TextView(this).apply {
            text = "Select Lesson Chapters:"; setTextColor(Color.WHITE); setPadding(0, 15, 0, 10); setTypeface(null, Typeface.BOLD)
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
        mainContainer.addView(cbIgnoreTones)
        mainContainer.addView(tvChapters)
        mainContainer.addView(scrollChapterView)

        builder.setView(mainContainer)
        builder.setPositiveButton("Apply Modifications") { dialog, _ ->
            val updatedChapters = HashSet<String>()
            for ((key, cb) in checkBoxMap) {
                if (cb.isChecked) updatedChapters.add(key)
            }

            prefs.edit().apply {
                putString(KEY_DIFFICULTY, spinDiff.selectedItem.toString())
                putBoolean(KEY_IGNORE_TONES, cbIgnoreTones.isChecked)
                putStringSet(KEY_CHAPTERS, updatedChapters)
                apply()
            }

            questionRotationQueue.clear()
            generateWritingQuestion()
            dialog.dismiss()
        }
        builder.setNegativeButton("Close") { dialog, _ -> dialog.dismiss() }
        builder.show()
    }
}
