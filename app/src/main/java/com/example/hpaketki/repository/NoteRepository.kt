package com.example.hpaketki.repository

import android.util.Log
import androidx.lifecycle.LiveData
import com.example.hpaketki.data.Note
import com.example.hpaketki.data.NoteDao

class NoteRepository(private val noteDao: NoteDao) {
    private val TAG = "NoteRepository"
    
    fun getAllNotes(): LiveData<List<Note>> {
        return noteDao.getAllNotes()
    }
    
    fun getFavoriteNotes(): LiveData<List<Note>> {
        return noteDao.getFavoriteNotes()
    }
    
    fun getNotesByCategory(category: String): LiveData<List<Note>> {
        return noteDao.getNotesByCategory(category)
    }
    
    fun getAllCategories(): LiveData<List<String>> {
        return noteDao.getAllCategories()
    }
    
    suspend fun getNotesCount(): Int {
        return try {
            noteDao.getNotesCount()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting notes count", e)
            0
        }
    }
    
    suspend fun getNoteById(noteId: Long): Note? {
        return try {
            noteDao.getNoteById(noteId)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting note by id: $noteId", e)
            null
        }
    }
    
    suspend fun insertNote(note: Note): Long {
        return try {
            val id = noteDao.insertNote(note)
            Log.d(TAG, "Note inserted with id: $id, title: ${note.title}")
            id
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting note", e)
            throw e
        }
    }
    
    suspend fun updateNote(note: Note) {
        try {
            noteDao.updateNote(note)
            Log.d(TAG, "Note updated: id=${note.id}, title=${note.title}")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating note", e)
            throw e
        }
    }
    
    suspend fun deleteNote(note: Note) {
        try {
            noteDao.deleteNote(note)
            Log.d(TAG, "Note deleted: id=${note.id}, title=${note.title}")
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting note", e)
            throw e
        }
    }
    
    suspend fun toggleFavorite(noteId: Long, isFavorite: Boolean) {
        try {
            noteDao.updateFavoriteStatus(noteId, isFavorite)
            Log.d(TAG, "Favorite status updated: noteId=$noteId, isFavorite=$isFavorite")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating favorite status", e)
            throw e
        }
    }
}

