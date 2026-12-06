package ru.lab.studyplanner.ui;

import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.databinding.ItemRowBinding;

public class RowAdapter extends RecyclerView.Adapter<RowAdapter.Holder> {
    public interface Click {
        void onClick(int position);
    }

    public static class Tag {
        public final String text;
        @ColorRes public final int color;

        public Tag(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }

    public static class Row {
        public final String title;
        @ColorRes public final int cardColor;
        @DrawableRes public final int icon;
        public final boolean check;
        public final boolean done;
        public final int mark;
        public final Tag[] tags;

        public Row(String title, int cardColor, int icon, boolean check, boolean done, Tag... tags) {
            this(title, cardColor, icon, check, done, done ? 2 : 0, tags);
        }

        public Row(String title, int cardColor, int icon, boolean check, boolean done, int mark, Tag... tags) {
            this.title = title;
            this.cardColor = cardColor;
            this.icon = icon;
            this.check = check;
            this.done = done;
            this.mark = mark;
            this.tags = tags == null ? new Tag[0] : tags;
        }
    }

    private final Click click;
    private final Click checkClick;
    private List<Row> rows = new ArrayList<>();

    public RowAdapter(Click click) {
        this(click, null);
    }

    public RowAdapter(Click click, Click checkClick) {
        this.click = click;
        this.checkClick = checkClick;
    }

    public void submit(List<Row> rows) {
        this.rows = rows;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRowBinding binding = ItemRowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Row row = rows.get(position);
        holder.binding.title.setText(row.title);
        int ink = ContextCompat.getColor(holder.itemView.getContext(), R.color.ink_strong);
        holder.binding.title.setTextColor(ink);
        holder.binding.title.setPaintFlags(row.done
                ? holder.binding.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : holder.binding.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        int card = row.cardColor == 0 ? R.color.card_lilac : row.cardColor;
        holder.binding.card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), card));
        TextView[] tags = {
                holder.binding.tag0,
                holder.binding.tag1,
                holder.binding.tag2,
                holder.binding.tag3,
                holder.binding.tag4
        };
        for (int i = 0; i < tags.length; i++) {
            if (i < row.tags.length && row.tags[i].text != null && !row.tags[i].text.isBlank()) {
                tags[i].setVisibility(View.VISIBLE);
                tags[i].setText(row.tags[i].text);
                tags[i].setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(holder.itemView.getContext(), row.tags[i].color)));
            } else {
                tags[i].setVisibility(View.GONE);
            }
        }
        boolean top = tags[0].getVisibility() == View.VISIBLE || tags[1].getVisibility() == View.VISIBLE;
        boolean bottom = tags[2].getVisibility() == View.VISIBLE
                || tags[3].getVisibility() == View.VISIBLE
                || tags[4].getVisibility() == View.VISIBLE;
        holder.binding.chipRowTop.setVisibility(top ? View.VISIBLE : View.GONE);
        holder.binding.chipRowBottom.setVisibility(bottom ? View.VISIBLE : View.GONE);
        if (row.check) {
            holder.binding.check.setVisibility(View.VISIBLE);
            int markIcon = row.mark == 2 ? R.drawable.ic_done
                    : row.mark == 1 ? R.drawable.ic_doing : R.drawable.ic_todo;
            holder.binding.check.setImageResource(markIcon);
            holder.binding.icon.setVisibility(View.GONE);
        } else {
            holder.binding.check.setVisibility(View.GONE);
            holder.binding.icon.setVisibility(row.icon == 0 ? View.GONE : View.VISIBLE);
            if (row.icon != 0) {
                holder.binding.icon.setImageResource(row.icon);
            }
        }
        holder.binding.getRoot().setOnClickListener(v -> click.onClick(holder.getBindingAdapterPosition()));
        holder.binding.check.setOnClickListener(v -> {
            if (checkClick != null) {
                checkClick.onClick(holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemRowBinding binding;

        Holder(ItemRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
