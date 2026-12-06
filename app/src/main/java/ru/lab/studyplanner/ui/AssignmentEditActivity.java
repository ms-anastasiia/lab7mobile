package ru.lab.studyplanner.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.ActivityAssignmentEditBinding;

public class AssignmentEditActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "assignment_id";
    public static final String EXTRA_SUBJECT_ID = "subject_id";
    private static final String[] STATUSES = {"Нужно сделать", "В работе", "Готово"};

    private ActivityAssignmentEditBinding binding;
    private Repository repository;
    private long assignmentId;
    private long preferredSubjectId;
    private final long[] deadline = {Format.tomorrowEvening()};
    private List<Subject> subjects = List.of();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssignmentEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = ((StudyApp) getApplication()).repository();
        assignmentId = getIntent().getLongExtra(EXTRA_ID, 0);
        preferredSubjectId = getIntent().getLongExtra(EXTRA_SUBJECT_ID, 0);
        binding.back.setOnClickListener(v -> finish());
        binding.heading.setText(assignmentId == 0 ? "Новое задание" : "Изменить задание");
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, STATUSES);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.status.setAdapter(statusAdapter);
        binding.pickDate.setOnClickListener(v -> DateTimePicker.pick(this, deadline[0], chosen -> {
            deadline[0] = chosen;
            binding.dateValue.setText(Format.dateTime(chosen));
        }));
        binding.dateValue.setText(Format.dateTime(deadline[0]));
        binding.save.setOnClickListener(v -> save());
        repository.io(() -> {
            List<Subject> loaded = repository.subjectsNow();
            Assignment existing = assignmentId == 0 ? null : repository.assignmentNow(assignmentId);
            runOnUiThread(() -> bind(loaded, existing));
        });
    }

    private void bind(List<Subject> loaded, Assignment existing) {
        if (assignmentId != 0 && existing == null) {
            finish();
            return;
        }
        subjects = loaded;
        if (subjects.isEmpty()) {
            showError(binding.subjectError, "Сначала добавьте дисциплину");
            binding.save.setEnabled(false);
            return;
        }
        List<String> names = new ArrayList<>();
        int selected = 0;
        long wanted = existing == null ? preferredSubjectId : existing.subjectId;
        for (int i = 0; i < subjects.size(); i++) {
            names.add(subjects.get(i).name);
            if (subjects.get(i).id == wanted) {
                selected = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.subject.setAdapter(adapter);
        binding.subject.setSelection(selected);
        if (existing != null) {
            binding.title.setText(existing.title);
            binding.details.setText(existing.details);
            binding.hours.setText(String.valueOf(existing.hours));
            binding.status.setSelection(Format.statusIndex(existing.status));
            deadline[0] = existing.deadlineMillis;
            binding.dateValue.setText(Format.dateTime(deadline[0]));
        } else {
            binding.hours.setText("1");
        }
    }

    private void save() {
        String title = Validate.clean(binding.title.getText().toString());
        String details = Validate.clean(binding.details.getText().toString());
        String titleError = Validate.taskTitle(title);
        String detailsError = Validate.details(details);
        String hoursError = Validate.hours(binding.hours.getText().toString());
        int subjectIndex = binding.subject.getSelectedItemPosition();
        String subjectError = subjectIndex < 0 || subjectIndex >= subjects.size() ? "Выберите дисциплину" : null;
        showError(binding.titleError, titleError);
        showError(binding.detailsError, detailsError);
        showError(binding.hoursError, hoursError);
        showError(binding.subjectError, subjectError);
        if (titleError != null || detailsError != null || hoursError != null || subjectError != null) {
            return;
        }
        int hours = Integer.parseInt(Validate.clean(binding.hours.getText().toString()));
        long subjectId = subjects.get(subjectIndex).id;
        String status = Format.statusCode(binding.status.getSelectedItemPosition());
        repository.io(() -> {
            for (AssignmentRow task : repository.assignmentsNow()) {
                if (task.subjectId == subjectId
                        && task.title != null
                        && task.title.equalsIgnoreCase(title)
                        && task.id != assignmentId) {
                    runOnUiThread(() -> showError(binding.titleError, "Такое задание у этой дисциплины уже есть"));
                    return;
                }
            }
            repository.saveAssignment(assignmentId == 0 ? null : assignmentId, subjectId, title, details, deadline[0], status, hours);
            runOnUiThread(this::finish);
        });
    }

    private void showError(android.widget.TextView view, String message) {
        view.setText(message == null ? "" : message);
        view.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}
