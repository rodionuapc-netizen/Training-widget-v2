package com.example.workoutwidget;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Вкладка «Неделя»: какая программа стоит в какой день. */
final class WeekTab {

    private WeekTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged,
                              final Runnable rebuild) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.header(c, "ПЛАН НА НЕДЕЛЮ", "Неделя",
                "Нажмите на день и выберите программу. Если она уже стоит в другой день, дни поменяются местами."));

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(list);

        int today = Prefs.todayIndex();
        int[] map = config.map();
        for (int d = 0; d < 7; d++) {
            final int day = d;
            boolean isToday = d == today;

            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(Ui.dp(c, 60));
            row.setPadding(Ui.dp(c, 16), Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8));
            row.setBackground(Ui.round(c, Ui.SURFACE, 20, isToday ? 0x733DF27A : Ui.LINE, 1));
            row.setClickable(true);
            row.setFocusable(true);
            row.setContentDescription(Schedule.DAY_NAMES[d] + ", " + Schedule.PROGRAM_LABELS[map[d]]
                    + ". Нажмите, чтобы выбрать другую программу.");

            LinearLayout left = new LinearLayout(c);
            left.setOrientation(LinearLayout.VERTICAL);
            left.addView(Ui.text(c, Schedule.DAY_NAMES[d], 15, Ui.TEXT, true));
            if (isToday) {
                left.addView(Ui.text(c, "СЕГОДНЯ", 11, Ui.GREEN, true), Ui.lpMargins(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, 0));
            }
            row.addView(left, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView pill = Ui.text(c, Schedule.PROGRAM_LABELS[map[d]] + "  ›", 13, 0xFFD9D9DD, true);
            pill.setGravity(Gravity.CENTER);
            pill.setMinHeight(Ui.dp(c, 44));
            pill.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
            pill.setBackground(Ui.round(c, Ui.SURFACE2, 22, 0, 0));
            row.addView(pill);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pick(c, config, onChanged, rebuild, day);
                }
            });
            list.addView(row, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 8)));
        }

        // Кнопки приложений внизу виджета.
        TextView appsTitle = Ui.text(c, "Кнопки на виджете", 15, Ui.TEXT, true);
        list.addView(appsTitle, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 12), 0, 0));
        TextView appsNote = Ui.text(c, "Две плоские кнопки внизу виджета: нажатие открывает выбранное приложение. Выключите обе, и полоса исчезнет.",
                12, Ui.GRAY, false);
        list.addView(appsNote, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 2), 0, Ui.dp(c, 10)));
        for (int s = 0; s < 2; s++) {
            final int slot = s;
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(Ui.dp(c, 60));
            row.setPadding(Ui.dp(c, 16), Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8));
            row.setBackground(Ui.round(c, Ui.SURFACE, 20, Ui.LINE, 1));
            row.setClickable(true);
            row.setFocusable(true);
            String current = ShortcutPicker.label(c, config.shortcut(slot));
            row.setContentDescription("Кнопка " + (slot + 1) + ": " + current + ". Нажмите, чтобы выбрать приложение.");
            row.addView(Ui.text(c, "Кнопка " + (slot + 1), 15, Ui.TEXT, true), Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView pill = Ui.text(c, current + "  ›", 13, 0xFFD9D9DD, true);
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pill.setMaxWidth(Ui.dp(c, 200));
            pill.setMinHeight(Ui.dp(c, 44));
            pill.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
            pill.setBackground(Ui.round(c, Ui.SURFACE2, 22, 0, 0));
            row.addView(pill);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ShortcutPicker.pick(c, config, slot, new Runnable() {
                        @Override
                        public void run() {
                            onChanged.run();
                            rebuild.run();
                        }
                    });
                }
            });
            list.addView(row, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 8)));
        }

        TextView reset = Ui.pill(c, "Вернуть стандартный план", Ui.TEXT,
                Ui.round(c, Color.TRANSPARENT, 22, Ui.DIM, 1));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(c)
                        .setTitle("Вернуть стандартный план?")
                        .setMessage("Дни, порядок упражнений, подходы, повторы и убранные упражнения "
                                + "вернутся к исходным.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Вернуть", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                Prefs.reset(c);
                                onChanged.run();
                                rebuild.run();
                            }
                        })
                        .show();
            }
        });
        list.addView(reset, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 8), 0, 0));
        return root;
    }

    private static void pick(final Context c, final Config config, final Runnable onChanged,
                             final Runnable rebuild, final int day) {
        new AlertDialog.Builder(c)
                .setTitle(Schedule.DAY_NAMES[day])
                .setItems(Schedule.PROGRAM_LABELS, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.assign(c, day, which);
                        onChanged.run();
                        rebuild.run();
                    }
                })
                .show();
    }
}
