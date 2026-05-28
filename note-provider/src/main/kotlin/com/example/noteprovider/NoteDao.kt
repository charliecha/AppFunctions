package com.example.noteprovider

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface NoteDao {
    @Insert
    suspend fun insert(note: Note): Long

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    suspend fun queryAll(): List<Note>
}
