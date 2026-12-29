package com.example.workoutwidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Приложение «План тренировок»: вкладки «Программы», «Состав», «Упражнения» и «Неделя».
 * Открывается с иконки и из настроек виджета (долгое нажатие на виджет,
 * если лаунчер показывает такую кнопку).
 */
public class SettingsActivity extends Activity {

    private static final String[] TAB_NAMES = {"Программы", "Состав", "Упражнения", "Неделя"};
    private static final int TABS = 4;

    private FrameLayout body;
    private final TextView[] tabViews = new TextView[TABS];
    private int tab = 0;
    private int shownTab = -1;
    private final ComposeTab.State compose = new ComposeTab.State();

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

        if (savedInstanceState != null) {
            tab = Math.max(0, Math.min(TABS - 1, savedInstanceState.getInt("tab", 0)));
            compose.program = Math.max(0, Math.min(6, savedInstanceState.getInt("plan", 0)));
        }

        getWindow().getDecorView().setBackgroundColor(Ui.BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        // Приложение рисуется под системными панелями: отступы берём из системы.
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                return insets;
            }
        });

        body = new FrameLayout(this);
        root.addView(body, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View line = new View(this);
        line.setBackgroundColor(0xFF1E1E22);
        root.addView(line, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(0xFF070708);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        for (int i = 0; i < TABS; i++) {
            final int index = i;
            TextView t = Ui.text(this, TAB_NAMES[i], 12, Ui.GRAY, true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(this, 48));
            t.setClickable(true);
            t.setFocusable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    tab = index;
                    show();
                }
            });
            tabViews[i] = t;
            bar.addView(t, Ui.lpMargins(0, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Ui.dp(this, 4), 0, Ui.dp(this, 4), 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1f;
        }
        root.addView(bar);

        setContentView(root);
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", tab);
        outState.putInt("plan", compose.program);
    }

    private void show() {
        for (int i = 0; i < TABS; i++) {
            boolean on = i == tab;
            tabViews[i].setTextColor(on ? Color.WHITE : Ui.GRAY);
            tabViews[i].setBackground(on ? Ui.round(this, 0xFF1B1B1E, 16, 0, 0) : null);
        }
        final Runnable onChanged = new Runnable() {
            @Override
            public void run() {
                WorkoutWidget.updateAll(SettingsActivity.this);
            }
        };
        final Runnable rebuild = new Runnable() {
            @Override
            public void run() {
                show();
            }
        };
        Config config = Prefs.config(this);
        LinearLayout content;
        if (tab == 0) {
            content = ProgramsTab.build(this, config, onChanged, new ProgramsTab.Editor() {
                @Override
                public void edit(int program) {
                    compose.program = program;
                    compose.replacing = null;
                    tab = 1;
                    show();
                }
            });
        } else if (tab == 1) {
            content = ComposeTab.build(this, config, onChanged, rebuild, compose);
        } else if (tab == 2) {
            content = ExercisesTab.build(this, config, onChanged);
        } else {
            content = WeekTab.build(this, config, onChanged, rebuild);
        }
        // Перерисовка той же вкладки не должна прыгать к началу списка.
        int keepY = 0;
        if (shownTab == tab && body.getChildCount() > 0 && body.getChildAt(0) instanceof ScrollView) {
            keepY = body.getChildAt(0).getScrollY();
        }
        shownTab = tab;
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.removeAllViews();
        body.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (keepY > 0) {
            final int y = keepY;
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.scrollTo(0, y);
                }
            });
        }
    }
}
