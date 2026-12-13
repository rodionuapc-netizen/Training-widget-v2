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

    static final String[] DAY_SHORT = {"ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"};

    /** Название программы; по умолчанию программа k стоит в день k. Состав — в {@link Catalog}. */
    static final String[] FOCUS = {
            "Ноги + кор", "Кардио", "Плечи", "Восстановление", "Отдых", "Улица", "Восстановление"
    };

    /** Названия программ для экрана выбора: оба «восстановления» различимы. */
    static final String[] PROGRAM_LABELS = {
            "Ноги + кор", "Кардио", "Плечи", "Восстановление А", "Отдых", "Улица", "Восстановление Б"
    };

    /** Текст для озвучки (TalkBack): виджет нарисован картинкой, и без него был бы «немым». */
    static String describe(int day, int program, boolean done, java.util.List<Item> items) {
        StringBuilder sb = new StringBuilder();
        sb.append(DAY_NAMES[day]).append(", ").append(FOCUS[program].toLowerCase()).append(". ");
        if (done) {
            sb.append("Выполнено. ");
        }
        for (Item item : items) {
            sb.append(item.text).append(". ");
        }
        return sb.toString();
    }
}
