package com.example.workoutwidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** Хранит перестановку программ по дням и отметку «сегодня выполнено». */
final class Prefs {

    private static final String FILE = "workout";
    private static final String KEY_MAP = "map";
    private static final String KEY_DONE = "done";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Номер сегодняшнего дня недели: понедельник = 0, воскресенье = 6. */
    static int todayIndex() {
        return (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    private static int todayKey() {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR);
    }

    static int[] getMap(Context context) {
        return Plan.parse(prefs(context).getString(KEY_MAP, null));
    }

    static int programForDay(Context context, int day) {
        return getMap(context)[day];
    }

    static void assign(Context context, int day, int program) {
        int[] map = getMap(context);
        int today = todayIndex();
        int before = map[today];
        Plan.assign(map, day, program);
        prefs(context).edit().putString(KEY_MAP, Plan.format(map)).apply();
        if (map[today] != before) {
            setDone(context, false); // программа сегодняшнего дня сменилась, прежняя отметка не подходит
        }
    }

    static void reset(Context context) {
        prefs(context).edit().remove(KEY_MAP).remove(KEY_DONE).apply();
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
