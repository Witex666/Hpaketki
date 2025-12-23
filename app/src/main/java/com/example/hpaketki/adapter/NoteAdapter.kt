package com.example.hpaketki.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hpaketki.R
import com.example.hpaketki.data.Note
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

class NoteAdapter(
    private val onItemClick: (Note) -> Unit,
    private val onItemLongClick: (Note) -> Unit,
    private val onToggleFavorite: (Note) -> Unit
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {
    
    // Массив цветов для карточек заметок (используем ресурсы для поддержки темной темы)
    fun getNoteColors(context: android.content.Context): IntArray {
        return intArrayOf(
            context.getColor(R.color.note_color_1),
            context.getColor(R.color.note_color_2),
            context.getColor(R.color.note_color_3),
            context.getColor(R.color.note_color_4),
            context.getColor(R.color.note_color_5),
            context.getColor(R.color.note_color_6)
        )
    }
    
    
    companion object {
        val COLOR_NAMES = arrayOf("Синий", "Фиолетовый", "Зеленый", "Оранжевый", "Серый", "Розовый")
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }
    
    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.textViewTitle)
        private val contentTextView: TextView = itemView.findViewById(R.id.textViewContent)
        private val dateTextView: TextView = itemView.findViewById(R.id.textViewDate)
        private val charCountTextView: TextView = itemView.findViewById(R.id.textViewCharCount)
        private val categoryTextView: TextView = itemView.findViewById(R.id.textViewCategory)
        private val favoriteImageView: android.widget.ImageView = itemView.findViewById(R.id.imageViewFavorite)
        private val cardView: MaterialCardView = itemView.findViewById(R.id.cardViewNote)
        private val colorIndicator: View = itemView.findViewById(R.id.colorIndicator)
        
        fun bind(note: Note, position: Int) {
            val noteColors = getNoteColors(itemView.context)
            titleTextView.text = note.title
            contentTextView.text = note.content
            
            val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            dateTextView.text = dateFormat.format(Date(note.updatedAt))
            
            // Показываем категорию
            categoryTextView.text = note.category
            
            // Показываем избранное
            favoriteImageView.visibility = if (note.isFavorite) View.VISIBLE else View.GONE
            if (note.isFavorite) {
                favoriteImageView.setImageResource(android.R.drawable.btn_star_big_on)
            }
            favoriteImageView.setOnClickListener {
                onToggleFavorite(note)
            }
            
            // Показываем количество символов
            val charCount = note.content.length
            charCountTextView.text = "$charCount симв."
            
            // Применяем цвет к карточке и индикатору
            val colorIndex = if (note.color in 0 until noteColors.size) {
                note.color
            } else {
                position % noteColors.size
            }
            cardView.setCardBackgroundColor(noteColors[colorIndex])
            colorIndicator.setBackgroundColor(noteColors[colorIndex])
            
            // Анимация появления
            itemView.alpha = 0f
            itemView.translationY = 20f
            itemView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(300)
                .setStartDelay(position * 50L)
                .start()
            
            itemView.setOnClickListener {
                onItemClick(note)
            }
            
            itemView.setOnLongClickListener {
                onItemLongClick(note)
                true
            }
        }
    }
    
    class NoteDiffCallback : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem == newItem
        }
    }
}

