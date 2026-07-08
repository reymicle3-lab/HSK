package com.company.hsk2

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class WordDetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_word_detail)

        findViewById<TextView>(R.id.detailHanzi).text = intent.getStringExtra("HANZI")
        findViewById<TextView>(R.id.detailPinyin).text = intent.getStringExtra("PINYIN")
        findViewById<TextView>(R.id.detailEnglish).text = intent.getStringExtra("ENGLISH")
        findViewById<TextView>(R.id.detailExHanzi).text = intent.getStringExtra("EX_HANZI")
        findViewById<TextView>(R.id.detailExPinyin).text = intent.getStringExtra("EX_PINYIN")
        findViewById<TextView>(R.id.detailExEnglish).text = intent.getStringExtra("EX_ENGLISH")
    }
}