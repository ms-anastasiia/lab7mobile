package ru.lab.studyplanner.notify;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.Assignment;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.ui.Format;
import ru.lab.studyplanner.ui.MainActivity;

public class DeadlineWorker extends Worker {
    static final String CHANNEL_ID = "deadlines";
    public static final int NOTIFICATION_ID = 7;

    public DeadlineWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            if (!canNotify()) {
                return Result.success();
            }
            List<AssignmentRow> tasks = ((StudyApp) getApplicationContext()).repository().assignmentsNow();
            List<String> today = new ArrayList<>();
            List<String> tomorrow = new ArrayList<>();
            int overdue = 0;
            for (AssignmentRow task : tasks) {
                if (Assignment.DONE.equals(task.status)) {
                    continue;
                }
                int days = Format.daysUntil(task.deadlineMillis);
                if (days < 0) {
                    overdue++;
                } else if (days == 0) {
                    today.add(task.title);
                } else if (days == 1) {
                    tomorrow.add(task.title);
                }
            }
            if (overdue == 0 && today.isEmpty() && tomorrow.isEmpty()) {
                return Result.success();
            }
            String title;
            if (!today.isEmpty()) {
                title = "Сегодня есть срок";
            } else if (!tomorrow.isEmpty()) {
                title = "Завтра есть срок";
            } else {
                title = "Есть просроченные задания";
            }
            StringBuilder body = new StringBuilder();
            if (overdue > 0) {
                body.append("Просрочено: ").append(overdue);
            }
            appendLine(body, "Сегодня", today);
            appendLine(body, "Завтра", tomorrow);
            show(title, body.toString().trim());
            return Result.success();
        } catch (RuntimeException exception) {
            return Result.retry();
        }
    }

    private boolean canNotify() {
        if (Build.VERSION.SDK_INT < 33) {
            return true;
        }
        return ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void appendLine(StringBuilder body, String label, List<String> titles) {
        if (titles.isEmpty()) {
            return;
        }
        if (body.length() > 0) {
            body.append('\n');
        }
        body.append(label).append(": ");
        for (int i = 0; i < titles.size(); i++) {
            if (i > 0) {
                body.append(", ");
            }
            body.append(titles.get(i));
        }
    }

    private void show(String title, String text) {
        Context context = getApplicationContext();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Сроки заданий",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Напоминание о заданиях на сегодня и завтра");
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(
                context,
                0,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pending)
                .setAutoCancel(true);
        manager.notify(NOTIFICATION_ID, builder.build());
    }
}
