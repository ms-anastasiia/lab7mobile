package ru.lab.studyplanner.network;

import java.util.List;

public class ChatResponse {
    public List<Choice> choices;

    public String text() {
        if (choices == null || choices.isEmpty() || choices.get(0).message == null) {
            return "";
        }
        String content = choices.get(0).message.content;
        return content == null ? "" : content.trim();
    }

    public static class Choice {
        public Message message;
    }

    public static class Message {
        public String role;
        public String content;
    }
}
