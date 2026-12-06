package ru.lab.studyplanner.ui;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.Lesson;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.ActivitySubjectDetailBinding;
import ru.lab.studyplanner.databinding.DialogLessonBinding;
import ru.lab.studyplanner.databinding.ItemLessonBinding;

public class SubjectDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "subject_id";

    private ActivitySubjectDetailBinding binding;
    private Repository repository;
    private long subjectId;
    private RowAdapter todoAdapter;
    private RowAdapter doingAdapter;
    private RowAdapter doneAdapter;
    private final List<AssignmentRow> todo = new ArrayList<>();
    private final List<AssignmentRow> doing = new ArrayList<>();
    private final List<AssignmentRow> done = new ArrayList<>();
    private boolean openTodo = true;
    private boolean openDoing = true;
    private boolean openDone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        subjectId = getIntent().getLongExtra(EXTRA_ID, 0);
        if (subjectId == 0) {
            finish();
            return;
        }
        binding = ActivitySubjectDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = ((StudyApp) getApplication()).repository();
        binding.back.setOnClickListener(v -> finish());
        todoAdapter = sectionAdapter(todo);
        doingAdapter = sectionAdapter(doing);
        doneAdapter = sectionAdapter(done);
        prepareList(binding.todoList, todoAdapter);
        prepareList(binding.doingList, doingAdapter);
        prepareList(binding.doneList, doneAdapter);
        binding.todoHeader.setOnClickListener(v -> {
            openTodo = !openTodo;
            showTasks();
        });
        binding.doingHeader.setOnClickListener(v -> {
            openDoing = !openDoing;
            showTasks();
        });
        binding.doneHeader.setOnClickListener(v -> {
            openDone = !openDone;
            showTasks();
        });
        repository.observeSubject(subjectId).observe(this, subject -> showSubject(subject));
        repository.observeAssignmentsFor(subjectId).observe(this, list -> {
            todo.clear();
            doing.clear();
            done.clear();
            for (AssignmentRow task : list) {
                if (Assignment.DONE.equals(task.status)) {
                    done.add(task);
                } else if (Assignment.DOING.equals(task.status)) {
                    doing.add(task);
                } else {
                    todo.add(task);
                }
            }
            showTasks();
        });
        binding.edit.setOnClickListener(v -> startActivity(new Intent(this, SubjectEditActivity.class)
                .putExtra(SubjectEditActivity.EXTRA_ID, subjectId)));
        binding.addTask.setOnClickListener(v -> startActivity(new Intent(this, AssignmentEditActivity.class)
                .putExtra(AssignmentEditActivity.EXTRA_SUBJECT_ID, subjectId)));
        repository.observeLessonsFor(subjectId).observe(this, this::showLessons);
        binding.addLesson.setOnClickListener(v -> addLesson());
        binding.delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Удалить дисциплину, её задания и пары?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> {
                    repository.io(() -> repository.deleteSubject(subjectId));
                    finish();
                })
                .show());
    }

    private void showLessons(List<Lesson> list) {
        binding.lessonList.removeAllViews();
        binding.lessonsEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Lesson lesson : list) {
            ItemLessonBinding row = ItemLessonBinding.inflate(inflater, binding.lessonList, false);
            String line = Format.weekday(lesson.weekday)
                    + "  " + Format.minutes(lesson.startMinutes)
                    + "–" + Format.minutes(lesson.endMinutes);
            if (lesson.room != null && !lesson.room.isBlank()) {
                line += "  ·  ауд. " + lesson.room;
            }
            row.lessonLine.setText(line);
            row.remove.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage("Убрать эту пару?")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Убрать", (dialog, which) ->
                            repository.io(() -> repository.deleteLesson(lesson.id)))
                    .show());
            binding.lessonList.addView(row.getRoot());
        }
    }

    private void addLesson() {
        DialogLessonBinding form = DialogLessonBinding.inflate(getLayoutInflater());
        String[] days = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, days);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        form.day.setAdapter(adapter);
        int today = Format.todayWeekday();
        form.day.setSelection(Math.max(0, today - 1));
        int[] start = {10 * 60};
        int[] end = {11 * 60 + 30};
        form.start.setText(Format.minutes(start[0]));
        form.end.setText(Format.minutes(end[0]));
        form.start.setOnClickListener(v -> new TimePickerDialog(this, R.style.Theme_Study_Picker,
                (view, hour, minute) -> {
                    start[0] = hour * 60 + minute;
                    form.start.setText(Format.minutes(start[0]));
                }, start[0] / 60, start[0] % 60, true).show());
        form.end.setOnClickListener(v -> new TimePickerDialog(this, R.style.Theme_Study_Picker,
                (view, hour, minute) -> {
                    end[0] = hour * 60 + minute;
                    form.end.setText(Format.minutes(end[0]));
                }, end[0] / 60, end[0] % 60, true).show());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Новая пара")
                .setView(form.getRoot())
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String problem = end[0] <= start[0]
                    ? "Конец должен быть позже начала"
                    : Validate.room(form.room.getText().toString());
            if (problem != null) {
                form.error.setText(problem);
                form.error.setVisibility(View.VISIBLE);
                return;
            }
            String room = Validate.clean(form.room.getText().toString());
            int weekday = form.day.getSelectedItemPosition() + 1;
            repository.io(() -> repository.saveLesson(subjectId, weekday, start[0], end[0], room));
            dialog.dismiss();
        }));
        dialog.show();
    }

    private RowAdapter sectionAdapter(List<AssignmentRow> bucket) {
        return new RowAdapter(position -> openTask(bucket, position), position -> toggle(bucket, position));
    }

    private void prepareList(RecyclerView list, RowAdapter adapter) {
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setNestedScrollingEnabled(false);
        list.setHasFixedSize(false);
        list.setAdapter(adapter);
    }

    private void showTasks() {
        int total = todo.size() + doing.size() + done.size();
        boolean empty = total == 0;
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.todoHeader.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.doingHeader.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.doneHeader.setVisibility(empty ? View.GONE : View.VISIBLE);
        paintSection(openTodo, todo, binding.todoCount, binding.todoArrow, binding.todoEmpty, binding.todoList, todoAdapter);
        paintSection(openDoing, doing, binding.doingCount, binding.doingArrow, binding.doingEmpty, binding.doingList, doingAdapter);
        paintSection(openDone, done, binding.doneCount, binding.doneArrow, binding.doneEmpty, binding.doneList, doneAdapter);
        binding.stats.setText(total + " " + Format.tasksWord(total) + " · сделано " + done.size());
    }

    private void paintSection(boolean open, List<AssignmentRow> items, android.widget.TextView count,
                              android.widget.ImageView arrow, android.widget.TextView empty,
                              RecyclerView list, RowAdapter adapter) {
        count.setText(String.valueOf(items.size()));
        arrow.setRotation(open ? 90f : 0f);
        empty.setVisibility(open && items.isEmpty() ? View.VISIBLE : View.GONE);
        list.setVisibility(open && !items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submit(rows(items));
    }

    private List<RowAdapter.Row> rows(List<AssignmentRow> items) {
        List<RowAdapter.Row> rows = new ArrayList<>();
        for (AssignmentRow task : items) {
            boolean finished = Assignment.DONE.equals(task.status);
            int card = finished ? R.color.card_mint
                    : Assignment.DOING.equals(task.status) ? R.color.card_lilac : R.color.card_peach;
            int statusColor = finished ? R.color.white
                    : Assignment.DOING.equals(task.status) ? R.color.card_butter : R.color.card_pink;
            rows.add(new RowAdapter.Row(
                    task.title,
                    card,
                    0,
                    true,
                    finished,
                    Format.statusIndex(task.status),
                    new RowAdapter.Tag(Format.status(task.status), statusColor),
                    new RowAdapter.Tag(task.hours + " ч", R.color.chip_sand),
                    new RowAdapter.Tag(Format.date(task.deadlineMillis), R.color.white),
                    new RowAdapter.Tag(Format.time(task.deadlineMillis), R.color.chip_mist)));
        }
        return rows;
    }

    private void openTask(List<AssignmentRow> bucket, int position) {
        if (position == RecyclerView.NO_POSITION || position < 0 || position >= bucket.size()) {
            return;
        }
        startActivity(new Intent(this, AssignmentDetailActivity.class)
                .putExtra(AssignmentDetailActivity.EXTRA_ID, bucket.get(position).id));
    }

    private void showSubject(Subject subject) {
        if (subject == null) {
            finish();
            return;
        }
        binding.name.setText(subject.name);
        binding.teacher.setText(subject.teacher == null || subject.teacher.isBlank()
                ? "Преподаватель не указан"
                : subject.teacher);
    }

    private void toggle(List<AssignmentRow> bucket, int position) {
        if (position < 0 || position >= bucket.size()) {
            return;
        }
        AssignmentRow task = bucket.get(position);
        String next = Format.nextStatus(task.status);
        if (Assignment.TODO.equals(next)) {
            openTodo = true;
        } else if (Assignment.DOING.equals(next)) {
            openDoing = true;
        } else {
            openDone = true;
        }
        String details = task.details == null ? "" : task.details;
        repository.io(() -> repository.saveAssignment(
                task.id, task.subjectId, task.title, details, task.deadlineMillis, next, task.hours));
    }
}
