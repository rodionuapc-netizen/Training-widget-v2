package com.example.workoutwidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** Хранилище настроек плана (через {@link Config}) и отметка «сегодня выполнено». */
final class Prefs {

    private static final String FILE = "workout";
    private static final String KEY_DONE = "done";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Настройки плана, которые лежат в SharedPreferences. */
    static Config config(Context context) {
        final SharedPreferences sp = prefs(context);
        return new Config(new Config.Store() {
            @Override
            public String get(String key) {
                try {
                    return sp.getString(key, null);
                } catch (ClassCastException e) {
                    return null;
                }
            }

            @Override
            public void put(String key, String value) {
                sp.edit().putString(key, value).apply();
            }

            @Override
            public void remove(String key) {
                sp.edit().remove(key).apply();
            }
        });
    }

    /** Номер сегодняшнего дня недели: понедельник = 0, воскресенье = 6. */
    static int todayIndex() {
        return (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    private static int todayKey() {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR);
    }

    /** Ставит программу на день. Если сегодняшняя программа сменилась, отметка «выполнено» сбрасывается. */
    static void assign(Context context, int day, int program) {
        Config config = config(context);
        int today = todayIndex();
        int before = config.programForDay(today);
        config.assign(day, program);
        if (config.programForDay(today) != before) {
            setDone(context, false);
        }
    }

    /** Возвращает стандартный план: дни, порядок, убранные упражнения и счётчики. */
    static void reset(Context context) {
        config(context).resetAll();
        setDone(context, false);
    }

    private static final String KEY_VIEW = "view";

    /** На сколько дней вперёд от сегодня листнули виджет стрелкой (0–6). С новым днём снова 0. */
    static int viewOffset(Context context) {
        int v = prefs(context).getInt(KEY_VIEW, 0);
        if (v / 10 != todayKey()) {
            return 0;
        }
        return v % 10;
    }

    static void setViewOffset(Context context, int offset) {
        prefs(context).edit().putInt(KEY_VIEW, todayKey() * 10 + ((offset % 7) + 7) % 7).apply();
    }

    static boolean isDoneToday(Context context) {
        return prefs(context).getInt(KEY_DONE, 0) == todayKey();
    }

    static void setDone(Context context, boolean done) {
        prefs(context).edit().putInt(KEY_DONE, done ? todayKey() : 0).apply();
    }

    static void toggleDone(Context context) {
        setDone(context, !isDoneToday(context));
    }
}
