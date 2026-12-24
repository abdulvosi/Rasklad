package ru.rasklad.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class CalculationsTest {

    private final List<Person> people = Arrays.asList(
            new Person(1, "Я", true), new Person(2, "Аня", false), new Person(3, "Тимур", false));

    private static SharedExpense paid(long payer, long amount, Long... participants) {
        return new SharedExpense(0, 1, payer, amount, "", 0, false, Arrays.asList(participants));
    }

    @Test
    public void readsMoney() {
        assertEquals(125050, Money.parse("1 250,50"));
        assertEquals(125050, Money.parse("1250.5"));
        assertEquals(500, Money.parse("5."));
        for (String bad : new String[]{"", "0", "0,00", "abc", "-5", "1,234", "1.2.3", "9999999999"}) {
            assertEquals(bad, Money.INVALID, Money.parse(bad));
        }
    }

    @Test
    public void writesMoney() {
        assertEquals("1\u00A0234\u00A0567\u00A0₽", Money.format(123456700));
        assertEquals("999\u00A0₽", Money.format(99900));
        assertEquals("−10,05\u00A0₽", Money.format(-1005));
        assertEquals("1250,50", Money.forInput(125050));
        assertEquals(123456789, Money.parse(Money.forInput(123456789)));
    }

    @Test
    public void sharesAddUpToTheWholeAmount() {
        SharedExpense record = paid(1, 10000, 1L, 2L, 3L);
        assertEquals(3334, record.shareOf(1));
        assertEquals(3333, record.shareOf(2));
        assertEquals(3333, record.shareOf(3));
        assertEquals(0, record.shareOf(4));
    }

    @Test
    public void friendsOweThePayer() {
        Map<Long, Long> balances = Debts.balances(people, Collections.singletonList(paid(1, 90000, 1L, 2L, 3L)));
        assertEquals(60000L, (long) balances.get(1L));
        List<Debts.Transfer> transfers = Debts.transfers(balances);
        assertEquals(2, transfers.size());
        for (Debts.Transfer transfer : transfers) {
            assertEquals(1, transfer.to);
            assertEquals(30000, transfer.amount);
        }
    }

    @Test
    public void paymentClosesTheDebt() {
        SharedExpense dinner = paid(1, 50000, 1L, 2L);
        SharedExpense back = new SharedExpense(0, 1, 2, 25000, "", 0, true, Collections.singletonList(1L));
        assertTrue(Debts.transfers(Debts.balances(people, Arrays.asList(dinner, back))).isEmpty());
    }

    @Test
    public void transfersAlwaysSettleEveryone() {
        Random random = new Random(7);
        for (int round = 0; round < 500; round++) {
            int count = 2 + random.nextInt(7);
            List<Person> group = new ArrayList<>();
            for (long id = 1; id <= count; id++) group.add(new Person(id, "p" + id, id == 1));
            List<SharedExpense> records = new ArrayList<>();
            for (int i = random.nextInt(12); i >= 0; i--) {
                List<Long> participants = new ArrayList<>();
                for (Person person : group) if (random.nextBoolean()) participants.add(person.id);
                if (participants.isEmpty()) participants.add(1L);
                records.add(new SharedExpense(0, 1, 1 + random.nextInt(count), 1 + random.nextInt(1000000),
                        "", 0, false, participants));
            }
            Map<Long, Long> balances = Debts.balances(group, records);
            List<Debts.Transfer> transfers = Debts.transfers(balances);
            assertTrue(transfers.size() < count);
            for (Debts.Transfer transfer : transfers) {
                assertTrue(transfer.amount > 0);
                balances.merge(transfer.from, transfer.amount, Long::sum);
                balances.merge(transfer.to, -transfer.amount, Long::sum);
            }
            for (long balance : balances.values()) assertEquals(0, balance);
        }
    }
}
