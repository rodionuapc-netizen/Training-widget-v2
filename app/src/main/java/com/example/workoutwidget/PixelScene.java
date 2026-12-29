package com.example.workoutwidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Раскладывает план одного дня в набор точек. Не зависит от Android,
 * поэтому раскладку можно проверить обычной Java.
 */
final class PixelScene {

    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFF8C8C8C;
    static final int DIM = 0xFF4A4A4A;
    static final int RED = 0xFFD71921;
    /** Цвет «тренировка выполнена»: яркий зелёный, как символы в «Матрице». */
    static final int GREEN = 0xFF3DF27A;
    static final int GREEN_DIM = 0xFF1F9E4F;

    static final class Dot {
        int x;
        int y;
        final int size;
        final int color;

        Dot(int x, int y, int size, int color) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.color = color;
        }
    }

    final List<Dot> dots = new ArrayList<>();
    int dotSize;
    int contentHeight;
    boolean overflow;

    private PixelScene() {
    }

    /**
     * Рисует день недели {@code day} с программой {@code program}.
     * Размер точки подбирается так, чтобы помещалась любая программа:
     * тогда вид виджета не «прыгает» от дня к дню и после перестановок.
     */
    static PixelScene build(int day, int program, int widthPx, int heightPx,
                            float density, boolean done, Config config) {
        return build(day, program, widthPx, heightPx, density, done, config, 0, 0, 0);
    }

    /**
     * То же, но нижние углы заняты кнопками: слева шириной {@code leftW}, справа {@code cornerW},
     * оба высотой {@code cornerH}. Строки, которые доходят до углов, идут между кнопками,
     * остальные — на всю ширину.
     */
    static PixelScene build(int day, int program, int widthPx, int heightPx, float density,
                            boolean done, Config config, int leftW, int cornerW, int cornerH) {
        List<List<Schedule.Item>> items = new ArrayList<>();
        for (int k = 0; k < 7; k++) {
            items.add(config.items(k));
        }
        int start = Math.max(2, Math.round(2.0f * density));
        for (int d = start; d >= 2; d--) {
            boolean allFit = true;
            for (int k = 0; k < 7 && allFit; k++) {
                allFit = layout(k, k, items, widthPx, heightPx, d, false, false, leftW, cornerW, cornerH) != null;
            }
            if (allFit) {
                return layout(day, program, items, widthPx, heightPx, d, false, done, leftW, cornerW, cornerH);
            }
        }
        return layout(day, program, items, widthPx, heightPx, 2, true, done, leftW, cornerW, cornerH);
    }

    private static PixelScene layout(int day, int program, List<List<Schedule.Item>> allItems,
                                     int w, int h, int d, boolean force, boolean done,
                                     int leftW, int cornerW, int cornerH) {
        PixelScene s = new PixelScene();
        s.dotSize = d;
        int mainColor = done ? GREEN : WHITE;
        int subColor = done ? GREEN_DIM : GRAY;
        int accent = done ? GREEN : RED;
        int pad = 8 * d;
        int top = 5 * d;
        int big = d + d / 2;
        int y = top;

        // Шапка в одну строку: точка-акцент, день недели, справа от него крупнее название
        // тренировки, у правого края неделя из 7 точек. Низ букв на одной линии.
        String dayName = Schedule.DAY_NAMES[day];
        String focus = Schedule.FOCUS[program];
        int pitch = 4 * d;
        int weekX = w - pad - (7 * pitch - 2 * d);
        int nameX = pad + 5 * d;
        int focusX = nameX + textWidth(dayName, d) + 7 * d;
        // Длинное название, которое не влезает крупным, пишется обычным размером, но белым.
        int fs = focusX + textWidth(focus, big) + 3 * d <= weekX ? big : d;
        if (focusX + textWidth(focus, fs) + 3 * d > weekX && !force) {
            return null;
        }
        int lineH = 7 * big;
        int dayY = y + lineH - 7 * d;
        s.dots.add(new Dot(pad, dayY + 2 * d, 3 * d, accent));
        s.text(dayName, nameX, dayY, d, subColor);
        s.text(focus, focusX, y + lineH - 7 * fs, fs, mainColor);
        for (int i = 0; i < 7; i++) {
            s.dots.add(new Dot(weekX + i * pitch, dayY + (5 * d) / 2, 2 * d, i == day ? accent : DIM));
        }
        y += lineH + 11 * d;

        // Пункты плана: иконка слева, текст справа с переносом по словам.
        int cornerTop = h - cornerH;
        boolean corners = cornerH > 0 && (leftW > 0 || cornerW > 0);
        for (Schedule.Item item : allItems.get(program)) {
            // Пункт, который начинается на уровне кнопок, целиком сдвигается вправо от левой кнопки.
            boolean startsLow = corners && y + 9 * d > cornerTop;
            int iconX = startsLow ? Math.max(pad, leftW) : pad;
            int itemTextX = iconX + 12 * d;
            int fullW = w - pad - itemTextX;
            int lowX = Math.max(itemTextX, leftW);
            int lowW = Math.max(6 * d, w - Math.max(pad, cornerW) - lowX);
            // Первая строка пункта, которая заходит на уровень кнопок.
            int narrowFrom = Integer.MAX_VALUE;
            if (corners) {
                narrowFrom = 0;
                while (y + d + narrowFrom * 10 * d + 7 * d <= cornerTop) {
                    narrowFrom++;
                }
            }
            List<String> lines = wrap(item.text, fullW, lowW, narrowFrom, d);
            for (int k = 0; k < lines.size(); k++) {
                int limit = k >= narrowFrom ? lowW : fullW;
                if (textWidth(lines.get(k), d) > limit && !force) {
                    return null;
                }
            }
            s.icon(item.icon, iconX, y, d, mainColor);
            for (int k = 0; k < lines.size(); k++) {
                s.text(lines.get(k), k >= narrowFrom ? lowX : itemTextX, y + d + k * 10 * d, d, mainColor);
            }
            int itemH = Math.max(9 * d, (lines.size() * 10 - 2) * d);
            y += itemH + 3 * d;
        }

        // День недели прижат к верху, содержимое начинается на одной и той же высоте.
        int needed = y - 3 * d + top;
        s.contentHeight = needed;
        if (needed > h) {
            if (!force) {
                return null;
            }
            s.overflow = true;
        }
        return s;
    }

    private void icon(int id, int x, int y, int d, int color) {
        String[] rows = PixelIcons.get(id);
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') {
                    dots.add(new Dot(x + c * d, y + r * d, d, color));
                }
            }
        }
    }

    private void text(String text, int x, int y, int d, int color) {
        int cx = x;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            String[] g = PixelFont.glyph(ch);
            if (g != null) {
                for (int r = 0; r < g.length; r++) {
                    for (int c = 0; c < g[r].length(); c++) {
                        if (g[r].charAt(c) == '#') {
                            dots.add(new Dot(cx + c * d, y + r * d, d, color));
                        }
                    }
                }
            }
            cx += PixelFont.advance(ch) * d;
        }
    }

    static int textWidth(String text, int d) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += PixelFont.advance(text.charAt(i)) * d;
        }
        return Math.max(0, w - d);
    }

    /** Перенос по словам; тире «—» остаётся в конце строки, а не переходит в начало следующей. */
    static List<String> wrap(String text, int maxWidth, int d) {
        return wrap(text, maxWidth, maxWidth, Integer.MAX_VALUE, d);
    }

    /** Перенос, где строки начиная с {@code narrowFrom} должны уместиться в {@code narrowWidth}. */
    static List<String> wrap(String text, int fullWidth, int narrowWidth, int narrowFrom, int d) {
        List<String> lines = new ArrayList<>();
        String cur = "";
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            int maxWidth = lines.size() >= narrowFrom ? narrowWidth : fullWidth;
            if (word.equals("—") && !cur.isEmpty() && textWidth(cur + " " + word, d) <= maxWidth) {
                cur = cur + " " + word;
                continue;
            }
            String cand = cur.isEmpty() ? word : cur + " " + word;
            if (cur.isEmpty() || textWidth(cand, d) <= maxWidth) {
                cur = cand;
            } else {
                lines.add(cur);
                cur = word;
            }
        }
        if (!cur.isEmpty()) {
            lines.add(cur);
        }
        return lines;
    }
}
