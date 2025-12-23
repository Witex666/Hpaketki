package com.example.hpaketki

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hpaketki.adapter.NoteAdapter
import com.example.hpaketki.data.Note
import com.example.hpaketki.repository.NoteRepository
import com.example.hpaketki.viewmodel.NoteViewModel
import com.example.hpaketki.viewmodel.NoteViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: NoteAdapter
    private lateinit var searchEditText: TextInputEditText
    private lateinit var emptyStateLayout: LinearLayout
    private var allNotes: List<Note> = emptyList()
    private val viewModel: NoteViewModel by viewModels {
        val app = application
        if (app is NotesApplication) {
            NoteViewModelFactory(app, app.repository)
        } else {
            // Fallback если application не NotesApplication
            val noteDao = com.example.hpaketki.data.NoteDatabase.getDatabase(app).noteDao()
            val repository = com.example.hpaketki.repository.NoteRepository(noteDao)
            NoteViewModelFactory(app, repository)
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        if (toolbar != null) {
            setSupportActionBar(toolbar)
        }
        
        searchEditText = findViewById(R.id.searchEditText)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        
        setupRecyclerView()
        setupFloatingActionButton()
        setupSearch()
        setupFilters()
        observeNotes()
        val bottomNavigation = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_notes
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_notes -> {
                    // Уже на экране заметок
                    true
                }
                R.id.nav_settings -> {
                    startActivity(android.content.Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }
    
    private var deletedNote: Note? = null
    private var deletedNotePosition: Int = -1
    
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recyclerViewNotes)
        adapter = NoteAdapter(
            onItemClick = { note ->
                openNoteForEdit(note)
            },
            onItemLongClick = { note ->
                showNoteActionsBottomSheet(note)
            },
            onToggleFavorite = { note ->
                viewModel.toggleFavorite(note)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        
        // Swipe to delete
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false
            
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val note = adapter.currentList[position]
                deletedNote = note
                deletedNotePosition = position
                
                viewModel.deleteNote(note)
                Toast.makeText(this@MainActivity, "Заметка удалена", Toast.LENGTH_SHORT).show()
                
                // Показываем Snackbar с возможностью отменить
                com.google.android.material.snackbar.Snackbar.make(
                    recyclerView,
                    "Заметка удалена",
                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG
                )
                    .setAction("ОТМЕНИТЬ") {
                        deletedNote?.let {
                            viewModel.insertNote(it)
                            Toast.makeText(this@MainActivity, "Заметка восстановлена", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .show()
            }
        })
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }
    
    private fun setupFilters() {
        val chipGroup: ChipGroup? = findViewById(R.id.chipGroupFilters)
        chipGroup?.let { group ->
            group.findViewById<Chip>(R.id.chipAll)?.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    viewModel.setFilter(NoteViewModel.FilterType.ALL)
                    // Обновление произойдет автоматически через observeNotes
                }
            }
            
            group.findViewById<Chip>(R.id.chipFavorites)?.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    viewModel.setFilter(NoteViewModel.FilterType.FAVORITES)
                    // Обновление произойдет автоматически через observeNotes
                }
            }
        }
    }
    
    private fun setupFloatingActionButton() {
        val fab: ExtendedFloatingActionButton = findViewById(R.id.fabAddNote)
        fab.setOnClickListener {
            openNoteForEdit(null)
        }
    }
    
    private fun setupSearch() {
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterNotes(s.toString())
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun filterNotes(query: String) {
        val filtered = if (query.isBlank()) {
            allNotes
        } else {
            allNotes.filter { note ->
                note.title.contains(query, ignoreCase = true) ||
                note.content.contains(query, ignoreCase = true)
            }
        }
        adapter.submitList(filtered)
        updateEmptyState(filtered.isEmpty())
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            emptyStateLayout.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            emptyStateLayout.alpha = 0f
            emptyStateLayout.animate()
                .alpha(1f)
                .setDuration(300)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            emptyStateLayout.animate()
                .alpha(0f)
                .setDuration(200)
                .setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        emptyStateLayout.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                    }
                })
                .start()
        }
    }
    
    private fun observeNotes() {
        viewModel.getFilteredNotes().observe(this) { notes ->
            allNotes = notes
            filterNotes(searchEditText.text?.toString() ?: "")
            updateStats()
        }
    }
    
    private fun updateStats() {
        lifecycleScope.launch {
            val count = viewModel.getNotesCount()
            // Можно обновить статистику если добавите виджет
        }
    }
    
    private fun openNoteForEdit(note: Note?) {
        val intent = Intent(this, AddEditNoteActivity::class.java)
        if (note != null) {
            intent.putExtra(AddEditNoteActivity.EXTRA_NOTE_ID, note.id)
        }
        startActivity(intent)
    }
    
    private fun showDeleteDialog(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Удалить заметку")
            .setMessage("Вы уверены, что хотите удалить эту заметку?")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteNote(note)
                Toast.makeText(this, "Заметка удалена", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    
    private fun showNoteActionsBottomSheet(note: Note) {
        val bottomSheet = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_note_actions, null)
        bottomSheet.setContentView(view)
        
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnFavorite).setOnClickListener {
            viewModel.toggleFavorite(note)
            bottomSheet.dismiss()
            Toast.makeText(this, if (note.isFavorite) "Удалено из избранного" else "Добавлено в избранное", Toast.LENGTH_SHORT).show()
        }
        
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnChangeColor).setOnClickListener {
            showColorPickerDialog(note)
            bottomSheet.dismiss()
        }
        
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnChangeCategory).setOnClickListener {
            showCategoryDialog(note)
            bottomSheet.dismiss()
        }
        
        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnDelete).setOnClickListener {
            bottomSheet.dismiss()
            showDeleteDialog(note)
        }
        
        bottomSheet.show()
    }
    
    private fun showColorPickerDialog(note: Note) {
        val colors = adapter.getNoteColors(this)
        val colorNames = NoteAdapter.COLOR_NAMES
        
        val items = colorNames.mapIndexed { index, name -> "$name" }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("Выберите цвет")
            .setItems(items) { _, which ->
                val updatedNote = note.copy(color = which, updatedAt = System.currentTimeMillis())
                viewModel.updateNote(updatedNote)
                Toast.makeText(this, "Цвет изменен", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    
    private fun showCategoryDialog(note: Note) {
        val input = android.widget.EditText(this)
        input.hint = "Введите категорию"
        input.setText(note.category)
        
        AlertDialog.Builder(this)
            .setTitle("Изменить категорию")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val category = input.text.toString().trim().takeIf { it.isNotEmpty() } ?: "Без категории"
                val updatedNote = note.copy(category = category, updatedAt = System.currentTimeMillis())
                viewModel.updateNote(updatedNote)
                Toast.makeText(this, "Категория изменена", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_sort -> {
                showSortDialog()
                true
            }
            R.id.action_stats -> {
                showStatsDialog()
                true
            }
            R.id.action_delete_all -> {
                showDeleteAllDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun showSortDialog() {
        val items = arrayOf("По дате (новые)", "По дате (старые)", "По алфавиту (А-Я)", "По алфавиту (Я-А)")
        AlertDialog.Builder(this)
            .setTitle("Сортировка")
            .setItems(items) { _, which ->
                val sorted = when (which) {
                    0 -> allNotes.sortedByDescending { it.updatedAt }
                    1 -> allNotes.sortedBy { it.updatedAt }
                    2 -> allNotes.sortedBy { it.title.lowercase() }
                    3 -> allNotes.sortedByDescending { it.title.lowercase() }
                    else -> allNotes
                }
                adapter.submitList(sorted)
                Toast.makeText(this, "Сортировка применена", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    
    private fun showStatsDialog() {
        lifecycleScope.launch {
            val totalCount = viewModel.getNotesCount()
            val favoriteCount = viewModel.favoriteNotes.value?.size ?: 0
            val totalChars = allNotes.sumOf { it.content.length }
            val avgChars = if (totalCount > 0) totalChars / totalCount else 0
            
            val message = """
                Всего заметок: $totalCount
                В избранном: $favoriteCount
                Всего символов: $totalChars
                Среднее символов: $avgChars
            """.trimIndent()
            
            AlertDialog.Builder(this@MainActivity)
                .setTitle("Статистика")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show()
        }
    }
    
    private fun showDeleteAllDialog() {
        AlertDialog.Builder(this)
            .setTitle("Удалить все заметки")
            .setMessage("Вы уверены, что хотите удалить все заметки?")
            .setPositiveButton("Удалить все") { _, _ ->
                viewModel.allNotes.value?.forEach { note ->
                    viewModel.deleteNote(note)
                }
                Toast.makeText(this, "Все заметки удалены", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}

