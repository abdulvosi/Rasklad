package ru.rasklad.app;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ru.rasklad.app.databinding.ActivitySharedBinding;

/** Общий расход: кто платил и на кого делим. */
public final class SharedActivity extends AppCompatActivity {

    static final String ID = "id";
    static final String COMPANY = "company";

    private static final int PAYER_CHIP = 2000;
    private static final int PARTICIPANT_CHIP = 3000;

    private ActivitySharedBinding views;
    private List<Person> people;
    private long me;
    private long day;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivitySharedBinding.inflate(getLayoutInflater());
        Ui.show(this, views.getRoot(), views.hero);
        Store store = Store.get(this);
        long id = getIntent().getLongExtra(ID, 0);
        SharedExpense old = id == 0 ? null : store.shared(id);
        long companyId = old == null ? getIntent().getLongExtra(COMPANY, 0) : old.companyId;
        Expense myOld = old == null ? null : store.expenseOfShared(id);
        people = store.people(companyId);

        views.toolbar.setTitle(R.string.new_shared);
        views.toolbar.setNavigationOnClickListener(view -> finish());
        for (int i = 0; i < people.size(); i++) {
            Person person = people.get(i);
            if (person.me) me = person.id;
            Ui.addChip(views.payer, PAYER_CHIP + i, person.name)
                    .setChecked(old == null ? person.me : old.payerId == person.id);
            Ui.addChip(views.participants, PARTICIPANT_CHIP + i, person.name)
                    .setChecked(old == null || old.participants.contains(person.id));
        }
        Ui.fillCategories(views.categories, myOld == null ? Category.FOOD : myOld.category);
        day = old == null ? LocalDate.now().toEpochDay() : old.day;
        if (state != null) day = state.getLong("day");
        if (old != null) {
            views.toolbar.inflateMenu(R.menu.edit);
            views.toolbar.setOnMenuItemClickListener(item -> {
                Ui.confirm(this, getString(R.string.delete_shared), R.string.delete, () -> {
                    store.deleteShared(id);
                    finish();
                });
                return true;
            });
            if (state == null) {
                views.amount.setText(Money.forInput(old.amount));
                views.note.setText(old.note);
                views.mine.setChecked(myOld != null);
            }
        } else if (state == null) {
            views.amount.requestFocus();
        }

        showDay(day);
        views.date.setOnClickListener(view -> Ui.pickDay(this, day, this::showDay));
        views.mine.setOnCheckedChangeListener((button, checked) -> update());
        views.participants.setOnCheckedStateChangeListener((group, checked) -> update());
        Ui.onEdit(views.amountBox, views.amount, this::update);
        views.save.setOnClickListener(view -> {
            long amount = Money.parse(String.valueOf(views.amount.getText()));
            List<Long> participants = participants();
            if (amount == Money.INVALID) {
                views.amountBox.setError(getString(R.string.amount_error));
                views.amount.requestFocus();
                return;
            }
            if (participants.isEmpty()) return;
            long payer = people.get(views.payer.getCheckedChipId() - PAYER_CHIP).id;
            Category category = views.mine.isChecked() ? Ui.selectedCategory(views.categories) : null;
            store.saveShared(new SharedExpense(old == null ? 0 : id, companyId, payer, amount,
                    String.valueOf(views.note.getText()).trim(), day, false, participants), me, category);
            finish();
        });
        update();
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle state) {
        super.onRestoreInstanceState(state);
        update();
    }

    private List<Long> participants() {
        List<Long> result = new ArrayList<>();
        for (int id : views.participants.getCheckedChipIds()) result.add(people.get(id - PARTICIPANT_CHIP).id);
        return result;
    }

    private void update() {
        List<Long> participants = participants();
        long amount = Money.parse(String.valueOf(views.amount.getText()));
        views.save.setEnabled(!participants.isEmpty());
        if (participants.isEmpty()) {
            views.splitText.setText(R.string.split_error);
        } else {
            views.splitText.setText(amount == Money.INVALID ? ""
                    : getString(R.string.split_equal, Money.format(amount / participants.size())));
        }
        boolean mine = participants.contains(me);
        int category = mine && views.mine.isChecked() ? View.VISIBLE : View.GONE;
        views.mine.setVisibility(mine ? View.VISIBLE : View.GONE);
        views.categoriesTitle.setVisibility(category);
        views.categories.setVisibility(category);
    }

    private void showDay(long value) {
        day = value;
        views.date.setText(Ui.dayName(this, value));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("day", day);
    }
}
