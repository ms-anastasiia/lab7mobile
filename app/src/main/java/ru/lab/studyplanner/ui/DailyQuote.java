package ru.lab.studyplanner.ui;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Response;
import ru.lab.studyplanner.BuildConfig;
import ru.lab.studyplanner.network.AiClient;
import ru.lab.studyplanner.network.ApiMessage;
import ru.lab.studyplanner.network.ChatRequest;
import ru.lab.studyplanner.network.ChatResponse;
import ru.lab.studyplanner.network.NetworkStatus;

public final class DailyQuote {
    public static final String PLACEHOLDER = "Ты на верном пути";
    private static final String PREFS = "planner";
    private static final String DAY = "quote_day";
    private static final String TEXT = "quote_text";

    private DailyQuote() {
    }

    public static String saved(Context context) {
        String text = prefs(context).getString(TEXT, "");
        return text == null || text.isBlank() ? PLACEHOLDER : text;
    }

    public static void refresh(Context context, java.util.function.Consumer<String> ready) {
        Context app = context.getApplicationContext();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        SharedPreferences prefs = prefs(app);
        String savedDay = prefs.getString(DAY, "");
        String savedText = prefs.getString(TEXT, "");
        if (today.equals(savedDay) && savedText != null && !savedText.isBlank()) {
            ready.accept(savedText);
            return;
        }
        if (savedText != null && !savedText.isBlank()) {
            ready.accept(savedText);
        }
        if (!NetworkStatus.isOnline(app)) {
            return;
        }
        String fresh = ask(today);
        if (fresh.isBlank()) {
            return;
        }
        prefs.edit().putString(DAY, today).putString(TEXT, fresh).apply();
        ready.accept(fresh);
    }

    private static String ask(String today) {
        ChatRequest request = new ChatRequest();
        request.model = BuildConfig.AI_MODEL;
        request.max_tokens = 80;
        request.temperature = 0.9;
        request.stream = false;
        request.messages = List.of(
                new ApiMessage("system",
                        "Напиши одну короткую мотивационную фразу для студентки на сегодня. "
                                + "Только про учебу, тепло и мило. Одно предложение, не длиннее 90 символов. "
                                + "Можно один смайлик. Без кавычек, без длинного тире, без списков и без объяснений."),
                new ApiMessage("user", "Фраза на " + today + "."));
        try {
            Response<ChatResponse> response = AiClient.get().send(request).execute();
            if (!response.isSuccessful() || response.body() == null) {
                return "";
            }
            return tidy(response.body().text());
        } catch (Exception exception) {
            return "";
        }
    }

    private static String tidy(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();
        int line = text.indexOf('\n');
        if (line > 0) {
            text = text.substring(0, line).trim();
        }
        text = text.replace(" — ", ", ").replace(" – ", ", ");
        if ((text.startsWith("«") && text.endsWith("»"))
                || (text.startsWith("\"") && text.endsWith("\""))
                || (text.startsWith("“") && text.endsWith("”"))) {
            text = text.substring(1, text.length() - 1).trim();
        }
        if (text.length() > 110) {
            int cut = text.lastIndexOf(' ', 110);
            text = text.substring(0, cut > 40 ? cut : 110).trim();
        }
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        if (text.isBlank() || lower.contains("json") || text.contains("```") || lower.contains("todo")) {
            return "";
        }
        return text;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
