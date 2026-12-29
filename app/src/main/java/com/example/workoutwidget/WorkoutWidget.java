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
    private static final String ACTION_NEXT = "com.example.workoutwidget.NEXT";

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
            // На другом дне нажатие возвращает к сегодняшнему, отметка ставится только сегодня.
            if (Prefs.viewOffset(context) != 0) {
                Prefs.setViewOffset(context, 0);
            } else {
                Prefs.toggleDone(context);
            }
            updateAll(context);
        } else if (ACTION_NEXT.equals(action)) {
            // Стрелка вправо показывает завтра, на завтрашнем дне она смотрит влево и возвращает к сегодня.
            Prefs.setViewOffset(context, Prefs.viewOffset(context) == 0 ? 1 : 0);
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

        // Кнопки приложений в правом нижнем углу: показываем только те, что установлены.
        PackageManager pm = context.getPackageManager();
        PendingIntent[] launches = new PendingIntent[Config.APP_SLOTS];
        Bitmap[] icons = new Bitmap[Config.APP_SLOTS];
        boolean anyApp = false;
        int appCount = 0;
        int iconPx = Math.round(22 * dm.density);
        for (int slot = 0; slot < Config.APP_SLOTS; slot++) {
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
                appCount++;
            }
        }
        int w = Math.max(1, Math.round(widthDp * dm.density));
        int h = Math.max(1, Math.round(heightDp * dm.density));
        // Ряд кнопок 40 dp высотой, 10 dp от края и 4 dp запаса над ним.
        int cornerH = Math.round((10 + 40 + 4) * dm.density);

        int offset = Prefs.viewOffset(context);
        int day = (Prefs.todayIndex() + offset) % 7;
        int program = config.programForDay(day);
        boolean done = offset == 0 && Prefs.isDoneToday(context);

        // Текст плана занимает всё над рядом кнопок и не заходит на них.
        PixelScene scene = PixelScene.build(day, program, w, h - cornerH, dm.density, done, config);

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
        Bitmap buttonBg = buttonBitmap(dm.density);
        views.setImageViewBitmap(R.id.next_bg, buttonBg);
        views.setImageViewBitmap(R.id.next_icon, arrowBitmap(dm.density, offset != 0));
        views.setContentDescription(R.id.next, offset != 0 ? "Вернуться к сегодня" : "Показать завтра");
        views.setOnClickPendingIntent(R.id.next, nextIntent(context));

        views.setViewVisibility(R.id.strip, anyApp ? View.VISIBLE : View.GONE);
        int[] slotIds = {R.id.slot1, R.id.slot2, R.id.slot3};
        int[] iconIds = {R.id.icon1, R.id.icon2, R.id.icon3};
        int[] bgIds = {R.id.bg1, R.id.bg2, R.id.bg3};
        for (int slot = 0; slot < Config.APP_SLOTS; slot++) {
            boolean shown = launches[slot] != null;
            views.setViewVisibility(slotIds[slot], shown ? View.VISIBLE : View.GONE);
            if (shown) {
                String label = appLabel(pm, config.shortcut(slot));
                views.setImageViewBitmap(bgIds[slot], buttonBg);
                views.setImageViewBitmap(iconIds[slot], icons[slot]);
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

    private static PendingIntent nextIntent(Context context) {
        Intent intent = new Intent(context, WorkoutWidget.class);
        intent.setAction(ACTION_NEXT);
        return PendingIntent.getBroadcast(context, 2, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Выпуклая кнопка 48×40 dp из точек. */
    private static Bitmap buttonBitmap(float density) {
        int w = Math.round(48 * density);
        int h = Math.round(40 * density);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (PixelButton.Dot dot : PixelButton.dots(w, h, density)) {
            paint.setColor(dot.color);
            c.drawCircle(dot.x, dot.y, dot.r, paint);
        }
        return b;
    }

    /** Толстая стрелка из точек, как весь виджет: вправо или влево. */
    private static Bitmap arrowBitmap(float density, boolean left) {
        String[] rows = PixelButton.arrow(left);
        int d = Math.max(2, Math.round(1.8f * density));
        Bitmap b = Bitmap.createBitmap(rows[0].length() * d, rows.length * d, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(PixelScene.WHITE);
        for (int r = 0; r < rows.length; r++) {
            for (int col = 0; col < rows[r].length(); col++) {
                if (rows[r].charAt(col) == '#') {
                    c.drawCircle(col * d + d / 2f, r * d + d / 2f, d * 0.46f, paint);
                }
            }
        }
        return b;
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
