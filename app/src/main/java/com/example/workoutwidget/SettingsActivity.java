package com.example.workoutwidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Экран «План на неделю»: для каждого дня можно выбрать программу тренировки.
 * Открывается с иконки приложения и из настроек виджета (долгое нажатие на виджет,
 * если лаунчер показывает такую кнопку).
 */
public class SettingsActivity extends Activity {

    private LinearLayout list;
    private float density;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Если экран открыт при добавлении виджета, сразу подтверждаем добавление.
        int widgetId = getIntent().getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            Intent result = new Intent();
            result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
            setResult(RESULT_OK, result);
        }

        density = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(48), dp(16), dp(48));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("ПЛАН НА НЕДЕЛЮ");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Нажмите на день и выберите программу. "
                + "Если она уже стоит в другой день, дни поменяются местами.");
        hint.setTextColor(0xFF8C8C8C);
        hint.setTextSize(14);
        hint.setPadding(0, dp(8), 0, dp(16));
        root.addView(hint);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        Button reset = new Button(this);
        reset.setAllCaps(false);
        reset.setText("Вернуть стандартный план");
        reset.setOnClickListener(v -> {
            Prefs.reset(this);
            WorkoutWidget.updateAll(this);
            refresh();
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetParams.topMargin = dp(16);
        root.addView(reset, resetParams);

        setContentView(scroll);
        refresh();
    }

    private void refresh() {
        list.removeAllViews();
        int today = Prefs.todayIndex();
        int[] map = Prefs.getMap(this);
        for (int i = 0; i < 7; i++) {
            final int day = i;
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            String label = Schedule.DAY_NAMES[i] + " — " + Schedule.PROGRAM_LABELS[map[i]];
            if (i == today) {
                label += "  (сегодня)";
            }
            button.setText(label);
            button.setOnClickListener(v -> pick(day));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(6);
            list.addView(button, params);
        }
    }

    private void pick(final int day) {
        new AlertDialog.Builder(this)
                .setTitle(Schedule.DAY_NAMES[day])
                .setItems(Schedule.PROGRAM_LABELS, (dialog, which) -> {
                    Prefs.assign(this, day, which);
                    WorkoutWidget.updateAll(this);
                    refresh();
                })
                .show();
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
