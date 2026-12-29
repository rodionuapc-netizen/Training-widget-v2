package com.example.workoutwidget;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Вкладка «Кнопка»: какие приложения открывают кнопки в правом нижнем углу виджета. */
final class ButtonsTab {

    private ButtonsTab() {
    }

    static LinearLayout build(final Context c, final Config config, final Runnable onChanged,
                              final Runnable rebuild) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Ui.header(c, "КНОПКИ НА ВИДЖЕТЕ", "Кнопка",
                "Кнопки в правом нижнем углу виджета открывают выбранные приложения. "
                        + "Их может быть до трёх, лишние выключите."));

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 16));
        root.addView(list);

        for (int s = 0; s < Config.APP_SLOTS; s++) {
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

        return root;
    }
}
