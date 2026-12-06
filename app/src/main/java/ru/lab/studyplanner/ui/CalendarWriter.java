package ru.lab.studyplanner.ui;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

import ru.lab.studyplanner.domain.EventSuggestion;

public final class CalendarWriter {
    public static final String[] PERMISSIONS = {
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
    };

    private CalendarWriter() {
    }

    public static boolean granted(Context context) {
        for (String permission : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    public static List<EventSuggestion> notOnCalendar(Context context, List<EventSuggestion> events) {
        if (events == null || events.isEmpty() || !granted(context)) {
            return events == null ? List.of() : events;
        }
        long calendarId = writableCalendar(context);
        if (calendarId < 0) {
            return events;
        }
        ContentResolver resolver = context.getContentResolver();
        List<EventSuggestion> fresh = new ArrayList<>();
        for (EventSuggestion event : events) {
            if (event.title == null || event.title.isBlank() || event.startMillis <= 0) {
                continue;
            }
            if (!alreadyThere(resolver, calendarId, event.title, event.startMillis)) {
                fresh.add(event);
            }
        }
        return fresh;
    }

    public static int insertAll(Context context, List<EventSuggestion> events) {
        if (!granted(context) || events == null || events.isEmpty()) {
            return 0;
        }
        long calendarId = writableCalendar(context);
        if (calendarId < 0) {
            return -1;
        }
        ContentResolver resolver = context.getContentResolver();
        int added = 0;
        try {
        for (EventSuggestion event : events) {
            if (event.title == null || event.title.isBlank() || event.startMillis <= 0) {
                continue;
            }
            long end = event.endMillis > event.startMillis
                    ? event.endMillis
                    : event.startMillis + 60L * 60L * 1000L;
            if (alreadyThere(resolver, calendarId, event.title, event.startMillis)) {
                continue;
            }
            ContentValues values = new ContentValues();
            values.put(CalendarContract.Events.CALENDAR_ID, calendarId);
            values.put(CalendarContract.Events.TITLE, event.title);
            values.put(CalendarContract.Events.DESCRIPTION, event.description == null ? "" : event.description);
            values.put(CalendarContract.Events.DTSTART, event.startMillis);
            values.put(CalendarContract.Events.DTEND, end);
            values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
            values.put(CalendarContract.Events.HAS_ALARM, 1);
            values.put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY);
            Uri uri = resolver.insert(CalendarContract.Events.CONTENT_URI, values);
            if (uri == null) {
                continue;
            }
            long eventId = ContentUris.parseId(uri);
            ContentValues reminder = new ContentValues();
            reminder.put(CalendarContract.Reminders.EVENT_ID, eventId);
            int minutes = event.remindMinutes > 0 ? event.remindMinutes : 30;
            reminder.put(CalendarContract.Reminders.MINUTES, minutes);
            reminder.put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT);
            resolver.insert(CalendarContract.Reminders.CONTENT_URI, reminder);
            added++;
        }
        } catch (RuntimeException ignored) {
            return added == 0 ? -1 : added;
        }
        return added;
    }

    private static long writableCalendar(Context context) {
        String[] projection = {CalendarContract.Calendars._ID};
        String selection = CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + ">=?";
        String[] args = {String.valueOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR)};
        String order = CalendarContract.Calendars.IS_PRIMARY + " DESC, "
                + CalendarContract.Calendars.VISIBLE + " DESC";
        try (Cursor cursor = context.getContentResolver().query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                args,
                order)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        } catch (RuntimeException ignored) {
            return -1;
        }
        return -1;
    }

    private static boolean alreadyThere(ContentResolver resolver, long calendarId, String title, long start) {
        String[] projection = {CalendarContract.Events._ID};
        String selection = CalendarContract.Events.CALENDAR_ID + "=? AND "
                + CalendarContract.Events.TITLE + "=? AND "
                + CalendarContract.Events.DTSTART + "=?";
        String[] args = {String.valueOf(calendarId), title, String.valueOf(start)};
        try (Cursor cursor = resolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                args,
                null)) {
            return cursor != null && cursor.moveToFirst();
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
