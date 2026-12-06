package ru.lab.studyplanner.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.FragmentAssignmentsBinding;

public class AssignmentsFragment extends Fragment {
    private FragmentAssignmentsBinding binding;
    private Repository repository;
    private RowAdapter adapter;
    private final List<AssignmentRow> visible = new ArrayList<>();
    private List<AssignmentRow> all = List.of();
    private List<Subject> subjects = List.of();
    private int filter;
    private int timeFilter;
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAssignmentsBinding.inflate(inflater, container, false);
        repository = ((StudyApp) requireActivity().getApplication()).repository();
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RowAdapter(position -> {
            if (position == RecyclerView.NO_POSITION || position >= visible.size()) {
                return;
            }
            startActivity(new Intent(requireContext(), AssignmentDetailActivity.class)
                    .putExtra(AssignmentDetailActivity.EXTRA_ID, visible.get(position).id));
        }, this::toggleDone);
        binding.list.setAdapter(adapter);
        repository.observeSubjects().observe(getViewLifecycleOwner(), list -> subjects = list);
        repository.observeAssignments().observe(getViewLifecycleOwner(), list -> {
            all = list;
            show();
        });
        binding.add.setOnClickListener(v -> {
            if (subjects.isEmpty()) {
                Toast.makeText(requireContext(), "Сначала добавьте дисциплину", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivity(new Intent(requireContext(), AssignmentEditActivity.class));
        });
        timeFilter = requireActivity() instanceof MainActivity
                ? ((MainActivity) requireActivity()).taskTimeFilter()
                : 0;
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                show();
            }
        });
        binding.filterAll.setOnClickListener(v -> chooseStatus(0));
        binding.filterTodo.setOnClickListener(v -> chooseStatus(1));
        binding.filterDoing.setOnClickListener(v -> chooseStatus(2));
        binding.filterDone.setOnClickListener(v -> chooseStatus(3));
        binding.filterAnytime.setOnClickListener(v -> chooseTime(0));
        binding.filterOverdue.setOnClickListener(v -> chooseTime(1));
        binding.filterToday.setOnClickListener(v -> chooseTime(2));
        binding.filterWeek.setOnClickListener(v -> chooseTime(3));
        paintFilters();
        return binding.getRoot();
    }

    private void chooseStatus(int next) {
        filter = next;
        timeFilter = 0;
        paintFilters();
        show();
    }

    private void chooseTime(int next) {
        timeFilter = next;
        filter = 0;
        paintFilters();
        show();
    }

    private void show() {
        visible.clear();
        for (AssignmentRow task : all) {
            if (matches(task)) {
                visible.add(task);
            }
        }
        visible.sort((left, right) -> {
            boolean leftDone = Assignment.DONE.equals(left.status);
            boolean rightDone = Assignment.DONE.equals(right.status);
            if (leftDone != rightDone) {
                return leftDone ? 1 : -1;
            }
            return Long.compare(left.deadlineMillis, right.deadlineMillis);
        });
        List<RowAdapter.Row> rows = new ArrayList<>();
        for (AssignmentRow task : visible) {
            boolean done = Assignment.DONE.equals(task.status);
            int mark = Format.statusIndex(task.status);
            int card = done ? R.color.card_mint
                    : Assignment.DOING.equals(task.status) ? R.color.card_lilac : R.color.card_peach;
            int statusColor = done ? R.color.white
                    : Assignment.DOING.equals(task.status) ? R.color.card_butter : R.color.card_pink;
            rows.add(new RowAdapter.Row(
                    task.title,
                    card,
                    0,
                    true,
                    done,
                    mark,
                    new RowAdapter.Tag(task.subjectName, R.color.white),
                    new RowAdapter.Tag(Format.status(task.status), statusColor),
                    new RowAdapter.Tag(Format.date(task.deadlineMillis), R.color.white),
                    new RowAdapter.Tag(Format.time(task.deadlineMillis), R.color.chip_mist),
                    new RowAdapter.Tag(task.hours + " ч", R.color.chip_sand)));
        }
        adapter.submit(rows);
        boolean empty = visible.isEmpty();
        binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.emptyCat.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.empty.setText(all.isEmpty() ? "Добавь первое задание" : "Ничего не нашлось");
        binding.count.setText(all.isEmpty() ? "Пока пусто" : all.size() + " " + Format.tasksWord(all.size()));
    }

    private boolean matches(AssignmentRow task) {
        if (filter == 1 && !Assignment.TODO.equals(task.status)) {
            return false;
        }
        if (filter == 2 && !Assignment.DOING.equals(task.status)) {
            return false;
        }
        if (filter == 3 && !Assignment.DONE.equals(task.status)) {
            return false;
        }
        if (timeFilter != 0) {
            if (Assignment.DONE.equals(task.status)) {
                return false;
            }
            int days = Format.daysUntil(task.deadlineMillis);
            if (timeFilter == 1 && days >= 0) {
                return false;
            }
            if (timeFilter == 2 && days != 0) {
                return false;
            }
            if (timeFilter == 3 && (days < 1 || days > 7)) {
                return false;
            }
        }
        if (query.isEmpty()) {
            return true;
        }
        String title = task.title == null ? "" : task.title.toLowerCase(Locale.ROOT);
        String subject = task.subjectName == null ? "" : task.subjectName.toLowerCase(Locale.ROOT);
        return title.contains(query) || subject.contains(query);
    }

    private void paintFilters() {
        paint(binding.filterAll, filter == 0, R.drawable.bg_card_lilac);
        paint(binding.filterTodo, filter == 1, R.drawable.bg_card_peach);
        paint(binding.filterDoing, filter == 2, R.drawable.bg_card_sky);
        paint(binding.filterDone, filter == 3, R.drawable.bg_card_mint);
        paint(binding.filterAnytime, timeFilter == 0, R.drawable.bg_card_lilac);
        paint(binding.filterOverdue, timeFilter == 1, R.drawable.bg_card_pink);
        paint(binding.filterToday, timeFilter == 2, R.drawable.bg_card_butter);
        paint(binding.filterWeek, timeFilter == 3, R.drawable.bg_card_sky);
    }

    private void paint(TextView view, boolean selected, int selectedBackground) {
        view.setBackgroundResource(selected ? selectedBackground : R.drawable.bg_card_white);
    }

    private void toggleDone(int position) {
        if (position < 0 || position >= visible.size()) {
            return;
        }
        AssignmentRow task = visible.get(position);
        String next = Format.nextStatus(task.status);
        String details = task.details == null ? "" : task.details;
        repository.io(() -> repository.saveAssignment(
                task.id, task.subjectId, task.title, details, task.deadlineMillis, next, task.hours));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
