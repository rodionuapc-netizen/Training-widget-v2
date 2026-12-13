package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Маленький «захват» из шести точек: подсказка, что строку можно перетащить. */
final class GripView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int dot;
    private final int gap;

    GripView(Context context) {
        super(context);
        dot = Math.max(2, Ui.dp(context, 2));
        gap = Math.max(2, Ui.dp(context, 2));
        paint.setColor(Ui.DIM);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(dot * 2 + gap, dot * 3 + gap * 2);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = dot / 2f;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                canvas.drawCircle(col * (dot + gap) + r, row * (dot + gap) + r, r, paint);
            }
        }
    }
}
