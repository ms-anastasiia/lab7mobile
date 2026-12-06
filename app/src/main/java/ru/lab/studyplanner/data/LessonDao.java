package ru.lab.studyplanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY weekday ASC, startMinutes ASC")
    LiveData<List<Lesson>> observe();

    @Query("SELECT * FROM lessons WHERE subjectId = :subjectId ORDER BY weekday ASC, startMinutes ASC")
    LiveData<List<Lesson>> observeFor(long subjectId);

    @Query("SELECT * FROM lessons ORDER BY weekday ASC, startMinutes ASC")
    List<Lesson> allNow();

    @Query("SELECT * FROM lessons WHERE id = :id")
    Lesson byId(long id);

    @Insert
    long insert(Lesson lesson);

    @Delete
    void delete(Lesson lesson);
}
