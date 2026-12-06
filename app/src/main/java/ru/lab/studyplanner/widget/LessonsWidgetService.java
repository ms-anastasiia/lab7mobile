package ru.lab.studyplanner.widget;

import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.data.Lesson;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.ui.Format;

public class LessonsWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    private static final class Factory implements RemoteViewsFactory {
        private static final int[] TONES = {
                R.drawable.widget_tone_pink,
                R.drawable.widget_tone_peach,
                R.drawable.widget_tone_butter,
                R.drawable.widget_tone_mint,
                R.drawable.widget_tone_sky,
                R.drawable.widget_tone_lilac
        };

        private final android.content.Context context;
        private final List<Row> rows = new ArrayList<>();

        private Factory(android.content.Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            rows.clear();
            Repository repository = new Repository(context);
            int today = Format.todayWeekday();
            List<Lesson> lessons = new ArrayList<>();
            for (Lesson lesson : repository.lessonsNow()) {
                if (lesson.weekday == today) {
                    lessons.add(lesson);
                }
            }
            lessons.sort((left, right) -> Integer.compare(left.startMinutes, right.startMinutes));
            List<Subject> subjects = repository.subjectsNow();
            for (Lesson lesson : lessons) {
                Row row = new Row();
                row.time = Format.minutes(lesson.startMinutes) + "–" + Format.minutes(lesson.endMinutes);
                row.name = name(subjects, lesson.subjectId);
                row.room = lesson.room == null || lesson.room.isBlank() ? "" : "ауд. " + lesson.room;
                rows.add(row);
            }
        }

        @Override
        public void onDestroy() {
            rows.clear();
        }

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            Row row = rows.get(position);
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_lesson_item);
            views.setTextViewText(R.id.time, row.time);
            views.setTextViewText(R.id.name, row.name);
            views.setTextViewText(R.id.room, row.room);
            views.setViewVisibility(R.id.room, row.room.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
            views.setInt(R.id.row, "setBackgroundResource", TONES[position % TONES.length]);
            views.setOnClickFillInIntent(R.id.row, new Intent());
            return views;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        private static String name(List<Subject> subjects, long id) {
            for (Subject subject : subjects) {
                if (subject.id == id) {
                    return subject.name == null || subject.name.isBlank() ? "Дисциплина" : subject.name;
                }
            }
            return "Дисциплина";
        }
    }

    private static final class Row {
        private String time;
        private String name;
        private String room;
    }
}
