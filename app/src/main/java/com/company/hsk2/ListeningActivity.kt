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
import com.company.hsk2.R
import java.util.Locale
import java.util.Random

class ListeningActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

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
        val dialogueA2: String = "",       // 🆕 Added for "姐姐也比你大吗？"
        val dialogueA2Pinyin: String = "", // 🆕 Added for "Jiějie yě bǐ nǐ dà ma?"
        val dialogueA2Eng: String = ""    // 🆕 Added for the 3rd English translation
    )

    data class SentenceItem(
        val audioText: String,
        val pinyinText: String,
        val englishTranslation: String,
        val chapter: String,
        val type: String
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

    // Fixed database clearing out all "Extrù" and broken "of" string values
    private val globalDictionaryList = listOf(
        // ================= HSK 1 Core Vocabulary =================
        Word("我", "wǒ", "I, me", "hsk1 ch.1", "我是学生。", "Wǒ shì xuésheng.", "I am a student.", "你是学生吗？", "Nǐ shì xuésheng ma?", "我是学生。", "Wǒ shì xuésheng.", "Are you a student?", "I am a student."),
        Word("几", "jǐ", "how many, a few", "hsk1 ch.4", "你有几个苹果？", "Nǐ yǒu jǐ gè píngguǒ?", "How many apples do you have?", "你家有几个人？", "Nǐ jiā yǒu jǐ gè rén?", "我家有三个人。", "Wǒ jiā yǒu sān gè rén.", "How many people are there in your family?", "There are three people in my family."),
        Word("看", "kàn", "to look, see, watch, read", "hsk1 ch.6", "我喜欢看书。", "Wǒ kànshū.", "I like reading books.", "你喜欢看电影吗？", "Nǐ xǐhuan kàn diànyǐng ma?", "我很喜欢看电影。", "Wǒ hěn xǐhuan kàn diànyǐng.", "Do you like watching movies?", "I really like watching movies."),
        Word("现在", "xiànzài", "now", "hsk1 ch.12", "我现在有时间。", "Wǒ xiànzài yǒu shíjiān.", "I have time right now.", "现在几点了？", "Xiànzài jǐ diǎn le?", "现在下午三点了。", "Xiànzài xiàwǔ sān diǎn le.", "What time is it now?", "It's 3 o'clock in the afternoon now."),
        Word("医生", "yīshēng", "doctor", "hsk1 ch.15", "去医院看医生吧。", "Qù yīyuàn kàn yīshēng ba.", "Go to the hospital to see a doctor.", "你爸爸工作怎么样？", "Nǐ bàba gōngzuò zěnmeyàng?", "我爸爸是医生，他很忙。", "Wǒ bàba shì yīshēng, tā hěn máng.", "How is your dad's job?", "My dad is a doctor, he is very busy."),

        // ================= HSK 2 Expanded Vocabulary =================
        // --- Chapter 1 ---
        Word("旅游", "lǚyóu", "to travel, to take a trip", "hsk2 ch.1", "我想去北京旅游。", "Wǒ xiǎng qù Běijīng lǚyóu.", "I want to travel to Beijing.", "你想去哪儿旅游？", "Nǐ xiǎng qù nǎr lǚyóu?", "我想去中国旅游。", "Wǒ xiǎng qù Zhōngguó lǚyóu.", "Where do you want to travel?", "I want to travel to China."),
        Word("觉得", "juéde", "to think, to feel", "hsk2 ch.1", "你觉得今天天气怎么样？", "Nǐ juéde jīntiān tiānqì zěnmeyàng?", "What do you think of the weather today?", "你觉得这本书怎么样？", "Nǐ juéde zhè běn shū zěnmeyàng?", "我觉得很好看。", "Wǒ juéde hěn hǎokàn.", "What do you think of this book?", "I think it is very good."),
        Word("最", "zuì", "most, to the greatest extent", "hsk2 ch.1", "我最喜欢吃苹果。", "Wǒ zuì xǐhuan chī píngguǒ.", "I like eating apples the most.", "你最喜欢谁？", "Nǐ zuì xǐhuan shéi?", "我最喜欢我妈妈。", "Wǒ zuì xǐhuan wǒ māma.", "Who do you like the most?", "I like my mom the most."),
        Word("为什么", "wèi shénme", "why", "hsk2 ch.1", "你为什么没去学校？", "Nǐ wèi shénme méi qù xuéxiào?", "Why didn't you go to school?", "你为什么喜欢学习汉语？", "Nǐ wèi shénme xǐhuan xuéxí Hànyǔ?", "因为汉语很有意思。", "Yīnwèi Hànyǔ hěn yǒu yìsi.", "Why do you like learning Chinese?", "Because Chinese is very interesting."),
        Word("也", "yě", "also, too", "hsk2 ch.1", "我是学生，他也是学生。", "Wǒ shì xuésheng, tā yě shì xuésheng.", "I am a student, and he is also a student.", "你喜欢看电影吗？", "Nǐ xǐhuan kàn diànyǐng ma?", "我也很喜欢看电影。", "Wǒ yě hěn xǐhuan kàn diànyǐng.", "Do you like watching movies?", "I also like watching movies very much."),
        Word("运动", "yùndòng", "sport; to take physical exercise", "hsk2 ch.1", "你喜欢什么运动？", "Nǐ xǐhuan shénme yùndòng?", "What sports do you like?", "你天天都运动吗？", "Nǐ tiāntiān dōu yùndòng ma?", "对，我每天早上都跑步。", "Duì, wǒ měitiān zǎoshang dōu pǎobù.", "Do you exercise every day?", "Yes, I run every morning."),
        Word("踢足球", "tī zúqiú", "to play football", "hsk2 ch.1", "我们去踢足球吧。", "Wǒmen qù tī zúqiú ba.", "Let's go play football.", "下午一起去踢足球，好吗？", "Xiàwǔ yīqǐ qù tī zúqiú, hǎo ma?", "好，没问题。", "Hǎo, méi wèntí.", "Let's go play football together this afternoon, okay?", "Great, no problem."),
        Word("一起", "yìqǐ", "together", "hsk2 ch.1", "我们一起吃放吧。", "Wǒmen yīqǐ chīfàn ba.", "Let's eat together.", "你想跟我一起去吗？", "Nǐ xiǎng gēn wǒ yīqǐ qù ma?", "我想跟你一起去。", "Wǒ xiǎng gēn wǒ yīqǐ qù.", "Do you want to go together with me?", "I want to go with you."),
        Word("要", "yào", "to want to, would like to", "hsk2 ch.1", "我要买一个新手机。", "Wǒ yào mǎi yī gè xīn shǒujī.", "I want to buy a new cell phone.", "你要喝咖啡吗？", "Nǐ yào hē kāfēi ma?", "我不要，我想喝茶。", "Wǒ bú yào, wǒ xiǎng hē chá.", "Do you want to drink coffee?", "No, I want to drink tea."),
        Word("新", "xīn", "new", "hsk2 ch.1", "这是我的新衣服。", "Zhè shì wǒ de xīn yīfu.", "This is my new clothing.", "你的自行车是新的吗？", "Nǐ de zìxíngchē shì xīn de ma?", "是的，昨天买的。", "Shì de, zuótiān mǎi de.", "Is your bicycle new?", "Yes, bought it yesterday."),
        Word("它", "tā", "it", "hsk2 ch.1", "它是一只小猫。", "Tā shì yī zhī xiǎo māo.", "It is a small cat.", "你看见我的狗了吗？", "Nǐ kànjiàn wǒ de gǒu le ma?", "看见了，它在桌子下面。", "Kànjiàn le, tā zài zhuōzi xiàmiàn.", "Did you see my dog?", "Yes, it is under the table."),
        Word("眼睛", "yǎnjing", "eye", "hsk2 ch.1", "她的眼睛很大。", "Tā de yǎnjing hěn dà.", "Her eyes are very big.", "你眼睛怎么红了？", "Nǐ yǎnjing zěnme hóng le?", "昨天没有睡好。", "Zuótiān méiyǒu shuì hǎo.", "Why are your eyes red?", "I didn't sleep well yesterday."),

        // --- Chapter 2 ---
        Word("生病", "shēng bìng", "to fall ill, to be sick", "hsk2 ch.2", "我生病了，没去工作。", "Wǒ shēngbìng le, méi qù gōngzuò.", "I fell ill and didn't go to work.", "你身体怎么了？", "Nǐ shēntǐ zěnme le?", "我生病了，有点儿不舒服。", "Wǒ shēngbìng le, yǒudiǎnr bù shūfu.", "What happened to your body?", "I fell ill, feeling a bit uncomfortable."),
        Word("每", "měi", "every, each", "hsk2 ch.2", "我每天都喝牛奶。", "Wǒ měitiān dōu hē niúnǎi.", "I drink milk every day.", "你每个星期都去跑步吗？", "Nǐ měi gè xīngqī dōu qù pǎobù ma?", "对，我喜欢跑步。", "Duì, wǒ xǐhuan pǎobù.", "Do you go running every week?", "Yes, I like running."),
        Word("早上", "zǎoshang", "morning", "hsk2 ch.2", "今天早上天气很好。", "Jīntiān zǎoshang tiānqì hěn hǎo.", "The weather is very good this morning.", "你早上几点起床？", "Nǐ zǎoshang jǐ diǎn qǐchuáng?", "我早上六点起床。", "Wǒ zǎoshang liù diǎn qǐchuáng.", "What time do you get up in the morning?", "I get up at six o'clock in the morning."),
        Word("跑步", "pǎo bù", "to run, to jog", "hsk2 ch.2", "我去外面跑步。", "Wǒ qù wàimiàn pǎobù.", "I am going outside to jog.", "你喜欢跑步吗？", "Nǐ xǐhuan pǎobù ma?", "我很喜欢，每天都跑。", "Wǒ hěn xǐhuan, měitiān dōu pǎo.", "Do you like running?", "I like it very much, I run every day."),
        Word("起床", "qǐ chuáng", "to get up, to get out of bed", "hsk2 ch.2", "我七点半起床。", "Wǒ qī diǎn bàn qǐchuáng.", "I get up at 7:30.", "你醒了吗？起床吧。", "Nǐ xǐng le ma? Qǐchuáng ba.", "好，我这就起床。", "Hǎo, wǒ zhè jiù qǐchuáng.", "Are you awake? Get out of bed.", "Okay, I am getting up right now."),
        Word("药", "yào", "medicine, drug", "hsk2 ch.2", "记得按时吃药。", "Jìde ànshí chī yào.", "Remember to take your medicine on time.", "你吃药了吗？", "Nǐ chī yào le ma?", "吃了，好多了。", "Chī le, hǎo duō le.", "Did you take your medicine?", "Yes, I feel much better."),
        Word("身体", "shēntǐ", "body", "hsk2 ch.2", "他的身体很健康。", "Tā de shēntǐ hěn jiànkāng.", "His body is very healthy.", "你最近身体怎么样？", "Nǐ zuìjìn shēntǐ zěnmeyàng?", "很好，谢谢你。", "Hěn hǎo, xièxie nǐ.", "How is your health recently?", "Very good, thank you."),
        Word("出院", "chū yuàn", "to leave hospital", "hsk2 ch.2", "医生说他下周可以出院。", "Yīshēng shuō tā xiàzhōu kěyǐ chūyuàn.", "The doctor says he can leave the hospital next week.", "王老师出院了吗？", "Wáng lǎoshī chūyuàn le ma?", "出院了，昨天回家的。", "Chūyuàn le, zuótiān huíjiā de.", "Has Teacher Wang been discharged from the hospital?", "Yes, he went home yesterday."),
        Word("出", "chū", "to come/go out", "hsk2 ch.2", "他刚走出去。", "Tā gāng zǒu chūqù.", "He just walked out.", "你能出来一下吗？", "Nǐ néng chūlái yīxià ma?", "好的，请等我一分钟。", "Hǎo de, qǐng děng wǒ yī fēnzhōng.", "Can you come out for a moment?", "Okay, please wait one minute for me."),
        Word("高", "gāo", "tall, high", "hsk2 ch.2", "那个男孩子很高。", "Nàgè nán háizi hěn gāo.", "That boy is very tall.", "你哥哥有多高？", "Nǐ gēge yǒu duō gāo?", "他一米八五。", "Tā yī mǐ bā wǔ.", "How tall is your older brother?", "He is 1.85 meters."),
        Word("米", "mǐ", "meter", "hsk2 ch.2", "这根绳子有五米长。", "Zhè gēn shéngzi yǒu wǔ mǐ cháng.", "This rope is five meters long.", "你家离公司有几米？", "Nǐ jiā lí gōngsī yǒu jǐ mǐ?", "不远，只有两百米。", "Bù yuǎn, zhǐyǒu liǎng bǎi mǐ.", "How many meters is your house from the company?", "Not far, only two hundred meters."),
        Word("知道", "zhīdào", "to know", "hsk2 ch.2", "我知道这件事情。", "Wǒ zhīdào zhè jiàn shìqing.", "I know about this matter.", "你知道他在哪儿吗？", "Nǐ zhīdào tā zài nǎr ma?", "不知道，他没告诉我。", "Bù zhīdào, tā méi gàosù wǒ.", "Do you know where he is?", "I don't know, he didn't tell me."),
        Word("休息", "xiūxi", "to have or take a rest", "hsk2 ch.2", "太累了，我想休息一下。", "Tài lèi le, wǒ xiǎng xiūxi yīxià.", "Too tired, I want to take a rest.", "你周末休息吗？", "Nǐ zhōumò xiūxi ma?", "不休息, 我要工作。", "Bù xiūxi, wǒ yào gōngzuò.", "Do you rest on weekends?", "No, I have to work."),
        Word("忙", "máng", "busy", "hsk2 ch.2", "我今天工作很忙。", "Wǒ jīntiān gōngzuò hěn máng.", "I am very busy with work today.", "你在忙什么呢？", "Nǐ zài máng shénme ne?", "我在准备明天的考试。", "Wǒ zài zhǔnbèi míngtiān de kǎoshì.", "What are you busy with?", "I am preparing for tomorrow's exam."),
        Word("时间", "shíjiān", "time", "hsk2 ch.2", "我没有时间去商店。", "Wǒ méiyǒu shíjiān qù shāngdiàn.", "I don't have time to go to the shop.", "你什么时候有时间？", "Nǐ shénme shíhou yǒu shíjiān?", "今天下午我有时间。", "Jīntiān xiàwǔ wǒ yǒu shíjiān.", "When do you have time?", "I have time this afternoon."),

        // --- Chapter 3 ---
        Word("手表", "shǒubiǎo", "watch", "hsk2 ch.3", "这块手表是新买的。", "Zhè kuài shǒubiǎo shì xīn mǎi de.", "This watch is newly bought.", "这块手表多少钱？", "Zhè kuài shǒubiǎo duōshǎo qián?", "三千块钱。", "Sān qiān kuài qián.", "How much is this watch?", "Three thousand yuan."),
        Word("千", "qiān", "thousand", "hsk2 ch.3", "这台电脑五千块。", "Zhè tái diànnǎo wǔ qiān kuài.", "This computer costs five thousand yuan.", "学校里有多少学生？", "Xuéxiào lǐ yǒu duōshǎo xuésheng?", "大概有一千个学生。", "Dàgài yǒu yī qiān gè xuésheng.", "How many students are in the school?", "About one thousand students."),
        Word("报纸", "bàozhǐ", "newspaper", "hsk2 ch.3", "我爸爸喜欢看报纸。", "Wǒ bàba xǐhuan kàn bàozhǐ.", "My dad likes reading newspapers.", "今天的报纸在哪儿？", "Jīntiān de bàozhǐ zài nǎr?", "在桌子上。", "Zài zhuōzi shàng.", "Where is today's newspaper?", "It's on the table."),
        Word("送", "sòng", "to send, to deliver", "hsk2 ch.3", "我去送一个朋友。", "Wǒ qù sòng yī gè péngyou.", "I am going to see off a friend.", "谁送来的报纸？", "Shéi sòng lái de bàozhǐ?", "送报纸的人已经走了。", "Sòng bàozhǐ de rén yǐjing zǒu le.", "Who delivered the newspaper?", "The newspaper delivery person already left."),
        Word("一下", "yíxià", "indicating an act or attempt", "hsk2 ch.3", "请等我一下。", "Qǐng děng wǒ yīxià.", "Please wait for me a moment.", "我可以看一下你的表吗？", "Wǒ kěyǐ kàn yīxià nǐ de biǎo ma?", "可以，给你。", "Kěyǐ, gěi nǐ.", "Can I take a look at your watch?", "Yes, here you go."),
        Word("牛奶", "niúnǎi", "milk", "hsk2 ch.3", "我喜欢早起喝牛奶。", "Wǒ xǐhuan zǎoqǐ hē niúnǎi.", "I like to drink milk early in the morning.", "杯子里是牛奶吗？", "Bēizi lǐ shì niúnǎi ma?", "不是，杯子里是咖啡。", "Bú shì, bēizi lǐ shì kāfēi.", "Is that milk inside the cup?", "No, there is coffee inside the cup."),
        Word("房间", "fángjiān", "room", "hsk2 ch.3", "我的房间很小。", "Wǒ de fángjiān hěn xiǎo.", "My room is very small.", "这是谁的房间？", "Zhè shì shéi de fángjiān?", "这是我和我丈夫的房间。", "Zhè shì wǒ hé wǒ zhàngfu de fángjiān.", "Whose room is this?", "This is my husband's and my room."),
        Word("丈夫", "zhàngfu", "husband", "hsk2 ch.3", "我丈夫在公司工作。", "Wǒ zhàngfu zài gōngsī gōngzuò.", "My husband works at a company.", "你丈夫是医生吗？", "Nǐ zhàngfu shì yīshēng ma?", "不是，他是老师。", "Bú shì, tā shì lǎoshī.", "Is your husband a doctor?", "No, he is a teacher."),
        Word("旁边", "pángbiān", "beside", "hsk2 ch.3", "学校旁边有一个小商店。", "Xuéxiào pángbiān yǒu yī gè xiǎo shāngdiàn.", "Beside the school there is a small shop.", "谁坐在你旁边？", "Shéi zuò zài nǐ pángbiān?", "我哥哥坐在我旁边。", "Wǒ gēge zuò zài wǒ pángbiān.", "Who is sitting beside you?", "My older brother is sitting beside me."),
        Word("真", "zhēn", "really, indeed", "hsk2 ch.3", "今天天气真热！", "Jīntiān tiānqì zhēn rè!", "Today's weather is really hot!", "这件衣服真漂亮！", "Zhè jiàn yīfu zhēn piàoliang!", "谢谢，我也很喜欢。", "Xièxie, wǒ yě hěn xǐhuan.", "This clothing is really beautiful!", "Thank you, I like it too."),
        Word("粉色", "fěnsè", "pink", "hsk2 ch.3", "她喜欢穿粉色的衣服。", "Tā xǐhuan chuān fěnsè de yīfu.", "She likes wearing pink clothes.", "你喜欢粉色还是红色？", "Nǐ xǐhuan fěnsè háishi hóngsè?", "我更喜欢粉色。", "Wǒ gèng xǐhuan fěnsè.", "Do you like pink or red?", "I prefer pink."),
        Word("颜色", "yánsè", "color", "hsk2 ch.3", "你最喜欢什么颜色？", "Nǐ zuì xǐhuan shénme yánsè?", "What color do you like best?", "你喜欢这辆车的颜色吗？", "Nǐ xǐhuan zhè liàng chē de yánsè ma?", "喜欢，我觉得红色的很好看。", "Xǐhuan, wǒ juéde hóngsè de hěn hǎokàn.", "Do you like the color of this car?", "Yes, I think the red one is beautiful."),
        Word("左边", "zuǒbian", "left side", "hsk2 ch.3", "左边的杯子是我的。", "Zuǒbian de bēizi shì wǒ de.", "The cup on the left side is mine.", "医院在商店的左边吗？", "Yīyuàn zài shāngdiàn de zuǒbian ma?", "不对，在右边。", "Bú duì, zài yòubian.", "Is the hospital on the left side of the store?", "No, it's on the right."),
        Word("红色", "hóngsè", "red", "hsk2 ch.3", "我买了一件红色的衬衫。", "Wǒ mǎi le yī jiàn hóngsè de chènshān.", "I bought a red shirt.", "那本书是红色的吗？", "Nà běn shū shì hóngsè de ma?", "不是，是黑色的。", "Bú shì, shì hēisè de.", "Is that book red?", "No, it is black."),

        // --- Chapter 4 ---
        Word("生日", "shēngrì", "birthday", "hsk2 ch.4", "明天是我的生日。", "Míngtiān shì wǒ de shēngrì.", "Tomorrow is my birthday.", "你的生日是几月几号？", "Nǐ de shēngrì shì jǐ yuè jǐ hào?", "我的生日是九月十号。", "Wǒ de shēngrì transit jiǔ yuè shí hào.", "What month and date is your birthday?", "My birthday is September 10th."),
        Word("快乐", "kuàilè", "happy, glad", "hsk2 ch.4", "祝你生日快乐！", "Zhù nǐ shēngrì kuàilè!", "Wish you a happy birthday!", "你天天都很快乐吗？", "Nǐ tiāntiān dōu hěn kuàilè ma?", "是的，和朋友在一起很高兴。", "Shì de, hé péngyou zài yīqǐ hěn gāoxìng.", "Are you happy every day?", "Yes, being with friends makes me very glad."),
        Word("给", "gěi", "to, for", "hsk2 ch.4", "妈妈给我买了一个新手表。", "Māma gěi wǒ mǎi le yī gè xīn shǒubiǎo.", "Mom bought a new watch for me.", "你要给谁打电话？", "Nǐ yào gěi shéi dǎ diànhuà?", "我要给爸爸打电话。", "Wǒ yào gěi bàba dǎ diànhuà.", "Who are you going to make a phone call to?", "I am going to call dad."),
        Word("接", "jiē", "to receive, to take", "hsk2 ch.4", "我去接个电话。", "Wǒ qù jiē gè diànhuà.", "I am going to answer a call.", "下午你去机场接谁？", "Xiàwǔ nǐ qù jīchǎng jiē shéi?", "我去接我姐姐。", "Wǒ qù jiē wǒ jiějie.", "Who are you going to meet at the airport this afternoon?", "I am going to pick up my older sister."),
        Word("晚上", "wǎnshang", "evening, night", "hsk2 ch.4", "今天晚上你想吃什么？", "Jīntiān wǎnshang nǐ xiǎng chī shénme?", "What do you want to eat tonight?", "你晚上几点睡觉？", "Nǐ wǎnshang jǐ diǎn shuìjiào?", "我晚上十一点睡觉。", "Wǒ wǎnshang shíyī diǎn shuìjiào.", "What time do you sleep at night?", "I sleep at 11 o'clock at night."),
        Word("问", "wèn", "to ask", "hsk2 ch.4", "我想问你一个问题。", "Wǒ xiǎng wèn nǐ yī gè wèntí.", "I want to ask you a question.", "请问，去火车站怎么走？", "Qǐngwèn, qù huǒchēzhàn zěnmme zǒu?", "一直往前走就是了。", "Yīzhí wǎng qián zǒu jiùshì le.", "Excuse me, how do I get to the train station?", "Just go straight ahead."),
        Word("非常", "fēicháng", "very, extremely", "hsk2 ch.4", "他非常喜欢踢足球。", "Tā fēicháng xǐhuan tī zúqiú.", "He likes playing football extremely much.", "你觉得汉语难吗？", "Nǐ juéde Hànyǔ nán ma?", "非常有意思，不觉得难。", "Fēicháng yǒu yìsi, bù juéde nán.", "Do you think Chinese is hard?", "It's extremely interesting, I don't think it's hard."),
        Word("开始", "kāshǐ", "to begin, to start", "hsk2 ch.4", "我们两点开始上课。", "Wǒmen liǎng diǎn kāshǐ shàngkè.", "We start class at two o'clock.", "电影什么时候开始？", "Diànyǐng shénme shíhou kāshǐ?", "还有十分钟开始。", "Hái yǒu shí fēnzhōng kāshǐ.", "When does the movie start?", "There are still ten minutes left until it starts."),
        Word("已经", "yǐjīng", "already", "hsk2 ch.4", "他已经回家了。", "Tā yǐjīng huíjiā le.", "He has already gone home.", "你吃完饭了吗？", "Nǐ chī wán fàn le ma?", "我已经吃过了。", "Wǒ yǐjīng chī guò le.", "Have you finished your meal?", "I have already eaten."),
        Word("长", "cháng", "long", "hsk2 ch.4", "这条路很长。", "Zhè tiáo lù hěn cháng.", "This road is very long.", "你在这儿住了多长时间？", "Nǐ zài zhè'r zhù le duō cháng shíjiān?", "我住了两年了。", "Wǒ zhù le liǎng nián le.", "How long have you lived here?", "I have lived here for two years."),
        Word("两", "liǎng", "two", "hsk2 ch.4", "我有两个哥哥。", "Wǒ yǒu liǎng gè gēge.", "I have two older brothers.", "你要买几件衣服？", "Nǐ yào mǎi jǐ jiàn yīfu?", "我想买两件。", "Wǒ xiǎng mǎi liǎng jiàn.", "How many pieces of clothes do you want to buy?", "I want to buy two pieces."),
        Word("帮", "bāng", "to help, to assist", "hsk2 ch.4", "你能帮我买一杯咖啡吗？", "Nǐ néng bāng wǒ mǎi yī bēi kāfēi ma?", "Can you help me buy a cup of coffee?", "这个事情谁能帮我？", "Zhège shìqing shéi néng bāng wǒ?", "我可以帮你。", "Wǒ kěyǐ bāng nǐ.", "Who can assist me with this matter?", "I can help you."),
        Word("介绍", "jièshào", "to introduce, to recommend", "hsk2 ch.4", "我给你介绍一个新朋友。", "Wǒ gěi nǐ jièshào yī gè xīn péngyou.", "Let me introduce a new friend to you.", "你可以介绍一下你自己吗？", "Nǐ kěyǐ jièshào yīxià nǐ zìjǐ ma?", "好，我叫小明，是学生。", "Hǎo, wǒ jiào Xiǎomíng, shì xuésheng.", "Could you introduce yourself briefly?", "Sure, my name is Xiaoming, I'm a student."),

        // --- Chapter 5 ---
        Word("外面", "wàimiàn", "outside", "hsk2 ch.5", "外面正在下雪。", "Wàimiàn zhèngzài xià xuě.", "It is snowing outside.", "谁在外面说话？", "Shéi zài wàimiàn shuōhuà?", "是我弟弟和他的同学。", "Wǒ shì dìdi hé tā de tóngxué.", "Who is talking outside?", "It's my younger brother and his classmate."),
        Word("准备", "zhǔnbèi", "to intend, to plan", "hsk2 ch.5", "我准备明天去旅游。", "Wǒ zhǔnbèi míngtiān qù lǚyóu.", "I plan to go travel tomorrow.", "你周末准备做什么？", "Nǐ zhōumò zhǔnbèi zuò shénme?", "我准备在家里休息。", "Wǒ zhǔnbèi zài jiālǐ xiūxi.", "What do you plan to do over the weekend?", "I intend to rest at home."),
        Word("就", "jiù", "indicate a conclusion or resolution", "hsk2 ch.5", "你不去，我也不去。", "Nǐ bú qù, wǒ yě bù qù.", "If you don't go, then I am not going either.", "哪本字典好？", "Nǎ běn zìdiǎn hǎo?", "这本就很好看。", "Zhè běn jiù hěn hǎokàn.", "Which dictionary is good?", "This one right here is quite good."),
        Word("鱼", "yú", "fish", "hsk2 ch.5", "我最喜欢吃鱼。", "Wǒ zuì xǐhuan chī yú.", "I like eating fish the most.", "今天晚上做鱼吃，好吗？", "Jīntiān wǎnshang zuò yú chī, hǎo ma?", "太好了，我爱吃鱼。", "Tài hǎo le, wǒ ài chī yú.", "Let's cook fish for dinner tonight, okay?", "Wonderful, I love eating fish."),
        Word("吧", "ba", "used for consultation or suggestion", "hsk2 ch.5", "我们一起走吧。", "Wǒmen yīqǐ zǒu ba.", "Let's go together.", "现在两点了，去学校吗？", "Xiànzài liǎng diǎn le, qù xuéxiào ma?", "我们现在去吧。", "Wǒmen xiànzài qù ba.", "It's 2 o'clock now, heading to school?", "Let's go right now."),
        Word("件", "jiàn", "piece (for clothes/items)", "hsk2 ch.5", "这件衣服太贵了。", "Zhè jiàn yīfu tài guì le.", "This piece of clothing is too expensive.", "你看中哪件了？", "Nǐ kàn zhòng nǎ jiàn le?", "我觉得这件红色的不错。", "Wǒ juéde zhè jiàn hóngsè de búcuò.", "Which piece did you catch your eye on?", "I think this red piece is pretty good."),
        Word("还", "hái", "passably, fairly, rather", "hsk2 ch.5", "他的汉语说得还可以。", "Tā de Hànyǔ shuō de hái kěyǐ.", "His Chinese speaking is fairly acceptable.", "你身体怎么样了？", "Nǐ shēntǐ zěnmeyàng le?", "还行，药已经吃了。", "Hái xíng, yào yǐjing chī le.", "How is your body feeling now?", "Rather okay, I already took the medicine."),
        Word("可以", "kěyǐ", "not bad", "hsk2 ch.5", "我觉得这件衬衫还可以。", "Wǒ juéde zhè jiàn chènshān hái kěyǐ.", "I think this shirt is not bad.", "今天天气怎么样？", "Jīntiān tiānqì zěnmeyàng?", "还可以，不冷不热。", "Hái kěyǐ, bù lěng bù rè.", "How is the weather today?", "Not bad, neither cold nor hot."),
        Word("不错", "búcuò", "pretty good", "hsk2 ch.5", "这家商店的东西不错。", "Zhè jiā shāngdiàn de dōngxi búcuò.", "This shop's things are pretty good.", "你试一下这双鞋？", "Nǐ shì yīxià zhè shuāng xié?", "不错，大小很合适。", "Búcuò, dàxiǎo hěn héshì.", "Try on this pair of shoes?", "Pretty good, the size fits well."),
        Word("考试", "kǎoshì", "test, exam", "hsk2 ch.5", "明天的考试很重要。", "Míngtiān de kǎoshì hěn zhòngyào.", "Tomorrow's exam is very important.", "你准备好考试了吗？", "Nǐ zhǔnbèi hǎo kǎoshì le ma?", "我都准备好了。", "Wǒ dōu zhǔnbèi hǎo le.", "Are you ready for the test?", "I am completely ready."),
        Word("意思", "yìsi", "meaning", "hsk2 ch.5", "这个汉字是什么意思？", "Zhège Hànzì shì shénme yìsi?", "What is the meaning of this Chinese character?", "那个电影有意思吗？", "Nàgè diànyǐng yǒu yìsi ma?", "非常有意思，去看看吧。", "Fēicháng yǒu yìsi, qù kànkàn ba.", "Is that movie fun?", "Extremely interesting, go check it out."),
        Word("咖啡", "kāfēi", "coffee", "hsk2 ch.5", "我不喜欢喝热咖啡。", "Wǒ bù xǐhuan hē rè kāfēi.", "I do not like drinking hot coffee.", "你想喝茶还是咖啡？", "Nǐ xiǎng hē chá háishi kāfēi?", "给我一杯咖啡吧。", "Gěi wǒ yī bēi kāfēi ba.", "Do you want to drink tea or coffee?", "Give me a cup of coffee, please."),
        Word("对", "duì", "to, for", "hsk2 ch.5", "跑步对身体很好。", "Pǎobù duì shēntǐ hěn hǎo.", "Running is very good for the body.", "多喝水对生病好吗？", "Duō hē shuǐ duì shēngbìng hǎo ma?", "对，医生也是这么说的。", "Duì, yīshēng yě shì zhème shuō de.", "Is drinking plenty of water good for sickness?", "Yes, the doctor said so too."),
        Word("以后", "yǐhòu", "after, later", "hsk2 ch.5", "吃饭以后不要马上跑步。", "Chīfàn yǐhòu búyào mǎshàng pǎobù.", "Do not run immediately after eating a meal.", "你以后想做什么工作？", "Nǐ yǐhòu xiǎng zuò shénme gōngzuò?", "我以后想做医生。", "Wǒ yǐhòu xiǎng zuò yīshēng.", "What job do you want to do later in the future?", "I want to be a doctor later."),

        // --- Chapter 6 ---
        Word("门", "mén", "door, gate", "hsk2 ch.6", "请帮我开一下门。", "Qǐng bāng wǒ kāi yīxià mén.", "Please help me open the door a moment.", "谁在门外边？", "Shéi zài mén wàibiān?", "是送报纸的人。", "Shè sòng bàozhǐ de rén.", "Who is outside the door?", "It's the newspaper delivery person."),
        Word("外", "wài", "outer, outside", "hsk2 ch.6", "门外有一辆自行车。", "Mén wài yǒu yī liàng zìxíngchē.", "There is a bike outside the door.", "今天晚上我们在外边吃吗？", "Jīntiān wǎnshang wǒmen zài wàibiān chī ma?", "好，我们去吃羊肉面。", "Hǎo, wǒmen qù chī yángròu miàn.", "Are we eating outside tonight?", "Great, let's go eat mutton noodles."),
        Word("自行车", "zìxíngchē", "bike", "hsk2 ch.6", "我骑自行车去公司。", "Wǒ qí zìxíngchē qù gōngsī.", "I ride a bike to the company.", "这辆自行车是谁的？", "Zhè liàng zìxíngchē shì shéi de?", "是我姐姐的新车。", "Shì wǒ jiějie de xīn chē.", "Whose bike is this?", "It is my older sister's new bike."),
        Word("羊肉", "yángròu", "mutton", "hsk2 ch.6", "这家店的羊肉很好吃。", "Zhè jiā diàn de yángròu hěn hǎokàn.", "This shop's mutton is very delicious.", "你喜欢吃羊肉吗？", "Nǐ xǐhuan chī yángròu ma?", "我很喜欢，经常吃。", "Wǒ hěn xǐhuan, jīngcháng chī.", "Do you like eating mutton?", "I like it very much, eat it often."),
        Word("好吃", "hǎochī", "delicious, yummy", "hsk2 ch.6", "中国菜非常好吃。", "Zhōngguó cài fēicháng hǎochī.", "Chinese food is extremely delicious.", "西瓜好吃吗？", "Xīguā hǎochī ma?", "好吃，非常甜。", "Hǎochī, fēicháng tián.", "Is the watermelon yummy?", "Delicious, extremely sweet."),
        Word("面条", "miàntiáo", "noodles", "hsk2 ch.6", "我中午吃了面条。", "Wǒ zhōngwǔ chī le miàntiáo.", "I ate noodles at noon.", "你要米饭还是面条？", "Nǐ yào mǐfàn háishi miàntiáo?", "我要一碗面条。", "Wǒ yào yī wǎn miàntiáo.", "Do you want rice or noodles?", "I want a bowl of noodles."),
        Word("打篮球", "dǎ lánqiú", "to play basketball", "hsk2 ch.6", "我哥哥喜欢打篮球。", "Wǒ gēge xǐhuan dǎ lánqiú.", "My older brother likes playing basketball.", "下午一起去打篮球吗？", "Xiàwǔ yīqǐ qù dǎ lánqiú ma?", "不行，我身体不舒服。", "Bù xíng, wǒ shēntǐ bù shūfu.", "Going to play basketball together this afternoon?", "No can do, my body feels uncomfortable."),
        Word("because", "yīnwèi", "because, since", "hsk2 ch.6", "因为下雨，所以我没去运动。", "Yīnwèi xià yǔ, suǒyǐ wǒ méi qù yùndòng.", "Because it was raining, therefore I didn't go exercise.", "你为什么不吃羊肉？", "Nǐ wèi shénme bù chī yángròu?", "因为我不喜欢这个味道。", "Yīnwèi wǒ bù xǐhuan zhège wèidào.", "Why don't you eat mutton?", "Because I do not like this taste."),
        Word("所以", "suǒyǐ", "so, therefore", "hsk2 ch.6", "因为生病，所以他在家休息。", "Yīnwèi shēngbìng, suǒyǐ tā zài jiā xiūxi.", "Because of sickness, therefore he is resting at home.", "明天的考试难吗？", "Míngtiān de kǎoshì nán ma?", "我没准备，所以觉得难。", "Wǒ méi zhǔnbèi, suǒyǐ juéde nán.", "Is tomorrow's exam hard?", "I didn't prepare, so I find it hard."),
        Word("游泳", "yóu yǒng", "to swim", "hsk2 ch.6", "夏天去游泳最好。", "Xiàtiān qù yóuyǒng zuì hǎo.", "Going swimming in summer is best.", "你会游泳吗？", "Nǐ huì yóuyǒng ma?", "会，我经常去游泳。", "Huì, wǒ jīngcháng qù yóuyǒng.", "Can you swim?", "Yes, I frequently go swimming."),
        Word("经常", "jīngcháng", "often, frequently", "hsk2 ch.6", "我经常给妈妈打电话。", "Wǒ jīngcháng gěi māma dǎ diànhuà.", "I frequently make calls to mom.", "你经常打篮球吗？", "Nǐ jīngcháng dǎ lánqiú ma?", "对，每个周末都打。", "Duì, měi gè zhōumò dōu dǎ.", "Do you often play basketball?", "Yes, play it every weekend."),
        Word("公斤", "gōngjīn", "kilogram", "hsk2 ch.6", "我买了三公斤苹果。", "Wǒ mǎi le sān gōngjīn píngguǒ.", "I bought three kilograms of apples.", "这个西瓜有多重？", "Zhège xīguā yǒu duō zhòng?", "大概有五公斤。", "Dàgài yǒu wǔ gōngjīn.", "How heavy is this watermelon?", "About five kilograms."),
        Word("姐姐", "jiějie", "elder sister", "hsk2 ch.6", "我姐姐比我大两岁。", "Wǒ jiějie bǐ wǒ dà liǎng suì.", "My elder sister is two years older than me.", "坐在左边的是你姐姐吗？", "Zuò zài zuǒbian de shì nǐ jiějie ma?", "是的，她是我姐姐。", "Shì de, tā shì wǒ jiějie.", "Is the person sitting on the left your elder sister?", "Yes, she is my elder sister."),

        // --- Chapter 7 ---
        Word("教室", "jiàoshì", "classroom", "hsk2 ch.7", "同学们都在教室里上课。", "Tóngxuémen dōu zài jiàoshì lǐ shàngkè.", "The classmates are all inside the classroom having class.", "张老师在教室吗？", "Zhāng lǎoshī zài jiàoshì ma?", "不在，他在办公室。", "Bú zài, tā zài bàngōngshì.", "Is Teacher Zhang in the classroom?", "No, he is in the office."),
        Word("机场", "jīchǎng", "airport", "hsk2 ch.7", "去机场的路有点儿远。", "Qù jīchǎng de lù yǒudiǎnr yuǎn.", "The road heading to the airport is a bit far.", "现在去机场来得及吗？", "Xiànzài qù jīchǎng láidejí ma?", "坐公共汽车可能太慢了。", "Zuò gōnggòng qìchē kěnéng tài màn le.", "Is there enough time to head to the airport now?", "Taking the bus might be too slow."),
        Word("路", "lù", "road, path, way", "hsk2 ch.7", "这条路正在修，不方便。", "Zhè tiáo lù zhèngzài xiū, bù fāngbiàn.", "This road is currently being repaired, not convenient.", "去公司走哪条路近？", "Qù gōngsī zǒu nǎ tiáo lù jìn?", "走左边这条路近一些。", "Zǒu zuǒbian zhè tiáo lù jìn yīxiē.", "Which road is closer to the company?", "Taking this road on the left side is a bit closer."),
        Word("离", "lí", "to be away from", "hsk2 ch.7", "我家离学校很近。", "Wǒ jiā lí xuéxiào hěn jìn.", "My house is very close away from the school.", "公司离火车站远吗？", "Gōngsī lí huǒchēzhàn yuǎn ma?", "不远，坐车十分钟就到。", "Bù yuǎn, zuòchē shí fēnzhōng jiù dào.", "Is the company far away from the railway station?", "Not far, arrives in ten minutes by vehicle."),
        Word("公司", "gōngsī", "company, firm", "hsk2 ch.7", "他在一家电脑公司工作。", "Tā zài yī jiā diànnǎo gōngsī gōngzuò.", "He works at a computer company.", "你几点到公司？", "Nǐ jǐ diǎn dào gōngsī?", "我早上八点半到公司。", "Wǒ zǎoshang bā diǎn bàn dào gōngsī.", "What time do you arrive at the company?", "I arrive at the company at 8:30 in the morning."),
        Word("远", "yuǎn", "far, distant", "hsk2 ch.7", "火车站离这里很远。", "Huǒchēzhàn lí zhèlǐ hěn yuǎn.", "The railway station is very far from here.", "你家离公司远吗？", "Nǐ jiā lí gōngsī yuǎn ma?", "有点儿远，要坐一小时车。", "Yǒudiǎnr yuǎn, yào zuò yī xiǎoshí chē.", "Is your house far from the company?", "A bit far, need to take a vehicle for one hour."),
        Word("公共汽车", "gōnggòngqìchē", "bus", "hsk2 ch.7", "我每天坐公共汽车上学。", "Wǒ měitiān zuò gōnggòng qìchē shàngxué.", "I ride the bus to school every day.", "去机场有公共汽车吗？", "Qù jīchǎng yǒu gōnggòng qìchē ma?", "有，就在门外坐。", "Yǒu, jiù zài mén wài zuò.", "Is there a bus to the airport?", "Yes, take it right outside the door."),
        Word("小时", "xiǎoshí", "hour", "hsk2 ch.7", "我每天学习三个小时汉语。", "Wǒ měitiān xuéxí sān gè xiǎoshí Hànyǔ.", "I study Chinese for three hours every day.", "坐公共汽车要多长时间？", "Zuò gōnggòng qìchē yào duō cháng shíjiān?", "大概要一个小时。", "Dàgài yào yī gè xiǎoshí.", "How long does it take by bus?", "It takes about one hour."),
        Word("慢", "màn", "slow", "hsk2 ch.7", "公共汽车开得很慢。", "Gōnggòng qìchē kāi de hěn màn.", "The bus drives very slowly.", "你怎么走得这么慢？", "Nǐ zěnme zǒu de zhème màn?", "我脚有点儿不舒服。", "Wǒ jiǎo yǒudiǎnr bù shūfu.", "Why are you walking so slowly?", "My foot feels a bit uncomfortable."),
        Word("快", "kuài", "quick, fast", "hsk2 ch.7", "坐火车比公共汽车快。", "Zuò huǒchē bǐ gōnggòng qìchē kuài.", "Taking a train is faster than a bus.", "快点儿走，要下雨了。", "Kuài diǎnr zǒu, yào xià yǔ le.", "Walk faster, it's about to rain.", "好，我们跑吧。", "Hǎo, wǒmen pǎo ba.", "Okay, let's run."),
        Word("过", "guò", "to pass (time), to spend (time)", "hsk2 ch.7", "下周我过生日，请你来我家。", "Xiàzhōu wǒ guò shēngrì, qǐng nǐ lái wǒ jiā.", "Next week I spend my birthday, please come to my house.", "你在中国过得怎么样？", "Nǐ zài Zhōngguó guò de zěnmeyàng?", "过得很好，朋友很多。", "Guò de hěn hǎo, péngyou hěn duō.", "How are you passing your time in China?", "Passing it very well, have many friends."),
        Word("走", "zǒu", "to walk", "hsk2 ch.7", "我们走路去商店吧。", "Wǒmen zǒulù qù shāngdiàn ba.", "Let's walk to the shop.", "去火车站怎么走？", "Qù huǒchēzhàn zěnme zǒu?", "往前走两百米就到了。", "Wǎng qián zǒu liǎng bǎi mǐ jiù dào le.", "How do I walk to the railway station?", "Walk forward two hundred meters and you're there."),
        Word("到", "dào", "to arrive, to reach", "hsk2 ch.7", "我已经到教室了。", "Wǒ yaǐjīng dào jiàoshì le.", "I have already arrived in the classroom.", "你几点到机场？", "Nǐ jǐ diǎn dào jīchǎng?", "下午三点准时到。", "Xiàwǔ sān diǎn zhǔnshí dào.", "What time do you arrive at the airport?", "Arrive at 3:00 PM sharp."),

        // --- Chapter 8 ---
        Word("再", "zài", "again, once more", "hsk2 ch.8", "请让我再听一次。", "Qǐng ràng wǒ zài tīng yī cì.", "Please let me listen once more.", "明天能再来吗？", "Míngtiān néng zài lái ma?", "没问题，明天下午来。", "Méi wèntí, míngtiān xiàwǔ lái.", "Can you come again tomorrow?", "No problem, will come tomorrow afternoon."),
        Word("让", "ràng", "to let, to allow", "hsk2 ch.8", "医生不让我吃羊肉。", "Yīshēng bù ràng wǒ chī yángròu.", "The doctor does not let me eat mutton.", "谁让你去那里的？", "Shéi ràng nǐ qù nàlǐ de?", "老师让我去拿报纸。", "Lǎoshī ràng wǒ qù ná bàozhǐ.", "Who allowed you to go there?", "The teacher let me go get the newspaper."),
        Word("告诉", "gàosù", "to tell", "hsk2 ch.8", "请告诉他今天有考试。", "Qǐng gàosù tā jīntiān yǒu kǎoshì.", "Please tell him there is a test today.", "他把事情告诉你了吗？", "Tā bǎ shìqing gàosù nǐ le ma?", "没有，他谁也没告诉。", "Méiyǒu, tā shéi yě méi gàosù.", "Did he tell the matter to you?", "No, he didn't tell anyone."),
        Word("等", "děng", "to wait, to await", "hsk2 ch.8", "请在门外等一下。", "Qǐng zài mén wài děng yīxià.", "Please wait outside the door a moment.", "你在等谁呢？", "Nǐ zài děng shéi ne?", "我在等服务员拿菜单。", "Wǒ zài děng fúwùyuán ná càidān.", "Who are you waiting for?", "I am waiting for the waiter to bring the menu."),
        Word("找", "zhǎo", "to look for", "hsk2 ch.8", "我在找我的新手机。", "Wǒ zài zhǎo wǒ de xīn shǒujī.", "I am looking for my new cell phone.", "你找谁？", "Nǐ zhǎo shéi?", "我找张老师，他在吗？", "Wǒ zhǎo Zhāng lǎoshī, tā zài ma?", "Who are you looking for?", "I am looking for Teacher Zhang, is he in?"),
        Word("事情", "shìqing", "thing, matter, affair", "hsk2 ch.8", "今天有很多事情要做。", "Jīntiān yǒu hěn duō shìqing yào zuò.", "There are many things to do today.", "出什么事情了？", "Chū shénme shìqing le?", "没事情，大家别担心。", "Méi shìqing, dàjiā bié dānxīn.", "What matter occurred?", "Nothing happened, everyone don't worry."),
        Word("服务员", "fúwùyuán", "attendant, waiter", "hsk2 ch.8", "服务员，请给我一杯水。", "Fúwùyuán, qǐng gěi wǒ yī bēi shuǐ.", "Waiter, please give me a cup of water.", "这家店的服务员怎么样？", "Zhè jiā diàn de fúwùyuán zěnmeyàng?", "非常好，很热情。", "Fēicháng hǎo, hěn rèqíng.", "How are the attendants in this shop?", "Exceedingly good, very warm."),
        Word("白", "bái", "white", "hsk2 ch.8", "我很喜欢那只白色的猫。", "Wǒ hěn xǐhuan nà zhī báisè de māo.", "I really like that white cat.", "你要白色的还是黑色的？", "Nǐ yào báisè de háishi hēisè de?", "我要白色的衬衫。", "Wǒ yào báisè de chènshān.", "Do you want the white one or the black one?", "I want the white shirt."),
        Word("黑", "hēi", "black", "hsk2 ch.8", "这块黑色的手表很贵。", "Zhè kuài hēisè de shǒubiǎo hěn guì.", "This black watch is very expensive.", "外边怎么这么黑？", "Wài biān zěnme zhème hēi?", "因为现在已经晚上十一点了。", "Yīnwèi xiànzài yǐjing wǎnshang shíyī diǎn le.", "Why is it so black outside?", "Because it is already 11 o'clock at night."),
        Word("贵", "guì", "expensive", "hsk2 ch.8", "这件衣服太贵了。", "Zhè jiàn yīfu tài guì le.", "This piece of clothing is too expensive.", "自行车贵不贵？", "Zìxíngchē guì bú guì?", "不贵，只要三百块。", "Bú guì, zhǐyào sān bǎi kuài.", "Is the bike expensive?", "Not expensive, only costs three hundred yuan."),

        // --- Chapter 9 ---
        Word("错", "cuò", "wrong, incorrect", "hsk2 ch.9", "这道题你做错了。", "Zhè dào tí nǐ zuò cuò le.", "You did this question wrong.", "我说错了吗？", "Wǒ shuō cuò le ma?", "没错，你说的对。", "Méi cuò, nǐ shuō de duì.", "Did I say something incorrect?", "No mistakes, what you said is correct."),
        Word("从", "cóng", "from", "hsk2 ch.9", "他从早到晚都在忙。", "Tā cóng zǎo dào wǎn dōu zài máng.", "He is busy from morning till night.", "你从哪儿来？", "Nǐ cóng nǎr lái?", "我从办公室过来。", "Wǒ cóng bàngōngshì guòlái.", "Where do you come from?", "I came over from the office."),
        Word("跳舞", "tiào wǔ", "to dance", "hsk2 ch.9", "姐姐从小喜欢跳舞。", "Jiějie cóngxiǎo xǐhuan tiàowǔ.", "Older sister liked to dance since childhood.", "你会跳舞吗？", "Nǐ huì tiàowǔ ma?", "不会，我会唱歌。", "Bú huì, wǒ huì chànggē.", "Can you dance?", "No, I can sing."),
        Word("第一", "dì yī", "first", "hsk2 ch.9", "这是我第一次来北京。", "Zhè shì wǒ dì yī cì lái Běijīng.", "This is my first time coming to Beijing.", "谁得第一了？", "Shéi dé dì yī le?", "我哥哥得了第一名。", "Wǒ gēge dé le dì yī míng.", "Who got first place?", "My older brother got first place."),
        Word("希望", "xīwàng", "to hope, to wish", "hsk2 ch.9", "我希望明天不下雨。", "Wǒ xīwàng míngtiān bú xià yǔ.", "I hope it doesn't rain tomorrow.", "你希望以后做什么？", "Nǐ xīwàng yǐhòu zuò shénme?", "我希望做一名医生。", "Wǒ xīwàng zuò yī míng yīshēng.", "What do you wish to do later?", "I hope to become a doctor."),
        Word("问题", "wèntí", "question, problem", "hsk2 ch.9", "你听懂了我的问题吗？", "Nǐ tīng dǒng le wǒ de wèntí ma?", "Did you understand my question?", "老师，我有一个问题。", "Lǎoshī, wǒ yǒu yī gè wèntí.", "请问，什么问题？", "Qǐngwèn, shénme wèntí?", "Teacher, I have a problem.", "Please ask, what is the problem?"),
        Word("欢迎", "huānyíng", "to welcome", "hsk2 ch.9", "欢迎你到我们公司来。", "Huānyíng nǐ dào wǒmen gōngsī lái.", "Welcome you to come to our company.", "欢迎光临面馆！", "Huānyíng guānglín miànguǎn!", "谢谢，一碗羊肉面。", "Xièxie, yī wǎn yángròu miàn.", "Welcome to the noodle shop!", "Thank you, one bowl of mutton noodles."),
        Word("上班", "shàng bān", "to work, to do a job", "hsk2 ch.9", "他每天坐车去上班。", "Tā měitiān zuòchē qù shàngbān.", "He takes a vehicle to work every day.", "你几点上班？", "Nǐ jǐ diǎn shàngbān?", "我早上九点上班。", "Wǒ zǎoshang jiǔ diǎn shàngbān.", "What time do you go to work?", "I go to work at 9:00 AM."),
        Word("懂", "dǒng", "to understand", "hsk2 ch.9", "我没听懂他说的话。", "Wǒ méi tīng dǒng tā shuō de huà.", "I didn't understand the words he spoke.", "你看懂了吗？", "Nǐ kàn dǒng le ma?", "看懂了，这个题不难。", "Kàn dǒng le, zhège tí bù nán.", "Did you understand what you read?", "Understood, this problem isn't hard."),
        Word("完", "wán", "to finish, to end", "hsk2 ch.9", "事情已经做完了。", "Shìqing yaǐjīng zuò wán le.", "The matter has already been finished.", "你看完报纸了吗？", "Nǐ kàn wán bàozhǐ le ma?", "看完了，给你吧。", "Kàn wán le, gěi nǐ ba.", "Have you finished reading the newspaper?", "Finished, here you go."),
        Word("题", "tí", "question, problem", "hsk2 ch.9", "这次考试的题很多。", "Zhè cì kǎoshì de tí hěn duō.", "There are many questions in this exam.", "这道题你怎么没做？", "Zhè dào tí nǐ zěnme méi zuò?", "因为我没看懂。", "Yīnwèi wǒ méi kàn dǒng.", "Why didn't you do this question?", "Because I didn't understand it."),

        // --- Chapter 10 ---
        Word("课", "kè", "class, lesson", "hsk2 ch.10", "我们今天有三节课。", "Wǒmen jīntiān yǒu sān jié kè.", "We have three classes today.", "今天下午有汉语课吗？", "Jīntiān xiàwǔ yǒu Hànyǔ kè ma?", "没有，明天早上有。", "Méiyǒu, míngtiān zǎoshang yǒu.", "Is there a Chinese lesson this afternoon?", "No, there is one tomorrow morning."),
        Word("帮助", "bāngzhù", "to help, to assist", "hsk2 ch.10", "谢谢你对我的帮助。", "Xièxie nǐ duì wǒ de bāngzhù.", "Thank you for your assistance to me.", "在学校谁帮助你学习？", "Zài xuéxiào shéi bāngzhù nǐ xuéxí?", "老师和同学都帮助我。", "Lǎoshī hé tóngxué dōu bāngzhù wǒ.", "Who assists you in studying at school?", "The teacher and classmates all help me."),
        Word("别", "bié", "don't", "hsk2 ch.10", "别看手机了，快睡觉。", "Bié kàn shǒujī le, kuài shuìjiào.", "Don't look at your phone anymore, sleep quickly.", "明天考试，我有点儿担心。", "Míngtiān kǎoshì, wǒ yǒudiǎnr dānxīn.", "别担心，你准备得很好。", "Bié dānxīn, nǐ zhǔnbèi de hěn hǎo.", "Exam tomorrow, I'm a bit worried.", "Don't worry, you prepared very well."),
        Word("哥哥", "gēge", "elder brother", "hsk2 ch.10", "我哥哥在电脑公司工作。", "Wǒ gēge zài diànnǎo gōngsī gōngzuò.", "My elder brother works at a computer company.", "你哥哥比你高吗？", "Nǐ gēge bǐ nǐ gāo ma?", "对，他比我高十厘米。", "Duì, tā bǐ wǒ gāo shí límǐ.", "Is your older brother taller than you?", "Yes, he is ten centimeters taller than me."),
        Word("鸡蛋", "jīdàn", "egg", "hsk2 ch.10", "我早起吃了一个鸡蛋。", "Wǒ zǎoqǐ chī le yī gè jīdàn.", "I got up early and ate an egg.", "桌子上的鸡蛋是谁的？", "Zhuōzi shàng de jīdàn shì shéi de?", "是妈妈买的。", "Shì māma mǎi de.", "Whose eggs are those on the table?", "They were bought by mom."),
        Word("西瓜", "xīguā", "watermelon", "hsk2 ch.10", "夏天吃西瓜非常舒服。", "Xiàtiān chī xīguā fēicháng shūfu.", "Eating watermelon in summer is extremely comfortable.", "这个西瓜甜不甜？", "Zhège xīguā tián bù tián?", "非常甜，很好吃。", "Fēicháng tián, hěn hǎochī.", "Is this watermelon sweet?", "Extremely sweet, very delicious."),
        Word("正在", "zhèngzài", "in the process of", "hsk2 ch.10", "他正在教室里上课。", "Tā zhèngzài jiàoshì lǐ shàngkè.", "He is currently having class in the classroom.", "你在做什么呢？", "Nǐ zài zuò shénme ne?", "我正在洗衣服呢。", "Wǒ zhèngzài xǐ yīfu ne.", "What are you doing?", "I am in the process of washing clothes."),
        Word("手机", "shǒujī", "cell phone", "hsk2 ch.10", "这是我新买的手机。", "Zhè shì wǒ xīn mǎi de shǒujī.", "This is my newly bought cell phone.", "你看见我的手机了吗？", "Nǐ kànjiàn wǒ de shǒujī le ma?", "看见了，在黑色的包里。", "Kànjiàn le, zài hēisè de bāo lǐ.", "Did you see my cell phone?", "Yes, it's inside the black bag."),
        Word("洗", "xǐ", "to wash, to bathe", "hsk2 ch.10", "吃饭以前要洗手。", "Chīfàn yǐqián yào xǐshǒu.", "Must wash hands before eating a meal.", "你在洗衣服吗？", "Nǐ zài xǐ yīfu ma?", "不是，我在洗苹果。", "Bú shì, wǒ zài xǐ píngguǒ.", "Are you washing clothes?", "No, I am washing apples."),

        // --- Chapter 11 ---
        Word("唱歌", "chàng gē", "to sing", "hsk2 ch.11", "妹妹喜欢唱歌和跳舞。", "Mèimei xǐhuan chànggē hé tiàowǔ.", "Younger sister likes to sing and dance.", "谁在房间里唱歌？", "Shéi zài fángjiān lǐ chànggē?", "是我姐姐在唱歌。", "Shì wǒ jiějie zài chànggē.", "Who is singing inside the room?", "It's my elder sister singing."),
        Word("男", "nán", "man, male", "hsk2 ch.11", "那个男医生很高。", "Nàgè nán yīshēng hěn gāo.", "That male doctor is very tall.", "那个男孩子是谁？", "Nàgè nán háizi shì shéi?", "他是王老师的孩子。", "Tā shì Wáng lǎoshī de háizi.", "Who is that boy?", "He is Teacher Wang's kid."),
        Word("女", "nǚ", "woman, female", "hsk2 ch.11", "我们班有十个女学生。", "Wǒmen bān yǒu shí gè nǚ xuésheng.", "Our class has ten female students.", "穿粉色衣服的女服务员是谁？", "Chuān fěnsè yīfu de nǚ fúwùyuán shì shéi?", "她是我妹妹。", "Tā shì wǒ mèimei.", "Who is that waitress wearing pink clothes?", "She is my younger sister."),
        Word("孩子", "háizi", "child, kid", "hsk2 ch.11", "大人的鞋比孩子的便宜。", "Dàrén de xié bǐ háizi de piányi.", "Adult shoes are cheaper than kids' shoes.", "你有几个孩子？", "Nǐ yǒu jǐ gè háizi?", "我有两个孩子，一男一女。", "Wǒ yǒu liǎng gè háizi, yī nán yī nǚ.", "How many children do you have?", "I have two children, one boy and one girl."),
        Word("右边", "yòubian", "right, right side", "hsk2 ch.11", "右边的自行车是新的。", "Yòubian de zìxíngchē shì xīn de.", "The bike on the right side is new.", "去火车站往左走还是往右走？", "Qù huǒchēzhàn wǎng zuǒ zǒu háishi wǎng yòu zǒu?", "往右边走就到了。", "Wǎng yòubian zǒu jiù dào le.", "Go left or go right to reach the train station?", "Go towards the right side and you're there."),
        Word("比", "bǐ", "than", "hsk2 ch.11", "今天比昨天冷一些。", "Jīntiān bǐ zuótiān lěng yīxiē.", "Today is a bit colder than yesterday.", "我哥哥比我大两岁。", "Wǒ gēge bǐ wǒ dà liǎng suì.", "姐姐也比你大吗？", "Jiějie yě bǐ nǐ dà ma?", "对，姐姐比我大五岁。", "Duì, jiějie bǐ wǒ dà wǔ suì.", "My older brother is two years older than me.", "Is your older sister also older than you?", "Yes, she is five years older than me."),
        Word("便宜", "piányi", "cheap, inexpensive", "hsk2 ch.11", "这件白衬衫很便宜。", "Zhè jiàn bái chènshān hěn piányi.", "This white shirt is very cheap.", "那块手表贵吗？", "Nà kuài shǒubiǎo guì ma?", "不贵，非常便宜。", "Bú guì, fēicháng piányi.", "Is that watch expensive?", "Not expensive, extremely cheap."),
        Word("说话", "shuō huà", "to speak, to say, to talk", "hsk2 ch.11", "别说话，正在上课呢。", "Bié shuōhuà, zhèngzài shàngkè ne.", "Don't talk, class is in progress.", "他在跟谁说话呢？", "Tā zài gēn shéi shuōhuà ne?", "他在跟公司老板说话。", "Tā zài gēn gōngsī lǎobǎn shuōhuà.", "Who is he speaking with?", "He is talking with the company boss."),
        Word("可能", "kěnéng", "maybe, perhaps", "hsk2 ch.11", "明天可能下雪。", "Míngtiān kěnéng xià xuě.", "Maybe it will snow tomorrow.", "他今天怎么没来上班？", "Tā jīntiān zěnme méi lái shàngbān?", "可能他生病了。", "Kěnéng tā shēngbìng le.", "Why didn't he come to work today?", "Perhaps he fell ill."),
        Word("去年", "qùnián", "last year", "hsk2 ch.11", "我去年在学校学习汉语。", "Wǒ qùnián zài xuéxiào xuéxí Hànyǔ.", "I studied Chinese at school last year.", "你去年去北京旅游了吗？", "Nǐ qùnián qù Běijīng lǚyóu le ma?", "去了，去年九月去的。", "Qù le, qùnián jiǔ yuè qù de.", "Did you travel to Beijing last year?", "Yes, went last year in September."),
        Word("姓", "xìng", "family name, surname", "hsk2 ch.11", "我姓王，是这里的老师。", "Wǒ xìng Wáng, shì zhèlǐ de lǎoshī.", "My surname is Wang, I am a teacher here.", "请问您贵姓？", "Qǐngwèn nín guìxìng?", "我姓张，叫张华。", "Wǒ xìng Zhāng, jiào Zhāng Huá.", "Excuse me, what is your honorable surname?", "My surname is Zhang, named Zhang Hua."),

        // --- Chapter 12 ---
        Word("得", "de", "introducing a complement of degree", "hsk2 ch.12", "她唱歌唱得非常好听。", "Tā chànggē chàng de fēicháng hǎotīng.", "She sings songs beautifully.", "我弟弟跑得快不快？", "Wǒ dìdi pǎo de kuài bú kuài?", "他跑得非常快。", "Tā pǎo de fēicháng kuài.", "Does my younger brother run fast?", "He runs extremely fast."),
        Word("妻子", "qīzi", "wife", "hsk2 ch.12", "我妻子喜欢做红色的衣服。", "Wǒ qīzi xǐhuan zuò hóngsè de yīfu.", "My wife likes making red clothing.", "你妻子是医生还是老师？", "Nǐ qīzi shì yīshēng háishi lǎoshī?", "她是一家医院的医生。", "Tā shì yī jiā yīyuàn de yīshēng.", "Is your wife a doctor or a teacher?", "She is a doctor at a hospital."),
        Word("雪", "xuě", "snow", "hsk2 ch.12", "外面的雪很大，别出去了。", "Wàimiàn de xuě hěn dà, bié chūqù le.", "The snow outside is heavy, don't go out.", "去年下雪了吗？", "Qùnián xià xuě le ma?", "下了一次，非常漂亮。", "Xià le yī cì, fēicháng piàoliang.", "Did it snow last year?", "It snowed once, extremely beautiful."),
        Word("零", "líng", "zero", "hsk2 ch.12", "今天温度是零下五度。", "Jīntiān wēndù shì língxià wǔ dù.", "Today's temperature is five degrees below zero.", "你的手机号里有零吗？", "Nǐ de shǒujī hào lǐ yǒu líng ma?", "有两个零。", "Yǒu liǎng gè líng.", "Is there a zero in your mobile phone number?", "There are two zeros."),
        Word("度", "dù", "degree", "hsk2 ch.12", "现在的温度是二十度。", "Xiànzài de wēndù shì èrshí dù.", "The current temperature is twenty degrees.", "外面多少度？冷不冷？", "Wài miàn duō shǎo dù? Lěng bù lěng?", "只有零度，非常冷。", "Zhǐyǒu líng dù, fēicháng lěng.", "How many degrees is it outside? Is it cold?", "Only zero degrees, extremely cold."),
        Word("穿", "chuān", "to wear, to put on", "hsk2 ch.12", "外面冷，多穿点衣服。", "Wài miàn lěng, duō chuān diǎn yī fu.", "It's cold outside, put on more clothes.", "你看我穿这件衣服合适吗？", "Nǐ kàn wǒ chuān zhè jiàn yīfu héshì ma?", "非常合适，很漂亮。", "Fēicháng héshì, hěn piàoliang.", "Do you think my wearing this clothing is suitable?", "Extremely suitable, very beautiful."),
        Word("进", "jìn", "to enter, to come/go in", "hsk2 ch.12", "请进，张老师在里边。", "Qǐng jìn, Zhāng lǎoshī zài lǐbiān.", "Please come in, Teacher Zhang is inside.", "我可以进来吗？", "Wǒ kěyǐ jìnlái ma?", "请进，请坐。", "Qǐng jìn, qǐng zuò.", "Can I come enter?", "Please come in, please sit."),
        Word("弟弟", "dìdi", "younger brother", "hsk2 ch.12", "我弟弟今年十岁了。", "Wǒ dìdi jīntiān shí suì le.", "My younger brother is ten years old this year.", "那只白猫是你弟弟的吗？", "Nà zhī bái māo shì nǐ dìdi de ma?", "对，是他去年买的。", "Duì, shì tā qùnián mǎi de.", "Is that white cat your younger brother's?", "Yes, it was bought by him last year."),
        Word("近", "jìn", "near, close", "hsk2 ch.12", "学校离我家最近。", "Xuéxiào lí wǒ jiā zuì jìn.", "The school is closest away from my house.", "离这里近的地方有商店吗？", "Lí zhèlǐ jìn de dìfang yǒu shāngdiàn ma?", "旁边就有一个小商店。", "Pángbiān jiù yǒu yī gè xiǎo shāngdiàn.", "Is there a store in a place near here?", "There is a small store right beside."),

        // --- Chapter 13 ---
        Word("着", "zhe", "indicate a state", "hsk2 ch.13", "门开着，你进门吧。", "Mén kāi zhe, nǐ jìn mén ba.", "The door is open (is opening state), come in.", "他手里拿老什么？", "Tā shǒu lǐ ná zhe shénme?", "拿老一本书和一支铅笔。", "Ná zhe yī běn shū hé yī zhī qiānbǐ.", "What is he holding in his hand?", "Holding a book and a pencil."),
        Word("手", "shǒu", "hand", "hsk2 ch.13", "洗手以后再吃西瓜。", "Xǐshǒu yǐhòu zài chī xīguā.", "Eat watermelon again after washing hands.", "你手里拿着什么？", "Nǐ shǒu lǐ ná zhe shénme?", "这是我买的新手机。", "Zhè shì wǒ mǎi de xīn shǒujī.", "What are you holding in your hand?", "This is the new cell phone I bought."),
        Word("拿", "nā", "to hold, to take", "hsk2 ch.13", "请帮我拿一下报纸。", "Qǐng bāng wǒ ná yīxià bàozhǐ.", "Please help me hold the newspaper a moment.", "你手里拿的是谁的手表？", "Nǐ shǒu lǐ ná de shì shéi de shǒubiǎo?", "是我丈夫的。", "Sì wǒ zhàngfu de.", "Whose watch is that you are holding in your hand?", "It is my husband's."),
        Word("铅笔", "qiānbǐ", "pencil", "hsk2 ch.13", "这支铅笔是红色的。", "Zhè zhī qiānbǐ shì hóngsè de.", "This pencil is red.", "你有一支多的铅笔吗？", "Nǐ yǒu yī zhī duō de qiānbǐ ma?", "有，这支黑色的给你。", "Yǒu, zhè zhī hēisè de gěi nǐ.", "Do you have an extra pencil?", "Yes, this black one is for you."),
        Word("班", "bān", "class, grade, team", "hsk2 ch.13", "我们班有十五个学生。", "Wǒmen bān yǒu shíwǔ gè xuésheng.", "Our class has fifteen students.", "你是哪个班的？", "Nǐ shì nǎgè bān de?", "我是汉语一班的。", "Wǒ shì Hànyǔ yī bān de.", "Which class belong to you?", "I belong to Chinese Class One."),
        Word("长", "zhǎng", "to grow, to develop", "hsk2 ch.13", "那个女孩子长得很漂亮。", "Nàgè nán háizi zhǎng de hěn piàoliang.", "That girl grows up to look very beautiful.", "你儿子长得像谁？", "Nǐ érzi zhǎng de xiàng shéi?", "长得像他爸爸，很高。", "Zhǎng de xiàng tā bàba, hěn gāo.", "Who does your son grow up to look like?", "Grows up to look like his dad, very tall."),
        Word("笑", "xiào", "to smile, to laugh", "hsk2 ch.13", "她笑起来非常可爱。", "Tā xiào qǐlái fēicháng kě'ài.", "She looks extremely cute when smiling.", "你笑什么呢？有意思吗？", "Nǐ xiào shénme ne? Yǒu yìsi ma?", "这个电影太有意思了。", "Zhège diànyǐng tài oǔy yìsi le.", "What are you laughing at? Is it fun?", "This movie is way too interesting."),
        Word("宾馆", "bīnguǎn", "hotel", "hsk2 ch.13", "火车站旁边有一个大宾馆。", "Huǒchēzhàn pángbiān yǒu yī gè dà bīnguǎn.", "Beside the railway station there is a big hotel.", "请问去宾馆怎么走？", "Qǐngwèn qù bīnguǎn zěnmme zǒu?", "一直往前走，在第一个路口往右边走。", "Yīzhí wǎng qián zǒu, zài dì yī gè lùkǒu wǎng yòubian zǒu.", "Excuse me, how do I get to the hotel?", "Go straight ahead, turn right at the first crossing."),
        Word("一直", "yìzhí", "straight, all along", "hsk2 ch.13", "顺着这条路一直走就是机场。", "Shùnzhe zhè tiáo lù yīzhí zǒu jiùshì jīchǎng.", "Follow along this road straight and it's the airport.", "你一直在这里工作吗？", "Nǐ yīzhí zài zhèlǐ gōngzuò ma?", "对，我在这儿工作两年了。", "Duì, wǒ zài zhè'r gōngzuò liǎng nián le.", "Have you been working here all along?", "Yes, I've worked here for two years."),
        Word("往", "wǎng", "to, towards", "hsk2 ch.13", "请往左边看，医院在那儿。", "Qǐng wǎng zuǒbian kàn, yīyuàn zài nà'r.", "Please look towards the left, the hospital is right there.", "下一个路口往哪儿走？", "Xià yī gè lùkǒu wǎng nǎ'r zǒu?", "往右边走就到了。", "Wǎng yòubian zǒu jiù dào le.", "Which way to turn at the next crossroad?", "Turn towards the right and you arrive."),
        Word("路口", "lùkǒu", "crossing, crossroad", "hsk2 ch.13", "前面的路口有一辆白色的车。", "Qiánmiàn de lùkǒu yǒu yī liàng báisè de chē.", "There is a white car at the crossing ahead.", "在哪个路口往右走？", "Zài nǎgè lùkǒu wǎng yòu zǒu?", "在第二个路口往右转。", "Zài dì èr gè lùkǒu wǎng yòu zhuǎn.", "At which crossing do I turn right?", "Turn right at the second crossing."),

        // --- Chapter 14 ---
        Word("有意思", "yǒu yìsi", "interesting, fun", "hsk2 ch.14", "这个汉语题非常有意思。", "Zhège Hànyǔ tí fēicháng oǔy yìsi.", "This Chinese problem is extremely interesting.", "你觉得跳舞有意思吗？", "Nǐ juéde tiàowǔ oǔy yìsi ma?", "有意思，但我不会跳。", "Yǒu yìsi, dàn wǒ bú huì tiào.", "Do you think dancing is fun?", "Interesting, but I cannot dance."),
        Word("但是", "dànshì", "but, still, yet", "hsk2 ch.14", "虽然很累，但是我很快乐。", "Suīrán hěn lèi, dànshì wǒ hěn kuàilè.", "Although very tired, but I am very happy.", "你想去去北京旅游吗？", "Nǐ xiǎng qù Běijīng lǚyóu ma?", "想去，但是现在没有时间。", "Xiǎng qù, dànshì xiànzài méiyǒu shíjiān.", "Do you want to travel to Beijing?", "Want to go, but right now don't have time."),
        Word("虽然", "suīrán", "although, though", "hsk2 ch.14", "虽然这件衣服很贵，但我买了。", "Suīrán zhè jiàn yīfu hěn guì, dàn wǒ mǎi le.", "Although this clothing is expensive, but I bought it.", "你今天怎么来上班了？", "Nǐ jīntiān zěnme lái shàngbān le?", "虽然我病了，但是工作很忙。", "Suīrán wǒ bìng le, dànshì gōngzuò hěn máng.", "Why did you come to work today?", "Although I am sick, but work is very busy."),
        Word("次", "cì", "time", "hsk2 ch.14", "我听了三次才听懂。", "Wǒ tīng le sān cì cái tīng dǒng.", "I listened three times before understanding.", "你来过这家店几次？", "Nǐ lái guò zhè jiā diàn jǐ cì?", "这是我第二次来。", "Zhè shì wǒ dì èr cì lái.", "How many times have you been to this shop?", "This is my second time coming."),
        Word("玩儿", "wánr", "to play, to have fun", "hsk2 ch.14", "周末我想去北京玩儿。", "Zhōumò wǒ xiǎng qù Běijīng wánr.", "I want to go to Beijing to have fun over the weekend.", "孩子们在外面做什么？", "Háizimen zài wàimiàn zuò shénme?", "他们正在外面玩儿呢。", "Tāmen zhèngzài wàimiàn wánr ne.", "What are the kids doing outside?", "They are playing outside right now."),
        Word("晴", "qíng", "sunny, fine, clear", "hsk2 ch.14", "今天是晴天，天气很好。", "Jīntiān shì qíngtiān, tiānqì hěn hǎo.", "Today is a sunny day, the weather is good.", "明天天气怎么样？", "Míngtiān tiānqì zěnmeyàng?", "明天是晴天，不冷不热。", "Míngtiān shì qíngtiān, bù lěng bù rè.", "How is the weather tomorrow?", "Tomorrow is sunny, neither cold nor hot."),
        Word("百", "bǎi", "hundred", "hsk2 ch.14", "这本书有一百页长。", "Zhè běn shū yǒu yī bǎi yè cháng.", "This book is one hundred pages long.", "这块黑手表多少钱？", "Zhè kuài hēi shǒubiǎo duōshǎo qián?", "九百块钱。", "Jiǔ bǎi kuài qián.", "How much is this black watch?", "Nine hundred yuan."),

        // --- Chapter 15 ---
        Word("日", "rì", "day, date", "hsk2 ch.15", "今天是一月一日，新年快乐！", "Jīntiān shì yī yuè yī rì, xīnnián kuàilè!", "Today is January 1st, Happy New Year!", "你的生日是几月几日？", "Nǐ de shēngrì shì jǐ yuè jǐ rì?", "十月二日。", "Shí yuè èr rì.", "What month and date is your birthday?", "October 2nd."),
        Word("新年", "xīnnián", "New Year", "hsk2 ch.15", "新年就要到了，你想去哪儿？", "Xīnnián jiùyào dào le, nǐ xiǎng qù nǎr?", "New Year is coming up, where do you want to go?", "祝大家新年快乐！", "Zhù dàjiā xīnnián kuàilè!", "谢谢老师，也祝您新年快乐！", "Xièxie lǎoshī, yě zhù nín xīnnián kuàilè!", "Wish everybody a Happy New Year!", "Thank you teacher, wish you a Happy New Year too!"),
        Word("票", "piào", "ticket", "hsk2 ch.15", "我买到了去北京的火车票。", "Wǒ mǎi dào le qù Běijīng de huǒchē piào.", "I successfully bought the train ticket to Beijing.", "电影票多少钱一张？", "Diànyǐng piào duōshǎo qián yī zhāng?", "五十块钱一张。", "Wǔshí kuài qián yī zhāng.", "How much is one movie ticket?", "Fifty yuan per ticket."),
        Word("火车站", "huǒchēzhàn", "railway station", "hsk2 ch.15", "火车站离我们公司不远。", "Huǒchēzhàn lí wǒmen gōngsī bù yuǎn.", "The railway station is not far from our company.", "去火车站坐公共汽车要多久？", "Qù huǒchēzhàn zuò gōnggòng qìchē yào duōjiǔ?", "半个小时就到了。", "Bàn gè xiǎoshí jiù dào le.", "How long does it take by bus to go to the railway station?", "Arrives in half an hour."),
        Word("大家", "dàjiā", "all, everybody", "hsk2 ch.15", "请大家坐在教室里。", "Qǐng dàjiā zuò zài jiàoshì lǐ.", "Please everybody sit inside the classroom.", "大家听懂我说的话了吗？", "Dàjiā tīng dǒng wǒ shuō de huà le ma?", "听懂了，谢谢老师。", "Tīng dǒng le, xièxie lǎoshī.", "Did everyone understand what I said?", "Understood, thank you teacher."),
        Word("更", "gèng", "more, to a greater extent", "hsk2 ch.15", "今天比昨天更冷。", "Jīntiān bǐ zuótiān gèng lěng.", "Today is even more cold than yesterday.", "苹果和西瓜你更喜欢哪个？", "Píngguǒ hé xīguā nǐ gèng xǐhuan nǎgè?", "我更喜欢吃西瓜。", "Wǒ gèng xǐhuan chī xīguā.", "Which one do you prefer more, apples or watermelon?", "I prefer eating watermelon more."),
        Word("妹妹", "mèimei", "younger sister", "hsk2 ch.15", "我妹妹今年上小学一年级。", "Wǒ mèimei jīntiān shàng xiǎoxué yī niánjí.", "My younger sister enters first grade of primary school this year.", "穿白色衣服的是你妹妹吗？", "Chuān báisè yīfu de shì nǐ mèimei ma?", "不是，她是我姐姐。", "Bú shì, tā shì wǒ jiějie.", "Is the one wearing white clothes your younger sister?", "No, she is my older sister."),
        Word("阴", "yīn", "overcast, cloudy", "hsk2 ch.15", "今天是个阴天，没有太阳。", "Jīntiān shì gè yīntiān, méiyǒu tàiyáng.", "Today is an overcast day, there is no sun.", "外边怎么样？下雪了吗？", "Wài biān zěnmeyàng? Xià xuě le ma?", "没下雪，但是个阴天，很冷。", "Méi xià xuě, dànshì gè yīntiān, hěn lěng.", "How is it outside? Is it snowing?", "Not snowing, but it is overcast and very cold.")
    )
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
            val validRawWords = globalDictionaryList.filter { item ->
                item.ch != "Extra" && (selectedChapters.isEmpty() || selectedChapters.contains(item.ch))
            }

            val dynamicSentencePool = ArrayList<SentenceItem>()

            for (word in validRawWords) {
                if (difficulty == "Easy") {
                    dynamicSentencePool.add(SentenceItem(word.hanzi, word.pinyin, word.english, word.ch, "CoreWord"))
                } else if (difficulty == "Medium") {
                    if (word.exHanzi.isNotEmpty()) {
                        dynamicSentencePool.add(SentenceItem(word.exHanzi, word.exPinyin, word.exEnglish, word.ch, "ExampleSentence"))
                    }
                    if (word.dialogueQ.isNotEmpty()) {
                        dynamicSentencePool.add(SentenceItem(word.dialogueQ, word.dialogueQPinyin, word.dialogueQEng, word.ch, "DialogueQ"))
                    }
                    if (word.dialogueA.isNotEmpty()) {
                        dynamicSentencePool.add(SentenceItem(word.dialogueA, word.dialogueAPinyin, word.dialogueAEng, word.ch, "DialogueA"))
                    }
                } else if (difficulty == "Hard") {
                    if (word.dialogueQ.isNotEmpty()) {
                        dynamicSentencePool.add(SentenceItem(word.dialogueQ, word.dialogueQPinyin, word.dialogueAEng, word.ch, "DialogueQ"))
                    }
                    if (word.dialogueA.isNotEmpty()) {
                        dynamicSentencePool.add(SentenceItem(word.dialogueA, word.dialogueAPinyin, word.dialogueQEng, word.ch, "DialogueA"))
                    }
                }
            }

            if (dynamicSentencePool.isEmpty()) {
                tvQuestionText.text = "No sentences found for selected configuration filters!"
                tvA.text = "" ; tvB.text = "" ; tvC.text = "" ; tvD.text = ""
                return
            }

            sentenceRotationQueue.addAll(dynamicSentencePool.shuffled())
        }

        val currentTargetItem = sentenceRotationQueue.removeAt(0)
        hasAnsweredCorrectly = false
        resetCardBackgrounds()

        val wrongChoicesPool = globalDictionaryList.filter { 
            it.english != currentTargetItem.englishTranslation && 
            it.exEnglish != currentTargetItem.englishTranslation &&
            it.dialogueQEng != currentTargetItem.englishTranslation &&
            it.dialogueAEng != currentTargetItem.englishTranslation
        }.shuffled()

        val correctString = currentTargetItem.englishTranslation
        val wrongChoices = wrongChoicesPool.take(3).map { fallback ->
            when {
                difficulty == "Easy" -> fallback.english
                fallback.exEnglish.isNotEmpty() && difficulty == "Medium" -> fallback.exEnglish
                fallback.dialogueQEng.isNotEmpty() -> fallback.dialogueQEng
                else -> fallback.english
            }
        }

        val choices = (listOf(correctString) + wrongChoices).shuffled()

        val promptText = when(difficulty) {
            "Easy" -> "Identify the spoken vocabulary word:"
            "Medium" -> "Select the matching translation of the sentence line:"
            else -> "Listen to the dialogue line and choose the matching English response:"
        }

        activeQuestion = Question(
            audioText = currentTargetItem.audioText,
            displayQuestion = promptText,
            options = choices,
            correctIndex = choices.indexOf(correctString),
            hintText = "Spoken: ${currentTargetItem.audioText}\n[${currentTargetItem.pinyinText}]"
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
