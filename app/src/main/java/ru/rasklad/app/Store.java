package ru.rasklad.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** База данных приложения. Лежит только в его закрытой папке на телефоне. */
final class Store extends SQLiteOpenHelper {

    private static Store instance;

    static synchronized Store get(Context context) {
        if (instance == null) instance = new Store(context.getApplicationContext(), "rasklad.db");
        return instance;
    }

    Store(Context context, String fileName) {
        super(context, fileName, null, 1);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE company (id INTEGER PRIMARY KEY, name TEXT NOT NULL)");
        db.execSQL("CREATE TABLE person (id INTEGER PRIMARY KEY, name TEXT NOT NULL, me INTEGER NOT NULL,"
                + " company_id INTEGER NOT NULL REFERENCES company(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE shared (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, note TEXT NOT NULL,"
                + " day INTEGER NOT NULL, payment INTEGER NOT NULL, payer_id INTEGER NOT NULL REFERENCES person(id),"
                + " company_id INTEGER NOT NULL REFERENCES company(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE participant (person_id INTEGER NOT NULL REFERENCES person(id),"
                + " shared_id INTEGER NOT NULL REFERENCES shared(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE expense (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, category TEXT NOT NULL,"
                + " note TEXT NOT NULL, day INTEGER NOT NULL, shared_id INTEGER REFERENCES shared(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX expense_day ON expense(day)");
        db.execSQL("CREATE INDEX participant_shared ON participant(shared_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Нет перехода с версии " + oldVersion + " на " + newVersion);
    }

    // Личные траты

    List<Expense> expenses(long firstDay, long lastDay) {
        return readExpenses("day BETWEEN ? AND ?", firstDay, lastDay);
    }

    Expense expense(long id) {
        List<Expense> found = readExpenses("id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    /** Моя доля из общего расхода, если её записали в личные траты. */
    Expense expenseOfShared(long sharedId) {
        List<Expense> found = readExpenses("shared_id = ?", sharedId);
        return found.isEmpty() ? null : found.get(0);
    }

    void saveExpense(long id, long amount, Category category, String note, long day) {
        ContentValues values = expenseValues(amount, category, note, day);
        if (id == 0) getWritableDatabase().insertOrThrow("expense", null, values);
        else getWritableDatabase().update("expense", values, "id = " + id, null);
    }

    void deleteExpense(long id) {
        getWritableDatabase().delete("expense", "id = " + id, null);
    }

    private static ContentValues expenseValues(long amount, Category category, String note, long day) {
        ContentValues values = new ContentValues();
        values.put("amount", amount);
        values.put("category", category.name());
        values.put("note", note);
        values.put("day", day);
        return values;
    }

    private List<Expense> readExpenses(String where, long... args) {
        List<Expense> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, amount, category, note, day, shared_id"
                + " FROM expense WHERE " + where + " ORDER BY day DESC, id DESC", strings(args))) {
            while (c.moveToNext()) {
                result.add(new Expense(c.getLong(0), c.getLong(1), Category.valueOf(c.getString(2)),
                        c.getString(3), c.getLong(4), c.getLong(5)));
            }
        }
        return result;
    }

    // Компании и люди

    List<Company> companies() {
        List<Company> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, name FROM company ORDER BY id DESC", null)) {
            while (c.moveToNext()) result.add(new Company(c.getLong(0), c.getString(1)));
        }
        return result;
    }

    Company company(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, name FROM company WHERE id = ?", strings(id))) {
            return c.moveToNext() ? new Company(c.getLong(0), c.getString(1)) : null;
        }
    }

    long addCompany(String name, String myName, List<String> friends) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("name", name);
            long id = db.insertOrThrow("company", null, values);
            addPerson(id, myName, true);
            for (String friend : friends) addPerson(id, friend, false);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    void addPerson(long companyId, String name, boolean me) {
        ContentValues values = new ContentValues();
        values.put("company_id", companyId);
        values.put("name", name);
        values.put("me", me ? 1 : 0);
        getWritableDatabase().insertOrThrow("person", null, values);
    }

    /** Удаляет компанию со всеми записями, включая мои доли в личных тратах. */
    void deleteCompany(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("shared", "company_id = " + id, null);
            db.delete("company", "id = " + id, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    List<Person> people(long companyId) {
        List<Person> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, me FROM person WHERE company_id = ? ORDER BY id", strings(companyId))) {
            while (c.moveToNext()) result.add(new Person(c.getLong(0), c.getString(1), c.getInt(2) == 1));
        }
        return result;
    }

    // Общие расходы

    List<SharedExpense> sharedOfCompany(long companyId) {
        return readShared("company_id = ?", companyId);
    }

    SharedExpense shared(long id) {
        List<SharedExpense> found = readShared("id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    /**
     * Сохраняет общий расход. record.id = 0 создаёт новый.
     * myCategory не null: доля человека me записывается и в личные траты.
     */
    void saveShared(SharedExpense record, long me, Category myCategory) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("company_id", record.companyId);
            values.put("payer_id", record.payerId);
            values.put("amount", record.amount);
            values.put("note", record.note);
            values.put("day", record.day);
            values.put("payment", record.payment ? 1 : 0);
            long id = record.id;
            if (id == 0) {
                id = db.insertOrThrow("shared", null, values);
            } else {
                db.update("shared", values, "id = " + id, null);
                db.delete("participant", "shared_id = " + id, null);
                db.delete("expense", "shared_id = " + id, null);
            }
            for (long person : record.participants) {
                ContentValues part = new ContentValues();
                part.put("shared_id", id);
                part.put("person_id", person);
                db.insertOrThrow("participant", null, part);
            }
            long share = record.shareOf(me);
            if (myCategory != null && share > 0) {
                ContentValues mine = expenseValues(share, myCategory, record.note, record.day);
                mine.put("shared_id", id);
                db.insertOrThrow("expense", null, mine);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void deleteShared(long id) {
        getWritableDatabase().delete("shared", "id = " + id, null);
    }

    private List<SharedExpense> readShared(String where, long arg) {
        List<SharedExpense> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, company_id, payer_id, amount, note, day, payment"
                + " FROM shared WHERE " + where + " ORDER BY day DESC, id DESC", strings(arg))) {
            while (c.moveToNext()) {
                result.add(new SharedExpense(c.getLong(0), c.getLong(1), c.getLong(2), c.getLong(3),
                        c.getString(4), c.getLong(5), c.getInt(6) == 1, participants(c.getLong(0))));
            }
        }
        return result;
    }

    private List<Long> participants(long sharedId) {
        List<Long> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT person_id FROM participant WHERE shared_id = ? ORDER BY person_id", strings(sharedId))) {
            while (c.moveToNext()) result.add(c.getLong(0));
        }
        return result;
    }

    private static String[] strings(long... values) {
        String[] result = new String[values.length];
        for (int i = 0; i < values.length; i++) result[i] = Long.toString(values[i]);
        return result;
    }
}
