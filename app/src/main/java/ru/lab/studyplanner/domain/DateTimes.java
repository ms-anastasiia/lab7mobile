package ru.lab.studyplanner.domain;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateTimes {
    private DateTimes() {
    }

    public static long parse(String value) {
        if (value == null || value.isBlank()) {
            return -1;
        }
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm",
                "yyyy-MM-dd HH:mm",
                "dd.MM.yyyy HH:mm",
                "dd.MM.yyyy",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.US);
                format.setLenient(false);
                Date date = format.parse(value.trim());
                if (date == null) {
                    continue;
                }
                if (!"yyyy-MM-dd".equals(pattern) && !"dd.MM.yyyy".equals(pattern)) {
                    return date.getTime();
                }
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(date);
                calendar.set(Calendar.HOUR_OF_DAY, 10);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                return calendar.getTimeInMillis();
            } catch (ParseException ignored) {
                // next pattern
            }
        }
        return -1;
    }
}
