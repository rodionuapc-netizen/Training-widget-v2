package com.example.workoutwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;

/**
 * Виджет «план тренировок на сегодня» в пиксельном стиле Nothing.
 * Весь вид рисуется в картинку точками (PixelScene), так что шрифт и иконки
 * не зависят от системных шрифтов. Тап по виджету отмечает тренировку выполненной.
 */
public class WorkoutWidget extends AppWidgetProvider {

    private static final String ACTION_REFRESH = "com.example.workoutwidget.REFRESH";
    private static final String ACTION_TOGGLE = "com.example.workoutwidget.TOGGLE";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateOne(context, manager, id);
        }
        scheduleNextMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                          int appWidgetId, Bundle newOptions) {
        updateOne(context, manager, appWidgetId);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleNextMidnight(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(refreshIntent(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            Prefs.toggleDone(context);
            updateAll(context);
        } else if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            updateAll(context);
            scheduleNextMidnight(context);
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, WorkoutWidget.class));
        for (int id : ids) {
            updateOne(context, manager, id);
        }
    }

    private static void updateOne(Context context, AppWidgetManager manager, int id) {
        Bundle options = manager.getAppWidgetOptions(id);
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        boolean landscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        int widthDp = options.getInt(landscape
                ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int heightDp = options.getInt(landscape
                ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (widthDp <= 0) {
            widthDp = 250;
        }
        if (heightDp <= 0) {
            heightDp = 180;
        }
        Config config = Prefs.config(context);

        // Плоская полоса внизу с кнопками приложений: показываем только те, что установлены.
        PackageManager pm = context.getPackageManager();
        PendingIntent[] launches = new PendingIntent[2];
        Bitmap[] icons = new Bitmap[2];
        boolean anyApp = false;
        int iconPx = Math.round(18 * dm.density);
        for (int slot = 0; slot < 2; slot++) {
            String pkg = config.shortcut(slot);
            if (pkg == null) {
                continue;
            }
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            Bitmap icon = launch == null ? null : iconBitmap(pm, pkg, iconPx);
            if (launch != null && icon != null) {
                launches[slot] = PendingIntent.getActivity(context, 10 + slot, launch,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                icons[slot] = icon;
                anyApp = true;
            }
        }
        int stripDp = anyApp ? 40 : 0;
        int w = Math.max(1, Math.round(widthDp * dm.density));
        int h = Math.max(1, Math.round((heightDp - stripDp) * dm.density));

        int day = Prefs.todayIndex();
        int program = config.programForDay(day);
        boolean done = Prefs.isDoneToday(context);

        PixelScene scene = PixelScene.build(day, program, w, h, dm.density, done, config);

        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (PixelScene.Dot dot : scene.dots) {
            paint.setColor(dot.color);
            float r = dot.size * 0.46f;
            canvas.drawCircle(dot.x + dot.size / 2f, dot.y + dot.size / 2f, r, paint);
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_workout);
        views.setImageViewBitmap(R.id.image, bitmap);
        views.setContentDescription(R.id.image, Schedule.describe(day, program, done, config.items(program)));
        views.setOnClickPendingIntent(R.id.image, toggleIntent(context));

        views.setViewVisibility(R.id.strip, anyApp ? View.VISIBLE : View.GONE);
        int[] slotIds = {R.id.slot1, R.id.slot2};
        int[] iconIds = {R.id.icon1, R.id.icon2};
        int[] labelIds = {R.id.label1, R.id.label2};
        for (int slot = 0; slot < 2; slot++) {
            boolean shown = launches[slot] != null;
            views.setViewVisibility(slotIds[slot], shown ? View.VISIBLE : View.GONE);
            if (shown) {
                String label = appLabel(pm, config.shortcut(slot));
                views.setImageViewBitmap(iconIds[slot], icons[slot]);
                views.setTextViewText(labelIds[slot], label);
                views.setOnClickPendingIntent(slotIds[slot], launches[slot]);
                views.setContentDescription(slotIds[slot], "Открыть " + label);
            }
        }
        manager.updateAppWidget(id, views);
    }

    private static Bitmap iconBitmap(PackageManager pm, String pkg, int px) {
        try {
            Drawable d = pm.getApplicationIcon(pkg);
            Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            d.setBounds(0, 0, px, px);
            d.draw(c);
            return b;
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return null;
        }
    }

    private static String appLabel(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString();
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return pkg;
        }
    }

    private static PendingIntent toggleIntent(Context context) {
        Intent intent = new Intent(context, WorkoutWidget.class);
        intent.setAction(ACTION_TOGGLE);
        return PendingIntent.getBroadcast(context, 1, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent intent = new Intent(context, WorkoutWidget.class);
        intent.setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Будит виджет сразу после полуночи, чтобы он сменил день. Точное время не нужно. */
    private static void scheduleNextMidnight(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Calendar next = Calendar.getInstance();
        next.add(Calendar.DAY_OF_YEAR, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 5);
        next.set(Calendar.MILLISECOND, 0);
        am.setAndAllowWhileIdle(AlarmManager.RTC, next.getTimeInMillis(), refreshIntent(context));
    }
}
