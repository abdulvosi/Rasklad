package ru.rasklad.app;

import java.util.List;

/**
 * Запись общего счёта: payerId заплатил amount за всех из participants.
 * Возврат долга хранится так же: должник «заплатил» за одного человека.
 */
final class SharedExpense {
    final long id;
    final long companyId;
    final long payerId;
    final long amount;
    final String note;
    final long day;
    final boolean payment;
    final List<Long> participants;

    SharedExpense(long id, long companyId, long payerId, long amount, String note, long day,
                  boolean payment, List<Long> participants) {
        this.id = id;
        this.companyId = companyId;
        this.payerId = payerId;
        this.amount = amount;
        this.note = note;
        this.day = day;
        this.payment = payment;
        this.participants = participants;
    }

    /** Доля человека. Лишние копейки достаются первым в списке, сумма долей всегда равна amount. */
    long shareOf(long personId) {
        int index = participants.indexOf(personId);
        if (index < 0) return 0;
        int count = participants.size();
        return amount / count + (index < amount % count ? 1 : 0);
    }
}
