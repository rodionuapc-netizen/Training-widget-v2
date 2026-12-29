package com.example.workoutwidget;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Вкладка «План»: вся неделя на одном экране. У каждого дня можно сменить программу,
 * добавить, заменить или убрать упражнение и перетащить упражнения в другом порядке.
 */
final class PlanTab {

    private static final int ROW_HEIGHT_DP = 44;
    private static final int ROW_GAP_DP = 2;

    private PlanTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged,
                              final Runnable rebuild) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.header(c, "ПЛАН ТРЕНИРОВОК", "План",
                "Нажмите на название программы, чтобы поставить на день другую. "
                        + "Удерживайте упражнение, чтобы перетащить."));

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(list);

        int today = Prefs.todayIndex();
        int[] map = config.map();
        addCard(c, config, onChanged, rebuild, list, today, map[today], true);
        for (int d = 0; d < 7; d++) {
            if (d != today) {
                addCard(c, config, onChanged, rebuild, list, d, map[d], false);
            }
        }

        ExercisesTab.addTo(c, config, onChanged, list);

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

    private static void addCard(final Context c, final Config config, final Runnable onChanged,
                                final Runnable rebuild, LinearLayout list, final int day,
                                final int program, boolean isToday) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 6));
        card.setBackground(Ui.round(c, Ui.SURFACE, 20, isToday ? 0x733DF27A : Ui.LINE, 1));
        list.addView(card, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, Ui.dp(c, 10)));

        // Шапка: день, программа (нажать — сменить), «сегодня».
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

        LinearLayout titleBox = new LinearLayout(c);
        titleBox.setOrientation(LinearLayout.HORIZONTAL);
        titleBox.setGravity(Gravity.CENTER_VERTICAL);
        titleBox.setMinimumHeight(Ui.dp(c, 44));
        titleBox.setClickable(true);
        titleBox.setFocusable(true);
        titleBox.setContentDescription(Schedule.DAY_NAMES[day] + ", " + Schedule.PROGRAM_LABELS[program]
                + ". Нажмите, чтобы выбрать другую программу.");
        titleBox.addView(new PixelLabel(c, Schedule.PROGRAM_LABELS[program], 3, Ui.TEXT));
        titleBox.addView(Ui.text(c, "›", 18, Ui.GRAY, true), Ui.lpMargins(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 8), 0, 0, 0));
        titleBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickProgram(c, onChanged, rebuild, day);
            }
        });
        head.addView(titleBox, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, Ui.dp(c, 6), 0));
        ((LinearLayout.LayoutParams) titleBox.getLayoutParams()).weight = 1f;

        if (isToday) {
            head.addView(Ui.text(c, "СЕГОДНЯ", 12, Ui.GREEN, true), Ui.lpMargins(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, Ui.dp(c, 4), 0));
        }

        // Упражнения: перетаскивание, замена, удаление из этого плана.
        List<String> ids = config.visibleIds(program);
        ReorderLayout rows = new ReorderLayout(c);
        card.addView(rows, Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(c, 6), 0, 0));
        if (ids.isEmpty()) {
            rows.addView(Ui.text(c, "В плане нет упражнений.", 13, Ui.GRAY, false));
        }
        for (String id : ids) {
            rows.addView(buildRow(c, config, onChanged, rebuild, program, Catalog.byId(id)),
                    Ui.lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, ROW_HEIGHT_DP),
                            0, 0, 0, Ui.dp(c, ROW_GAP_DP)));
        }
        rows.setListener(new ReorderLayout.Listener() {
            @Override
            public void onReordered(List<String> idsInOrder) {
                config.reorder(program, idsInOrder);
                onChanged.run();
            }
        });

        TextView add = Ui.text(c, "+ Добавить упражнение", 13, Ui.GREEN, true);
        add.setGravity(Gravity.CENTER_VERTICAL);
        add.setMinHeight(Ui.dp(c, 44));
        add.setClickable(true);
        add.setFocusable(true);
        add.setContentDescription("Добавить упражнение в план " + Schedule.PROGRAM_LABELS[program]);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickExercise(c, config, onChanged, rebuild, program, null);
            }
        });
        card.addView(add, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static View buildRow(final Context c, final Config config, final Runnable onChanged,
                                 final Runnable rebuild, final int program, final Catalog.Exercise ex) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 4), 0, 0, 0);
        row.setTag(ex.id);

        row.addView(new PixelIconView(c, ex.icon, 18, Ui.TEXT));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(c, ex.name, 13, Ui.TEXT, false);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(name);
        String detail = config.detail(ex);
        if (!detail.isEmpty()) {
            texts.addView(Ui.text(c, detail, 11, Ui.GRAY, false));
        }
        row.addView(texts, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 10), 0, Ui.dp(c, 4), 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1f;

        TextView swap = iconButton(c, "⇄", Ui.TEXT, "Заменить: " + ex.name);
        swap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickExercise(c, config, onChanged, rebuild, program, ex.id);
            }
        });
        row.addView(swap, Ui.lp(Ui.dp(c, 40), Ui.dp(c, 40)));

        TextView remove = iconButton(c, "✕", Ui.DANGER, "Убрать из плана: " + ex.name);
        remove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                config.removeFromProgram(program, ex.id);
                onChanged.run();
                rebuild.run();
            }
        });
        row.addView(remove, Ui.lp(Ui.dp(c, 40), Ui.dp(c, 40)));
        return row;
    }

    private static TextView iconButton(Context c, String label, int color, String description) {
        TextView b = Ui.text(c, label, 16, color, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(c, Color.TRANSPARENT, 20, 0, 0));
        b.setClickable(true);
        b.setFocusable(true);
        b.setContentDescription(description);
        return b;
    }

    /** Выбор программы на день. Если она стояла в другой день, дни меняются местами. */
    private static void pickProgram(final Context c, final Runnable onChanged, final Runnable rebuild,
                                    final int day) {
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

    /** Список упражнений, которых нет в плане: добавить или поставить вместо {@code replacing}. */
    private static void pickExercise(final Context c, final Config config, final Runnable onChanged,
                                     final Runnable rebuild, final int program, final String replacing) {
        final List<Catalog.Exercise> options = new ArrayList<>();
        for (Catalog.Exercise ex : Catalog.EXERCISES) {
            if (!config.isRemoved(ex.id) && !config.inProgram(program, ex.id)) {
                options.add(ex);
            }
        }
        String title = replacing == null
                ? "Добавить в «" + Schedule.PROGRAM_LABELS[program] + "»"
                : "Заменить «" + Catalog.byId(replacing).name + "»";
        AlertDialog.Builder b = new AlertDialog.Builder(c).setTitle(title).setNegativeButton("Отмена", null);
        if (options.isEmpty()) {
            b.setMessage("Все упражнения уже в этом плане.");
        } else {
            CharSequence[] labels = new CharSequence[options.size()];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = options.get(i).name;
            }
            b.setItems(labels, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String id = options.get(which).id;
                    if (replacing == null) {
                        config.addToProgram(program, id);
                    } else {
                        config.replaceInProgram(program, replacing, id);
                    }
                    onChanged.run();
                    rebuild.run();
                }
            });
        }
        b.show();
    }
}
