package com.example.workoutwidget;

/**
 * Какая программа стоит в какой день. Это перестановка чисел 0–6:
 * map[день] = номер программы. Не зависит от Android, поэтому её можно проверить.
 */
final class Plan {

    private Plan() {
    }

    static int[] defaultMap() {
        int[] map = new int[7];
        for (int i = 0; i < 7; i++) {
            map[i] = i;
        }
        return map;
    }

    /** Разбирает строку вида «0,1,2,3,4,5,6»; при любой странности возвращает стандартный план. */
    static int[] parse(String s) {
        if (s == null) {
            return defaultMap();
        }
        String[] parts = s.split(",");
        if (parts.length != 7) {
            return defaultMap();
        }
        int[] map = new int[7];
        boolean[] seen = new boolean[7];
        for (int i = 0; i < 7; i++) {
            int v;
            try {
                v = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException e) {
                return defaultMap();
            }
            if (v < 0 || v > 6 || seen[v]) {
                return defaultMap();
            }
            seen[v] = true;
            map[i] = v;
        }
        return map;
    }

    static String format(int[] map) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < map.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(map[i]);
        }
        return sb.toString();
    }

    /** Ставит программу на день. Если она уже стояла в другой день, дни меняются местами. */
    static void assign(int[] map, int day, int program) {
        int old = map[day];
        for (int i = 0; i < map.length; i++) {
            if (i != day && map[i] == program) {
                map[i] = old;
            }
        }
        map[day] = program;
    }
}
