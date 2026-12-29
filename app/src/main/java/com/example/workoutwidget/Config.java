package com.example.workoutwidget;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Все настройки плана: какая программа в какой день, какие упражнения убраны,
 * их порядок внутри программы и подходы, повторы, минуты. Не зависит от Android:
 * хранилище подключается через {@link Store}.
 */
final class Config {

    interface Store {
        String get(String key);

        void put(String key, String value);

        void remove(String key);
    }

    private static final String KEY_MAP = "map";
    private static final String KEY_REMOVED = "removed";

    private final Store store;

    Config(Store store) {
        this.store = store;
    }

    // ---------- дни недели ----------

    int[] map() {
        return Plan.parse(store.get(KEY_MAP));
    }

    int programForDay(int day) {
        return map()[day];
    }

    void assign(int day, int program) {
        int[] map = map();
        Plan.assign(map, day, program);
        store.put(KEY_MAP, Plan.format(map));
    }

    // ---------- кнопки приложений на виджете ----------

    /** Сколько кнопок приложений может быть на виджете. */
    static final int APP_SLOTS = 3;

    /** Приложение, которое по умолчанию открывает первая кнопка виджета. */
    static final String DEFAULT_APP = "com.anthropic.claude";

    /** Пакет приложения для кнопки виджета (0 или 1) или null, если кнопка выключена. */
    String shortcut(int slot) {
        String v = store.get("app." + slot);
        if (v == null) {
            return slot == 0 ? DEFAULT_APP : null;
        }
        return v.isEmpty() || v.equals("-") ? null : v;
    }

    void setShortcut(int slot, String pkg) {
        store.put("app." + slot, pkg == null ? "-" : pkg);
    }

    // ---------- убранные упражнения ----------

    private Set<String> removedSet() {
        Set<String> set = new HashSet<>();
        String raw = store.get(KEY_REMOVED);
        if (raw != null && !raw.isEmpty()) {
            for (String s : raw.split(",")) {
                if (Catalog.byId(s) != null) {
                    set.add(s);
                }
            }
        }
        return set;
    }

    boolean isRemoved(String id) {
        return removedSet().contains(id);
    }

    void setRemoved(String id, boolean removed) {
        Catalog.Exercise ex = Catalog.byId(id);
        if (ex == null || !ex.editable) {
            return;
        }
        Set<String> set = removedSet();
        if (removed) {
            set.add(id);
        } else {
            set.remove(id);
        }
        if (set.isEmpty()) {
            store.remove(KEY_REMOVED);
        } else {
            store.put(KEY_REMOVED, join(new ArrayList<>(set)));
        }
    }

    // ---------- подходы, повторы, минуты ----------

    private static String counterKey(Catalog.Exercise ex, int kind) {
        return "c." + ex.id + "." + Catalog.KIND_KEYS[kind];
    }

