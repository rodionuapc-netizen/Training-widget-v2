package com.example.workoutwidget;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/** Вкладка «Программы»: тренировки всех дней, строки можно перетаскивать. */
final class ProgramsTab {

    private static final int ROW_HEIGHT_DP = 32;
    private static final int ROW_GAP_DP = 2;

    /** Открыть вкладку «Состав» с выбранным планом. */
    interface Editor {
        void edit(int program);
    }

    private ProgramsTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged,
                              final Editor editor) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);

        int today = Prefs.todayIndex();
        String todayName = Schedule.DAY_NAMES[today].toLowerCase(new Locale("ru"));
        root.addView(Ui.header(c, "ПЛАН ТРЕНИРОВОК", "Программы",
                "Сегодня — " + todayName + ". Чтобы поменять порядок, удерживайте упражнение и перетащите."));

        // Полоска дней недели.
        LinearLayout strip = new LinearLayout(c);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(Ui.dp(c, 17), Ui.dp(c, 18), Ui.dp(c, 17), 0);
        for (int d = 0; d < 7; d++) {
            boolean isToday = d == today;
            TextView cell = Ui.text(c, Schedule.DAY_SHORT[d], 12, isToday ? 0xFF000000 : Ui.GRAY, true);
            cell.setGravity(Gravity.CENTER);
            cell.setBackground(Ui.round(c, isToday ? Ui.GREEN : Ui.SURFACE2, 14, 0, 0));
            LinearLayout.LayoutParams cellParams = Ui.lpMargins(0, Ui.dp(c, 44), Ui.dp(c, 3), 0, Ui.dp(c, 3), 0);
            cellParams.weight = 1f;
            strip.addView(cell, cellParams);
        }
        root.addView(strip);

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(list);

        int[] map = config.map();
        // Сначала сегодняшний день, потом остальные по порядку недели.
        addCard(c, config, onChanged, editor, list, today, map[today], true);
        for (int d = 0; d < 7; d++) {
            if (d != today) {
                addCard(c, config, onChanged, editor, list, d, map[d], false);
            }
        }
        return root;
    }

    private static void addCard(final Context c, final Config config, final Runnable onChanged,
                                final Editor editor, LinearLayout list, int day, final int program, boolean isToday) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 12));
        card.setBackground(Ui.round(c, Ui.SURFACE, 20, isToday ? 0x733DF27A : Ui.LINE, 1));
        list.addView(card, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 10)));

        List<String> ids = config.visibleIds(program);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(head);

        TextView tag = Ui.text(c, Schedule.DAY_SHORT[day], 12, isToday ? 0xFF000000 : 0xFFD9D9DD, true);
        tag.setGravity(Gravity.CENTER);
        tag.setMinWidth(Ui.dp(c, 38));
        tag.setPadding(Ui.dp(c, 8), 0, Ui.dp(c, 8), 0);
        tag.setBackground(Ui.round(c, isToday ? Ui.GREEN : 0xFF1B1B1E, 8, 0, 0));
        head.addView(tag, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 26)));

        PixelLabel title = new PixelLabel(c, Schedule.PROGRAM_LABELS[program], 3, Ui.TEXT);
        head.addView(title, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, Ui.dp(c, 10), 0));
        ((LinearLayout.LayoutParams) title.getLayoutParams()).weight = 1f;

        String metaText = isToday ? "СЕГОДНЯ" : ids.size() + " упр.";
        head.addView(Ui.text(c, metaText, 12, isToday ? Ui.GREEN : Ui.GRAY, true));

        ReorderLayout rows = new ReorderLayout(c);
        card.addView(rows, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 10), 0, 0));

        if (ids.isEmpty()) {
            rows.addView(Ui.text(c, "В плане нет упражнений. Добавьте их кнопкой «Изменить состав».", 13, Ui.GRAY, false));
        }
        for (String id : ids) {
            Catalog.Exercise ex = Catalog.byId(id);
            rows.addView(buildRow(c, config, ex), Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    Ui.dp(c, ROW_HEIGHT_DP), 0, 0, 0, Ui.dp(c, ROW_GAP_DP)));
        }
        rows.setListener(new ReorderLayout.Listener() {
            @Override
            public void onReordered(List<String> idsInOrder) {
                config.reorder(program, idsInOrder);
                onChanged.run();
            }
        });

        TextView edit = Ui.text(c, "Изменить состав  ›", 13, Ui.GREEN, true);
        edit.setGravity(Gravity.CENTER_VERTICAL);
        edit.setMinHeight(Ui.dp(c, 44));
        edit.setClickable(true);
        edit.setFocusable(true);
        edit.setContentDescription("Изменить состав плана " + Schedule.PROGRAM_LABELS[program]);
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editor.edit(program);
            }
        });
        card.addView(edit, Ui.lpMargins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 4), 0, 0));
    }

    private static View buildRow(Context c, Config config, Catalog.Exercise ex) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 8), 0, Ui.dp(c, 10), 0);
        row.setTag(ex.id);

        row.addView(new PixelIconView(c, ex.icon, 18, Ui.TEXT));

        TextView name = Ui.text(c, ex.name, 13, Ui.TEXT, false);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(name, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, Ui.dp(c, 8), 0));
        ((LinearLayout.LayoutParams) name.getLayoutParams()).weight = 1f;

        String detail = config.detail(ex);
        if (!detail.isEmpty()) {
            row.addView(new PixelLabel(c, detail, 2, 0xFFD9D9DD));
        }
        if (ex.editable) {
            row.addView(new GripView(c), Ui.lpMargins(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, 0, 0));
        }
        return row;
    }
}
