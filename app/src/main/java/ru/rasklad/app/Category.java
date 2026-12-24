package ru.rasklad.app;

/** Имена констант записаны в базу, поэтому переименовывать их нельзя. */
enum Category {
    FOOD("Еда", 0xFFE8743B, R.drawable.ic_food),
    TRANSPORT("Транспорт", 0xFF3D7EDB, R.drawable.ic_transport),
    HOME("Жильё", 0xFF9A6BDB, R.drawable.ic_home),
    STUDY("Учёба", 0xFF1E9E8A, R.drawable.ic_study),
    SPORT("Спорт", 0xFFDE4C57, R.drawable.ic_sport),
    FUN("Развлечения", 0xFFD9981A, R.drawable.ic_fun),
    CLOTHES("Одежда", 0xFFD268A8, R.drawable.ic_clothes),
    HEALTH("Здоровье", 0xFF4FA85A, R.drawable.ic_health),
    OTHER("Другое", 0xFF8A8F98, R.drawable.ic_other);

    final String title;
    final int color;
    final int icon;

    Category(String title, int color, int icon) {
        this.title = title;
        this.color = color;
        this.icon = icon;
    }
}
