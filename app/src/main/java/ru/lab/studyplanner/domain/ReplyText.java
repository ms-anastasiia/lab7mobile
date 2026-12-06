package ru.lab.studyplanner.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReplyText {
    private static final String HOURS =
            "двадцать три|двадцать два|двадцать один|двадцать|"
                    + "девятнадцать|восемнадцать|семнадцать|шестнадцать|пятнадцать|четырнадцать|тринадцать|"
                    + "двенадцать|одиннадцать|десять|девять|восемь|семь|шесть|пять|четыре|три|два|один|час|ноль";
    private static final Pattern CLOCK_ZERO = Pattern.compile(
            "(?iu)\\b(" + HOURS + ")[\\s\\-—–]+ноль[\\s\\-—–]*нол(?:ь|я)\\b");
    private static final Pattern CLOCK_MINUTES = Pattern.compile(
            "(?iu)\\b(" + HOURS + ")[\\s\\-—–]+(сорок пять|пятнадцать|тридцать|сорок|пятьдесят)(?!\\s*минут)");
    private static final Pattern SERVICE_LINE = Pattern.compile(
            "(?iu)^(title|description|start|end|remind|reminder|deadline|hours|status|type|name|teacher|subject|details|changes|events|"
                    + "название|преподаватель|дисциплина|предмет|задание|описание|срок|дедлайн|часов|часы|часа|статус)\\s*[:=]");
    private static final Pattern HARSH = Pattern.compile(
            "(?iu)умер\\p{L}*|умр\\p{L}*|уби\\p{L}*|убь\\p{L}*|сдох\\p{L}*|погиб\\p{L}*|могил\\p{L}*|смерт\\p{L}*|труп\\p{L}*|гибел\\p{L}*");

    private ReplyText() {
    }

    public static String plain(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String line : raw.split("\n")) {
            if (hidden(line)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(soften(line));
        }
        return calm(builder.toString().trim());
    }

    private static String calm(String text) {
        if (text.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            String cleaned = calmLine(line);
            if (cleaned.isEmpty() && !line.isBlank()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(cleaned);
        }
        String result = builder.toString().trim();
        if (result.isEmpty()) {
            return "Давай спокойно. Напиши ещё раз, и я коротко скажу, что лучше сделать сначала.";
        }
        return result;
    }

    private static String calmLine(String line) {
        String[] parts = line.split("(?<=[.!?…])\\s+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (HARSH.matcher(part).find()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }
        return builder.toString().trim();
    }

    private static String soften(String line) {
        String text = clocks(line.trim());
        text = text.replace(" — ", ", ");
        text = text.replace(" – ", ", ");
        text = text.replaceAll("^[—–]\\s+", "");
        text = text.replaceAll(",\\s*,", ",");
        text = text.replaceAll("\\s{2,}", " ");
        return text.trim();
    }

    private static String clocks(String text) {
        text = replaceClock(text, CLOCK_ZERO, ":00");
        return replaceClock(text, CLOCK_MINUTES, null);
    }

    private static String replaceClock(String text, Pattern pattern, String fixedMinutes) {
        Matcher matcher = pattern.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hour = hour(matcher.group(1));
            String minutes = fixedMinutes == null ? ":" + minutes(matcher.group(2)) : fixedMinutes;
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(hour + minutes));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static String hour(String word) {
        switch (word.toLowerCase(Locale.forLanguageTag("ru"))) {
            case "ноль":
                return "0";
            case "час":
            case "один":
                return "1";
            case "два":
                return "2";
            case "три":
                return "3";
            case "четыре":
                return "4";
            case "пять":
                return "5";
            case "шесть":
                return "6";
            case "семь":
                return "7";
            case "восемь":
                return "8";
            case "девять":
                return "9";
            case "десять":
                return "10";
            case "одиннадцать":
                return "11";
            case "двенадцать":
                return "12";
            case "тринадцать":
                return "13";
            case "четырнадцать":
                return "14";
            case "пятнадцать":
                return "15";
            case "шестнадцать":
                return "16";
            case "семнадцать":
                return "17";
            case "восемнадцать":
                return "18";
            case "девятнадцать":
                return "19";
            case "двадцать":
                return "20";
            case "двадцать один":
                return "21";
            case "двадцать два":
                return "22";
            case "двадцать три":
                return "23";
            default:
                return word;
        }
    }

    private static String minutes(String word) {
        switch (word.toLowerCase(Locale.forLanguageTag("ru"))) {
            case "пятнадцать":
                return "15";
            case "тридцать":
                return "30";
            case "сорок":
                return "40";
            case "сорок пять":
                return "45";
            case "пятьдесят":
                return "50";
            default:
                return "00";
        }
    }

    private static boolean hidden(String line) {
        String value = line.toLowerCase(Locale.ROOT);
        if (value.isEmpty()) {
            return false;
        }
        if ("...".equals(value) || "…".equals(value) || "```".equals(value)) {
            return true;
        }
        if (SERVICE_LINE.matcher(line.trim()).find()) {
            return true;
        }
        if (value.contains("\"") && value.matches(".*\\d{4}-\\d{2}-\\d{2}.*")) {
            return true;
        }
        return value.contains("не выдум")
                || value.contains("опирал")
                || value.contains("ваших данных")
                || value.contains("из ваших")
                || value.contains("todo")
                || value.contains("doing")
                || value.contains("done")
                || value.contains("changes")
                || value.contains("events")
                || value.contains("json")
                || value.contains("служебн")
                || value.contains("не разбива")
                || value.contains("реальное задание")
                || value.contains("это план, а не")
                || value.contains("\"start\"")
                || value.contains("\"end\"")
                || value.contains("\"title\"")
                || value.contains("\"description\"")
                || value.contains("\"deadline\"")
                || value.contains("\"hours\"")
                || value.contains("\"status\"")
                || value.contains("\"type\"")
                || value.contains("```")
                || value.matches("[\\[\\]{}\\s,\":.]+");
    }
}
