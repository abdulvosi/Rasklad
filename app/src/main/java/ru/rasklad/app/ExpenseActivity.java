package ru.rasklad.app;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;

import ru.rasklad.app.databinding.ActivityExpenseBinding;

/** Новая личная трата или правка старой. */
public final class ExpenseActivity extends AppCompatActivity {

    static final String ID = "id";

    private ActivityExpenseBinding views;
    private long day;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivityExpenseBinding.inflate(getLayoutInflater());
        Ui.show(this, views.getRoot(), views.hero);
        Store store = Store.get(this);
        long id = getIntent().getLongExtra(ID, 0);
        Expense old = id == 0 ? null : store.expense(id);

        views.toolbar.setTitle(old == null ? R.string.new_expense : R.string.edit_expense);
        views.toolbar.setNavigationOnClickListener(view -> finish());
        Ui.fillCategories(views.categories, old == null ? Category.FOOD : old.category);
        day = old == null ? LocalDate.now().toEpochDay() : old.day;
        if (state != null) day = state.getLong("day");
        if (old != null) {
            views.toolbar.inflateMenu(R.menu.edit);
            views.toolbar.setOnMenuItemClickListener(item -> {
                Ui.confirm(this, getString(R.string.delete_expense), R.string.delete, () -> {
                    store.deleteExpense(id);
                    finish();
                });
                return true;
            });
            if (state == null) {
                views.amount.setText(Money.forInput(old.amount));
                views.note.setText(old.note);
            }
        }
        if (old == null && state == null) views.amount.requestFocus();
        Ui.onEdit(views.amountBox, views.amount, () -> {
        });
        showDay(day);
        views.date.setOnClickListener(view -> Ui.pickDay(this, day, this::showDay));
        views.save.setOnClickListener(view -> {
            long amount = Money.parse(String.valueOf(views.amount.getText()));
            if (amount == Money.INVALID) {
                views.amountBox.setError(getString(R.string.amount_error));
                views.amount.requestFocus();
                return;
            }
            store.saveExpense(old == null ? 0 : id, amount, Ui.selectedCategory(views.categories),
                    String.valueOf(views.note.getText()).trim(), day);
            finish();
        });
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
