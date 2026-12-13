package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Цвета и мелкие помощники для экранов приложения. */
final class Ui {

    static final int BG = 0xFF000000;
    static final int SURFACE = 0xFF0E0E10;
    static final int SURFACE2 = 0xFF17171A;
    static final int SURFACE3 = 0xFF26262A;
    static final int LINE = 0xFF222226;
    static final int TEXT = 0xFFF4F4F5;
    static final int GRAY = 0xFF9A9AA2;
    static final int DIM = 0xFF4A4A52;
    static final int GREEN = 0xFF3DF27A;
    static final int GREEN_LINE = 0x8C3DF27A;
    static final int RED = 0xFFD71921;
    static final int DANGER = 0xFFFF8A8F;

    private Ui() {
    }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Скруглённый прямоугольник с необязательной рамкой. */
    static GradientDrawable round(Context c, int fill, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) {
            d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        }
        return d;
    }

    /** То же, но с пунктирной рамкой. */
    static GradientDrawable dashed(Context c, float radiusDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(Color.TRANSPARENT);
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(Math.max(1, dp(c, 1)), strokeColor, dp(c, 4), dp(c, 3));
        return d;
    }

    static TextView text(Context c, CharSequence value, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    /** Кнопка-«таблетка»: нажимаемый текст минимум 44dp высотой. */
    static TextView pill(Context c, CharSequence label, int color, android.graphics.drawable.Drawable bg) {
        TextView t = text(c, label, 13, color, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 44));
        t.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        t.setBackground(bg);
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    static LinearLayout.LayoutParams lpMargins(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    /** Шапка вкладки: красная точка, подпись, крупный пиксельный заголовок и пояснение. */
    static LinearLayout header(Context c, String kicker, String title, String subtitle) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 20), dp(c, 24), dp(c, 20), 0);

        LinearLayout kick = new LinearLayout(c);
        kick.setOrientation(LinearLayout.HORIZONTAL);
        kick.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(c);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(RED);
        dot.setBackground(dotBg);
        kick.addView(dot, lp(dp(c, 8), dp(c, 8)));
        TextView k = text(c, kicker, 11, GRAY, true);
        k.setLetterSpacing(0.16f);
        kick.addView(k, lpMargins(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(c, 8), 0, 0, 0));
        box.addView(kick);

        PixelLabel h1 = new PixelLabel(c, title, 4, TEXT);
        box.addView(h1, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                0, dp(c, 12), 0, 0));

        TextView sub = text(c, subtitle, 13, GRAY, false);
        sub.setLineSpacing(0, 1.15f);
        box.addView(sub, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                0, dp(c, 8), 0, 0));
        return box;
    }
}
