package com.example.workoutwidget;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Вкладка «Упражнения»: подходы, повторы, минуты и кнопка «Убрать из тренировок». */
final class ExercisesTab {

    private ExercisesTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.header(c, "ВСЕ УПРАЖНЕНИЯ", "Упражнения",
                "Подходы и повторы меняются сразу во всех программах, где есть упражнение. "
                        + "«Убрать из тренировок» прячет его из всех программ. "
                        + "Состав отдельного плана меняется на вкладке «Состав»."));

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(list);

        for (Catalog.Exercise ex : Catalog.EXERCISES) {
            if (!ex.editable) {
                continue;
            }
            FrameLayout holder = new FrameLayout(c);
            list.addView(holder, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 10)));
            bind(c, config, onChanged, holder, ex);
        }
        return root;
    }

    /** Перерисовывает одну карточку на месте, чтобы список не прыгал. */
    private static void bind(final Context c, final Config config, final Runnable onChanged,
                             final FrameLayout holder, final Catalog.Exercise ex) {
        holder.removeAllViews();
        final Runnable rebuild = new Runnable() {
            @Override
            public void run() {
                bind(c, config, onChanged, holder, ex);
            }
        };
        if (config.isRemoved(ex.id)) {
            holder.addView(removedRow(c, config, onChanged, ex, rebuild));
        } else {
            holder.addView(card(c, config, onChanged, ex, rebuild));
        }
    }

    private static View removedRow(final Context c, final Config config, final Runnable onChanged,
                                   final Catalog.Exercise ex, final Runnable rebuild) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(c, 64));
        row.setPadding(Ui.dp(c, 16), Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10));
        row.setBackground(Ui.dashed(c, 20, 0xFF33333A));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(c, ex.name, 14, Ui.GRAY, false);
        name.setPaintFlags(name.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        texts.addView(name);
        TextView note = Ui.text(c, "Убрано из всех программ", 12, Ui.GRAY, false);
        texts.addView(note, Ui.lpMargins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, 0));
        row.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView restore = Ui.pill(c, "Вернуть", Ui.GREEN, Ui.round(c, Color.TRANSPARENT, 22, Ui.GREEN_LINE, 1));
        restore.setContentDescription("Вернуть в тренировки: " + ex.name);
        restore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.setRemoved(ex.id, false);
                onChanged.run();
                rebuild.run();
            }
        });
        row.addView(restore);
        return row;
    }

    private static View card(final Context c, final Config config, final Runnable onChanged,
                             final Catalog.Exercise ex, final Runnable rebuild) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 4));
        card.setBackground(Ui.round(c, Ui.SURFACE, 20, Ui.LINE, 1));

        // Шапка: иконка, название, в каких днях стоит.
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(head);

        FrameLayout iconBox = new FrameLayout(c);
        iconBox.setBackground(Ui.round(c, Ui.SURFACE2, 12, 0, 0));
        PixelIconView icon = new PixelIconView(c, ex.icon, 22, Ui.TEXT);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        iconBox.addView(icon, iconParams);
        head.addView(iconBox, Ui.lp(Ui.dp(c, 40), Ui.dp(c, 40)));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(c, ex.name, 15, Ui.TEXT, true));
        texts.addView(Ui.text(c, config.usedDays(ex.id), 12, Ui.GRAY, false), Ui.lpMargins(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, 0));
        head.addView(texts, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 12), 0, Ui.dp(c, 8), 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1f;

        // Счётчики.
        int[] present = new int[Catalog.KINDS];
        int presentCount = 0;
        for (int kind = 0; kind < Catalog.KINDS; kind++) {
            if (config.counter(ex, kind) != null) {
                present[presentCount++] = kind;
            }
        }
        int addKind = config.nextAddable(ex);

        if (presentCount == 0 && addKind >= 0) {
            head.addView(addPill(c, config, onChanged, ex, addKind, rebuild));
        }
        if (presentCount > 0) {
            LinearLayout counters = new LinearLayout(c);
            counters.setOrientation(LinearLayout.HORIZONTAL);
            counters.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(counters, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 12), 0, 0));
            for (int i = 0; i < presentCount; i++) {
                counters.addView(stepper(c, config, onChanged, ex, present[i], rebuild),
                        Ui.lpMargins(0, Ui.dp(c, 52), 0, 0, Ui.dp(c, 10), 0));
                ((LinearLayout.LayoutParams) counters.getChildAt(i).getLayoutParams()).weight = 1f;
            }
            if (addKind >= 0) {
                counters.addView(addPill(c, config, onChanged, ex, addKind, rebuild));
            }
        }

        // Подвал: убрать упражнение из всех программ.
        View divider = new View(c);
        divider.setBackgroundColor(0xFF1E1E22);
        card.addView(divider, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 1),
                -Ui.dp(c, 12), Ui.dp(c, 10), -Ui.dp(c, 12), 0));

        LinearLayout remove = new LinearLayout(c);
        remove.setOrientation(LinearLayout.HORIZONTAL);
        remove.setGravity(Gravity.CENTER_VERTICAL);
        remove.setMinimumHeight(Ui.dp(c, 44));
        remove.setClickable(true);
        remove.setFocusable(true);
        remove.setContentDescription("Убрать из тренировок: " + ex.name);
        remove.addView(new PixelIconView(c, PixelIcons.TRASH, 16, Ui.DANGER));
        remove.addView(Ui.text(c, "Убрать из тренировок", 13, Ui.DANGER, true), Ui.lpMargins(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 8), 0, 0, 0));
        remove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.setRemoved(ex.id, true);
                onChanged.run();
                rebuild.run();
            }
        });
        card.addView(remove, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private static View addPill(Context c, final Config config, final Runnable onChanged,
                                final Catalog.Exercise ex, final int kind, final Runnable rebuild) {
        TextView pill = Ui.pill(c, Catalog.ADD_LABELS[kind], 0xFFD9D9DD, Ui.dashed(c, 22, Ui.DIM));
        pill.setTextSize(12.5f);
        pill.setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 14), 0);
        pill.setContentDescription(Catalog.ADD_LABELS[kind].substring(2) + ": добавить для «" + ex.name + "»");
        pill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.addCounter(ex, kind);
                onChanged.run();
                rebuild.run();
            }
        });
        return pill;
    }

    /** Счётчик с кнопками «минус» и «плюс». */
    private static View stepper(final Context c, final Config config, final Runnable onChanged,
                                final Catalog.Exercise ex, final int kind, final Runnable rebuild) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        box.setBackground(Ui.round(c, Ui.SURFACE2, 26, 0, 0));

        final String unit = Catalog.KIND_UNITS[kind];
        final PixelLabel value = new PixelLabel(c, Config.range(config.counter(ex, kind)), 3, Ui.TEXT);

        TextView minus = roundButton(c, "−", "Уменьшить: " + unit);
        TextView plus = roundButton(c, "+", "Увеличить: " + unit);

        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (config.bump(ex, kind, -1)) {
                    onChanged.run();
                    if (config.counter(ex, kind) == null) {
                        rebuild.run();
                    } else {
                        value.setText(Config.range(config.counter(ex, kind)));
                    }
                }
            }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (config.bump(ex, kind, 1)) {
                    onChanged.run();
                    value.setText(Config.range(config.counter(ex, kind)));
                }
            }
        });

        box.addView(minus, Ui.lp(Ui.dp(c, 44), Ui.dp(c, 44)));

        LinearLayout middle = new LinearLayout(c);
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setGravity(Gravity.CENTER);
        middle.addView(value);
        TextView unitView = Ui.text(c, unit, 10.5f, Ui.GRAY, false);
        unitView.setGravity(Gravity.CENTER);
        middle.addView(unitView, Ui.lpMargins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, 0));
        box.addView(middle, Ui.lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        box.addView(plus, Ui.lp(Ui.dp(c, 44), Ui.dp(c, 44)));
        return box;
    }

    private static TextView roundButton(Context c, String label, String description) {
        TextView b = Ui.text(c, label, 22, Ui.TEXT, false);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(c, Ui.SURFACE3, 22, 0, 0));
        b.setClickable(true);
        b.setFocusable(true);
        b.setContentDescription(description);
        return b;
    }
}
