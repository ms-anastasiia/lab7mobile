package ru.lab.studyplanner.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.Lesson;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.databinding.FragmentSubjectsBinding;
import ru.lab.studyplanner.databinding.ItemTodayLessonBinding;

public class SubjectsFragment extends Fragment {
    private FragmentSubjectsBinding binding;
    private Repository repository;
    private final List<Subject> items = new ArrayList<>();
    private List<Lesson> lessons = List.of();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSubjectsBinding.inflate(inflater, container, false);
        repository = ((StudyApp) requireActivity().getApplication()).repository();
        binding.motto.setText(DailyQuote.saved(requireContext()));
        repository.io(() -> DailyQuote.refresh(requireContext(), quote -> {
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (binding != null) {
                    binding.motto.setText(quote);
                }
            });
        }));
        repository.observeSubjects().observe(getViewLifecycleOwner(), list -> {
            items.clear();
            items.addAll(list);
            binding.subjectsCount.setText(list.isEmpty()
                    ? "Пока пусто"
                    : list.size() + " " + SubjectsListActivity.subjectsWord(list.size()));
            showTodayLessons();
        });
        repository.observeLessons().observe(getViewLifecycleOwner(), list -> {
            lessons = list;
            showTodayLessons();
        });
        repository.observeAssignments().observe(getViewLifecycleOwner(), this::showSummary);
        binding.overdueBox.setOnClickListener(v -> ((MainActivity) requireActivity()).showTasks(1));
        binding.todayBox.setOnClickListener(v -> ((MainActivity) requireActivity()).showTasks(2));
        binding.weekBox.setOnClickListener(v -> ((MainActivity) requireActivity()).showTasks(3));
        binding.subjectsOpen.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SubjectsListActivity.class)));
        return binding.getRoot();
    }

    private void showSummary(List<AssignmentRow> tasks) {
        int done = 0;
        int overdue = 0;
        int today = 0;
        int week = 0;
        AssignmentRow nearest = null;
        for (AssignmentRow task : tasks) {
            if (Assignment.DONE.equals(task.status)) {
                done++;
                continue;
            }
            int days = Format.daysUntil(task.deadlineMillis);
            if (days < 0) {
                overdue++;
            } else if (days == 0) {
                today++;
            } else if (days <= 7) {
                week++;
            }
            if (nearest == null || task.deadlineMillis < nearest.deadlineMillis) {
                nearest = task;
            }
        }
        binding.overdueCount.setText(String.valueOf(overdue));
        binding.todayCount.setText(String.valueOf(today));
        binding.weekCount.setText(String.valueOf(week));
        binding.overdueCount.setTextColor(ContextCompat.getColor(
                requireContext(), overdue > 0 ? R.color.rose : R.color.ink_strong));
        binding.progressLine.setText("Сделано " + done + " из " + tasks.size());
        if (nearest == null) {
            paintDeadline(R.color.card_lilac, R.color.ink_strong);
            binding.countdownValue.setText("—");
            binding.countdownUnit.setText("");
            binding.taskCaption.setVisibility(View.GONE);
            binding.countdownTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_strong));
            binding.countdownTitle.setTypeface(Typeface.DEFAULT);
            binding.countdownTitle.setText(tasks.isEmpty()
                    ? "Добавь задание, и здесь появится срок"
                    : "Все задания уже закрыты");
            binding.subjectCaption.setVisibility(View.GONE);
            binding.countdownSubject.setVisibility(View.GONE);
            return;
        }
        int days = Format.daysUntil(nearest.deadlineMillis);
        int card = R.color.card_lilac;
        int number = R.color.ink_strong;
        if (days < 0) {
            card = R.color.card_blush;
            number = R.color.rose;
        } else if (days == 0) {
            card = R.color.card_butter;
        } else if (days <= 3) {
            card = R.color.card_peach;
        }
        paintDeadline(card, number);
        if (days > 0) {
            binding.countdownValue.setText(String.valueOf(days));
            binding.countdownUnit.setText(Format.daysWord(days) + " до сдачи");
        } else if (days == 0) {
            binding.countdownValue.setText("сегодня");
            binding.countdownUnit.setText("день сдачи");
        } else {
            binding.countdownValue.setText(String.valueOf(Math.abs(days)));
            binding.countdownUnit.setText(Format.daysWord(days) + " просрочки");
        }
        binding.taskCaption.setVisibility(View.VISIBLE);
        binding.countdownTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_strong));
        binding.countdownTitle.setTypeface(Typeface.DEFAULT_BOLD);
        binding.countdownTitle.setText(nearest.title);
        binding.subjectCaption.setVisibility(View.VISIBLE);
        binding.countdownSubject.setText(nearest.subjectName);
        binding.countdownSubject.setVisibility(View.VISIBLE);
    }

    private void showTodayLessons() {
        if (binding == null) {
            return;
        }
        int today = Format.todayWeekday();
        List<Lesson> todayList = new ArrayList<>();
        for (Lesson lesson : lessons) {
            if (lesson.weekday == today) {
                todayList.add(lesson);
            }
        }
        todayList.sort((left, right) -> Integer.compare(left.startMinutes, right.startMinutes));
        binding.todayLessons.removeAllViews();
        binding.todayEmpty.setVisibility(todayList.isEmpty() ? View.VISIBLE : View.GONE);
        int[] tones = {
                R.color.card_pink,
                R.color.card_peach,
                R.color.card_butter,
                R.color.card_mint,
                R.color.card_sky,
                R.color.card_lilac
        };
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < todayList.size(); i++) {
            Lesson lesson = todayList.get(i);
            ItemTodayLessonBinding row = ItemTodayLessonBinding.inflate(inflater, binding.todayLessons, false);
            row.time.setText(Format.minutes(lesson.startMinutes) + "–" + Format.minutes(lesson.endMinutes));
            row.name.setText(subjectName(lesson.subjectId));
            if (lesson.room != null && !lesson.room.isBlank()) {
                row.room.setVisibility(View.VISIBLE);
                row.room.setText("ауд. " + lesson.room);
            } else {
                row.room.setVisibility(View.GONE);
            }
            row.getRoot().setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), tones[i % tones.length])));
            binding.todayLessons.addView(row.getRoot());
        }
    }

    private String subjectName(long id) {
        for (Subject subject : items) {
            if (subject.id == id) {
                return subject.name;
            }
        }
        return "Дисциплина";
    }

    private void paintDeadline(@ColorRes int card, @ColorRes int number) {
        int color = ContextCompat.getColor(requireContext(), number);
        binding.deadlineCard.setCardBackgroundColor(ContextCompat.getColor(requireContext(), card));
        binding.countdownValue.setTextColor(color);
        binding.countdownUnit.setTextColor(color);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
