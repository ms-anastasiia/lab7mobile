package ru.lab.studyplanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE assignmentId = :assignmentId ORDER BY addedAt DESC")
    LiveData<List<Attachment>> observeFor(long assignmentId);

    @Query("SELECT * FROM attachments WHERE assignmentId = :assignmentId")
    List<Attachment> forAssignmentNow(long assignmentId);

    @Query("SELECT attachments.* FROM attachments INNER JOIN assignments "
            + "ON assignments.id = attachments.assignmentId WHERE assignments.subjectId = :subjectId")
    List<Attachment> forSubjectNow(long subjectId);

    @Query("SELECT * FROM attachments WHERE id = :id")
    Attachment byId(long id);

    @Insert
    long insert(Attachment attachment);

    @Query("DELETE FROM attachments WHERE id = :id")
    void deleteById(long id);
}
