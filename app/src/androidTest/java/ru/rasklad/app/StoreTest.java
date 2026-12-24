package ru.rasklad.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Работает с базой в памяти и не трогает настоящие записи. */
@RunWith(AndroidJUnit4.class)
public class StoreTest {

    private Store store;

    @Before
    public void open() {
        store = new Store(InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
    }

    @After
    public void close() {
        store.close();
    }

    @Test
    public void keepsExpensesOfTheMonth() {
        store.saveExpense(0, 100, Category.FOOD, "чай", 10);
        store.saveExpense(0, 200, Category.SPORT, "", 20);
        store.saveExpense(0, 300, Category.HOME, "", 40);
        List<Expense> month = store.expenses(1, 31);
        assertEquals(2, month.size());
        assertEquals(Category.SPORT, month.get(0).category);

        store.saveExpense(month.get(1).id, 150, Category.FUN, "кино", 11);
        Expense changed = store.expense(month.get(1).id);
        assertEquals(150, changed.amount);
        assertEquals("кино", changed.note);
        store.deleteExpense(changed.id);
        assertNull(store.expense(changed.id));
    }

    @Test
    public void myShareFollowsTheSharedExpense() {
        long company = store.addCompany("Комната", "Я", Arrays.asList("Аня", "Тимур"));
        List<Person> people = store.people(company);
        long me = people.get(0).id, anna = people.get(1).id, timur = people.get(2).id;
        assertTrue(people.get(0).me);

        store.saveShared(new SharedExpense(0, company, me, 90000, "Ужин", 5, false,
                Arrays.asList(me, anna, timur)), me, Category.FOOD);
        SharedExpense saved = store.sharedOfCompany(company).get(0);
        assertEquals(30000, store.expenseOfShared(saved.id).amount);

        store.saveShared(new SharedExpense(saved.id, company, anna, 80000, "Ужин", 5, false,
                Arrays.asList(me, anna)), me, Category.FUN);
        assertEquals(1, store.sharedOfCompany(company).size());
        assertEquals(2, store.shared(saved.id).participants.size());
        assertEquals(40000, store.expenseOfShared(saved.id).amount);

        store.deleteShared(saved.id);
        assertTrue(store.expenses(0, 100).isEmpty());
    }

    @Test
    public void deletesCompanyWithItsRecords() {
        long company = store.addCompany("Поездка", "Я", Collections.singletonList("Аня"));
        List<Person> people = store.people(company);
        store.saveExpense(0, 500, Category.FOOD, "", 1);
        store.saveShared(new SharedExpense(0, company, people.get(1).id, 1000, "", 1, false,
                Arrays.asList(people.get(0).id, people.get(1).id)), people.get(0).id, Category.TRANSPORT);
        assertEquals(2, store.expenses(0, 10).size());

        store.deleteCompany(company);
        assertTrue(store.companies().isEmpty());
        assertTrue(store.people(company).isEmpty());
        assertEquals(1, store.expenses(0, 10).size());
    }
}
