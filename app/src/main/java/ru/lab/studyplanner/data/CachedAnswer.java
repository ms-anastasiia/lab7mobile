package ru.lab.studyplanner.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "answer_cache", indices = {@Index(value = "question", unique = true)})
public class CachedAnswer {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String question;
    public String answer;
    public long createdAt;
}
