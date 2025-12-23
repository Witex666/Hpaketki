package com.example.hpaketki.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.hpaketki.data.Note
import com.example.hpaketki.repository.NoteRepository
import kotlinx.coroutines.launch

class NoteViewModel(application: Application, private val repository: NoteRepository) : AndroidViewModel(application) {
    private val TAG = "NoteViewModel"
    
    val allNotes: LiveData<List<Note>> = repository.getAllNotes()
    val favoriteNotes: LiveData<List<Note>> = repository.getFavoriteNotes()
    val categories: LiveData<List<String>> = repository.getAllCategories()
    
    private val _currentFilter = androidx.lifecycle.MutableLiveData<FilterType>(FilterType.ALL)
    val currentFilter: LiveData<FilterType> = _currentFilter
    
    private var currentCategory: String? = null
    
    enum class FilterType {
        ALL, FAVORITES, CATEGORY
    }
    
    init {
        Log.d(TAG, "NoteViewModel initialized")
    }
    
    fun getFilteredNotes(): LiveData<List<Note>> {
        return _currentFilter.switchMap { filter: FilterType ->
            when (filter) {
                FilterType.ALL -> allNotes
                FilterType.FAVORITES -> favoriteNotes
                FilterType.CATEGORY -> {
                    currentCategory?.let { repository.getNotesByCategory(it) } ?: allNotes
                }
            }
        }
    }
    
    fun setFilter(filter: FilterType, category: String? = null) {
        _currentFilter.value = filter
        currentCategory = category
    }
    
    suspend fun getNotesCount(): Int = repository.getNotesCount()
    
    fun insertNote(note: Note) = viewModelScope.launch {
        try {
            val id = repository.insertNote(note)
            Log.d(TAG, "Note inserted successfully with id: $id")
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting note in ViewModel", e)
        }
    }
    
    fun updateNote(note: Note) = viewModelScope.launch {
        try {
            repository.updateNote(note)
            Log.d(TAG, "Note updated successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating note in ViewModel", e)
        }
    }
    
    fun deleteNote(note: Note) = viewModelScope.launch {
        try {
            repository.deleteNote(note)
            Log.d(TAG, "Note deleted successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting note in ViewModel", e)
        }
    }
    
    fun toggleFavorite(note: Note) = viewModelScope.launch {
        try {
            repository.toggleFavorite(note.id, !note.isFavorite)
            Log.d(TAG, "Favorite toggled for note: ${note.id}")
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling favorite in ViewModel", e)
        }
    }
}

