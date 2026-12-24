package ru.rasklad.app;

/** Личная трата. Если sharedId не 0, это моя доля из общего счёта. */
final class Expense {
    final long id;
    final long amount;
    final Category category;
    final String note;
    final long day;
    final long sharedId;

    Expense(long id, long amount, Category category, String note, long day, long sharedId) {
        this.id = id;
        this.amount = amount;
        this.category = category;
        this.note = note;
        this.day = day;
        this.sharedId = sharedId;
    }
}
