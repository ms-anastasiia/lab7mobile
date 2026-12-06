package ru.lab.studyplanner.domain;

public class EventSuggestion {
    public final String title;
    public final String description;
    public final long startMillis;
    public final long endMillis;
    public final int remindMinutes;

    public EventSuggestion(String title, String description, long startMillis, long endMillis, int remindMinutes) {
        this.title = title;
        this.description = description;
        this.startMillis = startMillis;
        this.endMillis = endMillis;
        this.remindMinutes = remindMinutes;
    }
}
