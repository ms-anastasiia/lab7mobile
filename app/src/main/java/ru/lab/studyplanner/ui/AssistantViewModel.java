package ru.lab.studyplanner.ui;

import android.app.Application;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;
import ru.lab.studyplanner.BuildConfig;
import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.CachedAnswer;
import ru.lab.studyplanner.data.ChatEntry;
import ru.lab.studyplanner.data.Repository;
import ru.lab.studyplanner.domain.ChangeParser;
import ru.lab.studyplanner.domain.StudyContext;
import ru.lab.studyplanner.network.AiClient;
import ru.lab.studyplanner.network.ChatRequest;
import ru.lab.studyplanner.network.NetworkStatus;
import ru.lab.studyplanner.network.SseReader;

public class AssistantViewModel extends AndroidViewModel {
    private final Repository repository;
    private final ConnectivityManager connectivity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final MutableLiveData<UiState> state = new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<String> draft = new MutableLiveData<>(null);
    private volatile boolean loading;
    private volatile Call<ResponseBody> current;
    private volatile int generation;
    private String lastAsked = "";
    private String lastModelText = "";
    private boolean calendarPrimed;
    private long seenCalendarMessage;

    private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onLost(@NonNull Network network) {
            Call<ResponseBody> call = current;
            if (call != null) {
                call.cancel();
            }
        }
    };

    public AssistantViewModel(@NonNull Application application) {
        super(application);
        repository = ((StudyApp) application).repository();
        connectivity = (ConnectivityManager) application.getSystemService(Application.CONNECTIVITY_SERVICE);
        if (connectivity != null) {
            try {
                connectivity.registerDefaultNetworkCallback(networkCallback);
            } catch (RuntimeException ignored) {
                // the request still reports its own failure
            }
        }
    }

    public LiveData<UiState> state() {
        return state;
    }

    public LiveData<String> draft() {
        return draft;
    }

    public LiveData<List<ChatEntry>> history() {
        return repository.observeChat();
    }

    public boolean isLoading() {
        return loading;
    }

    public boolean ask(String raw) {
        return ask(raw, null);
    }

    public boolean ask(String visible, String modelText) {
        String problem = Validate.message(visible);
        if (problem != null) {
            state.setValue(UiState.error(problem));
            return false;
        }
        if (loading) {
            return false;
        }
        lastAsked = Validate.clean(visible);
        lastModelText = modelText == null ? "" : modelText;
        generation++;
        int ticket = generation;
        loading = true;
        draft.setValue("Печатает…");
        state.setValue(UiState.loading());
        repository.io(() -> begin(ticket));
        return true;
    }

    public void retry() {
        if (!lastAsked.isEmpty()) {
            ask(lastAsked, lastModelText.isEmpty() ? null : lastModelText);
        }
    }

    public void primeCalendar() {
        if (!calendarPrimed) {
            calendarPrimed = true;
            seenCalendarMessage = getApplication()
                    .getSharedPreferences("assistant", Context.MODE_PRIVATE)
                    .getLong("seen_calendar_message", 0L);
        }
    }

    public boolean isCalendarPrimed() {
        return calendarPrimed;
    }

    public boolean claimCalendarOffer(long messageId) {
        if (!calendarPrimed || messageId <= seenCalendarMessage) {
            return false;
        }
        seenCalendarMessage = messageId;
        getApplication()
                .getSharedPreferences("assistant", Context.MODE_PRIVATE)
                .edit()
                .putLong("seen_calendar_message", messageId)
                .apply();
        return true;
    }

    private void begin(int ticket) {
        try {
            if (!NetworkStatus.isOnline(getApplication())) {
                main.postDelayed(() -> repository.io(() -> serveCache(ticket)), 700);
                return;
            }
            if (BuildConfig.AI_API_KEY == null || BuildConfig.AI_API_KEY.isBlank()) {
                fail(ticket, "Ключ API не задан. Добавьте AI_API_KEY в local.properties.");
                return;
            }
            List<ChatEntry> history = repository.chatNow();
            if (!alreadyStored(history)) {
                repository.insertChat(ChatEntry.USER, lastAsked, false);
                history = repository.chatNow();
            }
            ChatRequest request = StudyContext.request(
                    history,
                    repository.subjectsNow(),
                    repository.assignmentsNow(),
                    repository.lessonsNow(),
                    lastModelText.isEmpty() ? null : lastModelText);
            network.execute(() -> stream(ticket, request));
        } catch (RuntimeException exception) {
            fail(ticket, "Не удалось отправить запрос.");
        }
    }

    private void serveCache(int ticket) {
        if (ticket != generation) {
            return;
        }
        CachedAnswer cached = repository.findCache(lastAsked);
        if (cached == null || cached.answer == null || cached.answer.isBlank()) {
            fail(ticket, "Нет соединения. Для этого вопроса сохранённого ответа нет.");
            return;
        }
        if (!alreadyStored(repository.chatNow())) {
            repository.insertChat(ChatEntry.USER, lastAsked, false);
        }
        repository.insertChat(ChatEntry.ASSISTANT, cached.answer, true);
        draft.postValue(null);
        succeed(ticket);
    }

    private void stream(int ticket, ChatRequest request) {
        Call<ResponseBody> call = AiClient.get().sendStream(request);
        current = call;
        try {
            if (!NetworkStatus.isOnline(getApplication())) {
                call.cancel();
                fail(ticket, "Нет соединения. Запрос не отправлен.");
                return;
            }
            Response<ResponseBody> response = call.execute();
            if (ticket != generation) {
                return;
            }
            if (!response.isSuccessful() || response.body() == null) {
                fail(ticket, "Сервис недоступен, код " + response.code() + ". Нажмите «Повторить».");
                return;
            }
            String text = SseReader.read(response.body().source(), chunk -> {
                if (ticket == generation && chunk != null && !chunk.isBlank()) {
                    draft.postValue(chunk);
                }
            });
            response.body().close();
            if (text.isBlank()) {
                fail(ticket, "Пустой ответ сервиса. Нажмите «Повторить».");
                return;
            }
            repository.io(() -> storeAnswer(ticket, text));
        } catch (IOException exception) {
            if (call.isCanceled()) {
                fail(ticket, "Нет соединения. Запрос не обработан.");
            } else {
                fail(ticket, "Нет соединения. Проверьте интернет.");
            }
        } catch (RuntimeException exception) {
            fail(ticket, "Не удалось прочитать ответ.");
        } finally {
            if (current == call) {
                current = null;
            }
        }
    }

    private void storeAnswer(int ticket, String raw) {
        if (ticket != generation) {
            return;
        }
        try {
            ChangeParser.Result changes = ChangeParser.parse(raw);
            String summary = repository.applyChanges(changes.changes);
            String stored = changes.visible == null ? "" : changes.visible.trim();
            if (!summary.isEmpty()) {
                stored = stored.isEmpty() ? summary : stored + "\n\n" + summary;
            }
            if (stored.isBlank()) {
                fail(ticket, "Пустой ответ сервиса. Нажмите «Повторить».");
                return;
            }
            repository.insertChat(ChatEntry.ASSISTANT, stored, false);
            repository.saveCache(lastAsked, stored);
            draft.postValue(null);
            succeed(ticket);
        } catch (RuntimeException exception) {
            fail(ticket, "Не удалось записать предмет или задание.");
        }
    }

    private boolean alreadyStored(List<ChatEntry> history) {
        return !history.isEmpty()
                && ChatEntry.USER.equals(history.get(history.size() - 1).role)
                && lastAsked.equals(history.get(history.size() - 1).content);
    }

    private void succeed(int ticket) {
        if (ticket != generation) {
            return;
        }
        loading = false;
        state.postValue(UiState.success());
    }

    private void fail(int ticket, String message) {
        if (ticket != generation) {
            return;
        }
        loading = false;
        draft.postValue(null);
        state.postValue(UiState.error(message));
    }

    @Override
    protected void onCleared() {
        generation++;
        Call<ResponseBody> call = current;
        if (call != null) {
            call.cancel();
        }
        network.shutdownNow();
        if (connectivity != null) {
            try {
                connectivity.unregisterNetworkCallback(networkCallback);
            } catch (RuntimeException ignored) {
                // callback was not registered
            }
        }
        super.onCleared();
    }
}
