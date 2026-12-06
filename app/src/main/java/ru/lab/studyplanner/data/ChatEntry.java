package ru.lab.studyplanner.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class ChatEntry {
    public static final String USER = "user";
    public static final String ASSISTANT = "assistant";

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String role;
    public String content;
    public long createdAt;
    public boolean cached;
}
