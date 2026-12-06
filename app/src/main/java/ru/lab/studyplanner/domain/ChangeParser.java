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

public final class ChangeParser {
    private static final Pattern FIELD_LINE = Pattern.compile(
            "(?iu)^(type|name|teacher|subject|title|details|deadline|hours|status|"
                    + "название|преподаватель|дисциплина|предмет|задание|описание|срок|дедлайн|часов|часы|часа|статус)"
                    + "\\s*[:=]\\s*(.*)$");

    private ChangeParser() {
    }

    public static final class Result {
        public final String visible;
        public final List<PlannedChange> changes;

        public Result(String visible, List<PlannedChange> changes) {
            this.visible = visible;
            this.changes = changes;
        }
    }

    public static Result parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new Result("", List.of());
        }
        List<PlannedChange> changes = new ArrayList<>();
        String visible = stripPlain(stripBare(stripFences(raw, changes), changes), changes);
        return new Result(visible.trim(), changes);
    }

    private static String stripFences(String raw, List<PlannedChange> changes) {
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
            boolean changesFence = kind.startsWith("changes");
            boolean jsonFence = kind.startsWith("json");
            if (changesFence) {
                body = body.substring("changes".length()).trim();
            } else if (jsonFence) {
                body = body.substring("json".length()).trim();
            }
            List<PlannedChange> parsed = (changesFence || jsonFence || body.startsWith("[") || body.startsWith("{"))
                    ? read(body)
                    : List.of();
            if (parsed.isEmpty()) {
                out.append(raw.substring(index, close + 3));
            } else {
                changes.addAll(parsed);
                out.append(raw.substring(index, open));
            }
            index = close + 3;
        }
        return out.toString();
    }

    private static String stripBare(String text, List<PlannedChange> changes) {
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
                out.append(text.substring(index));
                break;
            }
            String json = text.substring(open, close + 1);
            List<PlannedChange> parsed = read(json);
            if (parsed.isEmpty()) {
                out.append(text.substring(index, open + 1));
                index = open + 1;
                continue;
            }
            changes.addAll(parsed);
            out.append(text.substring(index, open));
            index = close + 1;
        }
        return out.toString();
    }

    private static String stripPlain(String text, List<PlannedChange> changes) {
        String[] lines = text.split("\n", -1);
        StringBuilder out = new StringBuilder();
        List<String> block = new ArrayList<>();
        Map<String, String> fields = new LinkedHashMap<>();
        boolean inBlock = false;
        for (String line : lines) {
            Matcher matcher = FIELD_LINE.matcher(line.trim());
            if (matcher.matches()) {
                String key = canonicalKey(matcher.group(1));
                if (inBlock && "type".equals(key) && fields.containsKey("type")) {
                    flush(block, fields, out, changes);
                }
                inBlock = true;
                block.add(line);
                fields.put(key, matcher.group(2).trim());
                continue;
            }
            if (inBlock && line.isBlank()) {
                flush(block, fields, out, changes);
                inBlock = false;
                continue;
            }
            if (inBlock) {
                flush(block, fields, out, changes);
                inBlock = false;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        if (inBlock) {
            flush(block, fields, out, changes);
        }
        return out.toString();
    }

    private static void flush(List<String> block, Map<String, String> fields, StringBuilder out, List<PlannedChange> changes) {
        if (!block.isEmpty() && !isEventGroup(fields)) {
            PlannedChange change = fromFields(fields);
            if (change != null) {
                changes.add(change);
                block.clear();
                fields.clear();
                return;
            }
        }
        for (String line : block) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        block.clear();
        fields.clear();
    }

    private static boolean isEventGroup(Map<String, String> fields) {
        return fields.containsKey("start")
                || fields.containsKey("end")
                || fields.containsKey("remind")
                || fields.containsKey("reminder")
                || fields.containsKey("description");
    }

    private static PlannedChange fromFields(Map<String, String> fields) {
        String type = canonicalType(fields.get("type"));
        boolean task = "task".equals(type)
                || fields.containsKey("title")
                || fields.containsKey("deadline");
        boolean subject = "subject".equals(type)
                || (!task && (fields.containsKey("name") || fields.containsKey("teacher") || fields.containsKey("subject")));
        if (!task && !subject) {
            return null;
        }
        PlannedChange change = new PlannedChange();
        if (task) {
            change.type = "task";
            change.title = value(fields, "title");
            if (change.title == null) {
                change.title = value(fields, "name");
            }
            change.subject = value(fields, "subject");
            if (change.subject == null) {
                change.subject = value(fields, "name");
            }
            change.details = value(fields, "details");
            change.deadline = value(fields, "deadline");
            change.hours = number(fields.get("hours"));
            change.status = value(fields, "status");
            return change.title == null ? null : change;
        }
        change.type = "subject";
        change.name = value(fields, "name");
        if (change.name == null) {
            change.name = value(fields, "subject");
        }
        change.teacher = value(fields, "teacher");
        return change.name == null ? null : change;
    }

    private static String value(Map<String, String> fields, String key) {
        String text = fields.get(key);
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }

    private static String canonicalKey(String raw) {
        String key = raw.toLowerCase(Locale.forLanguageTag("ru"));
        switch (key) {
            case "название":
                return "name";
            case "преподаватель":
                return "teacher";
            case "дисциплина":
            case "предмет":
                return "subject";
            case "задание":
                return "title";
            case "описание":
                return "details";
            case "срок":
            case "дедлайн":
                return "deadline";
            case "часов":
            case "часы":
            case "часа":
                return "hours";
            case "статус":
                return "status";
            default:
                return key;
        }
    }

    private static String canonicalType(String raw) {
        if (raw == null) {
            return "";
        }
        String type = raw.trim().toLowerCase(Locale.forLanguageTag("ru"));
        if ("subject".equals(type) || "дисциплина".equals(type) || "предмет".equals(type)) {
            return "subject";
        }
        if ("task".equals(type) || "задание".equals(type)) {
            return "task";
        }
        return type;
    }

    private static int number(String raw) {
        if (raw == null) {
            return 0;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    private static List<PlannedChange> read(String json) {
        try {
            JsonElement element = JsonParser.parseString(json);
            List<PlannedChange> list = new ArrayList<>();
            if (element.isJsonObject()) {
                PlannedChange one = fromJson(element.getAsJsonObject());
                if (one != null) {
                    list.add(one);
                }
                return list;
            }
            if (!element.isJsonArray()) {
                return List.of();
            }
            for (JsonElement item : element.getAsJsonArray()) {
                if (!item.isJsonObject()) {
                    continue;
                }
                PlannedChange change = fromJson(item.getAsJsonObject());
                if (change != null) {
                    list.add(change);
                }
            }
            return list;
        } catch (RuntimeException exception) {
            return List.of();
        }
    }

    private static PlannedChange fromJson(JsonObject object) {
        if (isEvent(object)) {
            return null;
        }
        Map<String, String> fields = new LinkedHashMap<>();
        for (String key : object.keySet()) {
            JsonElement element = object.get(key);
            if (element == null || element.isJsonNull()) {
                continue;
            }
            fields.put(canonicalKey(key), jsonText(element));
        }
        String type = canonicalType(fields.get("type"));
        if (!"subject".equals(type) && !"task".equals(type)
                && !fields.containsKey("name")
                && !fields.containsKey("title")
                && !fields.containsKey("deadline")
                && !fields.containsKey("teacher")) {
            return null;
        }
        return fromFields(fields);
    }

    private static boolean isEvent(JsonObject object) {
        String type = canonicalType(text(object, "type"));
        if ("subject".equals(type) || "task".equals(type)) {
            return false;
        }
        return object.has("start") || object.has("remind") || object.has("reminder") || object.has("end");
    }

    private static String jsonText(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (!element.isJsonPrimitive()) {
            return element.toString();
        }
        try {
            return element.getAsString().trim();
        } catch (RuntimeException exception) {
            return element.getAsJsonPrimitive().toString().trim();
        }
    }

    private static String text(JsonObject object, String name) {
        JsonElement element = object.get(name);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return "";
        }
        return element.getAsString();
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
}
