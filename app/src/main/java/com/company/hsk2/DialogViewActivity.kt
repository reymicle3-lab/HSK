package com.company.hsk2

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import android.graphics.Color

data class DialogContent(
    val title: String,
    val lines: Array<String>
)

// 2. The main class
class DialogViewActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private enum class SpeechState { STOPPED, PLAYING, PAUSED }

    private lateinit var tts: TextToSpeech
    private lateinit var sbSpeechSpeed: SeekBar
    private lateinit var btnSpeak: ImageButton

    private val currentDialogLines = mutableListOf<String>()
    private var currentSpeechIndex = 0
    private var speechState = SpeechState.STOPPED


    private val dialogGroups = mutableMapOf<Int, List<String>>()
    private val dialogPairs = mutableListOf<Triple<String, String, String>>()
    private val chapterData = mutableMapOf<Int, List<DialogContent>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dialog_view)

        // 1. Setup TTS (Same as your original)
        tts = TextToSpeech(this, this)
        tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                runOnUiThread { if (speechState == SpeechState.PLAYING) speakNextLine() }
            }
            override fun onError(utteranceId: String?) {}
        })

        setupVideoBackground()

        val tvTitle = findViewById<TextView>(R.id.tvDisplayChapterTitle)
        btnSpeak = findViewById<ImageButton>(R.id.btnSpeakDialog)
        sbSpeechSpeed = findViewById<SeekBar>(R.id.sbSpeechSpeed)
        btnSpeak.setOnClickListener { handleSpeechControlClick() }

        val hskLevel = intent.getIntExtra("HSK_LEVEL", 2)
        val chapterNum = intent.getIntExtra("CHAPTER_NUM", 1)

        // Load all data into your existing map once
        loadAllChapters()

        val buttonContainer = findViewById<LinearLayout>(R.id.chapterButtonsContainer)
        buttonContainer.removeAllViews()

        // 4. Create Buttons based on data map
        val chapterDialogs = chapterData[chapterNum] ?: emptyList()
        for (i in chapterDialogs.indices) {
            val btn = android.widget.Button(this).apply {
                text = "Dialog ${i + 1}"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener {
                    showDialogContent(chapterNum, i + 1)
                }
            }
            buttonContainer.addView(btn)
        }

        // 5. Load the first dialog
        showDialogContent(chapterNum, 1)
    }
    private fun loadAllChapters() {
        registerChapter(1, listOf(
            DialogContent("Dialog 1: 你好", arrayOf("A: 你好！", "Pinyin: Nǐ hǎo!")),
            DialogContent("Dialog 2: 再见", arrayOf("A: 再见！", "Pinyin: Zàijiàn!"))
        ))
        // Just add more lines like this for all 30 chapters!
    }

    private fun setupVideoBackground() {
        val videoView = findViewById<com.company.hsk2.FixedVideoView>(R.id.videoBackground)

        // Check if the current theme is night mode
        val isNightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

        // Select the video based on the mode
        val videoRes = if (isNightMode) R.raw.background_night else R.raw.background_day

        // Construct the path
        val videoPath = "android.resource://$packageName/$videoRes"
        videoView.setVideoPath(videoPath)

        videoView.setOnPreparedListener { mediaPlayer ->
            mediaPlayer.isLooping = true
            videoView.start()
        }
    }


    private fun showDialogContent(chapterNum: Int, dialogNum: Int) {
        val container = findViewById<LinearLayout>(R.id.dialogContainer)
        val tvTitle = findViewById<TextView>(R.id.tvDisplayChapterTitle)

        // THIS IS THE FIX: Keep these two lines at the very top
        container.removeAllViews()
        currentDialogLines.clear()

        val hskLevel = intent.getIntExtra("HSK_LEVEL", 2)

        // Your existing structure stays exactly as it is
        if (hskLevel == 1) {
            when (chapterNum) {
                1 -> {
                    tvTitle.text = "Chapter 1:\n你好\nHello"
                    addDialogSection(container, "Dialog 1", arrayOf(
                        "A: 你好！", "Pinyin: Nǐ hǎo!", "English: Hello!",
                        "B: 你好！", "Pinyin: Nǐ hǎo!", "English: Hello!"
                    ))
                }
                2 -> {
                    tvTitle.text = "Chapter 2:\n谢谢你\nThank you"
                    addDialogSection(container, "Dialog 1", arrayOf(
                        "A: 谢谢你！", "Pinyin: Xièxie nǐ!", "English: Thank you!",
                        "B: 不谢！", "Pinyin: Bú xiè!", "English: You're welcome!"
                    ))
                    addDialogSection(container, "Dialog 2", arrayOf(
                        "A: 谢谢！", "Pinyin: Xièxie!", "English: Thanks!",
                        "B: 不客气！", "Pinyin: Bú kèqi!", "English: You're welcome!"
                    ))
                    addDialogSection(container, "Dialog 3", arrayOf(
                        "A: 再见！", "Pinyin: Zàijiàn!", "English: Goodbye!",
                        "B: 再见！", "Pinyin: Zàijiàn!", "English: Goodbye!"
                    ))
                }
                3 -> {
                    tvTitle.text = "Chapter 3:\n你叫什么名字\nWhat's your name?"
                    addDialogSection(container, "Dialog 1: 在学校 (In the school)", arrayOf(
                        "A: 你叫什么名字？", "Pinyin: Nǐ jiào shénme míngzi?", "English: What's your name?",
                        "B: 我叫李月。", "Pinyin: Wǒ jiào Lǐ Yuè.", "English: My name is Li Yue."
                    ))
                    addDialogSection(container, "Dialog 2: 在教室 (In the classroom)", arrayOf(
                        "A: 你是中国人吗？", "Pinyin: Nǐ shì Zhōngguórén ma?", "English: Are you Chinese?",
                        "B: 我不是中国人，我是美国人。", "Pinyin: Wǒ bú shì Zhōngguórén, wǒ shì Měiguórén.", "English: No, I am not Chinese. I am American."
                    ))
                    addDialogSection(container, "Dialog 3: 在学校 (In the school)", arrayOf(
                        "A: 你是老师吗？", "Pinyin: Nǐ shì lǎoshī ma?", "English: Are you a teacher?",
                        "B: 我不是老师，我是学生。", "Pinyin: Wǒ bú shì lǎoshī, wǒ shì xuésheng.", "English: No, I am not a teacher. I am a student."
                    ))
                }
                4 -> {
                    tvTitle.text = "Chapter 4:\n她是我的汉语老师\nShe is my Chinese teacher"
                    addDialogSection(container, "Dialog 1: 在教室 (In the classroom)", arrayOf(
                        "A: 她是谁？", "Pinyin: Tā shì shéi?", "English: Who is she?",
                        "B: 她是我的汉语老师，她叫李月。", "Pinyin: Tā shì wǒ de Hànyǔ lǎoshī, tā jiào Lǐ Yuè.", "English: She is my Chinese teacher. Her name is Li Yue."
                    ))
                    addDialogSection(container, "Dialog 2: 在图书馆 (In the library)", arrayOf(
                        "A: 你好！你叫什么名字？", "Pinyin: Nǐ hǎo! Nǐ jiào shénme míngzi?", "English: Hello! What's your name?",
                        "B: 我叫大卫。", "Pinyin: Wǒ jiào Dàwèi.", "English: My name is David.",
                        "A: 他是谁？", "Pinyin: Tā shì shéi?", "English: Who is he?",
                        "B: 他是我的同学，他叫马丁。", "Pinyin: Tā shì wǒ de tóngxué, tā jiào Mǎdīng.", "English: He is my classmate. His name is Martin."
                    ))
                    addDialogSection(container, "Dialog 3: 在办公室 (In the office)", arrayOf(
                        "A: 她是谁？", "Pinyin: Tā shì shéi?", "English: Who is she?",
                        "B: 她是我朋友，她是李老师的女儿。", "Pinyin: Tā shì wǒ péngyou, tā shì Lǐ lǎoshī de nǚ'ér.", "English: She is my friend. She is Teacher Li's daughter."
                    ))
                }
                5 -> {
                    tvTitle.text = "Chapter 5:\n她女儿今年二十岁\nHer daughter is 20 this year"
                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 你家有几口人？", "Pinyin: Nǐ jiā yǒu jǐ kǒu rén?", "English: How many people are there in your family?",
                        "B: 我家有三口人。", "Pinyin: Wǒ jiā yǒu sān kǒu rén.", "English: There are three people in my family."
                    ))
                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 你女儿今年多大了？", "Pinyin: Nǐ nǚ'ér jīnnián duō dà le?", "English: How old is your daughter this year?",
                        "B: 她今年二十岁了。", "Pinyin: Tā jīnnián èrshí suì le.", "English: She is twenty years old this year.",
                        "A: 李老师今年多大了？", "Pinyin: Lǐ lǎoshī jīnnián duō dà le?", "English: How old is Teacher Li this year?",
                        "B: 她今年五十岁了。", "Pinyin: Tā jīnnián wǔshí suì le.", "English: She is fifty years old this year."
                    ))
                    addDialogSection(container, "Dialog 3: 在学校 (In the school)", arrayOf(
                        "A: 你的汉语老师今年多大了？", "Pinyin: Nǐ de Hànyǔ lǎoshī jīnnián duō dà le?", "English: How old is your Chinese teacher this year?",
                        "B: 她今年三十三岁。", "Pinyin: Tā jīnnián sānshísān suì.", "English: She is thirty-three years old.",
                        "A: 她女儿呢？", "Pinyin: Tā nǚ'ér ne?", "English: What about her daughter?",
                        "B: 她女儿今年九岁。", "Pinyin: Tā nǚ'ér jīnnián jiǔ suì.", "English: Her daughter is nine years old this year."
                    ))
                }
                6 -> {
                    tvTitle.text = "Chapter 6:\n我会说汉语\nI can speak Chinese"
                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 你会说汉语吗？", "Pinyin: Nǐ huì shuō Hànyǔ ma?", "English: Can you speak Chinese?",
                        "B: 我会说汉语。", "Pinyin: Wǒ huì shuō Hànyǔ.", "English: Yes, I can speak Chinese.",
                        "A: 你妈妈会说汉语吗？", "Pinyin: Nǐ māma huì shuō Hànyǔ ma?", "English: Can your mother speak Chinese?",
                        "B: 她不会说。", "Pinyin: Tā bú huì shuō.", "English: No, she can't."
                    ))
                    addDialogSection(container, "Dialog 2: 在厨房 (In the kitchen)", arrayOf(
                        "A: 中国菜好吃吗？", "Pinyin: Zhōngguócài hǎochī ma?", "English: Is Chinese food delicious?",
                        "B: 中国菜很好吃。", "Pinyin: Zhōngguócài hěn hǎochī.", "English: Chinese food is very delicious.",
                        "A: 你会做中国菜吗？", "Pinyin: Nǐ huì zuò Zhōngguócài ma?", "English: Can you cook Chinese food?",
                        "B: 我不会做。", "Pinyin: Wǒ bú huì zuò.", "English: No, I can't cook it."
                    ))
                    addDialogSection(container, "Dialog 3: 在办公室 (In the office)", arrayOf(
                        "A: 你会写汉字吗？", "Pinyin: Nǐ huì xiě Hànzì ma?", "English: Can you write Chinese characters?",
                        "B: 我会写。", "Pinyin: Wǒ huì xiě.", "English: Yes, I can write them.",
                        "A: 这个字怎么写？", "Pinyin: Zhège zì zěnme xiě?", "English: How do you write this character?",
                        "B: 对不起，这个字我会读，不会写。", "Pinyin: Duìbuqǐ, zhège zì wǒ huì dú, bú huì xiě.", "English: Sorry, I can read this character, but I don't know how to write it."
                    ))
                }
                7 -> {
                    tvTitle.text = "Chapter 7:\n今天几号\nWhat's the date today?"
                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 请问，今天几号？", "Pinyin: Qǐngwèn, jīntiān jǐ hào?", "English: Excuse me, what's the date today?",
                        "B: 今天九月一号。", "Pinyin: Jīntiān jiǔyuè yī hào.", "English: Today is September 1st.",
                        "A: 今天星期几？", "Pinyin: Jīntiān xīngqījǐ?", "English: What day of the week is it today?",
                        "B: 今天星期三。", "Pinyin: Jīntiān xīngqīsān.", "English: Today is Wednesday."
                    ))
                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 昨天是几月几号？", "Pinyin: Zuótiān shì jǐ yuè jǐ hào?", "English: What was the date yesterday?",
                        "B: 昨天是八月三十一号，星期二。", "Pinyin: Zuótiān shì bāyuè sānshíyī hào, xīngqī'èr.", "English: Yesterday was August 31st, Tuesday.",
                        "A: 明天是几月几号？", "Pinyin: Míngtiān shì jǐ yuè jǐ hào?", "English: What is the date tomorrow?",
                        "B: 明天是九月二号，星期四。", "Pinyin: Míngtiān shì jiǔyuè èr hào, xīngqīsì.", "English: Tomorrow is September 2nd, Thursday."
                    ))
                    addDialogSection(container, "Dialog 3: 在咖啡馆 (In the coffee house)", arrayOf(
                        "A: 明天星期六，你去学校吗？", "Pinyin: Míngtiān xīngqīliù, nǐ qù xuéxiào ma?", "English: Tomorrow is Saturday, are you going to school?",
                        "B: 我去学校。", "Pinyin: Wǒ qù xuéxiào.", "English: Yes, I'm going to school.",
                        "A: 你去学校做什么？", "Pinyin: Nǐ qù xuéxiào zuò shénme?", "English: What are you going to do at school?",
                        "B: 我去学校看书。", "Pinyin: Wǒ qù xuéxiào kàn shū.", "English: I am going to school to read books."
                    ))
                }
                8 -> {
                    tvTitle.text = "Chapter 8:\n我想喝茶\nI'd like some tea"
                    addDialogSection(container, "Dialog 1: 在餐馆 (In a restaurant)", arrayOf(
                        "A: 你想喝什么？", "Pinyin: Nǐ xiǎng hē shénme?", "English: What would you like to drink?",
                        "B: 我想喝茶。", "Pinyin: Wǒ xiǎng hē chá.", "English: I'd like some tea.",
                        "A: 你想吃什么？", "Pinyin: Nǐ xiǎng chī shénme?", "English: What would you like to eat?",
                        "B: 我想吃米饭。", "Pinyin: Wǒ xiǎng chī mǐfàn.", "English: I'd like rice."
                    ))
                    addDialogSection(container, "Dialog 2: 在客厅 (In the living room)", arrayOf(
                        "A: 下午你想做什么？", "Pinyin: Xiàwǔ nǐ xiǎng zuò shénme?", "English: What would you like to do this afternoon?",
                        "B: 下午我想去商店。", "Pinyin: Xiàwǔ wǒ xiǎng qù shāngdiàn.", "English: This afternoon I'd like to go to the store.",
                        "A: 你想买什么？", "Pinyin: Nǐ xiǎng mǎi shénme?", "English: What do you want to buy?",
                        "B: 我想买一个杯子。", "Pinyin: Wǒ xiǎng mǎi yí ge bēizi.", "English: I want to buy a cup."
                    ))
                    addDialogSection(container, "Dialog 3: 在商店 (In a store)", arrayOf(
                        "A: 你好！这个杯子多少钱？", "Pinyin: Nǐ hǎo! Zhège bēizi duōshao qián?", "English: Hello! How much is this cup?",
                        "B: 二十八块。", "Pinyin: Èrshíbā kuài.", "English: 28 yuan.",
                        "A: 那个杯子多少钱？", "Pinyin: Nàge bēizi duōshao qián?", "English: How much is that cup?",
                        "B: 那个杯子十八块钱。", "Pinyin: Nàge bēizi shíbā kuài qián.", "English: That cup is 18 yuan."
                    ))
                }
                9 -> {
                    tvTitle.text = "Chapter 9:\n你儿子在哪儿工作\nWhere does your son work?"
                    addDialogSection(container, "Dialog 1: 在客厅 (In the living room)", arrayOf(
                        "A: 小猫在哪儿？", "Pinyin: Xiǎomāo zài nǎr?", "English: Where is the kitty?",
                        "B: 小猫在那儿。", "Pinyin: Xiǎomāo zài nàr.", "English: The kitty is over there.",
                        "A: 小狗在哪儿？", "Pinyin: Xiǎogǒu zài nǎr?", "English: Where is the puppy?",
                        "B: 小狗在椅子下面。", "Pinyin: Xiǎogǒu zài yǐzi xiàmiàn.", "English: The puppy is under the chair."
                    ))
                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 你在哪儿工作？", "Pinyin: Nǐ zài nǎr gōngzuò?", "English: Where do you work?",
                        "B: 我在学校工作。", "Pinyin: Wǒ zài xuéxiào gōngzuò.", "English: I work in a school.",
                        "A: 你儿子在哪儿工作？", "Pinyin: Nǐ érzi zài nǎr gōngzuò?", "English: Where does your son work?",
                        "B: 我儿子在医院工作，他是医生。", "Pinyin: Wǒ érzi zài yīyuàn gōngzuò, tā Extrù shì yīshēng.", "English: My son works in a hospital, he is a doctor."
                    ))
                    addDialogSection(container, "Dialog 3: 在医院 (In the hospital)", arrayOf(
                        "A: 你爸爸在家吗？", "Pinyin: Nǐ bàba zài jiā ma?", "English: Is your father at home?",
                        "B: 不在家。", "Pinyin: Bú zài jiā.", "English: No, he isn't.",
                        "A: 他在哪儿呢？", "Pinyin: Tā zài nǎr ne?", "English: Where is he?",
                        "B: 他在医院。", "Pinyin: Tā zài yīyuàn.", "English: He is at the hospital."
                    ))
                }
                10 -> {
                    tvTitle.text = "Chapter 10:\n我能坐这儿吗\nCan I sit here?"
                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 桌子上有什么？", "Pinyin: Zhuōzi shàng yǒu shénme?", "English: What is on the table?",
                        "B: 桌子上有一个电脑和一本书。", "Pinyin: Zhuōzi shàng yǒu yí ge diànnǎo hé yì běn shū.", "English: There is a computer and a book on the table.",
                        "A: 杯子在哪儿？", "Pinyin: Bēizi zài nǎr?", "English: Where is the cup?",
                        "B: 杯子在桌子里。", "Pinyin: Bēizi zài zhuōzi lǐ.", "English: The cup is inside the desk."
                    ))
                    addDialogSection(container, "Dialog 2: 在健身房 (In the gym)", arrayOf(
                        "A: 前面那个人是谁？", "Pinyin: Qiánmiàn nàge rén shì shéi?", "English: Who is the person in front?",
                        "B: 他叫张哲，在学校工作。", "Pinyin: Tā jiào Zhāng Zhé, zài xuéxiào gōngzuò.", "English: His name is Zhang Zhe, he works at the school.",
                        "A: 后面那个人是谁？", "Pinyin: Hòumiàn nàge rén shì shéi?", "English: Who is the person behind?",
                        "B: 她叫谢朋，在商店工作。", "Pinyin: Tā jiào Xiè Péng, zài shāngdiàn gōngzuò.", "English: Her name is Xie Peng, she works at a shop."
                    ))
                    addDialogSection(container, "Dialog 3: 在商店 (In a store)", arrayOf(
                        "A: 这儿有人吗？", "Pinyin: Zhèr yǒu rén ma?", "English: Is anyone sitting here?",
                        "B: 没有。", "Pinyin: Méiyǒu.", "English: No.",
                        "A: 我能坐这儿吗？", "Pinyin: Wǒ néng zuò zhèr ma?", "English: Can I sit here?",
                        "B: 请坐。", "Pinyin: Qǐng zuò.", "English: Please sit."
                    ))
                }
                11 -> {
                    tvTitle.text = "Chapter 11:\n现在几点\nWhat's the time now?"
                    addDialogSection(container, "Dialog 1: 在客厅 (In the living room)", arrayOf(
                        "A: 现在几点？", "Pinyin: Xiànzài jǐ diǎn?", "English: What time is it now?",
                        "B: 现在十点十分。", "Pinyin: Xiànzài shí diǎn shí fēn.", "English: It's ten past ten now.",
                        "A: 中午几点吃饭？", "Pinyin: Zhōngwǔ jǐ diǎn chī fàn?", "English: When shall we have lunch?",
                        "B: 十二点吃饭。", "Pinyin: Shí'èr diǎn chī fàn.", "English: We eat at 12 o'clock."
                    ))
                    addDialogSection(container, "Dialog 2: 在客厅 (In the living room)", arrayOf(
                        "A: 爸爸什么时候回家？", "Pinyin: Bàba shénme shíhou huí jiā?", "English: When is father coming home?",
                        "B: 下午五点多。", "Pinyin: Xiàwǔ wǔ diǎn duō.", "English: After 5 o'clock in the afternoon.",
                        "A: 我们什么时候去看电影？", "Pinyin: Wǒmen shénme shíhou qù kàn diànyǐng?", "English: When are we going to watch the movie?",
                        "B: 六点三十分。", "Pinyin: Liù diǎn sānshí fēn.", "English: 6:30."
                    ))
                    addDialogSection(container, "Dialog 3: 在家里 (At home)", arrayOf(
                        "A: 我星期一去北京。", "Pinyin: Wǒ xīngqīyī qù Běijīng.", "English: I am going to Beijing on Monday.",
                        "A: 你想在北京住几天？", "Pinyin: Nǐ xiǎng zài Běijīng zhù jǐ tiān?", "English: How many days do you want to stay in Beijing?",
                        "B: 住三天。", "Pinyin: Zhù sān tiān.", "English: Stay for three days.",
                        "A: 星期五前能回家吗？", "Pinyin: Xīngqīwǔ qián néng huí jiā ma?", "English: Can you return home before Friday?",
                        "B: 能。", "Pinyin: Néng.", "English: Yes, I can."
                    ))
                }
                12 -> {
                    tvTitle.text = "Chapter 12:\n明天天气怎么样\nWhat will the weather be like tomorrow?"
                    addDialogSection(container, "Dialog 1: 在外面 (Outside)", arrayOf(
                        "A: 昨天天气怎么样？", "Pinyin: Zuótiān tiānqì zěnmeyàng?", "English: How was the weather yesterday?",
                        "B: 昨天热，下雨了。", "Pinyin: Zuótiān rè, xià yǔ le.", "English: Yesterday was hot and it rained.",
                        "A: 明天天气怎么样？", "Pinyin: Míngtiān tiānqì zěnmeyàng?", "English: What will the weather be like tomorrow?",
                        "B: 明天天气很好，不冷不热。", "Pinyin: Míngtiān tiānqì hěn hǎo, bù lěng bú rè.", "English: Tomorrow's weather will be very good, neither cold nor hot."
                    ))
                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 今天会下雨吗？", "Pinyin: Jīntiān huì xià yǔ ma?", "English: Will it rain today?",
                        "B: 今天不会下雨。", "Pinyin: Jīntiān bú huì xià yǔ.", "English: It won't rain today.",
                        "A: 王小姐今天会来吗？", "Pinyin: Wáng xiǎojiě jīntiān huì lái ma?", "English: Will Miss Wang come today?",
                        "B: 不会来，天气太冷了。", "Pinyin: Bú huì lái, tiānqì tài lěng le.", "English: No, she won't. The weather is too cold."
                    ))
                    addDialogSection(container, "Dialog 3: 在办公室 (In the office)", arrayOf(
                        "A: 你身体怎么样？", "Pinyin: Nǐ shēntǐ zěnmeyàng?", "English: How do you feel physically?",
                        "B: 我身体不太好。天气太热了，不爱吃饭。", "Pinyin: Wǒ shēntǐ bú tài hǎo. Tiānqì tài rè le, bú ài chī fàn.", "English: My health is not very good. The weather is too hot, I don't feel like eating.",
                        "A: 你多吃些水果，多喝水。", "Pinyin: Nǐ duō chī xiē shuǐguǒ, duō hē shuǐ.", "English: Eat more fruit and drink more water.",
                        "B: 谢谢你，医生。", "Pinyin: Xièxie nǐ, yīshēng.", "English: Thank you, doctor."
                    ))
                }
                13 -> {
                    tvTitle.text = "Chapter 13:\n他在吃药呢\nHe is feeding on medicine"
                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 喂，你在做什么呢？", "Pinyin: Wéi, nǐ zài zuò shénme ne?", "English: Hey, what are you doing?",
                        "B: 我在看书呢。", "Pinyin: Wǒ zài kàn shū ne.", "English: I am reading a book.",
                        "A: 大卫也在看书吗？", "Pinyin: Dàwèi yě zài kàn shū ma?", "English: Is David reading too?",
                        "B: 他没看书，他在学做中国菜呢。", "Pinyin: Tā méi kàn shū, tā zài xué zuò Zhōngguócài ne.", "English: He isn't reading, he is learning to cook Chinese food."
                    ))
                    addDialogSection(container, "Dialog 2: 在家里 (At home)", arrayOf(
                        "A: 那个正在打电话的是谁？", "Pinyin: Nàge zhèngzài dǎ diànhuà de shì shéi?", "English: Who is that person on the phone?",
                        "B: 是张老师，他在听老师说话呢。", "Pinyin: Shì Zhāng lǎoshī, tā zài tīng lǎoshī shuōhuà ne.", "English: That's Teacher Zhang, he is listening to his teacher talk."
                    ))
                    addDialogSection(container, "Dialog 3: 在外面 (Outside)", arrayOf(
                        "A: 昨天下午你去看电影了吗？", "Pinyin: Zuótiān xiàwǔ nǐ qù kàn diànyǐng le ma?", "English: Did you go to see a movie yesterday afternoon?",
                        "B: 没去，我在家里看电视呢。", "Pinyin: Méi qù, wǒ zài jiālǐ kàn diànshì ne.", "English: No, I stayed home watching TV.",
                        "A: 他呢？他在做什么？", "Pinyin: Tā ne? Tā zài zuò shénme?", "English: What about him? What was he doing?",
                        "B: 他在吃药呢，他生病了。", "Pinyin: Tā zài chī yào ne, tā shēng bìng le.", "English: He was taking medicine, he was sick."
                    ))
                }
                14 -> {
                    tvTitle.text = "Chapter 14:\n她买了不少衣服\nShe has bought a lot of clothes"
                    addDialogSection(container, "Dialog 1: 在商店 (In a store)", arrayOf(
                        "A: 昨天上午你去哪儿了？", "Pinyin: Zuótiān shàngwǔ nǐ qù nǎr le?", "English: Where did you go yesterday morning?",
                        "B: 我去商店买东西了。", "Pinyin: Wǒ qù shāngdiàn mǎi dōngxi le.", "English: I went to the store to buy things.",
                        "A: 你买什么了？", "Pinyin: Nǐ mǎi shénme le?", "English: What did you buy?",
                        "B: 我买了一点儿苹果。", "Pinyin: W推 mǎile yìdiǎnr píngguǒ.", "English: I bought a few apples."
                    ))
                    addDialogSection(container, "Dialog 2: 在商店 (In a store)", arrayOf(
                        "A: 你看见张先生了吗？", "Pinyin: Nǐ kànjiàn Zhāng xiānsheng le ma?", "English: Have you seen Mr. Zhang?",
                        "B: 看见了，他去学开车了。", "Pinyin: Kànjiàn le, tā qù xué kāi chē le.", "English: Yes, he went to learn to drive.",
                        "A: 他什么时候能回来？", "Pinyin: Tā shénme shíhou néng huílái?", "English: When can he come back?",
                        "B: 四十分钟后回来。", "Pinyin: Sìshí fēnzhōng hòu huílái.", "English: After forty minutes."
                    ))
                    addDialogSection(container, "Dialog 3: 在商店门口 (Outside a store)", arrayOf(
                        "A: 王小姐买什么了？", "Pinyin: Wáng xiǎojiě mǎi shénme le?", "English: What did Miss Wang buy?",
                        "B: 她买了不少衣服。", "Pinyin: Tā mǎile bùshǎo yīfu.", "English: She bought quite a lot of clothes.",
                        "A: 你买什么了？", "Pinyin: Nǐ mǎi shénme le?", "English: What did you buy?",
                        "B: 我没买，这些都是王小姐的东西。", "Pinyin: Wǒ méi mǎi, zhèxiē dōu shì Wáng xiǎojiě de dōngxi.", "English: I didn't buy anything, these are all Miss Wang's things."
                    ))
                }
                15 -> {
                    tvTitle.text = "Chapter 15:\n我是坐出租车来的\nI came by taxi"
                    addDialogSection(container, "Dialog 1: 在学校 (In the school)", arrayOf(
                        "A: 你和李小姐是什么时候认识的？", "Pinyin: Nǐ hé Lǐ xiǎojiě shì shénme shíhou rènshi de?", "English: When did you and Miss Li first meet?",
                        "B: 我们是二0一一年九月认识的。", "Pinyin: Wǒmen shì èr líng yī yī nián jiǔyuè rènshi de.", "English: We met in September 2011.",
                        "A: 你们在哪儿认识的？", "Pinyin: Nǐmen zài nǎr rènshi de?", "English: Where did you meet?",
                        "B: 我们是在学校认识的，她是我大学同学。", "Pinyin: Wǒmen Extrù zài xuéxiào rènshi de, tā shì wǒ dàxué tóngxué.", "English: We met at school, she was my university classmate."
                    ))
                    addDialogSection(container, "Dialog 2: 在饭馆 (In a restaurant)", arrayOf(
                        "A: 你们是怎么来饭馆 of 的？", "Pinyin: Nǐmen shì zěnme lái fànguǎn de?", "English: How did you get to the restaurant?",
                        "B: 我们是坐出租车来的。", "Pinyin: Wǒmen shì zuò chūzūchē lái de.", "English: We came by taxi.",
                        "A: 李先生呢？", "Pinyin: Lǐ xiānsheng ne?", "English: What about Mr. Li?",
                        "B: 他是和朋友一块儿开车来的。", "Pinyin: Tā shì hé péngyou yíkuàir kāi chē lái de.", "English: He drove here together with his friends."
                    ))
                    addDialogSection(container, "Dialog 3: 在公司 (In the company)", arrayOf(
                        "A: 很高兴认识您，李小姐。", "Pinyin: Hěn gāoxìng rènshi nín, Lǐ xiǎojiě.", "English: Very nice to meet you, Miss Li.",
                        "B: 认识您我也很高兴。", "Pinyin: Rènshi nín wǒ yě hěn gāoxìng.", "English: Nice to meet you too.",
                        "A: 听张先生说，您是坐飞机来北京的？", "Pinyin: Tīng Zhāng xiānsheng shuō, nín shì zuò fēijī lái Běijīng de?", "English: I heard Mr. Zhang say that you came to Beijing by plane?",
                        "B: 对，我是昨天坐飞机来的。", "Pinyin: Duì, wǒ shì zuótiān zuò fēijī lái de.", "English: Yes, I flew here yesterday."
                    ))
                }
            }
        } 
        
        // Render HSK 2 contents cleanly
        else if (hskLevel == 2) {
            // Your actual HSK 2 chapters stay here cleanly
            when (chapterNum) {
                1 -> {
                    tvTitle.text = "Chapter 1:\n九月去北京旅游最好\nSeptember is the best time to visit Beijing"

                    addDialogSection(container, "Dialog 1: 在学校 (In the school)", arrayOf(
                        "A: 我要去北京旅游，你觉得什么时候去最好？", "Pinyin: Wǒ yào qù Běijīng lǚyóu, nǐ juéde shénme shíhou qù zuì hǎo?", "English: I'm thinking of a trip to Beijing. When do you think is the best time?",
                        "B: 九月去北京旅游最好。", "Pinyin: Jiǔ yuè qù Běijīng lǚyóu zuì hǎo.", "English: September is the best time to visit Beijing.",
                        "A: 为什么？", "Pinyin: Wèi shénme?", "English: Why?",
                        "B: 九月的北京天气不冷也不热。", "Pinyin: Jiǔ yuè de Běijīng tiānqì bù lěng yě bú rè.", "English: Because it's neither cold nor hot there in September."
                    ))

                    addDialogSection(container, "Dialog 2: 看照片 (Looking at a picture)", arrayOf(
                        "A: 你喜欢什么运动？", "Pinyin: Nǐ xǐhuan shénme yùndòng?", "English: What sport do you like?",
                        "B: 我最喜欢踢足球。", "Pinyin: Wǒ zuì xǐhuan tī zúqiú.", "English: I like playing football.",
                        "A: 下午我们一起去踢足球吧。", "Pinyin: Xiàwǔ wǒmen yìqǐ qù tī zúqiú ba.", "English: Let's go to play football this afternoon.",
                        "B: 好啊！", "Pinyin: Hǎo a!", "English: Great!"
                    ))

                    addDialogSection(container, "Dialog 3: 在家里 (At home)", arrayOf(
                        "A: 我们要不要买几个新的椅子？", "Pinyin: Wǒmen yào bu yào mǎi jǐ ge xīn de yǐzi?", "English: Don't you think we should buy some new chairs?",
                        "B: 好啊。什么时候去买？", "Pinyin: Hǎo a. Shénme shíhou qù mǎi?", "English: Yes. When shall we go to buy them?",
                        "A: 明天下午怎么样？你明天几点能回来？", "Pinyin: Míngtiān xiàwǔ zěnmeyàng? Nǐ míngtiān jǐ diǎn néng huílái?", "English: What about tomorrow afternoon? When will you be back tomorrow?",
                        "B: 三点多。", "Pinyin: Sān diǎn duō.", "English: A little bit later after three o'clock, maybe later."
                    ))

                    addDialogSection(container, "Dialog 4: 在家里 (At home)", arrayOf(
                        "A: 桌子下面有个猫。", "Pinyin: Zhuōzi xiàmiàn yǒu ge māo.", "English: There is a cat under the table.",
                        "B: 那是我的猫，它叫花花。", "Pinyin: Nà shì wǒ de māo, tā jiào Huāhua.", "English: It's my cat Huahua.",
                        "A: 它很漂亮。", "Pinyin: Tā hěn piàoliang.", "English: It's beautiful.",
                        "B: 是啊，我觉得它的眼睛最漂亮。", "Pinyin: Shì a, wǒ juéde tā de yǎnjing zuì piàoliang.", "English: Yes. I think it has the most beautiful eyes.",
                        "A: 它多大了？", "Pinyin: Tā duō dà le?", "English: How old is it?",
                        "B: 六个月多。", "Pinyin: Liù ge duō yuè.", "English: More than six months."
                    ))
                }

                2 -> {
                    tvTitle.text = "Chapter 2:\n我每天六点起床\nI get up at six every day"

                    addDialogSection(container, "Dialog 1: 在运动场 (On the playground)", arrayOf(
                        "A: 你很少生病，是不是喜欢运动？", "Pinyin: Nǐ hěn shǎo shēng bìng, shì bu shì xǐhuan yùndòng?", "English: You seldom get sick. I guess you like doing sports, don't you?",
                        "B: 是啊，我每天早上都要出去跑步。", "Pinyin: Shì a, wǒ měi tiān zǎoshang dōu yào chūqu pǎo bù.", "English: Yes. I go out for a jog every morning.",
                        "A: 你每天几点起床？", "Pinyin: Nǐ měi tiān jǐ diǎn qǐ chuáng?", "English: What time do you get up?",
                        "B: 我每天六点起床。", "Pinyin: Wǒ měi tiān liù diǎn qǐ chuáng.", "English: I get up at six every day."
                    ))

                    addDialogSection(container, "Dialog 2: 在医院 (In the hospital)", arrayOf(
                        "A: 吃药了吗？现在身体怎么样？", "Pinyin: Chī yào le ma? Xiànzài shēntǐ zěnmeyàng?", "English: Did you take your medicine? How do you feel now?",
                        "B: 吃了。现在好多了。", "Pinyin: Chī le. Xiànzài hǎo duō le.", "English: Yes, I did. I feel much better now.",
                        "A: 什么时候能出院？", "Pinyin: Shénme shíhou néng chū yuàn?", "English: When can you leave the hospital?",
                        "B: 医生说下个星期。", "Pinyin: Yīshēng shuō xià ge xīngqī.", "English: Next week according to the doctor."
                    ))

                    addDialogSection(container, "Dialog 3: 在操场 (On the playground)", arrayOf(
                        "A: 大卫今年多大？", "Pinyin: Dàwèi jīnnián duō dà?", "English: How old is David?",
                        "B: 二十多岁。", "Pinyin: Èrshí duō suì.", "English: Above 20 years old.",
                        "A: 他多高？", "Pinyin: Tā duō gāo?", "English: How tall is he?",
                        "B: 一米八几。", "Pinyin: Yī mǐ bā jǐ.", "English: He is more than 180 centimeters tall.",
                        "A: 你怎么知道这么多啊？", "Pinyin: Nǐ zěnme zhīdào zhème duō a?", "English: How come you know so much about him?",
                        "B: 他是我同学。", "Pinyin: Tā shì wǒ tóngxué.", "English: He is my classmate."
                    ))

                    addDialogSection(container, "Dialog 4: 在房间 (In the room)", arrayOf(
                        "A: 张老师星期六也不休息啊？", "Pinyin: Zhāng lǎoshī xīngqīliù yě bù xiūxi a?", "English: Doesn't Mr. Zhang take Saturday off?",
                        "B: 是啊，他这几天很忙，没有时间休息。", "Pinyin: Shì a, tā zhè jǐ tiān hěn máng, méiyǒu shíjiān xiūxi.", "English: No. He has been busy lately. He has no time to rest.",
                        "A: 那会很累吧？", "Pinyin: Nà huì hěn lèi ba?", "English: That must be really tiring.",
                        "B: 他每天回来都很累。", "Pinyin: Tā měi tiān huílái dōu hěn lèi.", "English: Every day he comes home exhausted."
                    ))
                }

                3 -> {
                    tvTitle.text = "Chapter 3:\n左边那个红色的是我的\nThe red one on the left is mine"

                    addDialogSection(container, "Dialog 1: 在房间 (In the room)", arrayOf(
                        "A: 这块手表是你的吗？", "Pinyin: Zhè kuài shǒubiǎo shì nǐ de ma?", "English: Is this watch yours?",
                        "B: 不是我的。是我爸爸的。", "Pinyin: Bú shì wǒ de. Shì wǒ bàba de.", "English: No, it isn't. It's my father's.",
                        "A: 多少钱买的？", "Pinyin: Duōshao qián mǎi de?", "English: How much is it?",
                        "B: 三千多块。", "Pinyin: Sānqiān duō kuài.", "English: More than 3,000 yuan."
                    ))

                    addDialogSection(container, "Dialog 2: 在家里 (At home)", arrayOf(
                        "A: 这是今天早上的报纸吗？", "Pinyin: Zhè shì jīntiān zǎoshang de bàozhǐ ma?", "English: Is it this morning's newspaper?",
                        "B: 不是，是昨天的。", "Pinyin: Bú shì, shì zuótiān de.", "English: No, it isn't. It's yesterday's.",
                        "A: 你听，是不是送报纸的来了？", "Pinyin: Nǐ tīng, shì bu shì sòng bàozhǐ de lái le?", "English: Listen. Is that the man who delivers newspaper?",
                        "B: 我看一下。不是，是送牛奶的。", "Pinyin: Wǒ kàn yíxià. Bú shì, shì sòng niúnǎi de.", "English: Let me see. No, it's the milkman."
                    ))

                    addDialogSection(container, "Dialog 3: 在家里 (At home)", arrayOf(
                        "A: 这是谁的房间？", "Pinyin: Zhè shì shéi de fángjiān?", "English: Whose room is this?",
                        "B: 这是我和我丈夫的，旁边那个小的房间是我女儿的。", "Pinyin: Zhè shì wǒ hé wǒ zhàngfu de, pángbiān nàge xiǎo de fángjiān shì wǒ nǚ'ér de.", "English: It's my husband's and mine. The small one beside it is my daughter's.",
                        "A: 你女儿的房间真漂亮！都是粉色的。", "Pinyin: Nǐ nǚ'ér de fángjiān zhēn piàoliang! Dōu shì fěnsè de.", "English: Your daughter's room is so pretty! It's all pink.",
                        "B: 是啊，粉色是我女儿最喜欢的颜色。", "Pinyin: Shì a, fěnsè shì wǒ nǚ'ér zuì xǐhuan de yánsè.", "English: Yes. Pink is her favorite color."
                    ))

                    addDialogSection(container, "Dialog 4: 在办公室 (In the office)", arrayOf(
                        "A: 你看见我的杯子了吗？", "Pinyin: Nǐ kànjiàn wǒ de bēizi le ma?", "English: Have you seen my cup?",
                        "B: 这里有几个杯子，哪个是你的？", "Pinyin: Zhèlǐ yǒu jǐ ge bēizi, nǎge shì nǐ de?", "English: Here are a few cups. Which one is yours?",
                        "A: 左边那个红色的是我的。", "Pinyin: Zuǒbian nàge hóngsè de shì wǒ de.", "English: The red one on the left is mine.",
                        "B: 给你。", "Pinyin: Gěi nǐ.", "English: Here you are."
                    ))
                }

                4 -> {
                    tvTitle.text = "Chapter 4:\n这个工作是他帮我介绍的\nHe recommended me for this job"

                    addDialogSection(container, "Dialog 1: 在教室 (In the classroom)", arrayOf(
                        "A: 生日快乐！这是送给你的！", "Pinyin: Shēngrì kuàilè! Zhè shì sòng gěi nǐ de!", "English: Happy birthday! This is for you.",
                        "B: 是什么？是一本书吗？", "Pinyin: Shì shénme? Shì yì běn shū ma?", "English: What is it? Is it a book?",
                        "A: 对，这本书是我写的。", "Pinyin: Duì, zhè běn shū shì wǒ xiě de.", "English: Yes. A book written by me.",
                        "B: 太谢谢你了！", "Pinyin: Tài xièxie nǐ le!", "English: Thank you so much!"
                    ))

                    addDialogSection(container, "Dialog 2: 在家里 (At home)", arrayOf(
                        "A: 早上有你一个电话。", "Pinyin: Zǎoshang yǒu nǐ yí ge diànhuà.", "English: Someone called you this morning.",
                        "B: 电话是谁打的？", "Pinyin: Diànhuà ...?", "English: Who?",
                        "A: 不知道，是儿子接的。", "Pinyin: Bù zhīdào, shì érzi jiē de.", "English: I don't know. Our son answered it.",
                        "B: 好，晚上我问一下儿子。", "Pinyin: Hǎo, wǎnshang wǒ wèn yíxià érzi.", "English: OK. I'll ask him about it this evening."
                    ))

                    addDialogSection(container, "Dialog 3: 在运动场 (On the playground)", arrayOf(
                        "A: 你喜欢踢足球吗？", "Pinyin: Nǐ xǐhuan tī zúqiú ma?", "English: Do you like playing football?",
                        "B: 非常喜欢。", "Pinyin: Fēicháng xǐhuan.", "English: Yes, very much.",
                        "A: 你是什么时候开始踢足球的？", "Pinyin: Nǐ shì shénme shíhou kāishǐ tī zúqiú de?", "English: When did you begin to play football?",
                        "B: 我十一岁的时候开始踢足球，已经踢了十年了。", "Pinyin: Wǒ shíyī suì de shíhou kāishǐ tī zúqiú, yǐjīng tī le shí nián le.", "English: I was 11 when I played football for the first time. It has been 10 years."
                    ))

                    addDialogSection(container, "Dialog 4: 在公司 (In the company)", arrayOf(
                        "A: 你在这儿工作多长时间了？", "Pinyin: Nǐ zài zhèr gōngzuò duō cháng shíjiān le?", "English: How long have you been working here?",
                        "B: 已经两年多了，我是2011年来的。", "Pinyin: Yǐjīng liǎng nián duō le, wǒ shì èr líng yī yī nián lái de.", "English: More than two years, since 2011.",
                        "A: 你认识谢先生吗？", "Pinyin: Nǐ rènshi Xiè xiānsheng ma?", "English: Do you know Mr. Xie?",
                        "B: 认识，我们是大学同学，这个工作是他帮我介绍的。", "Pinyin: Rènshi, wǒmen shì dàxué tóngxué, zhège gōngzuò shì tā bāng wǒ jièshào de.", "English: Yes. He is my college classmate. He recommended me for this job."
                    ))
                }

                5 -> {
                    tvTitle.text = "Chapter 5:\n就买这件吧\nTake this one"

                    addDialogSection(container, "Dialog 1: 在家里 (At home)", arrayOf(
                        "A: 晚上我们去饭馆吃饭，怎么样？", "Pinyin: Wǎnshang wǒmen qù fànguǎn chī fàn, zěnmeyàng?", "English: Let's go to a restaurant for dinner. What do you think?",
                        "B: 我不想去外面吃，我想在家吃。", "Pinyin: Wǒ bù xiǎng qù wàimiàn chī, wǒ xiǎng zài jiā chī.", "English: I don't want to eat out. I want to eat at home.",
                        "A: 那你准备做什么呢？", "Pinyin: Nà nǐ zhǔnbèi zuò shénme ne?", "English: What are you planning to cook?",
                        "B: 就做你爱吃的鱼吧。", "Pinyin: Jiù zuò nǐ ài chī de yú ba.", "English: I'm thinking of fish, your favorite."
                    ))

                    addDialogSection(container, "Dialog 2: 在商店 (In a store)", arrayOf(
                        "A: 帮我看一下这件衣服怎么样。", "Pinyin: Bāng wǒ kàn yíxià zhè jiàn yīfu zěnmeyàng.", "English: What do you think of this garment?",
                        "B: 颜色还可以，就是有点儿大。", "Pinyin: Yánsè hái kěyǐ, jiùshì yǒudiǎnr dà.", "English: The color is OK, but it seems too large.",
                        "A: 这件小的怎么样？", "Pinyin: Zhè jiàn xiǎo de zěnmeyàng?", "English: What about this small one?",
                        "B: 这件不错，就买这件吧。", "Pinyin: Zhè jiàn búcuò, jiù mǎi zhè jiàn ba.", "English: This one is good. Take this one."
                    ))

                    addDialogSection(container, "Dialog 3: 在教室 (In the classroom)", arrayOf(
                        "A: 今天去不去打球？", "Pinyin: Jīntiān qù bu qù dǎ qiú?", "English: Will you go to play the ball today?",
                        "B: 这两天有点儿累，不去打球了。", "Pinyin: Zhè liǎng tiān yǒudiǎnr lèi, bú qù dǎ qiú le.", "English: No, I won't. I've been feeling tired lately.",
                        "A: 你在做什么呢？是在想昨天的考试吗？", "Pinyin: Nǐ zài zuò shénme ne? Shì zài xiǎng zuótiān de kǎoshì ma?", "English: What are you doing? Are you thinking about yesterday's test?",
                        "B: 是啊，我觉得听和说还可以，读和写不好，很多字我都不知道是什么意思。", "Pinyin: Shì a, wǒ juéde tīng hé shuō hái kěyǐ, dú hé xiě bù hǎo, hěn duō zì wǒ dōu bù zhīdào shì shénme yìsi.", "English: Yes. I think I did OK in listening and speaking, but not in reading and writing. I didn't know the meanings of many characters."
                    ))

                    addDialogSection(container, "Dialog 4: 在公司 (In the company)", arrayOf(
                        "A: 休息一下吧，喝咖啡吗？", "Pinyin: Xiūxi yíxià ba, hē kāfēi ma?", "English: Let's take a rest. Would you like some coffee?",
                        "B: 不喝了，我已经喝两杯了。", "Pinyin: Bù hē le, wǒ yǐjīng hē liǎng bēi le.", "English: No, thanks. I've already had two cups.",
                        "A: 是啊，咖啡喝多了对身体不好。", "Pinyin: Shì a, kāfēi hē duō le duì shēntǐ bù hǎo.", "English: Right. Too much coffee is bad for our health.",
                        "B: 以后我少喝点儿，每天喝一杯。", "Pinyin: Yǐhòu wǒ shǎo hē diǎnr, měi tiān hē yì bēi.", "English: I'll drink less coffee. One cup a day."
                    ))
                }

                6 -> {
                    tvTitle.text = "Chapter 6:\n你怎么不吃了\nWhy don't you eat more"

                    addDialogSection(container, "Dialog 1: 在学校 (In the school)", arrayOf(
                        "A: 你知道小王今天什么时候来学校吗？", "Pinyin: Nǐ zhīdào Xiǎo Wáng jīntiān shénme shíhou lái xuéxiào ma?", "English: Do you know when Xiao Wang will come to school today?",
                        "B: 他已经来了。", "Pinyin: Tā yǐjīng lái le.", "English: He is already here.",
                        "A: 你怎么知道他来了？", "Pinyin: Nǐ zěnme zhīdào tā lái le?", "English: How do you know?",
                        "B: 我在门外看见他的自行车了。", "Pinyin: Wǒ zài mén wài kànjiàn tā de zìxíngchē le.", "English: I saw his bike outside the door."
                    ))

                    addDialogSection(container, "Dialog 2: 在饭馆 (In a restaurant)", arrayOf(
                        "A: 今天的羊肉很好吃，你怎么不吃了？", "Pinyin: Jīntiān de yángròu hěn hǎochī, nǐ zěnme bù chī le?", "English: The mutton today is excellent. Why don't you eat more?",
                        "B: 这个星期天天都吃羊肉，不想吃了。", "Pinyin: Zhège xīngqī tiāntiān dōu chī yángròu, bù xiǎng chī le.", "English: I eat mutton every day this week. I don't want to eat it any more.",
                        "A: 那你还想吃什么？", "Pinyin: Nà nǐ hái xiǎng chī shénme?", "English: What would you like then?",
                        "B: 来一点儿面条吧。", "Pinyin: Lái yìdiǎnr miàntiáo ba.", "English: Some noodles please."
                    ))

                    addDialogSection(container, "Dialog 3: 在健身房 (In the gym)", arrayOf(
                        "A: 昨天你们怎么都没去打篮球？", "Pinyin: Zuótiān nǐmen zěnme dōu méi qù dǎ lánqiú?", "English: Why didn't you guys go to play basketball yesterday?",
                        "B: 因为昨天下雨，所以我们都没去. 我去游泳了。", "Pinyin: Yīnwèi zuótiān xià yǔ, suǒyǐ wǒmen dōu méi qù. Wǒ qù yóu yǒng le.", "English: Because it rained yesterday. I went swimming.",
                        "A: 你经常游泳吗？", "Pinyin: Nǐ jīngcháng yóu yǒng ma?", "English: Do you often swim?",
                        "B: 这个月我天天游泳，我现在七十公斤了。", "Pinyin: Zhège yuè wǒ tiāntiān yóu yǒng, wǒ xiànzài qīshí gōngjīn le.", "English: I swim every day this month. I weigh 70 kilograms now."
                    ))

                    addDialogSection(container, "Dialog 4: 在办公室 (In the office)", arrayOf(
                        "A: 这两天怎么没看见小张？", "Pinyin: Zhè liǎng tiān zěnme méi kànjiàn Xiǎo Zhāng?", "English: I haven't seen Xiao Zhang for days. What's going on?",
                        "B: 他去北京了。", "Pinyin: Tā qù Běijīng le.", "English: He has gone to Beijing.",
                        "A: 去北京了？是去旅游吗？", "Pinyin: Qù Běijīng le? Shì qù lǚyóu ma?", "English: Gone to Beijing? For traveling?",
                        "B: 不是，听说 community 是去看他姐姐。", "Pinyin: Bú shì, tīngshuō shì qù kàn tā jiějie.", "English: No. Visiting his elder sister, as far as I've heard."
                    ))
                }

                7 -> {
                    tvTitle.text = "Chapter 7:\n你家离公司远吗\nDo you live far from your company"

                    addDialogSection(container, "Dialog 1: 在家里 (At home)", arrayOf(
                        "A: 大卫回来了吗？", "Pinyin: Dàwèi huílái le ma?", "English: Is David back?",
                        "B: 没有，他还在教室学习呢。", "Pinyin: Méiyǒu, tā hái zài jiàoshì xuéxí ne.", "English: No. He is still studying in the classroom.",
                        "A: 已经9点多了，他怎么还在学习？", "Pinyin: Yǐjīng jiǔ diǎn duō le, tā zěnme hái zài xuéxí?", "English: It's after 9 o'clock. Why is he still studying?",
                        "B: 明天有考试，他说今天 festival 要好好准备。", "Pinyin: Míngtiān yǒu kǎoshì, tā shuō jīntiān yào hǎohǎo zhǔnbèi.", "English: There will be a test tomorrow. He said he'll work hard in preparation for it today."
                    ))

                    addDialogSection(container, "Dialog 2: 去机场的路上 (On the way to the airport)", arrayOf(
                        "A: 你现在在哪儿呢？", "Pinyin: Nǐ xiànzài zài nǎr ne?", "English: Where are you now?",
                        "B: 在去机场的路上。你已经到了吗？", "Pinyin: Zài qù jīchǎng de lùshang. Nǐ yaǐjīng dàole ma?", "English: I'm on the way to the airport. Have you arrived?",
                        "A: 我下飞机了。你还有多长时间能到这儿？", "Pinyin: Wǒ xià fēijī le. Nǐ hái yǒu duō cháng shíjiān néng dào zhèr?", "English: I've got off the plane. How many more minutes do you need to get here?",
                        "B: 二十分钟就到。", "Pinyin: Èrshí fēnzhōng jiù dào.", "English: In 20 minutes."
                    ))

                    addDialogSection(container, "Dialog 3: 在健身房 (In the gym)", arrayOf(
                        "A: 你家离公司远吗？", "Pinyin: Nǐ jiā lí gōngsī yuǎn ma?", "English: Do you live far from your company?",
                        "B: 很远，坐公共汽车要一个多小时呢！", "Pinyin: Hěn yuǎn, zuò gōnggòng qìchē yào yí ge duō xiǎoshí ne!", "English: Yes, very far. It takes more than one hour by bus.",
                        "A: 坐公共汽车太慢了，你怎么不开车？", "Pinyin: Zuò gōnggòng qìchē tài màn le, nǐ zěnme bù kāi chē?", "English: Buses are slow. Why don't you drive?",
                        "B: 开车也不快，路上车太多了！", "Pinyin: Kāi chē yě bú kuài, lùshang chē tài duō le!", "English: It's not fast either. There are too many cars on the road."
                    ))

                    addDialogSection(container, "Dialog 4: 在路上 (On the way)", arrayOf(
                        "A: 今天晚上我们一起吃饭吧，给你过生日。", "Pinyin: Jīntiān wǎnshang wǒmen yìqǐ chī fàn ba, gěi nǐ guò shēngrì.", "English: Let's have dinner together tonight to celebrate your birthday.",
                        "B: 今天？离我的生日还有一个多星期呢！", "Pinyin: Jīntiān? Lí wǒ de shēngrì hái yǒu yí ge duō xīngqī ne!", "English: Tonight? My birthday is more than one week later.",
                        "A: 下个星期我要去北京，今天过吧。", "Pinyin: Xià ge xīngqī wǒ yào qù Běijīng, jīntiān guò ba.", "English: Next week I'll go to Beijing. Let's celebrate it today.",
                        "B: 好吧，离这儿不远有一个中国饭馆，走几分钟就到了。", "Pinyin: Hǎo ba, lí zhèr bù yuǎn yǒu yí ge Zhōngguó fànguǎn, zǒu jǐ fēnzhōng jiù dàole.", "English: Fine. There's a Chinese restaurant nearby, only a few minutes' walk away."
                    ))
                }

                8 -> {
                    tvTitle.text = "Chapter 8:\n让我想想再告诉你\nLet me think about it and I'll tell you later"

                    addDialogSection(container, "Dialog 1: 在教室 (In the classroom)", arrayOf(
                        "A: 我们下午去看电影，好吗？", "Pinyin: Wǒmen xiàwǔ qù kàn diànyǐng, hǎo ma?", "English: Let's go to see a movie this afternoon, shall we?",
                        "B: 今天下午我没有时间，明天下午再去吧。", "Pinyin: Jīntiān xiàwǔ wǒ méiyǒu shíjiān, míngtiān xiàwǔ zài qù ba.", "English: I'm not free this afternoon. Let's go tomorrow afternoon.",
                        "A: 你想看什么电影？", "Pinyin: Nǐ xiǎng kàn shénme diànyǐng?", "English: Which movie would you like to see?",
                        "B: 让我想想再告诉你。", "Pinyin: Ràng wǒ xiǎngxiang zài gàosu nǐ.", "English: Let me think about it and I'll tell you later."
                    ))

                    addDialogSection(container, "Dialog 2: 在宿舍 (In the Dorm)", arrayOf(
                        "A: 外边天气很好，我们出去运动运动吧！", "Pinyin: Wàibian tiānqì hěn hǎo, wǒmen chūqu yùndòng yùndòng ba!", "English: It's a nice day outside. Let's go out to do some exercise.",
                        "B: 你等等我，好吗？王老师让我给大卫打个电话。", "Pinyin: Nǐ děngdeng wǒ, hǎo ma? Wáng lǎoshī ràng wǒ gěi Dàwèi dǎ ge diànhuà.", "English: Please wait for me for a minute, will you? Professor Wang asked me to give David a call.",
                        "A: 回来再打吧。找大卫有什么事情吗？", "Pinyin: Huílái zài dǎ ba. Zhǎo Dàwèi yǒu shénme shìqing ma?", "English: Call him after we come back. What's the matter?",
                        "B: 听说大卫病了，我想找时间去看看他。", "Pinyin: Tīngshuō Dàwèi bìng le, wǒ xiǎng zhǎo shíjiān qù kànkan tā.", "English: I heard that David is sick. I want to visit him sometime."
                    ))

                    addDialogSection(container, "Dialog 3: 在宾馆的前台 (At the front desk of a hotel)", arrayOf(
                        "A: 服务员，我房间的门打不开了。", "Pinyin: Fúwùyuán, wǒ fángjiān de mén dǎ bù kāi le.", "English: Excuse me, I can't open my door.",
                        "B: 您住哪个房间？", "Pinyin: Nín zhù nǎge fángjiān?", "English: Which room do you stay in?",
                        "A: 317。", "Pinyin: Sān yāo qī.", "English: Room 317.",
                        "B: 好的，我叫人去看看。", "Pinyin: Hǎo de, wǒ jiào rén qù kànkan.", "English: OK. I'll send someone to have a check."
                    ))

                    addDialogSection(container, "Dialog 4: 在商店 (In a store)", arrayOf(
                        "A: 你看看这几件衣服怎么样。", "Pinyin: Nǐ kànkan zhè jǐ jiàn yīfu zěnmeyàng.", "English: What do you think of these dresses?",
                        "B: 这件白的有点儿长，那件黑的有点儿贵。", "Pinyin: Zhè jiàn bái de yǒudiǎnr cháng, nà jiàn hēi de yǒudiǎnr guì.", "English: This white one is a little bit too long. That black one is a bit expensive.",
                        "A: 这件红的呢？这是今天新来的。", "Pinyin: Zhè jiàn hóng de ne? Zhè shì jīntiān xīn lái de.", "English: What about this red one? This one has just got here today.",
                        "B: 让我再看看。", "Pinyin: Ràng wǒ zài kànkan.", "English: Thanks. I'll look around."
                    ))
                }

                9 -> {
                    tvTitle.text = "Chapter 9:\n题太多，我没做完\nThere were too many questions; I didn't finish all of them"

                    addDialogSection(container, "Dialog 1: 打电话 (On the phone)", arrayOf(
                        "A: 你好！请问张欢在吗？", "Pinyin: Nǐ hǎo! Qǐngwèn Zhāng Huàn zài ma?", "English: Hello! May I speak to Zhang Huan?",
                        "B: 你打错了，我们这儿没有叫张欢的。", "Pinyin: Nǐ dǎcuò le, wǒmen zhèr méiyǒu jiào Zhāng Huàn de.", "English: You've got the wrong number. There isn't a person called Zhang Huan here.",
                        "A: 对不起。", "Pinyin: Duìbuqǐ.", "English: I'm sorry."
                    ))

                    addDialogSection(container, "Dialog 2: 在学校 (In the school)", arrayOf(
                        "A: 您从几岁开始学习跳舞？", "Pinyin: Nín cóng jǐ suì kāishǐ xuéxí tiào wǔ?", "English: At what age did you start to learn dancing?",
                        "B: 我第一次跳舞是在七岁的时候。", "Pinyin: Wǒ dì yī cì tiào wǔ shì zài qī suì de shíhou.", "English: I was seven when I danced for the first time.",
                        "A: 我女儿今年也七岁了。我希望她能跟您学跳舞，可以吗？", "Pinyin: Wǒ nǚ'ér jīnnián yě qī suì le. Wǒ xīwàng tā néng gēn nín xué tiào wǔ, kěyǐ ma?", "English: My daughter is seven now. I hope she can learn to dance from you, can she?",
                        "B: 没问题，非常欢迎。", "Pinyin: Méi wèntí, fēicháng huānyíng.", "English: Sure. It's my pleasure."
                    ))

                    addDialogSection(container, "Dialog 3: 在家里 (At home)", arrayOf(
                        "A: 你知道吗？大卫找到工作了。", "Pinyin: Nǐ zhīdào ma? Dàwèi zhǎodào gōngzuò le.", "English: You know what? David has got a job.",
                        "B: 太好了！他从什么时候开始上班？", "Pinyin: Tài hǎo le! Tā cóng shénme shíhou kāishǐ shàng bān?", "English: That's great! When will he start to work?",
                        "A: 从下个星期一开始。", "Pinyin: Cóng xià ge xīngqīyī kāishǐ.", "English: Next Monday.",
                        "B: 这是他的第一个工作，希望他能喜欢。", "Pinyin: Zhè shì tā de dì yī ge gōngzuò, xīwàng tā néng xǐhuan.", "English: This is his first job. I hope he will like it."
                    ))

                    addDialogSection(container, "Dialog 4: 在教室 (In the classroom)", arrayOf(
                        "A: 昨天的考试怎么样？你都听懂了吗？", "Pinyin: Zuótiān de kǎoshì zěnmeyàng? Nǐ dōu tīngdǒng le ma?", "English: How was the test yesterday? Did you understand everything you heard?",
                        "B: 听懂了。", "Pinyin: Tīngdǒng le.", "English: Yes, I did.",
                        "A: 你都做完了没有？", "Pinyin: Nǐ dōu zuòwán le méiyǒu?", "English: Did you finish the test paper?",
                        "B: 题太多，我没做完。", "Pinyin: Tí tài duō, wǒ méi zuòwán.", "English: There were too many questions, I didn't finish all of them."
                    ))
                }

                10 -> {
                    tvTitle.text = "Chapter 10:\n别找了，手机在桌子上呢\nStop looking for your cell phone; it's on the desk"

                    addDialogSection(container, "Dialog 1: 在家里 (At home)", arrayOf(
                        "A: 不要看电视了，明天上午还有汉语课呢。", "Pinyin: Búyào kàn diànshì le, míngtiān shàngwǔ hái yǒu Hànyǔ kè ne.", "English: Stop watching TV. You'll have a Chinese class tomorrow morning.",
                        "B: 看电视对学汉语有帮助。", "Pinyin: Kàn diànshì duì xué Hànyǔ yǒu bāngzhù.", "English: Watching TV is good for Chinese learning.",
                        "A: 明天的课你都准备好了吗？", "Pinyin: Míngtiān de kè nǐ dōu zhǔnbèi hǎo le ma?", "English: Are you well prepared for the lessons tomorrow?",
                        "B: 都准备好了。", "Pinyin: Dōu zhǔnbèi hǎo le.", "English: Yes, I am."
                    ))

                    addDialogSection(container, "Dialog 2: 在医院 (In the hospital)", arrayOf(
                        "A: 别看报纸了，医生说你要多休息。", "Pinyin: Bié kàn bàozhǐ le, yīshēng shuō nǐ yào duō xiūxi.", "English: Stop reading the newspaper. The doctor said you need more rest.",
                        "B: 好，不看了。给我一杯茶吧。", "Pinyin: Hǎo, bú kàn le. Gěi wǒ yì bēi chá ba.", "English: OK. Give me a cup of tea.",
                        "A: 医生说吃药后两个小时不要喝茶。", "Pinyin: Yīshēng shuō chī yào hòu liǎng ge xiǎoshí búyào hē chá.", "English: The doctor said you shouldn't drink tea during the first two hours after you've taken the medicine.",
                        "B: 医生还说什么了？", "Pinyin: Yīshēng hái shuō shénme le?", "English: What else did the doctor say?",
                        "A: 医生让你听我的。", "Pinyin: Yīshēng ràng nǐ tīng wǒ de.", "English: The doctor said you should listen to me."
                    ))

                    addDialogSection(container, "Dialog 3: 在家里 (At home)", arrayOf(
                        "A: 你怎么买了这么多东西啊？", "Pinyin: Nǐ zěnme mǎile zhème duō dōngxi a?", "English: Why did you buy so many things?",
                        "B: 哥哥今天中午回来吃饭。", "Pinyin: Gēge jīntiān zhōngwǔ huílái chī fàn.", "English: Our elder brother will come back to have lunch.",
                        "A: 我看看买 what 了。羊肉、鸡蛋、面条、西瓜……真不少！妈妈呢？", "Pinyin: Wǒ kànkan mǎi shénme le. Yángròu, jīdàn, miàntiáo, xīguā... zhēn bù shǎo! Māma ne?", "English: Let me see. Mutton, eggs, noodles, watermelon... That's a lot! Where is Mom?",
                        "B: 正在准备午饭呢！", "Pinyin: Zhèngzài zhǔnbèi wǔfàn ne!", "English: She is preparing lunch!"
                    ))

                    addDialogSection(container, "Dialog 4: 在家里 (At home)", arrayOf(
                        "A: 你在找什么？", "Pinyin: Nǐ zài zhǎo shénme?", "English: What are you looking for?",
                        "B: 你看见我的手机了吗？白色的。", "Pinyin: Nǐ kànjiàn wǒ de shǒujī le ma? Báisè de.", "English: Have you seen my cell phone? It's white.",
                        "A: 别找了，手机在桌子上呢，电脑旁边。", "Pinyin: Bié zhǎo le, shǒujī zài zhuōzi shang ne, diànnǎo pángbiān.", "English: Stop looking for your cell phone. It's on the desk, beside the computer.",
                        "A: 你看见我的衣服了吗？红色的那件。", "Pinyin: Nǐ kànjiàn wǒ de yīfu le ma? Hóngsè de nà jiàn.", "English: Have you seen my garment? The red one.",
                        "B: 那件衣服我帮你洗了，在外边呢。", "Pinyin: Nà jiàn yīfu wǒ bāng nǐ xǐ le, zài wàibian ne.", "English: I have washed it for you. It's hung outside."
                    ))
                }

                11 -> {
                    tvTitle.text = "Chapter 11:\n他比我大三岁\nHe is three years older than me"

                    addDialogSection(container, "Dialog 1: 在歌厅 (In a karaoke bar)", arrayOf(
                        "A: 王方，昨天和你一起唱歌的人是谁？", "Pinyin: Wáng Fāng, zuótiān hé nǐ yìqǐ chàng gē de rén shì shéi?", "English: Wang Fang, who was the guy with you in the karaoke yesterday?",
                        "B: 一个朋友。", "Pinyin: Yí ge péngyou.", "English: A friend.",
                        "A: 什么朋友？是不是男朋友？", "Pinyin: Shénme péngyou? Shì bu shì nánpéngyou?", "English: What friend? Boyfriend?",
                        "B: 不是不是，我同学介绍 of, 昨天第一次见。", "Pinyin: Bú shì bú shì, wǒ tóngxué jièshào de, zuótiān dì yī cì jiàn.", "English: No. My classmate set me up with him. We met only yesterday."
                    ))

                    addDialogSection(container, "Dialog 2: 在宿舍 (In the dorm)", arrayOf(
                        "A: 左边这个看报纸的女孩子是你姐姐吗？", "Pinyin: Zuǒbian zhège kàn bàozhǐ de nǚ háizi shì nǐ jiějie ma?", "English: Is the girl on the left reading a newspaper your elder sister?",
                        "B: 是，右边写字的那个人是我哥哥。", "Pinyin: Shì, yòubian xiězì de nàge rén shì wǒ gēge.", "English: Yes. And the guy on the right writing is my elder brother.",
                        "A: 你哥哥多大？", "Pinyin: Nǐ gēge duō dà?", "English: How old is he?",
                        "B: 25岁，他比我大三岁。", "Pinyin: Èrshíwǔ suì, tā bǐ wǒ dà sān suì.", "English: 25. He is three years older than me."
                    ))

                    addDialogSection(container, "Dialog 3: 在商店 (At a store)", arrayOf(
                        "A: 今天的西瓜怎么卖？", "Pinyin: Jīntiān de xīguā zěnme mài?", "English: What's the price of watermelons today?",
                        "B: 三块五一斤。", "Pinyin: Sān kuài wǔ yì jīn.", "English: Three yuan and a half per 500 grams.",
                        "A: 比昨天便宜。", "Pinyin: Bǐ zuótiān piányi.", "English: It's cheaper than the price yesterday.",
                        "B: 是，苹果也比昨天便宜一些。您来点儿吧。", "Pinyin: Shì, píngguǒ yě bǐ zuótiān piányi yìxiē. Nín lái diǎnr ba.", "English: Yes. The apples are also cheaper. Why not take some?"
                    ))

                    addDialogSection(container, "Dialog 4: 在学校 (In the school)", arrayOf(
                        "A: 前边说话的那个人就是我的汉语老师。你可能不认识她。", "Pinyin: Qiánbian shuō huà de nàge rén jiùshì wǒ de Hànyǔ lǎoshī. Nǐ kěnéng bú rènshi tā.", "English: The woman speaking in front of us is my Chinese teacher. You may not know her.",
                        "B: 是新来的汉语老师吗？", "Pinyin: Shì xīn lái de Hànyǔ lǎoshī ma?", "English: Is she a new-comer?",
                        "A: 是去年来的，她姓王，28岁。", "Pinyin: Shì qùnián lái de, tā xìng Wáng, èrshíbā suì.", "English: She came here last year. Her family name is Wang, 28 years old.",
                        "B: 她比我们老师小两岁。", "Pinyin: Tā bǐ wǒmen lǎoshī xiǎo liǎng suì.", "English: She is two years younger than my teacher."
                    ))
                }

                12 -> {
                    tvTitle.text = "Chapter 12:\n你穿得太少了\nYou wear too little"

                    addDialogSection(container, "Dialog 1: 在教室 (In the classroom)", arrayOf(
                        "A: 你每天早上几点起床？", "Pinyin: Nǐ měitiān zǎoshang jǐ diǎn qǐ chuáng?", "English: When do you get up every morning?",
                        "B: 六点多。", "Pinyin: Liù diǎn duō.", "English: A few minutes past six.",
                        "A: 你比我早起一个小时。", "Pinyin: Nǐ bǐ wǒ zǎo qǐ yí ge xiǎoshí.", "English: You get up one hour earlier than I do.",
                        "B: 我睡得也早，我每天晚上十点就睡觉。早睡早起身体好。", "Pinyin: Wǒ shuì de yě zǎo, wǒ měitiān wǎnshang shí diǎn jiù shuì jiào. Zǎo shuì zǎo qǐ shēntǐ hǎo.", "English: I go to bed early also, at 10 o'clock every night. It's healthy to keep early hours."
                    ))

                    addDialogSection(container, "Dialog 2: 在朋友家 (At a friend's home)", arrayOf(
                        "A: 再来点儿米饭吧，你吃得太少了。", "Pinyin: Zài lái diǎnr mǐfàn ba, nǐ chī de tài shǎo le.", "English: Have more rice, please. You ate too little.",
                        "B: 不少了，今天吃得很好，太谢谢你了。", "Pinyin: Bù shǎo le, jīntiān chī de hěn hǎo, tài xièxie nǐ le.", "English: Not a little actually. I've enjoyed the meal a lot. Thank you so much.",
                        "A: 你做饭做得怎么样？", "Pinyin: Nǐ zuò fàn zuò de zěnmeyàng?", "English: How well can you cook?",
                        "B: 不怎么样，我妻子比我做得好。", "Pinyin: Bù zěnmeyàng, wǒ qīzi bǐ wǒ zuò de hǎo.", "English: Not very well. My wife is a better cook than I am."
                    ))

                    addDialogSection(container, "Dialog 3: 在家门口 (At the door of the house)", arrayOf(
                        "A: 下雪了，今天真冷。", "Pinyin: Xià xuě le, jīntiān zhēn lěng.", "English: It's snowing. It's really cold today.",
                        "B: 有零下10度吧？", "Pinyin: Yǒu língxià shí dù ba?", "English: The temperature may be 10 degrees below zero, am I right?",
                        "A: 是啊，你穿得太少了，我们进房间吧。", "Pinyin: Shì a, nǐ chuān de tài shǎo le, wǒmen jìn fángjiān ba.", "English: Yes. You wear too little. Let's go inside the house, OK?",
                        "B: 好吧。", "Pinyin: Hǎo ba.", "English: OK."
                    ))

                    addDialogSection(container, "Dialog 4: 在家里 (At home)", arrayOf(
                        "A: 你在忙什么呢？", "Pinyin: Nǐ zài máng shénme ne?", "English: What are you busy with?",
                        "B: 我弟弟让我帮他找个房子，现在他家离公司有点儿远。", "Pinyin: Wǒ dìdi ràng wǒ bāng tā zhǎo ge fángzi, xiànzài tā jiā lí gōngsī yǒudiǎnr yuǎn.", "English: My younger brother asked me to find an apartment for him. He now lives far from the company.",
                        "A: 住得远真的很累！", "Pinyin: Zhù de yuǎn zhēnde hěn lèi!", "English: It's really exhausting to live far.",
                        "B: 是啊，他也希望能住得近一点儿。", "Pinyin: Shì a, tā yě xīwàng néng zhù de jìn yìdiǎnr.", "English: It's true. He also wants to live nearer."
                    ))
                }

                13 -> {
                    tvTitle.text = "Chapter 13:\n门开着呢\nThe door is open"

                    addDialogSection(container, "Dialog 1: 在办公室 (In the office)", arrayOf(
                        "A: 门开着呢，请进。", "Pinyin: Mén kāi zhe ne, qǐng jìn.", "English: The door is open. Come on in.",
                        "B: 请问，张先生在吗？", "Pinyin: Qǐngwèn, Zhāng xiānsheng zài ma?", "English: Excuse me, is Mr. Zhang in?",
                        "A: 他出去了。你下午再来吧。", "Pinyin: Tā chūqu le. Nǐ xiàwǔ zài lái ba.", "English: He's gone out. Please come in the afternoon.",
                        "B: 好的，谢谢！", "Pinyin: Hǎo de, xièxie!", "English: OK. Thank you!"
                    ))

                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 那个正在说话的女孩子是谁？", "Pinyin: Nàge zhèngzài shuōhuà de nǚháir shì shéi?", "English: Who is the girl speaking?",
                        "B: 我知道她的名字，她姓杨，叫杨笑笑。她姐姐是我同学。", "Pinyin: Wǒ zhīdào tā de míngzi, tā xìng Yáng, jiào Yáng Xiàoxiào. Tā jiějie shì wǒ tóngxué.", "English: I know her name. Her name is Yang Xiaoxiao. Yang is her family name. Her elder sister is my classmate.",
                        "A: 那个手里拿着铅笔的呢？", "Pinyin: Nàge shǒu li názhe qiānbǐ de ne?", "English: What about the girl with a pencil in her hand?",
                        "B: 我不认识。", "Pinyin: Wǒ bú rènshi.", "English: That one I don't know."
                    ))

                    addDialogSection(container, "Dialog 3: 在运动场 (On the playground)", arrayOf(
                        "A: 听说你有女朋友了？我认识她吗？", "Pinyin: Tīngshuō nǐ yǒu nǚpéngyou le? Wǒ rènshi tā ma?", "English: I heard you have a girlfriend now? Do I know her?",
                        "B: 就是我们班那个长着两个大眼睛，非常爱笑的女孩。", "Pinyin: Jiùshì wǒmen bān nàge zhǎngzhe liǎng ge dà yǎnjing, fēicháng ài xiào de nǚháir.", "English: She is the girl in our class with big eyes and a smiling face.",
                        "A: 她不是有男朋友吗？", "Pinyin: Tā bú shì yǒu nánpéngyou ma?", "English: She's already got a boyfriend, hasn't she?",
                        "B: 那个已经是她的前男朋友了。", "Pinyin: Nàge yǐjīng shì tā de qián nánpéngyou le.", "English: That's her ex now."
                    ))

                    addDialogSection(container, "Dialog 4: 在路上 (On the road)", arrayOf(
                        "A: 请问，这儿离新京宾馆远吗？", "Pinyin: Qǐngwèn, zhèr lí Xīnjīng Bīnguǎn yuǎn ma?", "English: Excuse me, is Xinjing Hotel far away from here?",
                        "B: 不远，走路二十分钟就到。", "Pinyin: Bù yuǎn, zǒulù èrshí fēnzhōng jiù dào.", "English: No, it's about a 20 minutes' walk.",
                        "A: 你能告诉我怎么走吗？", "Pinyin: Nǐ néng gàosu wǒ zěnme zǒu ma?", "English: Could you tell me how to get there?",
                        "B: 从这儿一直往前走，到了前面路口再往右走。", "Pinyin: Cóng zhèr yìzhí wǎng qián zǒu, dào le qiánmiàn lùkǒu zài wǎng yòu zǒu.", "English: Walk straight ahead from here and turn right at the first crossing."
                    ))
                }

                14 -> {
                    tvTitle.text = "Chapter 14:\n你看过那个电影吗\nHave you seen that movie"

                    addDialogSection(container, "Dialog 1: 在教室 (In the classroom)", arrayOf(
                        "A: 你看过那个电影没有？", "Pinyin: Nǐ kànguo nàge diànyǐng méiyǒu?", "English: Have you seen that movie?",
                        "B: 没看过，听说很有意思。", "Pinyin: Méi kànguo, tīngshuō hěn yǒu yìsi.", "English: No. I was told it is fantastic.",
                        "A: 那我们下个星期一起去看吧？", "Pinyin: Nà wǒmen xià ge xīngqī yìqǐ qù kàn ba?", "English: Why don't we see it together next week?",
                        "B: 可以，但是我女朋友也想去。", "Pinyin: Kěyǐ, dànshì wǒ nǚpéngyou yě xiǎng qù.", "English: OK. But my girlfriend also wants to go."
                    ))

                    addDialogSection(container, "Dialog 2: 在办公室 (In the office)", arrayOf(
                        "A: 听说你去过中国，还想去吗？", "Pinyin: Tīngshuō nǐ qùguo Zhōngguó, hái xiǎng qù ma?", "English: It's said you've been to China. Do you want to go there again?",
                        "B: 我虽然去过好几次，但是还想再去玩儿玩儿。", "Pinyin: Wǒ suīrán qùguo hǎojǐ cì, dànshì hái xiǎng zài qù wánrwánr.", "English: Though I've been there several times, I still want to go for pleasure again.",
                        "A: 那我们一起去吧。", "Pinyin: Nà wǒmen yìqǐ qù ba.", "English: Let's go together.",
                        "B: 好啊，到时候我给你打电话。", "Pinyin: Hǎo a, dào shíhou wǒ gěi nǐ dǎ diànhuà.", "English: Great. I'll call you then."
                    ))

                    addDialogSection(container, "Dialog 3: 在房间 (In the room)", arrayOf(
                        "A: 明天天气怎么样？", "Pinyin: Míngtiān tiānqì zěnmeyàng?", "English: How will the weather be tomorrow?",
                        "B: 虽然是晴天，但是很冷。", "Pinyin: Suīrán shì qíngtiān, dànshì hěn lěng.", "English: It will be fine, but cold.",
                        "A: 那还能去跑步吗？", "Pinyin: Nà hái néng qù pǎobù ma?", "English: In that case, is it OK to go jogging?",
                        "B: 可以，但是你自己去吧， wǒ hái yǒu hěnduō shìqing yào zuò.", "Pinyin: Kěyǐ, dànshì nǐ zìjǐ qù ba, wǒ hái yǒu hěnduō shìqing yào zuò.", "English: I think so. But I'm afraid you have to go by yourself because I have a lot of work to do."
                    ))

                    addDialogSection(container, "Dialog 4: 在商店 (In a store)", arrayOf(
                        "A: 你在这个商店买过东西没有？", "Pinyin: Nǐ zài zhège shāngdiàn mǎiguo dōngxi méiyǒu?", "English: Have you ever bought anything in this store?",
                        "B: 买过一次，这儿的东西还可以，就是不便宜。", "Pinyin: Mǎiguo yí cì, zhèr de dōngxi hái kěyǐ, jiùshì bù piányi.", "English: Yes, once. Things here are pretty good, not cheap though.",
                        "A: 我喜欢这件衣服，但是觉得有点儿贵。", "Pinyin: Wǒ xǐhuan zhè jiàn yīfu, dànshì juéde yǒudiǎnr guì.", "English: I like this garment, but I think it's a little expensive.",
                        "B: 两百块还可以，喜欢就买吧。", "Pinyin: Liǎngbǎi kuài hái kěyǐ, xǐhuan jiù mǎi ba.", "English: Two hundred yuan is not that expensive. If you like it, just buy it."
                    ))
                }

                15 -> {
                    tvTitle.text = "Chapter 15:\n新年就要到了\nThe New Year is coming"

                    addDialogSection(container, "Dialog 1: 在朋友家 (At a friend's home)", arrayOf(
                        "A: 今天是12月20日，新年就要到了。新年你准备做什么？", "Pinyin: Jīntiān shì shí'èr yuè èrshí rì, xīnnián jiù yào dào le. Xīnnián nǐ zhǔnbèi zuò shénme?", "English: Today is December 20th. The New Year is coming. What plans do you have?",
                        "B: 我想去北京旅游，北京很不错，我去过一次。", "Pinyin: Wǒ xiǎng qù Běijīng lǚyóu, Běijīng hěn búcuò, wǒ qùguo yí cì.", "English: I want to take a trip to Beijing. Beijing is a nice place. I've been there once.",
                        "A: 你买票了吗？", "Pinyin: Nǐ mǎi piào le ma?", "English: Have you bought the ticket?",
                        "B: 还没有呢，明天就去火车站买票。", "Pinyin: Hái méiyǒu ne, míngtiān jiù qù huǒchēzhàn mǎi piào.", "English: Not yet. I'll go to the railway station to buy it tomorrow."
                    ))

                    addDialogSection(container, "Dialog 2: 在公司 (In the company)", arrayOf(
                        "A: 时间过得真快，新的一年快要到了！", "Pinyin: Shíjiān guò de zhēn kuài, xīn de yì nián kuàiyào dào le!", "English: How time flies! The New Year is approaching!",
                        "B: 是啊，谢谢大家这一年对我的帮助！", "Pinyin: Shì a, xièxie dàjiā zhè yì nián duì wǒ de bāngzhù!", "English: Yes. Thank you all for your help during the past year.",
                        "C: 希望我们的公司明年更好！", "Pinyin: Xīwàng wǒmen de gōngsī míngnián gèng hǎo!", "English: I hope our company will become even better in the next year."
                    ))

                    addDialogSection(container, "Dialog 3: 在车站 (At the station)", arrayOf(
                        "A: 你妹妹怎么还没来？都八点四十了！", "Pinyin: Nǐ mèimei zěnme hái méi lái? Dōu bā diǎn sìshí le!", "English: Why hasn't your younger sister arrived yet? It's already eight forty.",
                        "B: 我们再等她几分钟吧。", "Pinyin: Wǒmen zài děng tā jǐ fēnzhōng ba.", "English: Let's wait for a few more minutes.",
                        "A: 都等 ella 半个小时了！", "Pinyin: Dōu děng tā bàn ge xiǎoshí le!", "English: We've already waited for half an hour.",
                        "B: 她来了，我听见她说话了。", "Pinyin: Tā lái le, wǒ tīngjiàn tā shuō huà le.", "English: She is here. I heard her voice."
                    ))

                    addDialogSection(container, "Dialog 4: 在咖啡馆门口 (Outside a coffee house)", arrayOf(
                        "A: 天阴了，我要回去了。", "Pinyin: Tiān yīn le, wǒ yào huíqu le.", "English: It's overcast. I have to go home.",
                        "B: 好的。快要下雨了，你路上慢点儿。", "Pinyin: Hǎo de. Kuàiyào xià yǔ le, nǐ lùshang慢 diǎnr.", "English: OK. It's going to rain. Be careful on your way.",
                        "A: 没关系，我坐公共汽车。", "Pinyin: Méi guānxi, wǒ zuò gōnggòng qìchē.", "English: Don't worry. I'll take a bus.",
                        "B: 好的。再见。", "Pinyin: Hǎo de. Zàijiàn.", "English: Good. Bye."
                    ))
                }
            }        }
    }

    private fun addDialogSection(parent: LinearLayout, subTitle: String, lines: Array<String>) {
        // Add subtitle as a header
        val heading = TextView(this).apply {
            text = "\n$subTitle"
            setTextColor(0xFF0A84FF.toInt())
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        parent.addView(heading)

        for (line in lines) {
            currentDialogLines.add(line)

            // Wrap text in a custom background to look like a message bubble
            val bubble = TextView(this).apply {
                text = cleanPrefix(line) // Remove "A:" or "Pinyin:" labels
                setPadding(32, 24, 32, 24)
                textSize = 16f

                // Set bubble color based on sender (A/B) or type
                val isChinese = line.startsWith("A:") || line.startsWith("B:")
                setBackgroundResource(if (isChinese) R.drawable.bubble_blue else R.drawable.bubble_gray)
                setTextColor(0xFFFFFFFF.toInt())

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 16 }
            }
            parent.addView(bubble)
        }
    }

    private fun registerChapter(chapterNum: Int, dialogs: List<DialogContent>) {
        chapterData[chapterNum] = dialogs
    }

    private fun showDialogContent(dialogNum: Int) {
        val container = findViewById<LinearLayout>(R.id.dialogContainer)
        container.removeAllViews() // Clears the screen
        currentDialogLines.clear() // Clears the list used by TTS

        // Get only the lines for this specific dialog button
        val linesToShow = dialogGroups[dialogNum] ?: return

        // Add only these lines to the container
        for (line in linesToShow) {
            currentDialogLines.add(line) // For TTS

            // Add the TextViews (your existing bubble logic)
            val tv = TextView(this).apply {
                text = cleanPrefix(line)
                // ... set your colors/padding here
            }
            container.addView(tv)
        }
    }


    private fun handleSpeechControlClick() {
        if (currentDialogLines.isEmpty()) return

        when (speechState) {
            SpeechState.STOPPED -> {
                speechState = SpeechState.PLAYING
                // Use your own icons!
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
            btnSpeak.setImageResource(R.drawable.ic_play) // Use your own icon
            currentSpeechIndex = 0
            return
        }

        val currentLine = currentDialogLines[currentSpeechIndex]

        when {
            currentLine.startsWith("Heading:") -> {
                val rawTitle = currentLine.replace("Heading:", "").trim()
                val speechTitle = if (rawTitle.contains(":")) rawTitle.substringBefore(":") else rawTitle

                tts.setLanguage(Locale.US)
                val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "HEADING_$currentSpeechIndex") }
                tts.speak(speechTitle, TextToSpeech.QUEUE_FLUSH, params, "HEADING_$currentSpeechIndex")
                currentSpeechIndex++
            }
            currentLine.startsWith("Pinyin:") -> {
                tts.setLanguage(Locale.CHINESE)
                // Grabs the clean hanzi character line context right before the current pinyin row
                val chineseCharactersRow = if (currentSpeechIndex > 0) currentDialogLines[currentSpeechIndex - 1] else currentLine
                val cleanedChinese = cleanPrefix(chineseCharactersRow)

                val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "CHINESE_$currentSpeechIndex") }
                tts.speak(cleanedChinese, TextToSpeech.QUEUE_FLUSH, params, "CHINESE_$currentSpeechIndex")
                currentSpeechIndex++
            }
            currentLine.startsWith("English:") -> {
                tts.setLanguage(Locale.US)
                val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "ENGLISH_$currentSpeechIndex") }
                tts.speak(cleanPrefix(currentLine), TextToSpeech.QUEUE_FLUSH, params, "ENGLISH_$currentSpeechIndex")
                currentSpeechIndex++
            }
            else -> {
                currentSpeechIndex++
                speakNextLine()
            }
        }
    }

    private fun cleanPrefix(text: String): String {
        return text.replace(Regex("^(A:|B:|C:|Pinyin:|English:)\\s*"), "")
    }

    // =========================================================
    // DYNAMIC DIALOGUE PARSING LOGIC FOR QUIZZES / EXERCISES
    // =========================================================
    data class WritingQuestion(
        val characterSentence: String,
        val pinyinText: String,
        val englishText: String
    )

    fun generateWritingQuestionsFromData(): List<WritingQuestion> {
        val questions = mutableListOf<WritingQuestion>()
        var i = 0
        while (i < currentDialogLines.size) {
            val currentLine = currentDialogLines[i]

            // Look for a structural dialog pattern (Character -> Pinyin -> English)
            if ((currentLine.startsWith("A:") || currentLine.startsWith("B:") || currentLine.startsWith("C:")) &&
                (i + 1 < currentDialogLines.size && currentDialogLines[i + 1].startsWith("Pinyin:")) &&
                (i + 2 < currentDialogLines.size && currentDialogLines[i + 2].startsWith("English:"))
            ) {
                val cleanHanzi = cleanPrefix(currentLine)
                val cleanPinyin = cleanPrefix(currentDialogLines[i + 1])
                val cleanEnglish = cleanPrefix(currentDialogLines[i + 2])

                questions.add(WritingQuestion(cleanHanzi, cleanPinyin, cleanEnglish))
                i += 3 // Skip past the fully consumed triplet bundle
            } else {
                i++ // Move past layout text or structural headings
            }
        }
        return questions
    }

    fun scrambleSentenceChars(sentence: String): List<String> {
        val cleanString = sentence.replace(Regex("[。？！，、？：.,!?:]"), "")
        return cleanString.map { it.toString() }.shuffled()
    }
    // =========================================================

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