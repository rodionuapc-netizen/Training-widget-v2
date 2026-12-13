package com.example.workoutwidget;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Вертикальный список строк одной высоты. Строку можно удержать, а затем перетащить
 * на новое место. У каждой строки в tag лежит её идентификатор.
 */
final class ReorderLayout extends LinearLayout {

    interface Listener {
        void onReordered(List<String> idsInOrder);
    }

    private final int slop;
    private final int holdMillis;
    private Listener listener;

    private float downX;
    private float downY;
    private View pressed;
    private boolean dragging;
    private int startIndex;
    private int currentIndex;
    private int pitch;
    private android.graphics.drawable.Drawable savedBackground;

    private final Runnable beginDrag = new Runnable() {
        @Override
        public void run() {
            begin();
        }
    };

    ReorderLayout(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        ViewConfiguration vc = ViewConfiguration.get(context);
        slop = vc.getScaledTouchSlop();
        holdMillis = ViewConfiguration.getLongPressTimeout();
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    private View rowAt(float y) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (y < v.getBottom() + Ui.dp(getContext(), 2)) {
                return v;
            }
        }
        return null;
    }

    private void begin() {
        if (pressed == null || getChildCount() < 2) {
            return;
        }
        dragging = true;
        startIndex = indexOfChild(pressed);
        currentIndex = startIndex;
        pitch = getChildAt(1).getTop() - getChildAt(0).getTop();
        if (pitch <= 0) {
            pitch = pressed.getHeight();
        }
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        savedBackground = pressed.getBackground();
        pressed.setBackground(Ui.round(getContext(), 0xFF1E1E22, 10, Ui.GREEN_LINE, 1));
        pressed.setTranslationZ(Ui.dp(getContext(), 8));
        pressed.setScaleX(1.02f);
        pressed.setScaleY(1.02f);
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    }

    private void finish() {
        removeCallbacks(beginDrag);
        if (dragging && pressed != null) {
            pressed.setTranslationY(0);
            pressed.setTranslationZ(0);
            pressed.setScaleX(1f);
            pressed.setScaleY(1f);
            pressed.setBackground(savedBackground);
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < getChildCount(); i++) {
                Object tag = getChildAt(i).getTag();
                if (tag instanceof String) {
                    ids.add((String) tag);
                }
            }
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            if (listener != null && startIndex != currentIndex) {
                listener.onReordered(ids);
            }
        }
        dragging = false;
        pressed = null;
        savedBackground = null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                pressed = rowAt(downY);
                dragging = false;
                removeCallbacks(beginDrag);
                postDelayed(beginDrag, holdMillis);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) {
                    if (Math.abs(ev.getY() - downY) > slop || Math.abs(ev.getX() - downX) > slop) {
                        removeCallbacks(beginDrag);
                    }
                    return true;
                }
                int count = getChildCount();
                float dy = ev.getY() - downY;
                float minDy = -startIndex * (float) pitch;
                float maxDy = (count - 1 - startIndex) * (float) pitch;
                dy = Math.max(minDy, Math.min(maxDy, dy));
                int target = Math.round(startIndex + dy / pitch);
                target = Math.max(0, Math.min(count - 1, target));
                if (target != currentIndex) {
                    LayoutParams params = (LayoutParams) pressed.getLayoutParams();
                    removeView(pressed);
                    addView(pressed, target, params);
                    currentIndex = target;
                }
                pressed.setTranslationY(dy + (startIndex - currentIndex) * (float) pitch);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                finish();
                return true;
            default:
                return true;
        }
    }
}
