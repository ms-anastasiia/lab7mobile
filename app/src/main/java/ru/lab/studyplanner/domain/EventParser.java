package ru.lab.studyplanner.domain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EventParser {
    private static final Pattern FIELD_LINE = Pattern.compile(
            "(?iu)^(title|description|start|end|remind|reminder|deadline|hours|status|type|name|teacher|subject|details)\\s*[:=]\\s*(.*)$");

    private EventParser() {
    }

    public static ParsedReply parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ParsedReply("", List.of());
        }
        List<EventSuggestion> events = new ArrayList<>();
        String visible = stripPlain(stripBare(stripFences(raw, events), events), events);
        return new ParsedReply(visible.trim(), events);
    }

    private static String stripFences(String raw, List<EventSuggestion> events) {
        StringBuilder out = new StringBuilder();
        int index = 0;
        while (index < raw.length()) {
            int open = raw.indexOf("```", index);
            if (open < 0) {
                out.append(raw.substring(index));
                break;
            }
            int close = raw.indexOf("```", open + 3);
            if (close < 0) {
                out.append(raw.substring(index));
                break;
            }
            String body = raw.substring(open + 3, close).trim();
            String kind = body.toLowerCase(Locale.ROOT);
            boolean eventsFence = kind.startsWith("events");
            boolean jsonFence = kind.startsWith("json");
            if (eventsFence) {
                body = body.substring("events".length()).trim();
            } else if (jsonFence) {
                body = body.substring("json".length()).trim();
            }
            boolean candidate = eventsFence || jsonFence || body.startsWith("[") || body.startsWith("{");
            List<EventSuggestion> parsed = candidate ? read(body) : List.of();
            if (!parsed.isEmpty()) {
                events.clear();
                events.addAll(parsed);
            }
            if (eventsFence || !parsed.isEmpty()) {
                out.append(raw.substring(index, open));
            } else {
                out.append(raw.substring(index, close + 3));
            }
            index = close + 3;
        }
        return out.toString();
    }

    private static String stripPlain(String text, List<EventSuggestion> events) {
        String[] lines = text.split("\n", -1);
        StringBuilder out = new StringBuilder();
        Map<String, String> fields = new LinkedHashMap<>();
        boolean inBlock = false;
        for (String line : lines) {
            Matcher matcher = FIELD_LINE.matcher(line.trim());
            if (matcher.matches()) {
                inBlock = true;
                fields.put(matcher.group(1).toLowerCase(Locale.ROOT), matcher.group(2).trim());
                continue;
            }
            if (inBlock && line.isBlank()) {
                continue;
            }
            if (inBlock) {
                addEvent(events, fromFields(fields));
                fields.clear();
                inBlock = false;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        if (inBlock) {
            addEvent(events, fromFields(fields));
        }
        return out.toString();
    }

    private static EventSuggestion fromFields(Map<String, String> fields) {
        JsonObject object = new JsonObject();
        for (Map.Entry<String, String> field : fields.entrySet()) {
            object.addProperty(field.getKey(), field.getValue());
        }
        if (!object.has("start") && object.has("deadline")) {
            object.addProperty("start", object.get("deadline").getAsString());
        }
        if (!object.has("remind") && object.has("reminder")) {
            object.addProperty("remind", object.get("reminder").getAsString());
        }
        return suggestion(object);
    }

    private static void addEvent(List<EventSuggestion> events, EventSuggestion suggestion) {
        if (suggestion == null) {
            return;
        }
        for (EventSuggestion existing : events) {
            if (existing.title.equals(suggestion.title) && existing.startMillis == suggestion.startMillis) {
                return;
            }
        }
        events.add(suggestion);
    }

    private static String stripBare(String text, List<EventSuggestion> events) {
        StringBuilder out = new StringBuilder();
        int index = 0;
        while (index < text.length()) {
            int open = indexOfJsonStart(text, index);
            if (open < 0) {
                out.append(text.substring(index));
                break;
            }
            int close = matching(text, open);
            if (close < 0) {
                String tail = text.substring(open);
                if (looksLikeJson(tail)) {
                    out.append(text.substring(index, open));
                } else {
                    out.append(text.substring(index));
                }
                break;
            }
            String json = text.substring(open, close + 1);
            if (looksLikeJson(json)) {
                List<EventSuggestion> parsed = read(json);
                if (!parsed.isEmpty()) {
                    events.clear();
                    events.addAll(parsed);
                }
                out.append(text.substring(index, open));
                index = close + 1;
                continue;
            }
            out.append(text.substring(index, open + 1));
            index = open + 1;
        }
        return out.toString();
    }

    private static int indexOfJsonStart(String text, int from) {
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '{') {
                return i;
            }
        }
        return -1;
    }

    private static int matching(String text, int open) {
        int square = 0;
        int curly = 0;
        boolean quote = false;
        boolean escape = false;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    quote = false;
                }
                continue;
            }
            if (c == '"') {
                quote = true;
                continue;
            }
            if (c == '[') {
                square++;
            } else if (c == ']') {
                square--;
            } else if (c == '{') {
                curly++;
            } else if (c == '}') {
                curly--;
            }
            if (square == 0 && curly == 0 && i > open) {
                return i;
            }
        }
        return -1;
    }

    private static boolean looksLikeJson(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.contains("\"start\"")
                || lower.contains("\"end\"")
                || lower.contains("\"title\"")
                || lower.contains("\"description\"")
                || lower.contains("\"deadline\"")
                || lower.contains("\"hours\"")
                || lower.contains("\"status\"")
                || lower.contains("\"type\"");
    }

    private static List<EventSuggestion> read(String json) {
        try {
            JsonElement element = JsonParser.parseString(json);
            if (element.isJsonObject()) {
                EventSuggestion one = suggestion(element.getAsJsonObject());
                return one == null ? List.of() : List.of(one);
            }
            if (!element.isJsonArray()) {
                return List.of();
            }
            List<EventSuggestion> list = new ArrayList<>();
            for (JsonElement item : element.getAsJsonArray()) {
                if (!item.isJsonObject()) {
                    continue;
                }
                EventSuggestion suggestion = suggestion(item.getAsJsonObject());
                if (suggestion != null) {
                    list.add(suggestion);
                }
            }
            return list;
        } catch (RuntimeException exception) {
            return List.of();
        }
    }

    private static EventSuggestion suggestion(JsonObject object) {
        String title = text(object, "title");
        long start = time(text(object, "start"));
        if (title.isEmpty() || start < 0) {
            return null;
        }
        long end = time(text(object, "end"));
        if (end <= start) {
            end = start + 60L * 60L * 1000L;
        }
        int remind = number(object, "remind");
        if (remind < 1) {
            remind = number(object, "reminder");
        }
        if (remind < 1 || remind > 40320) {
            return null;
        }
        return new EventSuggestion(title, text(object, "description"), start, end, remind);
    }

    private static int number(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || element.isJsonNull()) {
            return -1;
        }
        try {
            if (element.getAsJsonPrimitive().isNumber()) {
                return element.getAsInt();
            }
            String digits = element.getAsString().replaceAll("[^0-9]", "");
            return digits.isEmpty() ? -1 : Integer.parseInt(digits);
        } catch (RuntimeException exception) {
            return -1;
        }
    }

    private static String text(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || element.isJsonNull()) {
            return "";
        }
        return element.getAsString().trim();
    }

    private static long time(String value) {
        return DateTimes.parse(value);
    }
}
