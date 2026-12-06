package ru.lab.studyplanner.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AssignmentDao {
    String LIST = "SELECT assignments.id AS id, assignments.subjectId AS subjectId, "
            + "assignments.title AS title, assignments.details AS details, "
            + "assignments.deadlineMillis AS deadlineMillis, assignments.status AS status, "
            + "assignments.hours AS hours, subjects.name AS subjectName "
            + "FROM assignments INNER JOIN subjects ON subjects.id = assignments.subjectId "
            + "ORDER BY assignments.deadlineMillis ASC";

    @Query(LIST)
    LiveData<List<AssignmentRow>> observe();

    @Query(LIST)
    List<AssignmentRow> allNow();

    @Query("SELECT * FROM assignments WHERE id = :id")
    Assignment byId(long id);

    @Query("SELECT assignments.id AS id, assignments.subjectId AS subjectId, "
            + "assignments.title AS title, assignments.details AS details, "
            + "assignments.deadlineMillis AS deadlineMillis, assignments.status AS status, "
            + "assignments.hours AS hours, subjects.name AS subjectName "
            + "FROM assignments INNER JOIN subjects ON subjects.id = assignments.subjectId "
            + "WHERE assignments.subjectId = :subjectId ORDER BY assignments.deadlineMillis ASC")
    LiveData<List<AssignmentRow>> observeForSubject(long subjectId);

    @Query("SELECT assignments.id AS id, assignments.subjectId AS subjectId, "
            + "assignments.title AS title, assignments.details AS details, "
            + "assignments.deadlineMillis AS deadlineMillis, assignments.status AS status, "
            + "assignments.hours AS hours, subjects.name AS subjectName "
            + "FROM assignments INNER JOIN subjects ON subjects.id = assignments.subjectId "
            + "WHERE assignments.id = :id")
    LiveData<AssignmentRow> observeOne(long id);

    @Insert
    long insert(Assignment assignment);

    @Update
    void update(Assignment assignment);

    @Delete
    void delete(Assignment assignment);
}
