package ru.lab.studyplanner.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import java.util.Calendar;
import java.util.function.LongConsumer;

import ru.lab.studyplanner.R;

public final class DateTimePicker {
    private DateTimePicker() {
    }

    public static void pick(Context context, long current, LongConsumer consumer) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(current);
        new DatePickerDialog(context, R.style.Theme_Study_Picker, (view, year, month, day) ->
                new TimePickerDialog(context, R.style.Theme_Study_Picker, (timeView, hour, minute) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(year, month, day, hour, minute, 0);
                    chosen.set(Calendar.MILLISECOND, 0);
                    consumer.accept(chosen.getTimeInMillis());
                }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show(),
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }
}
