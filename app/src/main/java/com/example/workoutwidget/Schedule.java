package com.example.workoutwidget;

/** Недельный план тренировок. День 0 — понедельник, 6 — воскресенье. */
final class Schedule {

    static final class Item {
        final int icon;
        final String text;

        Item(int icon, String text) {
            this.icon = icon;
            this.text = text;
        }
    }

    private static Item it(int icon, String text) {
        return new Item(icon, text);
    }

    static final String[] DAY_NAMES = {
            "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    };

    /** FOCUS и ITEMS описывают программы; по умолчанию программа k стоит в день k. */
    static final String[] FOCUS = {
            "Ноги + кор", "Кардио", "Плечи", "Восстановление", "Отдых", "Улица", "Восстановление"
    };

    /** Названия программ для экрана выбора: оба «восстановления» различимы. */
    static final String[] PROGRAM_LABELS = {
            "Ноги + кор", "Кардио", "Плечи", "Восстановление А", "Отдых", "Улица", "Восстановление Б"
    };

    static final Item[][] ITEMS = {
            // Понедельник — ноги + кор
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.WARMUP, "Разминка — 5–10 мин"),
                    it(PixelIcons.BARBELL, "Приседания со штангой — 5×10–12"),
                    it(PixelIcons.KETTLEBELL, "Проход с гирей в одной руке"),
            },
            // Вторник — кардио
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.WARMUP, "Разминка"),
                    it(PixelIcons.STAIRS, "Бег по ступенькам — 5–8 подъёмов"),
                    it(PixelIcons.WALK, "Спуск пешком"),
            },
            // Среда — плечи
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.WARMUP, "Разминка"),
                    it(PixelIcons.BARBELL, "Жим штанги над головой — 3×10"),
                    it(PixelIcons.DUMBBELL, "Разведение гантелей в стороны — 3×12–15"),
            },
            // Четверг — восстановление
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.KETTLEBELL, "Махи гирей — 3×10"),
                    it(PixelIcons.MOBILITY, "Мобильность суставов"),
                    it(PixelIcons.KETTLEBELL, "Шраги с гирей"),
            },
            // Пятница — отдых
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.REST, "Полный отдых"),
            },
            // Суббота — улица
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.WARMUP, "Разминка"),
                    it(PixelIcons.PULLUP, "Подтягивания на турнике — 3 подхода"),
                    it(PixelIcons.DIPS, "Отжимания на брусьях — 3 подхода"),
            },
            // Воскресенье — восстановление
            {
                    it(PixelIcons.MEDITATE, "Медитация — 5 мин"),
                    it(PixelIcons.KETTLEBELL, "Махи гирей — 3×10"),
                    it(PixelIcons.WALK, "Спокойная прогулка"),
                    it(PixelIcons.KETTLEBELL, "Шраги с гирей"),
            },
    };

    /** Текст для озвучки (TalkBack): виджет нарисован картинкой, и без него был бы «немым». */
    static String describe(int day, int program, boolean done) {
        StringBuilder sb = new StringBuilder();
        sb.append(DAY_NAMES[day]).append(", ").append(FOCUS[program].toLowerCase()).append(". ");
        if (done) {
            sb.append("Выполнено. ");
        }
        for (Item item : ITEMS[program]) {
            sb.append(item.text).append(". ");
        }
        return sb.toString();
    }
}
