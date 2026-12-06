package ru.lab.studyplanner.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.ActivitySubjectsBinding;

public class SubjectsListActivity extends AppCompatActivity {
    private ActivitySubjectsBinding binding;
    private final List<Subject> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySubjectsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Repository repository = ((StudyApp) getApplication()).repository();
        binding.back.setOnClickListener(v -> finish());
        binding.add.setOnClickListener(v -> startActivity(new Intent(this, SubjectEditActivity.class)));
        binding.list.setLayoutManager(new LinearLayoutManager(this));
        RowAdapter adapter = new RowAdapter(position -> {
            if (position == RecyclerView.NO_POSITION || position >= items.size()) {
                return;
            }
            startActivity(new Intent(this, SubjectDetailActivity.class)
                    .putExtra(SubjectDetailActivity.EXTRA_ID, items.get(position).id));
        });
        binding.list.setAdapter(adapter);
        repository.observeSubjects().observe(this, list -> {
            items.clear();
            items.addAll(list);
            int[] tones = {R.color.card_lilac, R.color.card_pink, R.color.card_peach, R.color.card_sky};
            List<RowAdapter.Row> rows = new ArrayList<>();
            int index = 0;
            for (Subject subject : list) {
                String teacher = subject.teacher == null || subject.teacher.isBlank()
                        ? "Преподаватель не указан"
                        : subject.teacher;
                rows.add(new RowAdapter.Row(
                        subject.name,
                        tones[index % tones.length],
                        R.drawable.art_book,
                        false,
                        false,
                        new RowAdapter.Tag(teacher, R.color.white)));
                index++;
            }
            adapter.submit(rows);
            binding.emptyBox.setVisibility(list.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
            binding.count.setText(list.isEmpty() ? "Пока пусто" : list.size() + " " + subjectsWord(list.size()));
        });
    }

    static String subjectsWord(int count) {
        int n100 = count % 100;
        int n10 = count % 10;
        if (n100 > 10 && n100 < 20) {
            return "дисциплин";
        }
        if (n10 == 1) {
            return "дисциплина";
        }
        if (n10 >= 2 && n10 <= 4) {
            return "дисциплины";
        }
        return "дисциплин";
    }
}
