package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Locale;

/**
 * Надпись точечным шрифтом. Размер точки подбирается так, чтобы надпись влезла в отведённую
 * ширину, но не больше заданного максимума.
 */
final class PixelLabel extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int maxDotPx;
    private String text = "";
    private int dot = 2;

    PixelLabel(Context context, String text, int maxDotDp, int color) {
        super(context);
        this.maxDotPx = Math.max(2, Ui.dp(context, maxDotDp));
        paint.setColor(color);
        setText(text);
    }

    void setText(String value) {
        String upper = value == null ? "" : value.toUpperCase(new Locale("ru"));
        if (!upper.equals(text)) {
            text = upper;
            requestLayout();
            invalidate();
        }
        setContentDescription(value);
    }

    void setColor(int color) {
        paint.setColor(color);
        invalidate();
    }

    private int units() {
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += PixelFont.advance(text.charAt(i));
        }
        return Math.max(1, w - 1);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int u = units();
        int mode = MeasureSpec.getMode(widthSpec);
        int size = MeasureSpec.getSize(widthSpec);
        int d = maxDotPx;
        if (mode != MeasureSpec.UNSPECIFIED) {
            d = Math.max(2, Math.min(maxDotPx, size / u));
        }
        dot = d;
        int w = u * d;
        if (mode != MeasureSpec.UNSPECIFIED) {
            w = Math.min(w, size);
        }
        setMeasuredDimension(w, PixelFont.HEIGHT * d);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = dot * 0.46f;
        int x = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            String[] g = PixelFont.glyph(ch);
            if (g != null) {
                for (int row = 0; row < g.length; row++) {
                    String line = g[row];
                    for (int col = 0; col < line.length(); col++) {
                        if (line.charAt(col) == '#') {
                            canvas.drawCircle(x + col * dot + dot / 2f, row * dot + dot / 2f, r, paint);
                        }
                    }
                }
            }
            x += PixelFont.advance(ch) * dot;
        }
    }
}
