package ru.lab.studyplanner;

import android.app.Application;

import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.notify.Reminder;
import ru.lab.studyplanner.ui.ThemeMode;
import ru.lab.studyplanner.widget.LessonsWidget;

public class StudyApp extends Application {
    private Repository repository;

    @Override
    public void onCreate() {
        ThemeMode.apply(this);
        super.onCreate();
        LessonsWidget.scheduleMidnight(this);
        repository().io(() -> {
            repository().seedIfNeeded();
            Reminder.schedule(this);
            LessonsWidget.refresh(this);
        });
    }

    public Repository repository() {
        if (repository == null) {
            repository = new Repository(this);
        }
        return repository;
    }
}
