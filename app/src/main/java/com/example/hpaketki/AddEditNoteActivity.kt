package com.example.hpaketki

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hpaketki.data.Note
import com.example.hpaketki.data.NoteDatabase
import com.example.hpaketki.repository.NoteRepository
import com.example.hpaketki.viewmodel.NoteViewModel
import com.example.hpaketki.viewmodel.NoteViewModelFactory
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class AddEditNoteActivity : AppCompatActivity() {
    private lateinit var titleEditText: TextInputEditText
    private lateinit var contentEditText: TextInputEditText
    private val viewModel: NoteViewModel by viewModels {
        val app = application
        if (app is NotesApplication) {
            NoteViewModelFactory(app, app.repository)
        } else {
            // Fallback если application не NotesApplication
            val noteDao = NoteDatabase.getDatabase(app).noteDao()
            val repository = NoteRepository(noteDao)
            NoteViewModelFactory(app, repository)
        }
    }
    private var noteId: Long = -1
    private var existingNote: Note? = null
    
    companion object {
        const val EXTRA_NOTE_ID = "extra_note_id"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_note)
        
        try {
            val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
            if (toolbar != null) {
                setSupportActionBar(toolbar)
                supportActionBar?.setDisplayHomeAsUpEnabled(true)
            }
            
            val titleEdit = findViewById<TextInputEditText>(R.id.editTextTitle)
            val contentEdit = findViewById<TextInputEditText>(R.id.editTextContent)
            
            if (titleEdit == null || contentEdit == null) {
                android.util.Log.e("AddEditNoteActivity", "EditText views not found!")
                Toast.makeText(this, "Ошибка: не найдены поля ввода", Toast.LENGTH_LONG).show()
                finish()
                return
            }
            
            titleEditText = titleEdit
            contentEditText = contentEdit
            
            noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1)
            
            if (noteId != -1L) {
                title = "Редактировать заметку"
                loadNote()
            } else {
                title = "Новая заметка"
            }
        } catch (e: Exception) {
            android.util.Log.e("AddEditNoteActivity", "Error in onCreate", e)
            e.printStackTrace()
            Toast.makeText(this, "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_add_edit, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_save -> {
                saveNote()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun loadNote() {
        lifecycleScope.launch {
            try {
                val repository = if (application is NotesApplication) {
                    (application as NotesApplication).repository
                } else {
                    val noteDao = NoteDatabase.getDatabase(application).noteDao()
                    NoteRepository(noteDao)
                }
                val note = repository.getNoteById(noteId)
                note?.let {
                    existingNote = it
                    titleEditText.setText(it.title)
                    contentEditText.setText(it.content)
                    findViewById<android.widget.TextView>(R.id.textViewCategoryDisplay)?.text = it.category
                }
            } catch (e: Exception) {
                android.util.Log.e("AddEditNoteActivity", "Error loading note", e)
                Toast.makeText(this@AddEditNoteActivity, "Ошибка загрузки заметки", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun saveNote() {
        try {
            if (!::titleEditText.isInitialized || !::contentEditText.isInitialized) {
                Toast.makeText(this, "Ошибка: поля не инициализированы", Toast.LENGTH_SHORT).show()
                return
            }
            
            val title = titleEditText.text?.toString()?.trim() ?: ""
            val content = contentEditText.text?.toString()?.trim() ?: ""
            
            if (title.isEmpty()) {
                Toast.makeText(this, "Введите заголовок", Toast.LENGTH_SHORT).show()
                return
            }
            
            val currentTime = System.currentTimeMillis()
            val note = if (noteId != -1L && existingNote != null) {
                Note(
                    id = noteId,
                    title = title,
                    content = content,
                    category = existingNote!!.category,
                    color = existingNote!!.color,
                    isFavorite = existingNote!!.isFavorite,
                    createdAt = existingNote!!.createdAt,
                    updatedAt = currentTime
                )
            } else {
                Note(
                    title = title,
                    content = content,
                    category = "Без категории",
                    color = 0,
                    isFavorite = false,
                    createdAt = currentTime,
                    updatedAt = currentTime
                )
            }
            
            if (noteId != -1L) {
                viewModel.updateNote(note)
                Toast.makeText(this, "Заметка обновлена", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.insertNote(note)
                Toast.makeText(this, "Заметка сохранена", Toast.LENGTH_SHORT).show()
            }
            
            finish()
        } catch (e: Exception) {
            android.util.Log.e("AddEditNoteActivity", "Error saving note", e)
            Toast.makeText(this, "Ошибка сохранения: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}

// Application class для инициализации ViewModel
class NotesApplication : android.app.Application() {
    val repository: NoteRepository by lazy {
        val noteDao = NoteDatabase.getDatabase(this).noteDao()
        NoteRepository(noteDao)
    }
}

