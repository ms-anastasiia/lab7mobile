package ru.lab.studyplanner.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "attachments",
        foreignKeys = @ForeignKey(
                entity = Assignment.class,
                parentColumns = "id",
                childColumns = "assignmentId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("assignmentId")}
)
public class Attachment {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long assignmentId;
    public String name;
    public String storedName;
    public String mime;
    public long addedAt;
}
