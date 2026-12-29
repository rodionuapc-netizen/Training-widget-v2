package com.example.workoutwidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Выпуклая кнопка из точек для виджета: светлая кромка сверху, тёмная снизу
 * и «тень» под кнопкой, чтобы она казалась приподнятой. Не зависит от Android.
 */
final class PixelButton {

    private PixelButton() {
    }

    /** Толстая стрелка вправо из точек; влево — та же, отражённая. */
    static final String[] ARROW = {
            "......#.....",
            "......##....",
            "......###...",
            "###########.",
            "############",
            "###########.",
            "......###...",
            "......##....",
            "......#.....",
    };

    static String[] arrow(boolean left) {
        if (!left) {
            return ARROW;
        }
        String[] out = new String[ARROW.length];
        for (int i = 0; i < ARROW.length; i++) {
            out[i] = new StringBuilder(ARROW[i]).reverse().toString();
        }
        return out;
    }

    /** Точка: центр, радиус и цвет. */
    static final class Dot {
        final float x;
        final float y;
        final float r;
        final int color;

        Dot(float x, float y, float r, int color) {
            this.x = x;
            this.y = y;
            this.r = r;
            this.color = color;
        }
    }

    /** Точки кнопки размером w×h пикселей; density — плотность экрана. */
    static List<Dot> dots(int w, int h, float density) {
        List<Dot> out = new ArrayList<>();
        float step = Math.max(3f, 3f * density);
        float r = step * 0.32f;
        float depth = 2 * step;              // «боковина» под кнопкой, как у клавиши
        float bodyH = h - depth;
        float radius = 12f * density;

        // Боковина: тот же контур, сдвинутый вниз, темнее лицевой части.
        for (float y = step / 2; y < h; y += step) {
            for (float x = step / 2; x < w; x += step) {
                if (inside(x, y - depth, w, bodyH, radius) && !inside(x, y, w, bodyH, radius)) {
                    out.add(new Dot(x, y, r, 0xFF1A1A1E));
                }
            }
        }
        // Лицевая часть: светлая кромка сверху, дальше плавно темнеет книзу.
        for (float y = step / 2; y < bodyH; y += step) {
            float t = y / bodyH;
            for (float x = step / 2; x < w; x += step) {
                if (!inside(x, y, w, bodyH, radius)) {
                    continue;
                }
                int color = !inside(x, y - step, w, bodyH, radius)
                        ? 0xFFB4B4BC
                        : mix(0xFF5A5A62, 0xFF303036, t);
                out.add(new Dot(x, y, r, color));
            }
        }
        return out;
    }

    /** Высота лицевой части: значок ставится по её центру. */
    static int faceHeight(int h, float density) {
        float step = Math.max(3f, 3f * density);
        return Math.round(h - 2 * step);
    }

    private static boolean inside(float x, float y, float w, float h, float rad) {
        if (x < 0 || y < 0 || x > w || y > h) {
            return false;
        }
        float cx = Math.max(rad, Math.min(w - rad, x));
        float cy = Math.max(rad, Math.min(h - rad, y));
        float dx = x - cx;
        float dy = y - cy;
        return dx * dx + dy * dy <= rad * rad;
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
