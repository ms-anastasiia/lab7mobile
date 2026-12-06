package ru.lab.studyplanner.ui;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Markdown {
    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*", Pattern.DOTALL);

    private Markdown() {
    }

    public static CharSequence format(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String text = raw.replace("\r\n", "\n");
        text = text.replaceAll("(?m)^#{1,6}\\s*", "");
        text = text.replaceAll("(?m)^\\*\\s+", "• ");
        if (count(text) % 2 == 1) {
            int cut = text.lastIndexOf("**");
            text = text.substring(0, cut) + text.substring(cut + 2);
        }
        SpannableStringBuilder out = new SpannableStringBuilder();
        Matcher matcher = BOLD.matcher(text);
        int cursor = 0;
        while (matcher.find()) {
            out.append(text, cursor, matcher.start());
            int start = out.length();
            out.append(matcher.group(1));
            out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            cursor = matcher.end();
        }
        out.append(text.substring(cursor));
        return out;
    }

    private static int count(String text) {
        int found = 0;
        int from = 0;
        while (true) {
            int at = text.indexOf("**", from);
            if (at < 0) {
                return found;
            }
            found++;
            from = at + 2;
        }
    }
}
