package ru.lab.studyplanner.domain;

import java.util.List;

public class ParsedReply {
    public final String visible;
    public final List<EventSuggestion> events;

    public ParsedReply(String visible, List<EventSuggestion> events) {
        this.visible = visible;
        this.events = events;
    }
}
