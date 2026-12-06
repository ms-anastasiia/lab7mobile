package ru.lab.studyplanner.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.lab.studyplanner.StudyApp;
import ru.lab.studyplanner.data.ChatEntry;
import ru.lab.studyplanner.databinding.FragmentAssistantBinding;
import ru.lab.studyplanner.domain.ChangeParser;
import ru.lab.studyplanner.domain.EventParser;
import ru.lab.studyplanner.domain.EventSuggestion;
import ru.lab.studyplanner.domain.ReplyText;
import ru.lab.studyplanner.network.NetworkStatus;

public class AssistantFragment extends Fragment {
    private static final String PLAN = "Составь план на неделю по моим заданиям и расписанию.";
    private static final String RISK = "Оцени риск не успеть по моим заданиям.";

    private FragmentAssistantBinding binding;
    private AssistantViewModel viewModel;
    private final MessageAdapter adapter = new MessageAdapter();
    private final Handler typer = new Handler(Looper.getMainLooper());
    private List<ChatEntry> history = List.of();
    private String target = "";
    private int shown;
    private boolean waitingMore;
    private boolean ticking;
    private List<EventSuggestion> pendingEvents = List.of();
    private boolean sawHistory;
    private boolean chatReady;
    private boolean awaitingAnswer;
    private boolean focusedAnswer;
    private final Runnable tick = this::typeNext;
    private final ActivityResultLauncher<String[]> calendarPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            granted -> {
                boolean allowed = true;
                for (String permission : CalendarWriter.PERMISSIONS) {
                    allowed &= Boolean.TRUE.equals(granted.get(permission));
                }
                if (allowed) {
                    writePendingEvents();
                } else {
                    toast("Без доступа к календарю события не записываются");
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAssistantBinding.inflate(inflater, container, false);
        viewModel = new ViewModelProvider(requireActivity()).get(AssistantViewModel.class);
        LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        layout.setStackFromEnd(false);
        binding.list.setLayoutManager(layout);
        binding.list.setItemAnimator(null);
        binding.list.setAdapter(adapter);
        binding.send.setOnClickListener(v -> sendInput());
        binding.input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendInput();
                return true;
            }
            return false;
        });
        binding.plan.setOnClickListener(v -> ask(PLAN, PLAN));
        binding.risk.setOnClickListener(v -> ask(RISK, RISK));
        binding.retry.setOnClickListener(v -> viewModel.retry());
        viewModel.history().observe(getViewLifecycleOwner(), items -> {
            history = items;
            sawHistory = true;
            adapter.submit(items);
            holdFinishedAnswer();
            focusLatest();
            writeCalendar(viewModel.isLoading());
        });
        viewModel.draft().observe(getViewLifecycleOwner(), this::onDraft);
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            showOfflineHint();
        }
    }

    private void sendInput() {
        if (ask(binding.input.getText().toString(), null)) {
            binding.input.setText("");
        }
    }

    private boolean ask(String visible, String modelText) {
        if (!viewModel.ask(visible, modelText)) {
            return false;
        }
        awaitingAnswer = true;
        focusedAnswer = false;
        return true;
    }

    private void render(UiState state) {
        boolean loading = state.kind == UiState.Kind.LOADING;
        binding.send.setEnabled(!loading);
        setQuiet(binding.plan, loading);
        setQuiet(binding.risk, loading);
        binding.input.setEnabled(!loading);
        boolean error = state.kind == UiState.Kind.ERROR;
        binding.error.setVisibility(error ? View.VISIBLE : View.GONE);
        binding.retry.setVisibility(error ? View.VISIBLE : View.GONE);
        if (error) {
            binding.error.setText(state.message);
        }
        showOfflineHint();
        writeCalendar(loading);
    }

    private void setQuiet(View view, boolean loading) {
        view.setEnabled(!loading);
        view.setAlpha(loading ? 0.45f : 1f);
    }

    private void showOfflineHint() {
        boolean offline = !NetworkStatus.isOnline(requireContext());
        binding.offline.setVisibility(offline ? View.VISIBLE : View.GONE);
    }

    private void onDraft(String text) {
        if (binding == null) {
            return;
        }
        if (text == null) {
            waitingMore = false;
            if (!ticking) {
                finishTyping();
            }
            return;
        }
        waitingMore = true;
        String visible = visibleStream(text);
        if (visible.isEmpty() || (!target.startsWith(visible) && !visible.startsWith(target))) {
            shown = 0;
        }
        target = visible;
        if (adapter.getItemCount() == 0 || shown == 0) {
            adapter.setDraft(target.substring(0, shown), true);
        }
        if (!visible.isEmpty() && !focusedAnswer) {
            focusedAnswer = true;
            focusTop(adapter.getItemCount() - 1);
        }
        ensureTyping();
    }

    private void ensureTyping() {
        if (!ticking) {
            ticking = true;
            typer.post(tick);
        }
    }

    private void typeNext() {
        if (binding == null) {
            ticking = false;
            return;
        }
        if (shown < target.length()) {
            int lag = target.length() - shown;
            int step = lag > 200 ? 6 : 2;
            shown = Math.min(target.length(), shown + step);
            showTyped(target.substring(0, shown));
            typer.postDelayed(tick, 32);
            return;
        }
        if (waitingMore) {
            if (!target.isEmpty()) {
                showTyped(target);
            }
            typer.postDelayed(tick, 80);
            return;
        }
        ticking = false;
        finishTyping();
    }

    private void finishTyping() {
        adapter.setHideTrailingAssistant(false);
        adapter.setDraft(null, false);
        awaitingAnswer = false;
        followTail();
    }

    private void holdFinishedAnswer() {
        boolean hide = (waitingMore || ticking)
                && !target.isEmpty()
                && !history.isEmpty()
                && ChatEntry.ASSISTANT.equals(history.get(history.size() - 1).role);
        adapter.setHideTrailingAssistant(hide);
    }

    private void focusLatest() {
        if (binding == null || history.isEmpty()) {
            return;
        }
        if (!chatReady) {
            chatReady = true;
            focusTop(adapter.getItemCount() - 1);
            return;
        }
        if (!awaitingAnswer || focusedAnswer) {
            return;
        }
        ChatEntry last = history.get(history.size() - 1);
        if (ChatEntry.USER.equals(last.role)) {
            focusTop(history.size() - 1);
        }
    }

    private void focusTop(int position) {
        if (binding == null || position < 0) {
            return;
        }
        binding.list.post(() -> {
            if (binding == null) {
                return;
            }
            LinearLayoutManager manager = (LinearLayoutManager) binding.list.getLayoutManager();
            if (manager != null) {
                manager.scrollToPositionWithOffset(position, 0);
            }
        });
    }

    private void showTyped(String text) {
        if (adapter.hasDraft()) {
            adapter.rememberDraft(text, true);
            RecyclerView.ViewHolder holder = binding.list.findViewHolderForAdapterPosition(adapter.getItemCount() - 1);
            TextView content = holder == null ? null : holder.itemView.findViewById(ru.lab.studyplanner.R.id.content);
            if (content != null) {
                content.setText(Markdown.format(text));
                followTail();
                return;
            }
        }
        adapter.setDraft(text, true);
        followTail();
    }

    private void followTail() {
        if (binding == null) {
            return;
        }
        binding.list.post(() -> binding.list.post(this::stickToTail));
    }

    private void stickToTail() {
        if (binding == null || binding.list.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING) {
            return;
        }
        LinearLayoutManager manager = (LinearLayoutManager) binding.list.getLayoutManager();
        if (manager == null) {
            return;
        }
        int last = adapter.getItemCount() - 1;
        if (last < 0) {
            return;
        }
        View child = manager.findViewByPosition(last);
        if (child == null) {
            binding.list.scrollToPosition(last);
            return;
        }
        int overflow = child.getBottom() - binding.list.getHeight() + binding.list.getPaddingBottom();
        if (overflow > 0) {
            binding.list.scrollBy(0, overflow);
        }
    }

    private String visibleStream(String raw) {
        if (raw == null || "Печатает…".equals(raw)) {
            return "";
        }
        String text = raw;
        int search = 0;
        while (search < text.length()) {
            int open = text.indexOf("```", search);
            if (open < 0) {
                break;
            }
            int close = text.indexOf("```", open + 3);
            if (close < 0) {
                text = text.substring(0, open);
                break;
            }
            search = close + 3;
        }
        try {
            text = ChangeParser.parse(text).visible;
            return ReplyText.plain(EventParser.parse(text).visible);
        } catch (RuntimeException exception) {
            return text;
        }
    }

    private void writeCalendar(boolean loading) {
        if (binding == null || loading || !sawHistory) {
            return;
        }
        ChatEntry entry = latestAssistantEntry();
        if (!viewModel.isCalendarPrimed()) {
            viewModel.primeCalendar();
        }
        if (entry == null) {
            return;
        }
        List<EventSuggestion> fresh = EventParser.parse(entry.content).events;
        if (fresh.isEmpty() || !viewModel.claimCalendarOffer(entry.id)) {
            return;
        }
        pendingEvents = fresh;
        if (CalendarWriter.granted(requireContext())) {
            writePendingEvents();
        } else {
            calendarPermission.launch(CalendarWriter.PERMISSIONS);
        }
    }

    private void writePendingEvents() {
        List<EventSuggestion> events = pendingEvents;
        pendingEvents = List.of();
        if (events.isEmpty() || !isAdded()) {
            return;
        }
        android.content.Context app = requireContext().getApplicationContext();
        ((StudyApp) requireActivity().getApplication()).repository().io(() -> {
            int added = CalendarWriter.insertAll(app, events);
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> showCalendarStatus(added, events.size()));
        });
    }

    private void showCalendarStatus(int added, int total) {
        String text;
        if (added < 0) {
            text = "На телефоне нет календаря, куда можно записать";
        } else if (added == 0) {
            text = "Это уже есть в календаре";
        } else if (added == total) {
            text = "Записала в календарь";
        } else {
            text = "Записала в календарь: " + added + " из " + total;
        }
        toast(text);
    }

    private void toast(String text) {
        if (isAdded()) {
            Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show();
        }
    }

    @Nullable
    private ChatEntry latestAssistantEntry() {
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatEntry entry = history.get(i);
            if (ChatEntry.ASSISTANT.equals(entry.role)) {
                return entry;
            }
        }
        return null;
    }

    @Override
    public void onDestroyView() {
        typer.removeCallbacks(tick);
        ticking = false;
        binding = null;
        super.onDestroyView();
    }
}
