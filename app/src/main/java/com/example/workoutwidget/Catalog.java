package com.example.workoutwidget;

/**
 * Справочник упражнений и состав программ по умолчанию.
 * Не зависит от Android, поэтому его можно проверить обычной Java.
 */
final class Catalog {

    /** Виды счётчиков у упражнения. */
    static final int MIN = 0;
    static final int SETS = 1;
    static final int REPS = 2;
    static final int CLIMBS = 3;
    static final int KINDS = 4;

    static final String[] KIND_KEYS = {"min", "sets", "reps", "n"};
    static final String[] KIND_UNITS = {"мин", "подходы", "повторы", "подъёмов"};
    static final String[] ADD_LABELS = {"+ Время", "+ Подходы", "+ Повторы", "+ Подъёмы"};

    static final class Exercise {
        final String id;
        final int icon;
        final String name;
        /** false — упражнение нельзя менять и убирать («Полный отдых»). */
        final boolean editable;
        /** Значения по умолчанию {от, до} для каждого вида или null, если счётчика нет. */
        final int[][] defaults = new int[KINDS][];
        /** Виды, которые можно добавить кнопкой, в порядке появления. */
        final int[] addable;

        Exercise(String id, int icon, String name, boolean editable, int[] addable) {
            this.id = id;
            this.icon = icon;
            this.name = name;
            this.editable = editable;
            this.addable = addable;
        }

        Exercise with(int kind, int lo, int hi) {
            defaults[kind] = new int[]{lo, hi};
            return this;
        }
    }

    private static final int[] NONE = {};

    /** Упражнения в том порядке, в каком они показываются на вкладке «Упражнения». */
    static final Exercise[] EXERCISES = {
            new Exercise("med", PixelIcons.MEDITATE, "Медитация", true, NONE).with(MIN, 5, 5),
            new Exercise("warm", PixelIcons.WARMUP, "Разминка", true, NONE).with(MIN, 5, 10),
            new Exercise("squat", PixelIcons.BARBELL, "Приседания со штангой", true, NONE)
                    .with(SETS, 5, 5).with(REPS, 10, 12),
            new Exercise("carry", PixelIcons.KETTLEBELL, "Проход с гирей в одной руке", true,
                    new int[]{SETS, REPS}),
            new Exercise("stairs", PixelIcons.STAIRS, "Бег по ступенькам", true, NONE)
                    .with(CLIMBS, 5, 8),
            new Exercise("down", PixelIcons.WALK, "Спуск пешком", true, new int[]{MIN}),
            new Exercise("press", PixelIcons.BARBELL, "Жим штанги над головой", true, NONE)
                    .with(SETS, 3, 3).with(REPS, 10, 10),
            new Exercise("raise", PixelIcons.DUMBBELL, "Разведение гантелей в стороны", true, NONE)
                    .with(SETS, 3, 3).with(REPS, 12, 15),
            new Exercise("swing", PixelIcons.KETTLEBELL, "Махи гирей", true, NONE)
                    .with(SETS, 3, 3).with(REPS, 10, 10),
            new Exercise("mob", PixelIcons.MOBILITY, "Мобильность суставов", true, new int[]{MIN}),
            new Exercise("shrug", PixelIcons.KETTLEBELL, "Шраги с гирей", true,
                    new int[]{SETS, REPS}),
            new Exercise("pull", PixelIcons.PULLUP, "Подтягивания на турнике", true,
                    new int[]{REPS}).with(SETS, 3, 3),
            new Exercise("dips", PixelIcons.DIPS, "Отжимания на брусьях", true,
                    new int[]{REPS}).with(SETS, 3, 3),
            new Exercise("stroll", PixelIcons.WALK, "Спокойная прогулка", true, new int[]{MIN}),
            new Exercise("rest", PixelIcons.REST, "Полный отдых", false, NONE),
    };

    /** Состав программ по умолчанию: программа k по умолчанию стоит в день k. */
    static final String[][] PROGRAMS = {
            {"med", "warm", "squat", "carry"},
            {"med", "warm", "stairs", "down"},
            {"med", "warm", "press", "raise"},
            {"med", "swing", "mob", "shrug"},
            {"med", "rest"},
            {"med", "warm", "pull", "dips"},
            {"med", "swing", "stroll", "shrug"},
    };

    private Catalog() {
    }

    static Exercise byId(String id) {
        for (Exercise e : EXERCISES) {
            if (e.id.equals(id)) {
                return e;
            }
        }
        return null;
    }

    /** Значение нового счётчика, когда его добавляют кнопкой. */
    static int[] startValue(int kind) {
        switch (kind) {
            case SETS:
                return new int[]{3, 3};
            case REPS:
                return new int[]{10, 10};
            case CLIMBS:
                return new int[]{5, 5};
            default:
                return new int[]{5, 5};
        }
    }

    static boolean inProgram(int program, String id) {
        for (String s : PROGRAMS[program]) {
            if (s.equals(id)) {
                return true;
            }
        }
        return false;
    }
}
