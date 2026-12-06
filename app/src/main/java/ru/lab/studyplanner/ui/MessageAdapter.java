package ru.lab.studyplanner.ui;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.data.ChatEntry;
import ru.lab.studyplanner.databinding.ItemMessageBinding;
import ru.lab.studyplanner.domain.EventParser;
import ru.lab.studyplanner.domain.ParsedReply;
import ru.lab.studyplanner.domain.ReplyText;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.Holder> {
    private static final Object TEXT = new Object();

    private List<ChatEntry> items = new ArrayList<>();
    private String draft;
    private boolean typing;
    private boolean hideTrailingAssistant;

    public void submit(List<ChatEntry> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    public void setDraft(String draft, boolean typing) {
        boolean had = this.draft != null;
        this.draft = draft;
        this.typing = typing;
        if (had != (draft != null)) {
            notifyDataSetChanged();
            return;
        }
        if (draft != null) {
            notifyItemChanged(historyCount(), TEXT);
        }
    }

    public void rememberDraft(String draft, boolean typing) {
        this.draft = draft;
        this.typing = typing;
    }

    public boolean hasDraft() {
        return draft != null;
    }

    public void setHideTrailingAssistant(boolean hide) {
        if (this.hideTrailingAssistant == hide) {
            return;
        }
        this.hideTrailingAssistant = hide;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMessageBinding binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && position == historyCount() && draft != null) {
            holder.binding.content.setText(Markdown.format(draft));
            holder.binding.typing.setVisibility(typing ? View.VISIBLE : View.GONE);
            return;
        }
        onBindViewHolder(holder, position);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        if (position == historyCount()) {
            bindBubble(holder, false, "Помощник", draft == null ? "" : draft, false, typing);
            return;
        }
        ChatEntry entry = items.get(position);
        boolean user = ChatEntry.USER.equals(entry.role);
        String role = user ? "Вы" : (entry.cached ? "Помощник · сохранённый ответ" : "Помощник");
        if (user) {
            bindBubble(holder, true, role, spoken(entry.content), false, false);
            return;
        }
        ParsedReply parsed = EventParser.parse(entry.content);
        String visible = ReplyText.plain(parsed.visible);
        if (visible.isEmpty()) {
            visible = parsed.events.isEmpty()
                    ? "Могу расписать это по дням и часам обычными словами. Спроси ещё раз."
                    : "Поставила напоминание.";
        }
        bindBubble(holder, user, role, visible, entry.cached, false);
    }

    private static String spoken(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace(" Не записывай ничего в приложение и не добавляй блок changes.", "")
                .replace(" Обязательно добавь блок changes.", "")
                .trim();
    }

    private void bindBubble(Holder holder, boolean user, String role, String text, boolean cached, boolean showTyping) {
        holder.binding.role.setText(role);
        holder.binding.content.setText(user ? text : Markdown.format(text));
        holder.binding.typing.setVisibility(showTyping ? View.VISIBLE : View.GONE);
        holder.binding.bubble.setBackgroundResource(user
                ? R.drawable.bg_bubble_user
                : (cached ? R.drawable.bg_note : R.drawable.bg_bubble_assistant));
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) holder.binding.bubble.getLayoutParams();
        int side = (int) (48 * holder.itemView.getResources().getDisplayMetrics().density);
        params.gravity = user ? Gravity.END : Gravity.START;
        params.setMarginStart(user ? side : 0);
        params.setMarginEnd(user ? 0 : side);
        holder.binding.bubble.setLayoutParams(params);
    }

    @Override
    public int getItemCount() {
        return historyCount() + (draft == null ? 0 : 1);
    }

    private int historyCount() {
        int count = items.size();
        if (hideTrailingAssistant && count > 0 && ChatEntry.ASSISTANT.equals(items.get(count - 1).role)) {
            count--;
        }
        return count;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemMessageBinding binding;

        Holder(ItemMessageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
