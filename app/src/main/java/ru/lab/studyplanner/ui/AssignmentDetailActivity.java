package ru.lab.studyplanner.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.Attachment;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.databinding.ActivityAssignmentDetailBinding;
import ru.lab.studyplanner.domain.EventSuggestion;

public class AssignmentDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "assignment_id";

    private ActivityAssignmentDetailBinding binding;
    private Repository repository;
    private long assignmentId;
    private AssignmentRow current;
    private EventSuggestion pendingEvent;
    private final ActivityResultLauncher<String[]> pickFile = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            this::storePickedFile);
    private final ActivityResultLauncher<String[]> calendarPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            granted -> {
                boolean allowed = true;
                for (String permission : CalendarWriter.PERMISSIONS) {
                    allowed &= Boolean.TRUE.equals(granted.get(permission));
                }
                if (allowed) {
                    writePendingEvent();
                } else {
                    pendingEvent = null;
                    Toast.makeText(this, "Без доступа к календарю событие не записывается", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        assignmentId = getIntent().getLongExtra(EXTRA_ID, 0);
        if (assignmentId == 0) {
            finish();
            return;
        }
        binding = ActivityAssignmentDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = ((StudyApp) getApplication()).repository();
        binding.back.setOnClickListener(v -> finish());
        repository.observeAssignment(assignmentId).observe(this, task -> {
            current = task;
            if (task == null) {
                finish();
                return;
            }
            binding.title.setText(task.title);
            binding.subject.setText(task.subjectName);
            binding.meta.setText(Format.date(task.deadlineMillis) + "  ·  " + Format.time(task.deadlineMillis)
                    + "  ·  " + task.hours + " ч");
            binding.details.setText(task.details == null || task.details.isBlank() ? "Без описания" : task.details);
            int mark = Format.statusIndex(task.status);
            binding.check.setImageResource(mark == 2
                    ? ru.lab.studyplanner.R.drawable.ic_done
                    : mark == 1 ? ru.lab.studyplanner.R.drawable.ic_doing : ru.lab.studyplanner.R.drawable.ic_todo);
            paintStatus(binding.statusTodo, mark == 0, ru.lab.studyplanner.R.drawable.bg_card_peach);
            paintStatus(binding.statusDoing, mark == 1, ru.lab.studyplanner.R.drawable.bg_card_lilac);
            paintStatus(binding.statusDone, mark == 2, ru.lab.studyplanner.R.drawable.bg_card_mint);
        });
        binding.check.setOnClickListener(v -> toggle());
        binding.statusTodo.setOnClickListener(v -> setStatus(Assignment.TODO));
        binding.statusDoing.setOnClickListener(v -> setStatus(Assignment.DOING));
        binding.statusDone.setOnClickListener(v -> setStatus(Assignment.DONE));
        binding.calendar.setOnClickListener(v -> {
            if (current == null) {
                return;
            }
            String description = current.subjectName
                    + (current.details == null || current.details.isBlank() ? "" : "\n" + current.details)
                    + "\n" + current.hours + " ч";
            pendingEvent = new EventSuggestion(
                    "Дедлайн: " + current.title,
                    description,
                    current.deadlineMillis,
                    current.deadlineMillis + 60L * 60L * 1000L,
                    30);
            if (CalendarWriter.granted(this)) {
                writePendingEvent();
            } else {
                calendarPermission.launch(CalendarWriter.PERMISSIONS);
            }
        });
        binding.edit.setOnClickListener(v -> startActivity(new Intent(this, AssignmentEditActivity.class)
                .putExtra(AssignmentEditActivity.EXTRA_ID, assignmentId)));
        binding.addFile.setOnClickListener(v -> pickFile.launch(new String[]{"*/*"}));
        repository.observeAttachments(assignmentId).observe(this, this::showFiles);
        binding.delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Удалить задание?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> {
                    repository.io(() -> repository.deleteAssignment(assignmentId));
                    finish();
                })
                .show());
    }

    private void writePendingEvent() {
        EventSuggestion event = pendingEvent;
        pendingEvent = null;
        if (event == null) {
            return;
        }
        repository.io(() -> {
            int added = CalendarWriter.insertAll(getApplicationContext(), List.of(event));
            runOnUiThread(() -> {
                String text;
                if (added < 0) {
                    text = "На телефоне нет календаря, куда можно записать";
                } else if (added == 0) {
                    text = "Это событие уже есть в календаре";
                } else {
                    text = "Дедлайн записан в календарь";
                }
                Toast.makeText(this, text, Toast.LENGTH_LONG).show();
            });
        });
    }

    private void storePickedFile(Uri uri) {
        if (uri == null) {
            return;
        }
        repository.io(() -> {
            String error = repository.copyAttachment(assignmentId, uri);
            runOnUiThread(() -> {
                if (error != null) {
                    Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void showFiles(List<Attachment> files) {
        if (binding == null) {
            return;
        }
        binding.fileList.removeAllViews();
        boolean empty = files == null || files.isEmpty();
        binding.filesEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Attachment file : files) {
            View row = inflater.inflate(R.layout.item_attachment, binding.fileList, false);
            TextView name = row.findViewById(R.id.fileName);
            name.setText(file.name == null || file.name.isBlank() ? "Файл" : file.name);
            row.setOnClickListener(v -> openFile(file));
            row.findViewById(R.id.remove).setOnClickListener(v -> confirmRemove(file));
            binding.fileList.addView(row);
        }
    }

    private void openFile(Attachment file) {
        File disk = repository.attachmentFile(file);
        if (!disk.exists()) {
            Toast.makeText(this, "Файл уже не на телефоне", Toast.LENGTH_LONG).show();
            return;
        }
        String mime = file.mime == null || file.mime.isBlank() ? "*/*" : file.mime;
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", disk);
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "На телефоне нет приложения для этого файла", Toast.LENGTH_LONG).show();
        }
    }

    private void confirmRemove(Attachment file) {
        String name = file.name == null || file.name.isBlank() ? "этот файл" : "«" + file.name + "»";
        new AlertDialog.Builder(this)
                .setMessage("Убрать " + name + "?")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Убрать", (dialog, which) ->
                        repository.io(() -> repository.deleteAttachment(file.id)))
                .show();
    }

    private void paintStatus(android.widget.TextView view, boolean selected, int background) {
        view.setBackgroundResource(selected ? background : ru.lab.studyplanner.R.drawable.bg_card_white);
    }

    private void toggle() {
        if (current == null) {
            return;
        }
        setStatus(Format.nextStatus(current.status));
    }

    private void setStatus(String status) {
        if (current == null || status.equals(current.status)) {
            return;
        }
        String details = current.details == null ? "" : current.details;
        AssignmentRow task = current;
        repository.io(() -> repository.saveAssignment(
                task.id, task.subjectId, task.title, details, task.deadlineMillis, status, task.hours));
    }
}
