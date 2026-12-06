package ru.lab.studyplanner.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.lifecycle.LiveData;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.lab.studyplanner.domain.DateTimes;
import ru.lab.studyplanner.domain.PlannedChange;
import ru.lab.studyplanner.ui.Format;
import ru.lab.studyplanner.ui.Validate;
import ru.lab.studyplanner.widget.LessonsWidget;

public class Repository {
    private final Context appContext;
    private final AppDatabase database;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    public Repository(Context context) {
        appContext = context.getApplicationContext();
        database = AppDatabase.get(appContext);
    }

    public void io(Runnable action) {
        io.execute(action);
    }

    public LiveData<List<Subject>> observeSubjects() {
        return database.subjectDao().observe();
    }

    public LiveData<List<AssignmentRow>> observeAssignments() {
        return database.assignmentDao().observe();
    }

    public LiveData<List<ChatEntry>> observeChat() {
        return database.chatDao().observe();
    }

    public LiveData<Subject> observeSubject(long id) {
        return database.subjectDao().observeOne(id);
    }

    public LiveData<List<AssignmentRow>> observeAssignmentsFor(long subjectId) {
        return database.assignmentDao().observeForSubject(subjectId);
    }

    public LiveData<AssignmentRow> observeAssignment(long id) {
        return database.assignmentDao().observeOne(id);
    }

    public List<Subject> subjectsNow() {
        return database.subjectDao().allNow();
    }

    public List<AssignmentRow> assignmentsNow() {
        return database.assignmentDao().allNow();
    }

    public LiveData<List<Lesson>> observeLessons() {
        return database.lessonDao().observe();
    }

    public LiveData<List<Lesson>> observeLessonsFor(long subjectId) {
        return database.lessonDao().observeFor(subjectId);
    }

    public List<Lesson> lessonsNow() {
        return database.lessonDao().allNow();
    }

    public List<ChatEntry> chatNow() {
        return database.chatDao().allNow();
    }

    public void saveSubject(Long id, String name, String teacher) {
        if (id == null) {
            Subject subject = new Subject();
            subject.name = name;
            subject.teacher = teacher;
            database.subjectDao().insert(subject);
            return;
        }
        Subject subject = database.subjectDao().byId(id);
        if (subject == null) {
            return;
        }
        subject.name = name;
        subject.teacher = teacher;
        database.subjectDao().update(subject);
        LessonsWidget.refresh(appContext);
    }

    public void deleteSubject(long id) {
        List<Attachment> files = database.attachmentDao().forSubjectNow(id);
        Subject subject = database.subjectDao().byId(id);
        if (subject != null) {
            database.subjectDao().delete(subject);
        }
        erase(files);
        LessonsWidget.refresh(appContext);
    }

    public void saveAssignment(Long id, long subjectId, String title, String details, long deadlineMillis, String status, int hours) {
        Assignment assignment = id == null ? new Assignment() : database.assignmentDao().byId(id);
        if (assignment == null) {
            return;
        }
        assignment.subjectId = subjectId;
        assignment.title = title;
        assignment.details = details;
        assignment.deadlineMillis = deadlineMillis;
        assignment.status = status;
        assignment.hours = hours;
        if (id == null) {
            database.assignmentDao().insert(assignment);
        } else {
            database.assignmentDao().update(assignment);
        }
    }

    public void saveLesson(long subjectId, int weekday, int startMinutes, int endMinutes, String room) {
        Lesson lesson = new Lesson();
        lesson.subjectId = subjectId;
        lesson.weekday = weekday;
        lesson.startMinutes = startMinutes;
        lesson.endMinutes = endMinutes;
        lesson.room = room == null ? "" : room;
        database.lessonDao().insert(lesson);
        LessonsWidget.refresh(appContext);
    }

    public void deleteLesson(long id) {
        Lesson lesson = database.lessonDao().byId(id);
        if (lesson != null) {
            database.lessonDao().delete(lesson);
        }
        LessonsWidget.refresh(appContext);
    }

    public void seedIfNeeded() {
        SharedPreferences prefs = appContext.getSharedPreferences("planner", Context.MODE_PRIVATE);
        if (prefs.getBoolean("seeded", false)) {
            return;
        }
        if (!database.subjectDao().allNow().isEmpty()) {
            prefs.edit().putBoolean("seeded", true).apply();
            return;
        }
        long math = subject("Математический анализ", "Иванов Иван Петрович");
        long programming = subject("Программирование", "Соколова Мария Андреевна");
        long english = subject("Английский язык", "Орлова Анна Сергеевна");
        task(math, "Конспект лекций", "Главы 1–2", 2, Assignment.TODO, 3);
        task(math, "Подготовка к контрольной", "Билеты 1–10", 6, Assignment.DOING, 5);
        task(programming, "Лабораторная работа", "Вариант 7", 0, Assignment.TODO, 4);
        task(programming, "Отчёт по практике", "Оформить выводы", -1, Assignment.TODO, 2);
        task(english, "Эссе", "Тема: учёба и город", 1, Assignment.TODO, 2);
        task(english, "Словарь", "20 новых слов", -2, Assignment.DONE, 1);
        int today = Format.todayWeekday();
        lesson(programming, today, 13 * 60 + 20, 14 * 60 + 50, "301");
        lesson(math, today == 1 ? 3 : 1, 9 * 60, 10 * 60 + 30, "214");
        lesson(english, today == 5 ? 2 : 5, 11 * 60, 12 * 60 + 20, "12");
        prefs.edit().putBoolean("seeded", true).apply();
    }

