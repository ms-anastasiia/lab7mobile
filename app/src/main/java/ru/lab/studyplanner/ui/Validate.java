package ru.lab.studyplanner.ui;

public final class Validate {
    private Validate() {
    }

    public static String subjectName(String raw) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return "Введите название дисциплины";
        }
        if (value.length() < 2) {
            return "Название должно быть не короче 2 символов";
        }
        if (value.length() > 100) {
            return "Название длиннее 100 символов";
        }
        if (!value.matches("[\\p{L}\\p{N} .,\\-]+")) {
            return "В названии можно использовать буквы, цифры, пробел и дефис";
        }
        return null;
    }

    public static String teacher(String raw) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > 92) {
            return "Имя преподавателя длиннее 92 символов";
        }
        if (!value.matches("[\\p{L} .\\-]+")) {
            return "В имени преподавателя можно использовать только буквы";
        }
        return null;
    }

    public static String personName(String raw, String label) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > 30) {
            return label + " — не больше 30 символов";
        }
        if (!value.matches("[\\p{L}\\-.]+")) {
            return label + " — только буквы";
        }
        return null;
    }

    public static String taskTitle(String raw) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return "Введите название задания";
        }
        if (value.length() < 2) {
            return "Название задания должно быть не короче 2 символов";
        }
        if (value.length() > 80) {
            return "Название задания длиннее 80 символов";
        }
        if (!value.matches("[\\p{L}\\p{N} .,\\-]+")) {
            return "В названии можно использовать буквы, цифры, пробел и дефис";
        }
        return null;
    }

    public static String details(String raw) {
        String value = clean(raw);
        if (value.length() > 400) {
            return "Описание длиннее 400 символов";
        }
        return null;
    }

    public static String hours(String raw) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return "Укажите часы от 1 до 24";
        }
        try {
            int hours = Integer.parseInt(value);
            if (hours < 1 || hours > 24) {
                return "Часы должны быть от 1 до 24";
            }
            return null;
        } catch (NumberFormatException exception) {
            return "Часы должны быть целым числом";
        }
    }

    public static String room(String raw) {
        String value = clean(raw);
        if (value.isEmpty()) {
            return null;
        }
        if (value.length() > 20) {
            return "Аудитория — не больше 20 символов";
        }
        if (!value.matches("[\\p{L}\\p{N} .\\-]+")) {
            return "В аудитории можно использовать буквы, цифры и дефис";
        }
        return null;
    }

    public static String message(String raw) {
        String value = clean(raw);
        if (value.length() < 2) {
            return "Напишите вопрос хотя бы из 2 символов";
        }
        if (value.length() > 800) {
            return "Вопрос длиннее 800 символов";
        }
        return null;
    }

    public static String clean(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
