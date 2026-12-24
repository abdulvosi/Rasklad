package ru.rasklad.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Считает, кто кому должен. */
final class Debts {

    static final class Transfer {
        final long from;
        final long to;
        final long amount;

        Transfer(long from, long to, long amount) {
            this.from = from;
            this.to = to;
            this.amount = amount;
        }
    }

    private Debts() {
    }

    /** Плюс: человеку должны. Минус: должен он. Сумма всех балансов равна нулю. */
    static Map<Long, Long> balances(List<Person> people, List<SharedExpense> records) {
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Person person : people) result.put(person.id, 0L);
        for (SharedExpense record : records) {
            result.merge(record.payerId, record.amount, Long::sum);
            for (long id : record.participants) result.merge(id, -record.shareOf(id), Long::sum);
        }
        return result;
    }

    /**
     * Переводы, после которых все в расчёте. Самый большой должник платит тому,
     * кому должны больше всех, поэтому переводов всегда меньше, чем людей.
     */
    static List<Transfer> transfers(Map<Long, Long> balances) {
        Map<Long, Long> left = new LinkedHashMap<>(balances);
        List<Transfer> result = new ArrayList<>();
        while (true) {
            long debtor = 0, creditor = 0, min = 0, max = 0;
            for (Map.Entry<Long, Long> entry : left.entrySet()) {
                if (entry.getValue() < min) {
                    min = entry.getValue();
                    debtor = entry.getKey();
                }
                if (entry.getValue() > max) {
                    max = entry.getValue();
                    creditor = entry.getKey();
                }
            }
            if (min == 0 || max == 0) return result;
            long amount = Math.min(-min, max);
            result.add(new Transfer(debtor, creditor, amount));
            left.put(debtor, min + amount);
            left.put(creditor, max - amount);
        }
    }
}
