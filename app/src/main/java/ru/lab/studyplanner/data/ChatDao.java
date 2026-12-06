package ru.lab.studyplanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ChatDao {
    @Query("SELECT * FROM messages ORDER BY createdAt ASC, id ASC")
    LiveData<List<ChatEntry>> observe();

    @Query("SELECT * FROM messages ORDER BY createdAt ASC, id ASC")
    List<ChatEntry> allNow();

    @Insert
    long insert(ChatEntry entry);
}
