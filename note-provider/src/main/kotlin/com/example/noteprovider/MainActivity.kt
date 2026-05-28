package com.example.noteprovider

import android.os.Bundle
import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val scope = CoroutineScope(Dispatchers.Main)
    private val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)
        val highlightId = intent.getLongExtra(NoteAppFunctionService.EXTRA_NOTE_ID, -1L)

        scope.launch {
            val notes = withContext(Dispatchers.IO) {
                NoteDatabase.get(this@MainActivity).noteDao().queryAll()
            }
            recycler.adapter = NoteAdapter(notes, highlightId)
            if (highlightId >= 0) {
                val idx = notes.indexOfFirst { it.id == highlightId }
                if (idx >= 0) recycler.scrollToPosition(idx)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }
}

private class NoteAdapter(private val notes: List<Note>, private val highlightId: Long = -1L) :
    RecyclerView.Adapter<NoteAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tv_title)
        val time: TextView = view.findViewById(R.id.tv_time)
    }

    private val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_note, parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val note = notes[position]
        holder.title.text = note.title
        holder.time.text = fmt.format(Date(note.createdAt))
        holder.itemView.setBackgroundColor(
            if (note.id == highlightId) 0xFFFFEB3B.toInt() else 0x00000000
        )
    }

    override fun getItemCount() = notes.size
}
