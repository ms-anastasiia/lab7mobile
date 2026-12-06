package ru.lab.studyplanner.network;

import java.io.IOException;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okio.BufferedSource;

public final class SseReader {
    private SseReader() {
    }

    public static String read(BufferedSource source, Consumer<String> onContent) throws IOException {
        StringBuilder content = new StringBuilder();
        StringBuilder rawJson = new StringBuilder();
        Boolean sse = null;
        while (!source.exhausted()) {
            String line = source.readUtf8Line();
            if (line == null) {
                break;
            }
            if (sse == null) {
                if (line.isBlank()) {
                    continue;
                }
                sse = line.startsWith("data:");
                if (!sse) {
                    rawJson.append(line);
                }
            } else if (!sse) {
                rawJson.append('\n').append(line);
            }
            if (Boolean.TRUE.equals(sse)) {
                appendDelta(line, content, onContent);
            }
        }
        if (!Boolean.TRUE.equals(sse)) {
            String text = jsonContent(rawJson.toString());
            if (!text.isEmpty()) {
                onContent.accept(text);
            }
            return text;
        }
        return content.toString().trim();
    }

    private static void appendDelta(String line, StringBuilder content, Consumer<String> onContent) {
        if (!line.startsWith("data:")) {
            return;
        }
        String payload = line.substring(5).trim();
        if (payload.isEmpty() || "[DONE]".equals(payload)) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(payload).getAsJsonObject();
            if (!root.has("choices") || !root.get("choices").isJsonArray() || root.getAsJsonArray("choices").isEmpty()) {
                return;
            }
            JsonObject choice = root.getAsJsonArray("choices").get(0).getAsJsonObject();
            JsonObject delta = choice.has("delta") && choice.get("delta").isJsonObject()
                    ? choice.getAsJsonObject("delta")
                    : null;
            if (delta == null || !delta.has("content") || delta.get("content").isJsonNull()) {
                return;
            }
            JsonElement piece = delta.get("content");
            if (!piece.isJsonPrimitive()) {
                return;
            }
            content.append(piece.getAsString());
            onContent.accept(content.toString());
        } catch (RuntimeException ignored) {
            // a broken chunk should not stop the rest of the stream
        }
    }

    private static String jsonContent(String raw) {
        try {
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            JsonObject message = root.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message");
            if (message == null || !message.has("content") || message.get("content").isJsonNull()) {
                return "";
            }
            return message.get("content").getAsString().trim();
        } catch (RuntimeException exception) {
            return "";
        }
    }
}
