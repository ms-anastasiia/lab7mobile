package ru.lab.studyplanner.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "assignments",
        foreignKeys = @ForeignKey(
                entity = Subject.class,
                parentColumns = "id",
                childColumns = "subjectId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("subjectId")}
)
public class Assignment {
    public static final String TODO = "TODO";
    public static final String DOING = "DOING";
    public static final String DONE = "DONE";

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long subjectId;
    public String title;
    public String details;
    public long deadlineMillis;
    public String status;
    public int hours;
}
