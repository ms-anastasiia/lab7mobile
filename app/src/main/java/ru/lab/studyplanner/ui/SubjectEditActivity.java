package ru.lab.studyplanner.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.ActivitySubjectEditBinding;

public class SubjectEditActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "subject_id";

    private ActivitySubjectEditBinding binding;
    private Repository repository;
    private long subjectId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySubjectEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = ((StudyApp) getApplication()).repository();
        subjectId = getIntent().getLongExtra(EXTRA_ID, 0);
        binding.back.setOnClickListener(v -> finish());
        binding.heading.setText(subjectId == 0 ? "Новая дисциплина" : "Изменить дисциплину");
        if (subjectId != 0) {
            repository.io(() -> {
                Subject subject = repository.subjectNow(subjectId);
                runOnUiThread(() -> {
                    if (subject == null) {
                        finish();
                        return;
                    }
                    binding.name.setText(subject.name);
                    String[] name = splitName(subject.teacher);
                    binding.lastName.setText(name[0]);
                    binding.firstName.setText(name[1]);
                    binding.middleName.setText(name[2]);
                });
            });
        }
        binding.save.setOnClickListener(v -> save());
    }

    private void save() {
        String name = Validate.clean(binding.name.getText().toString());
        String lastName = Validate.clean(binding.lastName.getText().toString());
        String firstName = Validate.clean(binding.firstName.getText().toString());
        String middleName = Validate.clean(binding.middleName.getText().toString());
        String nameError = Validate.subjectName(name);
        String lastError = Validate.personName(lastName, "Фамилия");
        String firstError = Validate.personName(firstName, "Имя");
        String middleError = Validate.personName(middleName, "Отчество");
        showError(binding.nameError, nameError);
        showError(binding.lastNameError, lastError);
        showError(binding.firstNameError, firstError);
        showError(binding.middleNameError, middleError);
        if (nameError != null || lastError != null || firstError != null || middleError != null) {
            return;
        }
        String teacher = joinName(lastName, firstName, middleName);
        repository.io(() -> {
            List<Subject> subjects = repository.subjectsNow();
            for (Subject subject : subjects) {
                if (subject.name != null
                        && subject.name.equalsIgnoreCase(name)
                        && subject.id != subjectId) {
                    runOnUiThread(() -> showError(binding.nameError, "Такая дисциплина уже есть"));
                    return;
                }
            }
            repository.saveSubject(subjectId == 0 ? null : subjectId, name, teacher);
            runOnUiThread(this::finish);
        });
    }

    private void showError(android.widget.TextView view, String message) {
        view.setText(message == null ? "" : message);
        view.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private static String[] splitName(String teacher) {
        String[] parts = {"", "", ""};
        if (teacher == null || teacher.isBlank()) {
            return parts;
        }
        String[] tokens = teacher.trim().split("\\s+");
        parts[0] = tokens[0];
        if (tokens.length > 1) {
            parts[1] = tokens[1];
        }
        if (tokens.length > 2) {
            StringBuilder middle = new StringBuilder();
            for (int i = 2; i < tokens.length; i++) {
                if (middle.length() > 0) {
                    middle.append(' ');
                }
                middle.append(tokens[i]);
            }
            parts[2] = middle.toString();
        }
        return parts;
    }

    private static String joinName(String lastName, String firstName, String middleName) {
        StringBuilder teacher = new StringBuilder();
        for (String part : new String[]{lastName, firstName, middleName}) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (teacher.length() > 0) {
                teacher.append(' ');
            }
            teacher.append(part.trim());
        }
        return teacher.toString();
    }
}
