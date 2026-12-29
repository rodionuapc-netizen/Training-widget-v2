package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Вкладка «Состав»: выбрать план и собрать его из общего списка упражнений —
 * добавить, убрать из плана или заменить одно упражнение другим.
 */
final class ComposeTab {

    /** Что выбрано на вкладке: план и упражнение, которое сейчас заменяют (или null). */
    static final class State {
        int program;
        String replacing;
    }

    private ComposeTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged,
                              final Runnable rebuild, final State st) {
        if (st.program < 0 || st.program > 6) {
            st.program = 0;
        }
        final int program = st.program;
        List<String> inPlan = config.visibleIds(program);
        if (st.replacing != null && !inPlan.contains(st.replacing)) {
            st.replacing = null;
        }

        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.header(c, "СОСТАВ ПЛАНА", "Состав",
                "Выберите план. Добавляйте упражнения из общего списка, убирайте и заменяйте их. "
                        + "Порядок меняется перетаскиванием на вкладке «Программы»."));

        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(body);

        // Выбор плана: сетка в две колонки.
        int[] map = config.map();
        LinearLayout gridRow = null;
        for (int p = 0; p < 7; p++) {
            if (p % 2 == 0) {
                gridRow = new LinearLayout(c);
                gridRow.setOrientation(LinearLayout.HORIZONTAL);
                body.addView(gridRow, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 8)));
            }
            final int target = p;
            boolean on = p == program;
            String label = Schedule.DAY_SHORT[dayOf(map, p)] + " · " + Schedule.PROGRAM_LABELS[p];
            TextView chip = Ui.pill(c, label, on ? 0xFF000000 : 0xFFD9D9DD,
                    on ? Ui.round(c, Ui.GREEN, 22, 0, 0) : Ui.round(c, Ui.SURFACE2, 22, Ui.LINE, 1));
            chip.setSingleLine(true);
            chip.setEllipsize(TextUtils.TruncateAt.END);
            chip.setPadding(Ui.dp(c, 10), 0, Ui.dp(c, 10), 0);
            chip.setContentDescription("План " + Schedule.PROGRAM_LABELS[p] + (on ? ", выбран" : ""));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    st.program = target;
                    st.replacing = null;
                    rebuild.run();
                }
            });
            LinearLayout.LayoutParams params = Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT,
                    p % 2 == 0 ? 0 : Ui.dp(c, 4), 0, p % 2 == 0 ? Ui.dp(c, 4) : 0, 0);
            params.weight = 1f;
            gridRow.addView(chip, params);
        }
        // Нечётное число планов: пустая ячейка, чтобы последняя кнопка была той же ширины.
        View filler = new View(c);
        LinearLayout.LayoutParams fillerParams = Ui.lpMargins(0, 1, Ui.dp(c, 4), 0, 0, 0);
        fillerParams.weight = 1f;
        gridRow.addView(filler, fillerParams);

        // Что сейчас в плане.
        body.addView(section(c, "В ПЛАНЕ «" + Schedule.PROGRAM_LABELS[program].toUpperCase() + "»"));
        if (inPlan.isEmpty()) {
            body.addView(Ui.text(c, "В плане пока нет упражнений. Добавьте их из списка ниже.", 14, Ui.GRAY, false));
        }
        for (final String id : inPlan) {
            final Catalog.Exercise ex = Catalog.byId(id);
            boolean isReplacing = id.equals(st.replacing);

            LinearLayout row = row(c, config, ex, isReplacing);

            TextView replace = Ui.pill(c, isReplacing ? "Отмена" : "Заменить", isReplacing ? Ui.GREEN : 0xFFD9D9DD,
                    Ui.round(c, Color.TRANSPARENT, 22, isReplacing ? Ui.GREEN_LINE : Ui.DIM, 1));
            replace.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 12), 0);
            replace.setContentDescription((isReplacing ? "Отменить замену: " : "Заменить: ") + ex.name);
            replace.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    st.replacing = id.equals(st.replacing) ? null : id;
                    rebuild.run();
                }
            });
            row.addView(replace);

            TextView remove = Ui.pill(c, "✕", Ui.DANGER, Ui.round(c, Color.TRANSPARENT, 22, 0x66FF8A8F, 1));
            remove.setPadding(0, 0, 0, 0);
            remove.setMinWidth(Ui.dp(c, 44));
            remove.setContentDescription("Убрать из плана: " + ex.name);
            remove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    config.removeFromProgram(program, id);
                    if (id.equals(st.replacing)) {
                        st.replacing = null;
                    }
                    onChanged.run();
                    rebuild.run();
                }
            });
            row.addView(remove, Ui.lpMargins(Ui.dp(c, 44), ViewGroup.LayoutParams.WRAP_CONTENT,
                    Ui.dp(c, 6), 0, 0, 0));

            body.addView(row, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 8)));
        }

        // Общий список: чем дополнить план или чем заменить выбранное упражнение.
        final String replacing = st.replacing;
        String title = replacing == null ? "ДОБАВИТЬ В ПЛАН"
                : "ЧЕМ ЗАМЕНИТЬ «" + Catalog.byId(replacing).name.toUpperCase() + "»";
        body.addView(section(c, title));

        boolean any = false;
        boolean hidden = false;
        for (final Catalog.Exercise ex : Catalog.EXERCISES) {
            if (config.isRemoved(ex.id)) {
                hidden = true;
                continue;
            }
            if (inPlan.contains(ex.id)) {
                continue;
            }
            any = true;
            LinearLayout row = row(c, config, ex, false);
            TextView action = Ui.pill(c, replacing == null ? "+ Добавить" : "Выбрать", Ui.GREEN,
                    Ui.round(c, Color.TRANSPARENT, 22, Ui.GREEN_LINE, 1));
            action.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 12), 0);
            action.setContentDescription(replacing == null
                    ? "Добавить в план: " + ex.name
                    : "Заменить на: " + ex.name);
            action.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (replacing == null) {
                        config.addToProgram(program, ex.id);
                    } else {
                        config.replaceInProgram(program, replacing, ex.id);
                        st.replacing = null;
                    }
                    onChanged.run();
                    rebuild.run();
                }
            });
            row.addView(action);
            body.addView(row, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 8)));
        }
        if (!any) {
            body.addView(Ui.text(c, "Все упражнения уже в этом плане.", 14, Ui.GRAY, false));
        }
        if (hidden) {
            body.addView(Ui.text(c, "Упражнения, убранные из всех тренировок, возвращаются на вкладке «Упражнения».",
                    12, Ui.GRAY, false), Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 8), 0, 0));
        }
        return root;
    }

    private static int dayOf(int[] map, int program) {
        for (int d = 0; d < map.length; d++) {
            if (map[d] == program) {
                return d;
            }
        }
        return program;
    }

    private static TextView section(Context c, String title) {
        TextView t = Ui.text(c, title, 11, Ui.GRAY, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(0, Ui.dp(c, 18), 0, Ui.dp(c, 10));
        return t;
    }

    /** Строка упражнения: иконка, название и подпись счётчиков. Кнопки добавляются справа. */
    private static LinearLayout row(Context c, Config config, Catalog.Exercise ex, boolean highlight) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(c, 60));
        row.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 8), Ui.dp(c, 8));
        row.setBackground(Ui.round(c, Ui.SURFACE, 18, highlight ? Ui.GREEN_LINE : Ui.LINE, 1));

        FrameLayout iconBox = new FrameLayout(c);
        iconBox.setBackground(Ui.round(c, Ui.SURFACE2, 10, 0, 0));
        iconBox.addView(new PixelIconView(c, ex.icon, 18, Ui.TEXT), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        row.addView(iconBox, Ui.lp(Ui.dp(c, 36), Ui.dp(c, 36)));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(c, ex.name, 14, Ui.TEXT, true));
        String detail = config.detail(ex);
        if (!detail.isEmpty()) {
            texts.addView(Ui.text(c, detail, 12, Ui.GRAY, false), Ui.lpMargins(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, 0));
        }
        row.addView(texts, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, Ui.dp(c, 8), 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1f;
        return row;
    }
}
