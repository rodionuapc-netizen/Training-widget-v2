package com.example.workoutwidget;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Выбор приложения для кнопки на виджете. */
final class ShortcutPicker {

    private ShortcutPicker() {
    }

    /** Название приложения по пакету или подсказка, если оно не установлено. */
    static String label(Context c, String pkg) {
        if (pkg == null) {
            return "Не показывать";
        }
        PackageManager pm = c.getPackageManager();
        try {
            return pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString();
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return "Не установлено";
        }
    }

    private static final class Entry {
        final String label;
        final String pkg;

        Entry(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }
    }

    static void pick(final Context c, final Config config, final int slot, final Runnable done) {
        PackageManager pm = c.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(main, 0);

        final List<Entry> entries = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo info : found) {
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(c.getPackageName()) || !seen.add(pkg)) {
                continue;
            }
            entries.add(new Entry(info.loadLabel(pm).toString(), pkg));
        }
        Collections.sort(entries, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        entries.add(0, new Entry("Не показывать", null));

        CharSequence[] labels = new CharSequence[entries.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = entries.get(i).label;
        }
        new AlertDialog.Builder(c)
                .setTitle("Кнопка " + (slot + 1))
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        config.setShortcut(slot, entries.get(which).pkg);
                        done.run();
                    }
                })
                .show();
    }
}
