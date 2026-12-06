package ru.lab.studyplanner.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "lessons",
        foreignKeys = @ForeignKey(
                entity = Subject.class,
                parentColumns = "id",
                childColumns = "subjectId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("subjectId")}
)
public class Lesson {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long subjectId;
    public int weekday;
    public int startMinutes;
    public int endMinutes;
    public String room;
}
