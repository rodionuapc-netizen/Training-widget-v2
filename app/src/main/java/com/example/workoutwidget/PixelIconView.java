package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Пиксельная иконка 9×9, нарисованная точками. */
final class PixelIconView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] rows;
    private final int dot;

    PixelIconView(Context context, int icon, int sizeDp, int color) {
        super(context);
        rows = PixelIcons.get(icon);
        dot = Math.max(2, Ui.dp(context, sizeDp) / PixelIcons.SIZE);
        paint.setColor(color);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int s = dot * PixelIcons.SIZE;
        setMeasuredDimension(s, s);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = dot * 0.46f;
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    canvas.drawCircle(col * dot + dot / 2f, row * dot + dot / 2f, r, paint);
                }
            }
        }
    }
}