    private static int[] parsePair(String s) {
        if (s == null) {
            return null;
        }
        String[] p = s.split(",");
        if (p.length != 2) {
            return null;
        }
        try {
            int lo = Integer.parseInt(p[0].trim());
            int hi = Integer.parseInt(p[1].trim());
            if (lo < 1 || hi < lo || hi > 99) {
                return null;
            }
            return new int[]{lo, hi};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Текущее значение {от, до} или null, если у упражнения нет такого счётчика. */
    int[] counter(Catalog.Exercise ex, int kind) {
        int[] saved = parsePair(store.get(counterKey(ex, kind)));
        if (saved != null) {
            return saved;
        }
        int[] def = ex.defaults[kind];
        return def == null ? null : new int[]{def[0], def[1]};
    }

    /**
     * Сдвигает оба конца диапазона на delta. Добавленный кнопкой счётчик при уменьшении
     * ниже 1 исчезает. Возвращает true, если что-то изменилось.
     */
    boolean bump(Catalog.Exercise ex, int kind, int delta) {
        int[] cur = counter(ex, kind);
        if (cur == null || !ex.editable) {
            return false;
        }
        int lo = cur[0] + delta;
        int hi = cur[1] + delta;
        if (lo < 1) {
            if (ex.defaults[kind] == null) {
                store.remove(counterKey(ex, kind));
                return true;
            }
            return false;
        }
        if (hi > 99) {
            return false;
        }
        store.put(counterKey(ex, kind), lo + "," + hi);
        return true;
    }

    /** Какой счётчик можно добавить следующим, или -1. Повторы добавляются только после подходов. */
    int nextAddable(Catalog.Exercise ex) {
        if (!ex.editable) {
            return -1;
        }
        for (int kind : ex.addable) {
            if (counter(ex, kind) != null) {
                continue;
            }
            if (kind == Catalog.REPS && counter(ex, Catalog.SETS) == null) {
                return -1;
            }
            return kind;
        }
        return -1;
    }

    void addCounter(Catalog.Exercise ex, int kind) {
        if (!ex.editable || counter(ex, kind) != null) {
            return;
        }
        int[] v = Catalog.startValue(kind);
        store.put(counterKey(ex, kind), v[0] + "," + v[1]);
    }

    static String range(int[] v) {
        return v[0] == v[1] ? String.valueOf(v[0]) : v[0] + "–" + v[1];
    }

    private static String plural(int n, String one, String few, String many) {
        int m100 = n % 100;
        int m10 = n % 10;
        if (m100 >= 11 && m100 <= 14) {
            return many;
        }
        if (m10 == 1) {
            return one;
        }
        if (m10 >= 2 && m10 <= 4) {
            return few;
        }
        return many;
    }

    /** Подпись счётчиков упражнения: «5×10–12», «3 подхода», «5–10 мин» или пустая строка. */
    String detail(Catalog.Exercise ex) {
        int[] sets = counter(ex, Catalog.SETS);
        int[] reps = counter(ex, Catalog.REPS);
        int[] min = counter(ex, Catalog.MIN);
        int[] climbs = counter(ex, Catalog.CLIMBS);
        List<String> parts = new ArrayList<>();
        if (sets != null && reps != null) {
            parts.add(range(sets) + "×" + range(reps));
        } else if (sets != null) {
            parts.add(range(sets) + " " + plural(sets[1], "подход", "подхода", "подходов"));
        } else if (reps != null) {
            parts.add(range(reps) + " " + plural(reps[1], "повтор", "повтора", "повторов"));
        }
        if (min != null) {
            parts.add(range(min) + " мин");
        }
        if (climbs != null) {
            parts.add(range(climbs) + " " + plural(climbs[1], "подъём", "подъёма", "подъёмов"));
        }
        return join(parts, ", ");
    }

    // ---------- состав и порядок упражнений в программе ----------

    private static String programKey(int program) {
        return "prog." + program;
    }

    /** Состав программы по старым настройкам: стандартный набор в сохранённом порядке. */
    private List<String> legacyOrder(int program) {
        List<String> out = new ArrayList<>();
        String raw = store.get("order." + program);
        if (raw != null && !raw.isEmpty()) {
            for (String id : raw.split(",")) {
                if (Catalog.inProgram(program, id) && !out.contains(id)) {
                    out.add(id);
                }
            }
        }
        for (String id : Catalog.PROGRAMS[program]) {
            if (!out.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** Полный состав программы в текущем порядке, вместе с упражнениями, убранными отовсюду. */
    List<String> programIds(int program) {
        String raw = store.get(programKey(program));
        if (raw == null) {
            return legacyOrder(program);
        }
        List<String> out = new ArrayList<>();
        if (!raw.isEmpty()) {
            for (String id : raw.split(",")) {
                if (Catalog.byId(id) != null && !out.contains(id)) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    private void saveProgram(int program, List<String> ids) {
        store.put(programKey(program), join(ids));
    }

    boolean inProgram(int program, String id) {
        return programIds(program).contains(id);
    }

    /** Добавляет упражнение в конец программы. */
    void addToProgram(int program, String id) {
        if (Catalog.byId(id) == null) {
            return;
        }
        List<String> ids = programIds(program);
        if (!ids.contains(id)) {
            ids.add(id);
            saveProgram(program, ids);
        }
    }

    /** Убирает упражнение только из этой программы. */
    void removeFromProgram(int program, String id) {
        List<String> ids = programIds(program);
        if (ids.remove(id)) {
            saveProgram(program, ids);
        }
    }

    /** Ставит новое упражнение на место старого. Если новое уже было в программе, оно переезжает. */
    void replaceInProgram(int program, String oldId, String newId) {
        if (Catalog.byId(newId) == null || oldId.equals(newId)) {
            return;
        }
        List<String> ids = programIds(program);
        int i = ids.indexOf(oldId);
        if (i < 0) {
            return;
        }
        int j = ids.indexOf(newId);
        ids.set(i, newId);
        if (j >= 0) {
            ids.remove(j);
        }
        saveProgram(program, ids);
    }

    /** Идентификаторы показываемых упражнений программы в текущем порядке. */
    List<String> visibleIds(int program) {
        Set<String> removed = removedSet();
        List<String> out = new ArrayList<>();
        for (String id : programIds(program)) {
            if (!removed.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** Запоминает новый порядок показываемых упражнений; убранные остаются на своих местах. */
    void reorder(int program, List<String> newVisible) {
        List<String> current = visibleIds(program);
        if (newVisible.size() != current.size() || !new HashSet<>(newVisible).equals(new HashSet<>(current))) {
            return;
        }
        Set<String> removed = removedSet();
        List<String> out = programIds(program);
        int k = 0;
        for (int i = 0; i < out.size(); i++) {
            if (!removed.contains(out.get(i))) {
                out.set(i, newVisible.get(k++));
            }
        }
        saveProgram(program, out);
    }

    /** Пункты плана для виджета. Если все упражнения убраны, возвращает одну заглушку. */
    List<Schedule.Item> items(int program) {
        List<Schedule.Item> out = new ArrayList<>();
        for (String id : visibleIds(program)) {
            Catalog.Exercise ex = Catalog.byId(id);
            String detail = detail(ex);
            out.add(new Schedule.Item(ex.icon, detail.isEmpty() ? ex.name : ex.name + " — " + detail));
        }
        if (out.isEmpty()) {
            out.add(new Schedule.Item(PixelIcons.REST, "Нет упражнений"));
        }
        return out;
    }

    /** В какие дни стоит упражнение: «ПН · ВТ» или «Каждый день». */
    String usedDays(String id) {
        int[] map = map();
        List<String> days = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            if (inProgram(map[d], id)) {
                days.add(Schedule.DAY_SHORT[d]);
            }
        }
        if (days.size() == 7) {
            return "Каждый день";
        }
        if (days.isEmpty()) {
            return "Нет ни в одном плане";
        }
        return join(days, " · ");
    }

    /** Сбрасывает всё к стандартному плану. */
    void resetAll() {
        store.remove(KEY_MAP);
        store.remove(KEY_REMOVED);
        for (int i = 0; i < APP_SLOTS; i++) {
            store.remove("app." + i);
        }
        for (int p = 0; p < 7; p++) {
            store.remove("order." + p);
            store.remove(programKey(p));
        }
        for (Catalog.Exercise ex : Catalog.EXERCISES) {
            for (int k = 0; k < Catalog.KINDS; k++) {
                store.remove(counterKey(ex, k));
            }
        }
    }

    private static String join(List<String> list) {
        return join(list, ",");
    }

    private static String join(List<String> list, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(sep);
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
