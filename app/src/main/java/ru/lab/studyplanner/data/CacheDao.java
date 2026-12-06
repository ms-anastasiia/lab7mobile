package ru.lab.studyplanner.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface CacheDao {
    @Query("SELECT * FROM answer_cache WHERE question = :question LIMIT 1")
    CachedAnswer find(String question);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(CachedAnswer answer);
}
