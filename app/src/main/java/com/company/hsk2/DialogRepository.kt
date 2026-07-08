package com.company.hsk2

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

/**
 * Data models matching the structure of assets/dialogs.json.
 * This is the SINGLE SOURCE of dialog content for the whole app.
 * DialogViewActivity, ListeningActivity, and WritingActivity all read from here.
 */
data class DialogExchange(
    val speaker: String,
    val hanzi: String,
    val pinyin: String,
    val english: String
)

data class DialogEntry(
    val subtitle: String,
    val exchanges: List<DialogExchange>
)

data class DialogChapter(
    val chapter: Int,
    val title: String,
    val dialogs: List<DialogEntry>
)

data class DialogRoot(
    @SerializedName("hsk1") val hsk1: List<DialogChapter>,
    @SerializedName("hsk2") val hsk2: List<DialogChapter>
)

/**
 * A single, flat line usable directly by quiz-style screens
 * (ListeningActivity, WritingActivity) without caring which
 * chapter/dialog it came from.
 *
 * chapterKey format matches what was already used across the app,
 * e.g. "hsk1 ch.3" or "hsk2 ch.10".
 */
data class DialogLine(
    val chapterKey: String,
    val hskLevel: Int,
    val chapterNum: Int,
    val speaker: String,
    val hanzi: String,
    val pinyin: String,
    val english: String
)

/**
 * A question/reply pair made of two consecutive exchanges within the same
 * dialog — used for "complete the reply" style writing exercises.
 */
data class DialogPair(
    val chapterKey: String,
    val question: DialogExchange,
    val answer: DialogExchange
)

object DialogRepository {

    private var cachedRoot: DialogRoot? = null
    private var cachedLines: List<DialogLine>? = null
    private var cachedPairs: List<DialogPair>? = null

    /** Loads (and caches) the raw chapter/dialog structure — used by DialogViewActivity for display. */
    fun loadRoot(context: Context): DialogRoot {
        cachedRoot?.let { return it }

        val jsonString = context.assets.open("dialogs.json").bufferedReader().use { it.readText() }
        val root = Gson().fromJson(jsonString, DialogRoot::class.java)
        cachedRoot = root
        return root
    }

    /** Returns every dialogue line across both HSK levels, flattened — used by Listening/Writing quizzes. */
    fun loadAllLines(context: Context): List<DialogLine> {
        cachedLines?.let { return it }

        val root = loadRoot(context)
        val lines = mutableListOf<DialogLine>()

        fun addLevel(level: List<DialogChapter>, hskLevel: Int) {
            for (chapter in level) {
                val chapterKey = "hsk$hskLevel ch.${chapter.chapter}"
                for (dialog in chapter.dialogs) {
                    for (exchange in dialog.exchanges) {
                        lines.add(
                            DialogLine(
                                chapterKey = chapterKey,
                                hskLevel = hskLevel,
                                chapterNum = chapter.chapter,
                                speaker = exchange.speaker,
                                hanzi = exchange.hanzi,
                                pinyin = exchange.pinyin,
                                english = exchange.english
                            )
                        )
                    }
                }
            }
        }

        addLevel(root.hsk1, 1)
        addLevel(root.hsk2, 2)

        cachedLines = lines
        return lines
    }

    /** All distinct chapter keys, e.g. ["hsk1 ch.1", "hsk1 ch.2", ..., "hsk2 ch.15"] - handy for chapter-filter UI. */
    fun allChapterKeys(context: Context): List<String> {
        return loadAllLines(context).map { it.chapterKey }.distinct()
    }

    /**
     * Returns every consecutive (question, answer) exchange pair within each dialog —
     * e.g. speaker A's line followed by speaker B's reply. Used for "complete the
     * dialogue reply" style writing exercises.
     */
    fun loadAllPairs(context: Context): List<DialogPair> {
        cachedPairs?.let { return it }

        val root = loadRoot(context)
        val pairs = mutableListOf<DialogPair>()

        fun addLevel(level: List<DialogChapter>, hskLevel: Int) {
            for (chapter in level) {
                val chapterKey = "hsk$hskLevel ch.${chapter.chapter}"
                for (dialog in chapter.dialogs) {
                    val exchanges = dialog.exchanges
                    for (i in 0 until exchanges.size - 1) {
                        pairs.add(DialogPair(chapterKey, exchanges[i], exchanges[i + 1]))
                    }
                }
            }
        }

        addLevel(root.hsk1, 1)
        addLevel(root.hsk2, 2)

        cachedPairs = pairs
        return pairs
    }
}
