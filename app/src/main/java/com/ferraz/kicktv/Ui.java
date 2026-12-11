package com.ferraz.kicktv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Pecas visuais comuns: botoes com destaque verde ao receber o foco do controle. */
final class Ui {
    static final int GREEN = Color.rgb(83, 252, 24);
    static final int BG = Color.rgb(11, 14, 15);
    static final int CARD = Color.rgb(28, 32, 36);

    private Ui() {}

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static Button button(Context c, String text, float sizeSp) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(sizeSp);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setFocusable(true);
        b.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        b.setBackground(cardBackground(c));
        return b;
    }

    static StateListDrawable cardBackground(Context c) {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(CARD);
        normal.setCornerRadius(dp(c, 10));
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.rgb(36, 52, 30));
        focused.setCornerRadius(dp(c, 10));
        focused.setStroke(dp(c, 3), GREEN);
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_focused}, focused);
        sl.addState(new int[]{android.R.attr.state_pressed}, focused);
        sl.addState(new int[]{}, normal);
        return sl;
    }

    static LinearLayout screen(Context c) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(c, 32), dp(c, 24), dp(c, 32), dp(c, 16));
        return root;
    }

    static TextView title(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(GREEN);
        t.setTextSize(34);
        return t;
    }

    static TextView hint(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(Color.GRAY);
        t.setTextSize(14);
        return t;
    }

    static LinearLayout.LayoutParams rowParams(Context c) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 10);
        return lp;
    }

    static LinearLayout.LayoutParams barParams(Context c, boolean gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (gap) lp.leftMargin = dp(c, 12);
        return lp;
    }

    /** 250460 -> "250.460" */
    static String number(int n) {
        return String.format(Locale.GERMANY, "%,d", n);
    }

    /** 458427 -> "458 mil" */
    static String compact(int n) {
        if (n >= 1_000_000) return String.format(Locale.GERMANY, "%.1f mi", n / 1_000_000f);
        if (n >= 1_000) return (n / 1000) + " mil";
        return String.valueOf(n);
    }
}
