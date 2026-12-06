package ru.lab.studyplanner.network;

public class ApiMessage {
    public String role;
    public String content;

    public ApiMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }
}
