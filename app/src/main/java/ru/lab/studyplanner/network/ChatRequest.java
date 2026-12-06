package ru.lab.studyplanner.network;

import java.util.List;

public class ChatRequest {
    public String model;
    public List<ApiMessage> messages;
    public int max_tokens;
    public double temperature;
    public boolean stream;
}
