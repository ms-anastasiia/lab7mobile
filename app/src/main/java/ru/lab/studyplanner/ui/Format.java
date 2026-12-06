package ru.lab.studyplanner.ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.lab.studyplanner.data.Assignment;

public final class Format {
    private Format() {
    }

    public static String dateTime(long millis) {
        return date(millis) + " " + time(millis);
    }

    public static String date(long millis) {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String time(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String range(long start, long end) {
        Calendar first = Calendar.getInstance();
        first.setTimeInMillis(start);
        Calendar second = Calendar.getInstance();
        second.setTimeInMillis(end);
        boolean sameDay = first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
        if (sameDay) {
            String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(end));
            return dateTime(start) + " – " + time;
        }
        return dateTime(start) + " – " + dateTime(end);
    }

    public static String status(String code) {
        if (Assignment.DOING.equals(code)) {
            return "В работе";
        }
        if (Assignment.DONE.equals(code)) {
            return "Готово";
        }
        return "Нужно сделать";
    }

    public static String statusCode(int index) {
        if (index == 1) {
            return Assignment.DOING;
        }
        if (index == 2) {
            return Assignment.DONE;
        }
        return Assignment.TODO;
    }

    public static int statusIndex(String code) {
        if (Assignment.DOING.equals(code)) {
            return 1;
        }
        if (Assignment.DONE.equals(code)) {
            return 2;
        }
        return 0;
    }

    public static String nextStatus(String code) {
        if (Assignment.TODO.equals(code) || code == null || code.isBlank()) {
            return Assignment.DOING;
        }
        if (Assignment.DOING.equals(code)) {
            return Assignment.DONE;
        }
        return Assignment.TODO;
    }

    public static int daysUntil(long millis) {
        Calendar today = startOfDay(System.currentTimeMillis());
        Calendar target = startOfDay(millis);
        long diff = target.getTimeInMillis() - today.getTimeInMillis();
        return (int) (diff / (24L * 60L * 60L * 1000L));
    }

    public static String daysWord(int days) {
        int value = Math.abs(days);
        int n100 = value % 100;
        int n10 = value % 10;
        if (n100 > 10 && n100 < 20) {
            return "дней";
        }
        if (n10 == 1) {
            return "день";
        }
        if (n10 >= 2 && n10 <= 4) {
            return "дня";
        }
        return "дней";
    }

    public static int todayWeekday() {
        int day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        return day == Calendar.SUNDAY ? 7 : day - 1;
    }

    public static String weekday(int index) {
        String[] names = {"", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье"};
        if (index < 1 || index > 7) {
            return "";
        }
        return names[index];
    }

    public static String minutes(int value) {
        int safe = Math.max(0, value);
        return String.format(Locale.getDefault(), "%02d:%02d", safe / 60, safe % 60);
    }

    public static String hoursWord(int hours) {
        int value = Math.abs(hours);
        int n100 = value % 100;
        int n10 = value % 10;
        if (n100 > 10 && n100 < 20) {
            return "часов";
        }
        if (n10 == 1) {
            return "час";
        }
        if (n10 >= 2 && n10 <= 4) {
            return "часа";
        }
        return "часов";
    }

    public static String tasksWord(int count) {
        int n100 = count % 100;
        int n10 = count % 10;
        if (n100 > 10 && n100 < 20) {
            return "заданий";
        }
        if (n10 == 1) {
            return "задание";
        }
        if (n10 >= 2 && n10 <= 4) {
            return "задания";
        }
        return "заданий";
    }

    private static Calendar startOfDay(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(millis);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar;
    }

    public static long tomorrowEvening() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 18);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}