    private long subject(String name, String teacher) {
        Subject subject = new Subject();
        subject.name = name;
        subject.teacher = teacher;
        return database.subjectDao().insert(subject);
    }

    private void task(long subjectId, String title, String details, int dayOffset, String status, int hours) {
        Assignment assignment = new Assignment();
        assignment.subjectId = subjectId;
        assignment.title = title;
        assignment.details = details;
        assignment.deadlineMillis = evening(dayOffset);
        assignment.status = status;
        assignment.hours = hours;
        database.assignmentDao().insert(assignment);
    }

    private void lesson(long subjectId, int weekday, int startMinutes, int endMinutes, String room) {
        Lesson lesson = new Lesson();
        lesson.subjectId = subjectId;
        lesson.weekday = weekday;
        lesson.startMinutes = startMinutes;
        lesson.endMinutes = endMinutes;
        lesson.room = room;
        database.lessonDao().insert(lesson);
    }

    private static long evening(int dayOffset) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, dayOffset);
        calendar.set(Calendar.HOUR_OF_DAY, 18);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    public void deleteAssignment(long id) {
        List<Attachment> files = database.attachmentDao().forAssignmentNow(id);
        Assignment assignment = database.assignmentDao().byId(id);
        if (assignment != null) {
            database.assignmentDao().delete(assignment);
        }
        erase(files);
    }

    public LiveData<List<Attachment>> observeAttachments(long assignmentId) {
        return database.attachmentDao().observeFor(assignmentId);
    }

    public File attachmentFile(Attachment attachment) {
        if (attachment == null || !safeStored(attachment.storedName)) {
            return new File(appContext.getFilesDir(), "attachments/missing");
        }
        return new File(attachmentDir(), attachment.storedName);
    }

    public String copyAttachment(long assignmentId, Uri source) {
        if (source == null || assignmentNow(assignmentId) == null) {
            return "Задание уже удалено";
        }
        String name = displayName(source);
        String mime = appContext.getContentResolver().getType(source);
        File dir = attachmentDir();
        if (!dir.exists() && !dir.mkdirs()) {
            return "Не удалось сохранить файл";
        }
        File dest = new File(dir, System.currentTimeMillis() + "_" + safe(name));
        try (InputStream in = appContext.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) {
                dest.delete();
                return "Не удалось прочитать файл";
            }
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) >= 0) {
                total += read;
                if (total > 20L * 1024L * 1024L) {
                    dest.delete();
                    return "Файл больше 20 МБ";
                }
                out.write(buffer, 0, read);
            }
        } catch (IOException | SecurityException exception) {
            dest.delete();
            return "Не удалось прочитать файл";
        }
        Attachment attachment = new Attachment();
        attachment.assignmentId = assignmentId;
        attachment.name = name;
        attachment.storedName = dest.getName();
        attachment.mime = mime == null ? "" : mime;
        attachment.addedAt = System.currentTimeMillis();
        database.attachmentDao().insert(attachment);
        return null;
    }

    public void deleteAttachment(long id) {
        Attachment attachment = database.attachmentDao().byId(id);
        if (attachment == null) {
            return;
        }
        database.attachmentDao().deleteById(id);
        erase(List.of(attachment));
    }

    private File attachmentDir() {
        return new File(appContext.getFilesDir(), "attachments");
    }

    private void erase(List<Attachment> files) {
        for (Attachment file : files) {
            if (safeStored(file.storedName)) {
                new File(attachmentDir(), file.storedName).delete();
            }
        }
    }

    private static boolean safeStored(String name) {
        return name != null && !name.isBlank() && !name.contains("/") && !name.contains("..");
    }

    private String displayName(Uri source) {
        try (Cursor cursor = appContext.getContentResolver().query(source, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (value != null && !value.isBlank()) {
                        return value.trim();
                    }
                }
            }
        } catch (RuntimeException ignored) {
            return "Файл";
        }
        return "Файл";
    }

    private static String safe(String name) {
        String cleaned = name.replaceAll("[^\\p{L}\\p{N}._-]", "_");
        if (cleaned.length() > 60) {
            cleaned = cleaned.substring(cleaned.length() - 60);
        }
        if (cleaned.isBlank()) {
            return "file";
        }
        return cleaned;
    }

    public Subject subjectNow(long id) {
        return database.subjectDao().byId(id);
    }

    public Assignment assignmentNow(long id) {
        return database.assignmentDao().byId(id);
    }

    public void insertChat(String role, String content, boolean cached) {
        ChatEntry entry = new ChatEntry();
        entry.role = role;
        entry.content = content;
        entry.createdAt = System.currentTimeMillis();
        entry.cached = cached;
        database.chatDao().insert(entry);
    }

    public CachedAnswer findCache(String question) {
        return database.cacheDao().find(cacheKey(question));
    }

    public void saveCache(String question, String answer) {
        CachedAnswer cached = new CachedAnswer();
        cached.question = cacheKey(question);
        cached.answer = answer;
        cached.createdAt = System.currentTimeMillis();
        database.cacheDao().upsert(cached);
    }

    public String applyChanges(List<PlannedChange> changes) {
        if (changes == null || changes.isEmpty()) {
            return "";
        }
        StringBuilder done = new StringBuilder();
        int skipped = 0;
        for (PlannedChange change : changes) {
            if (change == null || change.type == null) {
                skipped++;
                continue;
            }
            if ("subject".equalsIgnoreCase(change.type)) {
                if (!applySubject(change, done)) {
                    skipped++;
                }
            } else if ("task".equalsIgnoreCase(change.type)) {
                if (!applyTask(change, done)) {
                    skipped++;
                }
            } else {
                skipped++;
            }
        }
        if (skipped > 0) {
            done.append("Не всё записала: не хватает названия или срока.\n");
        }
        return done.toString().trim();
    }

    private boolean applySubject(PlannedChange change, StringBuilder done) {
        if (Validate.subjectName(change.name) != null) {
            return false;
        }
        String name = change.name.trim();
        String teacher = change.teacher == null ? "" : change.teacher.trim();
        if (!teacher.isEmpty() && Validate.teacher(teacher) != null) {
            return false;
        }
        Subject existing = findSubject(name);
        if (existing == null) {
            saveSubject(null, name, teacher);
            done.append("Добавила дисциплину «").append(name).append("».\n");
            return true;
        }
        if (!teacher.isEmpty() && !teacher.equals(existing.teacher)) {
            saveSubject(existing.id, existing.name, teacher);
            done.append("Обновила преподавателя у «").append(existing.name).append("».\n");
        }
        return true;
    }

    private boolean applyTask(PlannedChange change, StringBuilder done) {
        if (Validate.taskTitle(change.title) != null || Validate.subjectName(change.subject) != null) {
            return false;
        }
        long deadline = DateTimes.parse(change.deadline);
        if (deadline < 0) {
            return false;
        }
        int hours = change.hours == 0 ? 1 : change.hours;
        if (hours < 1 || hours > 24) {
            return false;
        }
        String status = normalizeStatus(change.status);
        if (status == null) {
            return false;
        }
        String details = change.details == null ? "" : change.details.trim();
        if (details.length() > 400) {
            return false;
        }
        Subject subject = findSubject(change.subject.trim());
        if (subject == null) {
            if (!applySubject(subjectChange(change.subject.trim()), done)) {
                return false;
            }
            subject = findSubject(change.subject.trim());
        }
        if (subject == null) {
            return false;
        }
        String title = change.title.trim();
        AssignmentRow same = findTask(subject.id, title);
        if (same == null) {
            saveAssignment(null, subject.id, title, details, deadline, status, hours);
            done.append("Добавила задание «").append(title).append("».\n");
        } else {
            saveAssignment(same.id, subject.id, title, details, deadline, status, hours);
            done.append("Обновила задание «").append(title).append("».\n");
        }
        return true;
    }

    private static PlannedChange subjectChange(String name) {
        PlannedChange change = new PlannedChange();
        change.type = "subject";
        change.name = name;
        change.teacher = "";
        return change;
    }

    private Subject findSubject(String name) {
        for (Subject subject : subjectsNow()) {
            if (subject.name != null && subject.name.equalsIgnoreCase(name)) {
                return subject;
            }
        }
        return null;
    }

    private AssignmentRow findTask(long subjectId, String title) {
        for (AssignmentRow task : assignmentsNow()) {
            if (task.subjectId == subjectId && task.title != null && task.title.equalsIgnoreCase(title)) {
                return task;
            }
        }
        return null;
    }

    private static String normalizeStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return Assignment.TODO;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (Assignment.TODO.equals(value) || "НУЖНО СДЕЛАТЬ".equals(value)) {
            return Assignment.TODO;
        }
        if (Assignment.DOING.equals(value) || "В РАБОТЕ".equals(value)) {
            return Assignment.DOING;
        }
        if (Assignment.DONE.equals(value) || "ГОТОВО".equals(value)) {
            return Assignment.DONE;
        }
        return null;
    }

    private static String cacheKey(String question) {
        return question == null ? "" : question.trim().toLowerCase(Locale.ROOT);
    }
}
