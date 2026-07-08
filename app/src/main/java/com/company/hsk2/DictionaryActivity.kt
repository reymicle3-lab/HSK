package com.company.hsk2

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DictionaryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DictionaryAdapter
    private var displayedWords = mutableListOf<Word>() // Changed to MutableList

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dictionary)

        recyclerView = findViewById(R.id.dictWordsContainer)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Initialize adapter with mutable list
        adapter = DictionaryAdapter(displayedWords) { word ->
            val intent = Intent(this, WordDetailActivity::class.java)
            intent.putExtra("HANZI", word.hanzi)
            intent.putExtra("PINYIN", word.pinyin)
            intent.putExtra("ENGLISH", word.english)
            startActivity(intent)
        }
        recyclerView.adapter = adapter

        loadWordsFromDb("")
        val etSearch = findViewById<EditText>(R.id.etSearch)
        setupSearchBar(etSearch)
    }

    private fun setupSearchBar(etSearch: EditText) {
        val btnClear = findViewById<TextView>(R.id.btnClearSearch)
        btnClear?.setOnClickListener { etSearch.setText("") }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim()
                btnClear?.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                loadWordsFromDb(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadWordsFromDb(query: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(this@DictionaryActivity)
            // Passing the raw query; DAO handles SQL wildcards
            val results = db.wordDao().searchWords(query)
            withContext(Dispatchers.Main) {
                // Update the adapter using the new method
                adapter.updateList(results)
            }
        }
    }

    // Updated Adapter to handle list updates properly
    private class DictionaryAdapter(
        private val words: MutableList<Word>,
        private val onItemClick: (Word) -> Unit
    ) : RecyclerView.Adapter<DictionaryAdapter.WordViewHolder>() {

        fun updateList(newWords: List<Word>) {
            words.clear()
            words.addAll(newWords)
            notifyDataSetChanged()
        }

        class WordViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvHanzi: TextView = view.findViewById(R.id.tvHanzi)
            val tvPinyin: TextView = view.findViewById(R.id.tvPinyin)
            val tvEnglish: TextView = view.findViewById(R.id.tvEnglish)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_word, parent, false)
            return WordViewHolder(view)
        }

        override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
            val word = words[position]
            holder.tvHanzi.text = word.hanzi
            holder.tvPinyin.text = word.pinyin
            holder.tvEnglish.text = word.english
            holder.itemView.setOnClickListener { onItemClick(word) }
        }

        override fun getItemCount(): Int = words.size
    }
}