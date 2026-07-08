package com.company.hsk2

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken

@Database(entities = [Word::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hsk_database"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            Thread {
                                val dao = getDatabase(context).wordDao()
                                try {
                                    val jsonString = context.assets.open("words.json").bufferedReader().use { it.readText() }
                                    val jsonObject = JsonParser.parseString(jsonString).asJsonObject
                                    val gson = Gson()

                                    for (key in jsonObject.keySet()) {
                                        val jsonArray = jsonObject.getAsJsonArray(key)
                                        val type = object : TypeToken<List<Word>>() {}.type
                                        val rawWords: List<Word> = gson.fromJson(jsonArray, type)

                                        // Apply normalization: create objects with the pinyinNoTone field populated
                                        val processedWords = rawWords.map { word ->
                                            word.copy(
                                                level = key,
                                                pinyinNoTone = removeTones(word.pinyin)
                                            )
                                        }
                                        dao.insertAll(processedWords)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }.start()
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        // Helper function to strip Pinyin tone marks
        private fun removeTones(input: String): String {
            val toneMap = mapOf(
                'ā' to 'a', 'á' to 'a', 'ǎ' to 'a', 'à' to 'a',
                'ē' to 'e', 'é' to 'e', 'ě' to 'e', 'è' to 'e',
                'ī' to 'i', 'í' to 'i', 'ǐ' to 'i', 'ì' to 'i',
                'ō' to 'o', 'ó' to 'o', 'ǒ' to 'o', 'ò' to 'o',
                'ū' to 'u', 'ú' to 'u', 'ǔ' to 'u', 'ù' to 'u',
                'ǖ' to 'u', 'ǘ' to 'u', 'ǚ' to 'u', 'ǜ' to 'u'
            )
            return input.lowercase().map { toneMap[it] ?: it }.joinToString("")
        }
    }
}