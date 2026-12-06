package ru.lab.studyplanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    LiveData<List<Subject>> observe();

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    List<Subject> allNow();

    @Query("SELECT * FROM subjects WHERE id = :id")
    Subject byId(long id);

    @Query("SELECT * FROM subjects WHERE id = :id")
    LiveData<Subject> observeOne(long id);

    @Insert
    long insert(Subject subject);

    @Update
    void update(Subject subject);

    @Delete
    void delete(Subject subject);
}
