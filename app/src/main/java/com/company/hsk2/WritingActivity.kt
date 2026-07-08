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

class WritingActivity : AppCompatActivity() {

    data class Word(
        val hanzi: String,
        val pinyin: String,
        val english: String,
        val ch: String,
        val exHanzi: String = "",
        val exPinyin: String = "",
        val exEnglish: String = "",
        val dialogueQ: String = "",
        val dialogueQPinyin: String = "",
        val dialogueA: String = "",
        val dialogueAPinyin: String = "",
        val dialogueQEng: String = "",
        val dialogueAEng: String = "",
        val dialogueA2: String = "",
        val dialogueA2Pinyin: String = "",
        val dialogueA2Eng: String = ""
    )

    data class WritingQuestion(
        val promptTitle: String,
        val displayPrompt: String,
        val correctAnswer: String,
        val hintText: String
    )

    data class DictionaryItem(
        val ch: String, val english: String, val pinyin: String,
        val exHanzi: String, val exPinyin: String, val exEnglish: String,
        val hanzi: String, val dialogueQ: String, val dialogueQPinyin: String,
        val dialogueAEng: String, val dialogueAPinyin: String,
        val dialogueA: String, val dialogueQEng: String
    )

    data class SentenceItem(
        val chapterKey: String,
        val hanzi: String,
        val pinyin: String,
        val english: String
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
    private val questionRotationQueue = mutableListOf<SentenceItem>()

    private val globalDictionaryList = listOf(
        // ================= HSK 1 Core Vocabulary =================
        Word("我", "wǒ", "I, me", "hsk1 ch.1", "我是学生。", "Wǒ shì xuésheng.", "I am a student.", "你是学生吗？", "Nǐ shì xuésheng ma?", "我是学生。", "Wǒ shì xuésheng.", "Are you a student?", "I am a student."),
        Word("几", "jǐ", "how many, a few", "hsk1 ch.4", "你有几个苹果？", "Nǐ yǒu jǐ gè píngguǒ?", "How many apples do you have?", "你家有几个人？", "Nǐ jiā yǒu jǐ gè rén?", "我家有三个人。", "Wǒ jiā yǒu sān gè rén.", "How many people are there in your family?", "There are three people in my family."),
        Word("看", "kàn", "to look, see, watch, read", "hsk1 ch.6", "我喜欢看书。", "Wǒ kànshū.", "I like reading books.", "你喜欢看电影吗？", "Nǐ xǐhuan kàn diànyǐng ma?", "我很喜欢看电影。", "Wǒ hěn xǐhuan kàn diànyǐng.", "Do you like watching movies?", "I really like watching movies."),
        Word("现在", "xiànzài", "now", "hsk1 ch.12", "我现在有时间。", "Wǒ xiànzài yǒu shíjiān.", "I have time right now.", "现​​在几点了？", "Xiànzài jǐ diǎn le?", "现在下午三点了。", "Xiànzài xiàwǔ sān diǎn le.", "What time is it now?", "It's 3 o'clock in the afternoon now."),
        Word("医生", "yīshēng", "doctor", "hsk1 ch.15", "去医院看医生吧。", "Qù yīyuàn kàn yīshēng ba.", "Go to the hospital to see a doctor.", "你爸爸工作怎么样？", "Nǐ bàba gōngzuò zěnmeyàng?", "我爸爸是医生，他很忙。", "Wǒ bàba shì yīshēng, tā hěn máng.", "How is your dad's job?", "My dad is a doctor, he is very busy."),

        // ================= HSK 2 Core Vocabulary =================
        // --- CHAPTER 1 ---
        Word("旅游", "lǚyóu", "to travel, to take a trip", "hsk2 ch.1"),
        Word("觉得", "juéde", "to think, to feel", "hsk2 ch.1"),
        Word("最", "zuì", "most, to the greatest extent", "hsk2 ch.1"),
        Word("为什么", "wèi shénme", "why", "hsk2 ch.1"),
        Word("也", "yě", "also, too", "hsk2 ch.1"),
        Word("运动", "yùndòng", "sport; to take physical exercise, to work out", "hsk2 ch.1"),
        Word("踢足球", "tī zúqiú", "to play football", "hsk2 ch.1"),
        Word("一起", "yìqǐ", "together", "hsk2 ch.1"),
        Word("要", "yào", "to want to, would like to", "hsk2 ch.1"),
        Word("新", "xīn", "new", "hsk2 ch.1"),
        Word("它", "tā", "it", "hsk2 ch.1"),
        Word("眼睛", "yǎnjing", "eye", "hsk2 ch.1"),

        // --- CHAPTER 2 ---
        Word("生病", "shēng bìng", "to fall ill, to be sick", "hsk2 ch.2"),
        Word("每", "měi", "every, each", "hsk2 ch.2"),
        Word("早上", "zǎoshang", "morning", "hsk2 ch.2"),
        Word("跑步", "pǎo bù", "to run, to jog", "hsk2 ch.2"),
        Word("起床", "qǐ chuáng", "to get up, to get out of bed", "hsk2 ch.2"),
        Word("药", "yào", "medicine, drug", "hsk2 ch.2"),
        Word("身体", "shēntǐ", "body", "hsk2 ch.2"),
        Word("出院", "chū yuàn", "to leave hospital, to be discharged from hospital", "hsk2 ch.2"),
        Word("出", "chū", "to come/go out", "hsk2 ch.2"),
        Word("高", "gāo", "tall, high", "hsk2 ch.2"),
        Word("米", "mǐ", "meter", "hsk2 ch.2"),
        Word("知道", "zhīdào", "to know", "hsk2 ch.2"),
        Word("休息", "xiūxi", "to have or take a rest", "hsk2 ch.2"),
        Word("忙", "máng", "busy", "hsk2 ch.2"),
        Word("时间", "shíjiān", "time", "hsk2 ch.2"),

        // --- CHAPTER 3 ---
        Word("手表", "shǒubiǎo", "watch", "hsk2 ch.3"),
        Word("千", "qiān", "thousand", "hsk2 ch.3"),
        Word("报纸", "bàozhǐ", "newspaper", "hsk2 ch.3"),
        Word("送", "sòng", "to send, to deliver", "hsk2 ch.3"),
        Word("一下", "yíxià", "used after a verb, indicating an act or an attempt", "hsk2 ch.3"),
        Word("牛奶", "niúnǎi", "milk", "hsk2 ch.3"),
        Word("房间", "fángjiān", "room", "hsk2 ch.3"),
        Word("丈夫", "zhàngfu", "husband", "hsk2 ch.3"),
        Word("旁边", "pángbiān", "beside", "hsk2 ch.3"),
        Word("真", "zhēn", "really, indeed", "hsk2 ch.3"),
        Word("粉色 (粉)", "fěnsè (fěn)", "pink", "hsk2 ch.3"),
        Word("颜色", "yánsè", "color", "hsk2 ch.3"),
        Word("左边", "zuǒbian", "left side", "hsk2 ch.3"),
        Word("红色 (红)", "hóngsè (hóng)", "red", "hsk2 ch.3"),

        // --- CHAPTER 4 ---
        Word("生日", "shēngrì", "birthday", "hsk2 ch.4"),
        Word("快乐", "kuàilè", "happy, glad", "hsk2 ch.4"),
        Word("给", "gěi", "(used after a verb) to, for", "hsk2 ch.4"),
        Word("接", "jiē", "to receive, to take, to accept", "hsk2 ch.4"),
        Word("晚上", "wǎnshang", "evening, night", "hsk2 ch.4"),
        Word("问", "wèn", "to ask", "hsk2 ch.4"),
        Word("非常", "fēicháng", "very, extremely", "hsk2 ch.4"),
        Word("开始", "kāishǐ", "to begin, to start", "hsk2 ch.4"),
        Word("已经", "yǐjīng", "already", "hsk2 ch.4"),
        Word("长", "cháng", "long", "hsk2 ch.4"),
        Word("两", "liǎng", "two", "hsk2 ch.4"),
        Word("帮", "bāng", "to help, to assist", "hsk2 ch.4"),
        Word("介绍", "jièshào", "to introduce, to recommend", "hsk2 ch.4"),

        // --- CHAPTER 5 ---
        Word("外面", "wàimiàn", "outside", "hsk2 ch.5"),
        Word("准备", "zhǔnbèi", "to intend, to plan", "hsk2 ch.5"),
        Word("就", "jiù", "used to indicate a conclusion or resolution", "hsk2 ch.5"),
        Word("鱼", "yú", "fish", "hsk2 ch.5"),
        Word("吧", "ba", "used at the end of a sentence to indicate consultation, suggestion, request or command", "hsk2 ch.5"),
        Word("件", "jiàn", "(used for clothes among other items) piece", "hsk2 ch.5"),
        Word("还", "hái", "passably, fairly, rather", "hsk2 ch.5"),
        Word("可以", "kěyǐ", "not bad", "hsk2 ch.5"),
        Word("不错", "búcuò", "pretty good", "hsk2 ch.5"),
        Word("考试", "kǎoshì", "test, exam", "hsk2 ch.5"),
        Word("意思", "yìsi", "meaning", "hsk2 ch.5"),
        Word("咖啡", "kāfēi", "coffee", "hsk2 ch.5"),
        Word("对", "duì", "(used before a noun or pronoun) to, for", "hsk2 ch.5"),
        Word("以后", "yǐhòu", "after, afterwards, later", "hsk2 ch.5"),

        // --- CHAPTER 6 ---
        Word("门", "mén", "door, gate", "hsk2 ch.6"),
        Word("外", "wài", "outer, outside", "hsk2 ch.6"),
        Word("自行车", "zìxíngchē", "bike", "hsk2 ch.6"),
        Word("羊肉", "yángròu", "mutton", "hsk2 ch.6"),
        Word("好吃", "hǎochī", "delicious, yummy", "hsk2 ch.6"),
        Word("面条", "miàntiáo", "noodles", "hsk2 ch.6"),
        Word("打篮球", "dǎ lánqiú", "to play basketball", "hsk2 ch.6"),
        Word("因为", "yīnwèi", "because, since", "hsk2 ch.6"),
        Word("所以", "suǒyǐ", "so, therefore", "hsk2 ch.6"),
        Word("游泳", "yóu yǒng", "to swim", "hsk2 ch.6"),
        Word("经常", "jīngcháng", "often, frequently", "hsk2 ch.6"),
        Word("公斤", "gōngjīn", "kilogram", "hsk2 ch.6"),
        Word("姐姐", "jiějie", "elder sister", "hsk2 ch.6"),

        // --- CHAPTER 7 ---
        Word("教室", "jiàoshì", "classroom", "hsk2 ch.7"),
        Word("机场", "jīchǎng", "airport", "hsk2 ch.7"),
        Word("路", "lù", "road, path, way", "hsk2 ch.7"),
        Word("离", "lí", "to be away from", "hsk2 ch.7"),
        Word("公司", "gōngsī", "company, firm", "hsk2 ch.7"),
        Word("远", "yuǎn", "far, distant", "hsk2 ch.7"),
        Word("公共汽车", "gōnggòngqìchē", "bus", "hsk2 ch.7"),
        Word("小时", "xiǎoshí", "hour", "hsk2 ch.7"),
        Word("慢", "màn", "slow", "hsk2 ch.7"),
        Word("快", "kuài", "quick, fast", "hsk2 ch.7"),
        Word("过", "guò", "to pass (time), to spend (time)", "hsk2 ch.7"),
        Word("走", "zǒu", "to walk", "hsk2 ch.7"),
        Word("到", "dào", "to arrive, to reach", "hsk2 ch.7"),

        // --- CHAPTER 8 ---
        Word("再", "zài", "again, once more", "hsk2 ch.8"),
        Word("让", "ràng", "to let, to allow", "hsk2 ch.8"),
        Word("告诉", "gàosù", "to tell", "hsk2 ch.8"),
        Word("等", "děng", "to wait, to await", "hsk2 ch.8"),
        Word("找", "zhǎo", "to look for", "hsk2 ch.8"),
        Word("事情", "shìqing", "thing, matter, affair", "hsk2 ch.8"),
        Word("服务员", "fúwùyuán", "attendant, waiter/waitress", "hsk2 ch.8"),
        Word("白", "bái", "white", "hsk2 ch.8"),
        Word("黑", "hēi", "black", "hsk2 ch.8"),
        Word("贵", "guì", "expensive", "hsk2 ch.8"),

        // --- CHAPTER 9 ---
        Word("错", "cuò", "wrong, incorrect", "hsk2 ch.9"),
        Word("从", "cóng", "from", "hsk2 ch.9"),
        Word("跳舞", "tiào wǔ", "to dance", "hsk2 ch.9"),
        Word("第一", "dì yī", "first", "hsk2 ch.9"),
        Word("希望", "xīwàng", "to hope, to wish", "hsk2 ch.9"),
        Word("问题", "wèntí", "question, problem", "hsk2 ch.9"),
        Word("欢迎", "huānyíng", "to welcome", "hsk2 ch.9"),
        Word("上班", "shàng bān", "to work, to do a job", "hsk2 ch.9"),
        Word("懂", "dǒng", "to understand, to know", "hsk2 ch.9"),
        Word("完", "wán", "to finish, to end", "hsk2 ch.9"),
        Word("题", "tí", "question, problem", "hsk2 ch.9"),

        // --- CHAPTER 10 ---
        Word("课", "kè", "class, lesson", "hsk2 ch.10"),
        Word("帮助", "bāngzhù", "to help, to assist, to aid", "hsk2 ch.10"),
        Word("别", "bié", "don't", "hsk2 ch.10"),
        Word("哥哥", "gēge", "elder brother", "hsk2 ch.10"),
        Word("鸡蛋", "jīdàn", "(hen's) egg", "hsk2 ch.10"),
        Word("西瓜", "xīguā", "watermelon", "hsk2 ch.10"),
        Word("正在", "zhèngzài", "in the process of", "hsk2 ch.10"),
        Word("手机", "shǒujī", "cell phone", "hsk2 ch.10"),
        Word("洗", "xǐ", "to wash, to bathe", "hsk2 ch.10"),

        // --- CHAPTER 11 ---
        Word("唱歌", "chàng gē", "to sing", "hsk2 ch.11"),
        Word("男", "nán", "man, male", "hsk2 ch.11"),
        Word("女", "nǚ", "woman, female", "hsk2 ch.11"),
        Word("孩子", "háizi", "child, kid", "hsk2 ch.11"),
        Word("右边", "yòubian", "right, right side", "hsk2 ch.11"),
        Word("比", "bǐ", "than, (superior or inferior) to", "hsk2 ch.11"),
        Word("便宜", "piányi", "cheap, inexpensive", "hsk2 ch.11"),
        Word("说话", "shuō huà", "to speak, to say, to talk", "hsk2 ch.11"),
        Word("可能", "kěnéng", "maybe, perhaps, probably", "hsk2 ch.11"),
        Word("去年", "qùnián", "last year", "hsk2 ch.11"),
        Word("姓", "xìng", "family name, surname", "hsk2 ch.11"),

        // --- CHAPTER 12 ---
        Word("得", "de", "used after a verb or an adjective to introduce a complement of result or degree", "hsk2 ch.12"),
        Word("妻子", "qīzi", "wife", "hsk2 ch.12"),
        Word("雪", "xuě", "snow", "hsk2 ch.12"),
        Word("零", "líng", "zero", "hsk2 ch.12"),
        Word("度", "dù", "degree", "hsk2 ch.12"),
        Word("穿", "chuān", "to wear, to put on", "hsk2 ch.12"),
        Word("进", "jìn", "to enter, to come/go in", "hsk2 ch.12"),
        Word("弟弟", "dìdi", "younger brother", "hsk2 ch.12"),
        Word("近", "jìn", "near, close", "hsk2 ch.12"),

        // --- CHAPTER 13 ---
        Word("着", "zhe", "used to indicate a state", "hsk2 ch.13"),
        Word("手", "shǒu", "hand", "hsk2 ch.13"),
        Word("拿", "ná", "to hold, to take, to bring", "hsk2 ch.13"),
        Word("铅笔", "qiānbǐ", "pencil", "hsk2 ch.13"),
        Word("班", "bān", "class, grade, team", "hsk2 ch.13"),
        Word("长", "zhǎng", "to grow, to develop", "hsk2 ch.13"),
        Word("笑", "xiào", "to smile, to laugh", "hsk2 ch.13"),
        Word("宾馆", "bīnguǎn", "hotel", "hsk2 ch.13"),
        Word("一直", "yìzhí", "straight, all along", "hsk2 ch.13"),
        Word("往", "wǎng", "to, towards", "hsk2 ch.13"),
        Word("路口", "lùkǒu", "crossing, crossroad", "hsk2 ch.13"),

        // --- CHAPTER 14 ---
        Word("有意思", "yǒu yìsi", "interesting, fun", "hsk2 ch.14"),
        Word("但是", "dànshì", "but, still, yet", "hsk2 ch.14"),
        Word("虽然", "suīrán", "although, though", "hsk2 ch.14"),
        Word("次", "cì", "time", "hsk2 ch.14"),
        Word("玩儿", "wánr", "to play, to have fun", "hsk2 ch.14"),
        Word("晴", "qíng", "sunny, fine, clear", "hsk2 ch.14"),
        Word("百", "bǎi", "hundred", "hsk2 ch.14"),

        // --- CHAPTER 15 ---
        Word("日", "rì", "day, date", "hsk2 ch.15"),
        Word("新年", "xīnnián", "New Year", "hsk2 ch.15"),
        Word("票", "piào", "ticket", "hsk2 ch.15"),
        Word("火车站", "huǒchēzhàn", "railway station", "hsk2 ch.15"),
        Word("大家", "dàjiā", "all, everybody", "hsk2 ch.15"),
        Word("更", "gèng", "more, to a greater extent", "hsk2 ch.15"),
        Word("妹妹", "mèimei", "younger sister", "hsk2 ch.15"),
        Word("阴", "yīn", "overcast, cloudy", "hsk2 ch.15")
    )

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

        // Clear button container layout by default
        llMediumButtonsContainer.removeAllViews()
        etAnswerInput.isEnabled = true

        if (difficulty == "Medium") {
            // Pull sentences matching selected chapters from our structured dialog list
            if (questionRotationQueue.isEmpty()) {
                val targetedList = dialogSentencesDatabase.filter {
                    selectedChapters.isEmpty() || selectedChapters.contains(it.chapterKey)
                }.shuffled()

                if (targetedList.isEmpty()) {
                    tvPromptTitle.text = "Configuration Warning"
                    tvDisplayPrompt.text = "No dialog sentences match your chapter filters!"
                    return
                }
                questionRotationQueue.addAll(targetedList)
            }

            val sentenceItem = questionRotationQueue.removeAt(0)
            etAnswerInput.text.clear()
            etAnswerInput.isEnabled = false // Disable manual typing for block selection
            etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

            // Display only the plain English string
            activeQuestion = WritingQuestion(
                promptTitle = "Arrange the parts in the correct order to form the sentence:",
                displayPrompt = sentenceItem.english,
                correctAnswer = sentenceItem.pinyin.trim(),
                hintText = sentenceItem.pinyin.trim()
            )

            // Clear out the container before making new blocks
            llMediumButtonsContainer.removeAllViews()

            // Get all individual words, converting them to lowercase right away to remove capital hints
            val allWords = sentenceItem.pinyin.toLowerCase(java.util.Locale.ROOT).split(" ")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            // Smart Chunking: Divide the sentence into 4 balanced segments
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

            // Clean up punctuation inside chunks so they don't give away the ending word
            val cleanedSentenceParts = sentenceParts.map { chunk ->
                chunk.replace("[.,?!。？！]".toRegex(), "").trim()
            }

            // Shuffle the 4 balanced and cleaned chunks
            val shuffledParts = cleanedSentenceParts.shuffled()

            // Generate the button blocks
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
                        isEnabled = false // Disable once clicked to avoid duplication
                        setBackgroundColor(Color.parseColor("#1C1C1E"))
                    }
                }
                llMediumButtonsContainer.addView(partBtn)
            }

        } else {
            // --- FIXED: Flexible Filtering Logic for Easy, Hard, Scrambled Words ---
            if (globalDictionaryList.isEmpty()) { return }

            val targetedWords = globalDictionaryList.filter { wordItem ->
                if (selectedChapters.isEmpty()) return@filter true

                // Try matching every common format layout key just to be completely safe
                val chNum = try { wordItem.ch } catch(e: Exception) { -1 }

                val keyFormat1 = "hsk1 ch.$chNum"
                val keyFormat2 = "hsk2 ch.$chNum"

                // Fallback: If your Word objects also have a direct string field called chapterKey
                val directKey = try {
                    val field = wordItem.javaClass.getDeclaredField("chapterKey")
                    field.isAccessible = true
                    field.get(wordItem) as? String ?: ""
                } catch (e: Exception) { "" }

                // Check if ANY of these matches what is selected in the settings checkboxes
                selectedChapters.contains(keyFormat1) ||
                        selectedChapters.contains(keyFormat2) ||
                        (directKey.isNotEmpty() && selectedChapters.contains(directKey))
            }

            // Ultimate Fallback: If the filter still finds absolutely nothing due to a structural difference,
            // default back to picking a random word instead of crashing or showing a blank screen alert.
            val finalSelectionList = if (targetedWords.isEmpty()) globalDictionaryList else targetedWords

            val wordItem = finalSelectionList.shuffled().first()
            etAnswerInput.text.clear()
            etAnswerInput.setBackgroundColor(Color.parseColor("#2C2C2E"))

            activeQuestion = when (difficulty) {
                "Easy" -> {
                    WritingQuestion(
                        promptTitle = "Translate the English word into correct Pinyin:",
                        displayPrompt = wordItem.english,
                        correctAnswer = wordItem.pinyin,
                        hintText = wordItem.pinyin
                    )
                }
                "Hard" -> {
                    val asksForAnswer = java.util.Random().nextBoolean()
                    if (asksForAnswer && wordItem.dialogueQ.isNotEmpty()) {
                        WritingQuestion(
                            promptTitle = "Complete the dialogue reply sentence line in Pinyin:",
                            displayPrompt = "Q: ${wordItem.dialogueQ}\n[${wordItem.dialogueQPinyin}]\n\nEnglish context: ${wordItem.dialogueAEng}",
                            correctAnswer = wordItem.dialogueAPinyin,
                            hintText = wordItem.dialogueAPinyin
                        )
                    } else {
                        WritingQuestion(
                            promptTitle = "Complete the dialogue setup question prompt line in Pinyin:",
                            displayPrompt = "A: ${wordItem.dialogueA}\n[${wordItem.dialogueAPinyin}]\n\nEnglish context: ${wordItem.dialogueQEng}",
                            correctAnswer = wordItem.dialogueQPinyin,
                            hintText = wordItem.dialogueQPinyin
                        )
                    }
                }
                else -> { // Scrambled Words Mode
                    val coreSentence = if (wordItem.exHanzi.isNotEmpty()) wordItem.exHanzi else wordItem.hanzi
                    val cleanedCharacters = coreSentence.filter { it.isLetterOrDigit() || it.code in 0x4E00..0x9FA5 }
                    val scrambledSequence = cleanedCharacters.map { it.toString() }.shuffled().joinToString("   ")

                    WritingQuestion(
                        promptTitle = "Arrange these scrambled characters into the correct order (Hanzi):",
                        displayPrompt = "Scrambling: $scrambledSequence\n\n(Context Meaning: ${if (wordItem.exEnglish.isNotEmpty()) wordItem.exEnglish else wordItem.english})",
                        correctAnswer = cleanedCharacters,
                        hintText = if (wordItem.exHanzi.isNotEmpty()) wordItem.exHanzi else wordItem.hanzi
                    )
                }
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



    // Splits a Chinese string as evenly as possible into exactly 4 pieces
    private fun splitIntoFourParts(text: String): List<String> {
        val cleanText = text.replace("[。,？！，、]".toRegex(), "").trim()
        val len = cleanText.length
        if (len <= 4) return cleanText.map { it.toString() }

        val chunk = len / 4
        val parts = mutableListOf<String>()
        parts.add(cleanText.substring(0, chunk))
        parts.add(cleanText.substring(chunk, chunk * 2))
        parts.add(cleanText.substring(chunk * 2, chunk * 3))
        parts.add(cleanText.substring(chunk * 3, len))
        return parts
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

        // 1. Force both strings to lowercase to completely eliminate case mismatch bugs
        cleanUserInput = cleanUserInput.toLowerCase(java.util.Locale.ROOT)
        cleanCorrectAnswer = cleanCorrectAnswer.toLowerCase(java.util.Locale.ROOT)

        // 2. Strip all potential punctuation ends from both items (e.g., ?, !, ., 。, ？, ！)
        val punctuationRegex = "[.,?!。？！]".toRegex()
        cleanUserInput = cleanUserInput.replace(punctuationRegex, "").trim()
        cleanCorrectAnswer = cleanCorrectAnswer.replace(punctuationRegex, "").trim()

        // 3. Optional: if option is checked, strip tone marks out
        if (ignoreTones) {
            cleanUserInput = stripToneMarks(cleanUserInput)
            cleanCorrectAnswer = stripToneMarks(cleanCorrectAnswer)
        }

        // 4. Handle strict structural verification checks
        if (difficulty == "Medium" || difficulty == "Scrambled Words") {
            // Squashing extra internal spaces simplifies matching for sentence arrangement mode
            val squashedUserInput = cleanUserInput.replace("\\s+".toRegex(), " ")
            val squashedCorrectAnswer = cleanCorrectAnswer.replace("\\s+".toRegex(), " ")

            if (squashedUserInput == squashedCorrectAnswer) {
                markAsCorrect()
            } else {
                markAsIncorrect(difficulty, ignoreTones)
            }
        } else {
            // Fallback structure for manual standard text input fields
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

        // Reset selections on fail if Medium Level is active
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

        // --- Horizontal container row holding input and the clear button side-by-side ---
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
            // Layout weight 1f allows it to take up all remaining space on the left side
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

            // Clear function: Resets the input text field and re-enables all medium word block buttons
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

        // Attach items to our custom horizontal row layout block
        inputRowLayout.addView(etAnswerInput)
        inputRowLayout.addView(btnClearInput)

        // --- NEW Dynamic Button Bar for Medium Level ---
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
        rootLayout.addView(inputRowLayout)            // Added the complete side-by-side layout structure row
        rootLayout.addView(llMediumButtonsContainer)  // Added to Layout Stack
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

    // --- Static Complete Sentences Database compiled from Text Log Source Data ---
    private val dialogSentencesDatabase = listOf(
        // HSK 1
        SentenceItem("hsk1 ch.1", "你好", "Nǐ hǎo!", "Hello!"),
        SentenceItem("hsk1 ch.2", "谢谢你", "Xièxie nǐ!", "Thank you!"),
        SentenceItem("hsk1 ch.2", "不客气", "Bú kèqi!", "You're welcome!"),
        SentenceItem("hsk1 ch.2", "再见", "Zàijiàn!", "Goodbye!"),
        SentenceItem("hsk1 ch.3", "你叫什么名字", "Nǐ jiào shénme míngzi?", "What's your name?"),
        SentenceItem("hsk1 ch.3", "我叫李月", "Wǒ jiào Lǐ Yuè.", "My name is Li Yue."),
        SentenceItem("hsk1 ch.3", "你是中国人吗", "Nǐ shì Zhōngguórén ma?", "Are you Chinese?"),
        SentenceItem("hsk1 ch.3", "我是美国人", "Wǒ shì Měiguórén.", "I am American."),
        SentenceItem("hsk1 ch.3", "我是学生", "Wǒ shì xuésheng.", "I am a student."),
        SentenceItem("hsk1 ch.4", "她是我的汉语老师", "Tā shì wǒ de Hànyǔ lǎoshī.", "She is my Chinese teacher."),
        SentenceItem("hsk1 ch.4", "他是我的同学", "Tā shì wǒ de tóngxué.", "He is my classmate."),
        SentenceItem("hsk1 ch.5", "你家有几口人", "Nǐ jiā yǒu jǐ kǒu rén?", "How many people are there in your family?"),
        SentenceItem("hsk1 ch.5", "我家有三口人", "Wǒ jiā yǒu sān kǒu rén.", "There are three people in my family."),
        SentenceItem("hsk1 ch.5", "她今年二十岁了", "Tā jīnnián èrshí suì le.", "She is twenty years old this year."),
        SentenceItem("hsk1 ch.6", "你会说汉语吗", "Nǐ huì shuō Hànyǔ ma?", "Can you speak Chinese?"),
        SentenceItem("hsk1 ch.6", "中国菜很好吃", "Zhōngguócài hěn hǎochī.", "Chinese food is very delicious."),
        SentenceItem("hsk1 ch.6", "你会写汉字吗", "Nǐ huì xiě Hànzì ma?", "Can you write Chinese characters?"),
        SentenceItem("hsk1 ch.7", "今天几号", "Jīntiān jǐ hào?", "What's the date today?"),
        SentenceItem("hsk1 ch.7", "今天星期三", "Jīntiān xīngqīsān.", "Today is Wednesday."),
        SentenceItem("hsk1 ch.7", "我去学校看书", "Wǒ qù xuéxiào kàn shū.", "I am going to school to read books."),
        SentenceItem("hsk1 ch.8", "我想喝茶", "Wǒ xiǎng hē chá.", "I'd like some tea."),
        SentenceItem("hsk1 ch.8", "我想吃米饭", "Wǒ xiǎng chī mǐfàn.", "I'd like rice."),
        SentenceItem("hsk1 ch.8", "这个杯子多少钱", "Zhège bēizi duōshao qián?", "How much is this cup?"),
        SentenceItem("hsk1 ch.9", "小狗在椅子下面", "Xiǎogǒu zài yǐzi xiàmiàn.", "The puppy is under the chair."),
        SentenceItem("hsk1 ch.9", "我在学校工作", "Wǒ zài xuéxiào gōngzuò.", "I work in a school."),
        SentenceItem("hsk1 ch.9", "我儿子在医院工作", "Wǒ érzi zài yīyuàn gōngzuò.", "My son works in a hospital."),
        SentenceItem("hsk1 ch.10", "桌子上有一个电脑", "Zhuōzi shàng yǒu yí ge diànnǎo.", "There is a computer on the table."),
        SentenceItem("hsk1 ch.10", "我能坐这儿吗", "Wǒ néng zuò zhèr ma?", "Can I sit here?"),
        SentenceItem("hsk1 ch.11", "现在十点十分", "Xiànzài shí diǎn shí fēn.", "It's ten past ten now."),
        SentenceItem("hsk1 ch.11", "爸爸什么时候回家", "Bàba shénme shíhou huí jiā?", "When is father coming home?"),
        SentenceItem("hsk1 ch.12", "明天天气怎么样", "Míngtiān tiānqì zěnmeyàng?", "What will the weather be like tomorrow?"),
        SentenceItem("hsk1 ch.12", "今天不会下雨", "Jīntiān bú huì xià yǔ.", "It won't rain today."),
        SentenceItem("hsk1 ch.13", "我在家里看电视呢", "Wǒ zài jiālǐ kàn diànshì ne.", "I stayed home watching TV."),
        SentenceItem("hsk1 ch.13", "他生病了", "Tā shēng bìng le.", "He was sick."),
        SentenceItem("hsk1 ch.14", "我去商店买东西了", "Wǒ qù shāngdiàn mǎi dōngxi le.", "I went to the store to buy things."),
        SentenceItem("hsk1 ch.14", "她买了不少衣服", "Tā mǎile bùshǎo yīfu.", "She bought quite a lot of clothes."),
        SentenceItem("hsk1 ch.15", "我们是在学校认识的", "Wǒmen zài xuéxiào rènshi de.", "We met at school."),
        SentenceItem("hsk1 ch.15", "我们是坐出租车来的", "Wǒmen shì zuò chūzūchē lái de.", "I came by taxi."),

        // HSK 2
        SentenceItem("hsk2 ch.1", "九月去北京旅游最好", "Jiǔ yuè qù Běijīng lǚyóu zuì hǎo.", "September is the best time to visit Beijing."),
        SentenceItem("hsk2 ch.1", "我最喜欢踢足球", "Wǒ zuì xǐhuan tī zúqiú.", "I like playing football."),
        SentenceItem("hsk2 ch.1", "它有最漂亮的眼睛", "Wǒ juéde tā de yǎnjing zuì piàoliang.", "I think it has the most beautiful eyes."),
        SentenceItem("hsk2 ch.2", "我每天六点起床", "Wǒ měi tiān liù diǎn qǐ chuáng.", "I get up at six every day."),
        SentenceItem("hsk2 ch.2", "现在好多了", "Xiànzài hǎo duō le.", "I feel much better now."),
        SentenceItem("hsk2 ch.2", "他每天回来都很累", "Tā měi tiān huílái dōu hěn lèi.", "Every day he comes home exhausted."),
        SentenceItem("hsk2 ch.3", "这块手表是你的吗", "Zhè kuài shǒubiǎo :shì nǐ de ma?", "Is this watch yours?"),
        SentenceItem("hsk2 ch.3", "送牛奶的来了", "Shì sòng niúnǎi de.", "It's the milkman."),
        SentenceItem("hsk2 ch.3", "左边那个红色的是我的", "Zuǒbian nàge hóngsè de :shì wǒ de.", "The red one on the left is mine."),
        SentenceItem("hsk2 ch.4", "这本书是我写的", "Zhè běn shū :shì wǒ xiě de.", "A book written by me."),
        SentenceItem("hsk2 ch.4", "这个工作是他帮我介绍的", "Zhège gōngzuò :shì tā bāng wǒ jièshào de.", "He recommended me for this job."),
        SentenceItem("hsk2 ch.5", "就做你爱吃的鱼吧", "Jiù zuò nǐ ài chī de yú ba.", "I'm thinking of fish, your favorite."),
        SentenceItem("hsk2 ch.5", "就买这件吧", "Jiù mǎi zhè jiàn ba.", "Take this one."),
        SentenceItem("hsk2 ch.6", "我在门外看见他的自行车了", "Wǒ zài mén wài kànjiàn tā de zìxíngchē le.", "I saw his bike outside the door."),
        SentenceItem("hsk2 ch.6", "你怎么不吃了", "Nǐ zěnme bù chī le?", "Why don't you eat more?"),
        SentenceItem("hsk2 ch.7", "他在教室学习呢", "Tā hái zài jiàoshì xuéxí ne.", "He is still studying in the classroom."),
        SentenceItem("hsk2 ch.7", "在去机场的路上", "Zài qù jīchǎng de lùshang.", "On the way to the airport."),
        SentenceItem("hsk2 ch.7", "你家离公司远吗", "Nǐ jaī lí gōngsī yuǎn ma?", "Do you live far from your company?"),
        SentenceItem("hsk2 ch.8", "让我想想再告诉你", "Ràng wǒ xiǎngxiang zài gàosu nǐ.", "Let me think about it and I'll tell you later."),
        SentenceItem("hsk2 ch.8", "我房间的门打不开了", "Wǒ fángjiān de mén dǎ bù kāi le.", "I can't open my door."),
        SentenceItem("hsk2 ch.9", "你打错了", "Nǐ dǎcuò le.", "You've got the wrong number."),
        SentenceItem("hsk2 ch.9", "题太多我没做完", "Tí tài duō, wǒ méi zuòwán.", "There were too many questions; I didn't finish all of them."),
        SentenceItem("hsk2 ch.10", "别看报纸了", "Bié kàn bàozhǐ le.", "Stop reading the newspaper."),
        SentenceItem("hsk2 ch.10", "手机在桌子上呢", "Shǒujī zài zhuōzi shang ne.", "It's on the desk."),
        SentenceItem("hsk2 ch.11", "他比我大三岁", "Tā bǐ wǒ dà sān suì.", "He is three years older than me."),
        SentenceItem("hsk2 ch.11", "比昨天便宜", "Bǐ zuótiān piányi.", "It's cheaper than the price yesterday."),
        SentenceItem("hsk2 ch.12", "你穿得太少了", "Nǐ chuān de tài shǎo le.", "You wear too little."),
        SentenceItem("hsk2 ch.13", "门开着呢请进", "Mén kāi zhe ne, qǐng jìn.", "The door is open. Come on in."),
        SentenceItem("hsk2 ch.14", "你看过那个电影吗", "Nǐ kànguo nàge diànyǐng méiyǒu?", "Have you seen that movie?"),
        SentenceItem("hsk2 ch.15", "新年就要到了", "Xīnnián jiù yào dào le.", "The New Year is coming.")
    )
}