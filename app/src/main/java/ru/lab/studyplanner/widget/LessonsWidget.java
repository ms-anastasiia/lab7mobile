package ru.lab.studyplanner.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.Locale;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.ui.Format;
import ru.lab.studyplanner.ui.MainActivity;

public class LessonsWidget extends AppWidgetProvider {
    private static final String MIDNIGHT = "ru.lab.studyplanner.widget.MIDNIGHT";

    public static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, LessonsWidget.class));
        for (int id : ids) {
            update(context, manager, id);
        }
    }

    public static void scheduleMidnight(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) {
            return;
        }
        PendingIntent pending = midnightIntent(context);
        int[] ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, LessonsWidget.class));
        if (ids.length == 0) {
            alarms.cancel(pending);
            return;
        }
        long when = nextMidnight();
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
                return;
            }
        } catch (SecurityException ignored) {
            // exact alarms are turned off for the app
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (MIDNIGHT.equals(action)) {
            refresh(context);
            scheduleMidnight(context);
            return;
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            scheduleMidnight(context);
            return;
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleMidnight(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) {
            alarms.cancel(midnightIntent(context));
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        scheduleMidnight(context);
        for (int id : ids) {
            update(context, manager, id);
        }
    }

    private static PendingIntent midnightIntent(Context context) {
        Intent intent = new Intent(context, LessonsWidget.class);
        intent.setAction(MIDNIGHT);
        return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static long nextMidnight() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
        return calendar.getTimeInMillis();
    }

    private static void update(Context context, AppWidgetManager manager, int id) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_lessons);
        views.setTextViewText(R.id.day, today());
        Intent service = new Intent(context, LessonsWidgetService.class);
        service.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        service.setData(Uri.parse(service.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(R.id.lessonList, service);
        views.setEmptyView(R.id.lessonList, R.id.empty);
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(
                context,
                0,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, pending);
        views.setPendingIntentTemplate(R.id.lessonList, pending);
        manager.updateAppWidget(id, views);
        manager.notifyAppWidgetViewDataChanged(id, R.id.lessonList);
    }

    private static String today() {
        String day = Format.weekday(Format.todayWeekday());
        if (day.isEmpty()) {
            return "";
        }
        return day.substring(0, 1).toUpperCase(Locale.forLanguageTag("ru")) + day.substring(1);
    }
}
