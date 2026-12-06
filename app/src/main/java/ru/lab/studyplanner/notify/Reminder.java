package ru.lab.studyplanner.notify;

import android.app.NotificationManager;
import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class Reminder {
    private Reminder() {
    }

    public static void schedule(Context context) {
        WorkManager manager = WorkManager.getInstance(context);
        manager.cancelUniqueWork("deadlines-now");
        NotificationManager notifications = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notifications != null) {
            notifications.cancel(DeadlineWorker.NOTIFICATION_ID);
        }
        PeriodicWorkRequest daily = new PeriodicWorkRequest.Builder(DeadlineWorker.class, 1, TimeUnit.DAYS)
                .build();
        manager.enqueueUniquePeriodicWork("deadlines-daily", ExistingPeriodicWorkPolicy.KEEP, daily);
    }
}
