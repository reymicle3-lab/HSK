package com.company.hsk2

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface WordDao {
    // We use '%' || :query || '%' to search for the query anywhere in the string
    // This now checks:
    // 1. hanzi
    // 2. pinyin_tone (will match 'chi' even if the data is 'chī')
    // 3. english (allows searching by meaning)
    @Query("""
    SELECT * FROM dictionary 
    WHERE hanzi LIKE '%' || :query || '%' 
    OR pinyinNoTone LIKE '%' || :query || '%' 
    OR english LIKE '%' || :query || '%'
""")
    fun searchWords(query: String): List<Word>

    @Insert
    fun insertAll(words: List<Word>)
}