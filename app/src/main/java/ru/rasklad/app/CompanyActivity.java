package ru.rasklad.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.rasklad.app.databinding.ActivityCompanyBinding;
import ru.rasklad.app.databinding.DialogFieldsBinding;
import ru.rasklad.app.databinding.ItemRowBinding;

/** Одна компания: кто кому должен и история расходов. */
public final class CompanyActivity extends AppCompatActivity {

    static final String ID = "id";

    private ActivityCompanyBinding views;
    private Store store;
    private Company company;
    private final Map<Long, String> names = new LinkedHashMap<>();
    private List<Debts.Transfer> transfers;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        views = ActivityCompanyBinding.inflate(getLayoutInflater());
        Ui.show(this, views.getRoot(), views.hero);
        store = Store.get(this);
        company = store.company(getIntent().getLongExtra(ID, 0));
        if (company == null) {
            finish();
            return;
        }
        views.toolbar.setTitle(company.name);
        views.toolbar.setNavigationOnClickListener(view -> finish());
        views.toolbar.setOnMenuItemClickListener(this::onMenu);
        views.add.setOnClickListener(view -> startActivity(new Intent(this, SharedActivity.class)
                .putExtra(SharedActivity.COMPANY, company.id)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (company != null) refresh();
    }

    private void refresh() {
        List<Person> people = store.people(company.id);
        List<SharedExpense> records = store.sharedOfCompany(company.id);
        long me = 0;
        names.clear();
        for (Person person : people) {
            names.put(person.id, person.name);
            if (person.me) me = person.id;
        }
        views.people.setText(String.join(", ", names.values()));

        Map<Long, Long> balances = Debts.balances(people, records);
        long mine = balances.get(me);
        views.balance.setText(mine > 0 ? getString(R.string.they_owe, Money.format(mine))
                : mine < 0 ? getString(R.string.you_owe, Money.format(-mine)) : getString(R.string.you_settled));
        transfers = Debts.transfers(balances);
        views.transfers.removeAllViews();
        if (transfers.isEmpty()) Ui.addRow(views.transfers, getString(R.string.settled), "", "");
        for (Debts.Transfer transfer : transfers) {
            ItemRowBinding row = Ui.addRow(views.transfers, title(transfer), Money.format(transfer.amount), "");
            Ui.setLetter(row, names.get(transfer.from), transfer.from);
            row.subtitle.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
            row.subtitle.setTextColor(getColor(transfer.to == me ? R.color.good
                    : transfer.from == me ? R.color.error : R.color.on_surface));
            row.action.setVisibility(View.VISIBLE);
            row.action.setText(R.string.returned);
            row.action.setOnClickListener(view -> Ui.confirm(this,
                    getString(R.string.confirm_return, names.get(transfer.from), names.get(transfer.to),
                            Money.format(transfer.amount)), R.string.record, () -> recordReturn(transfer)));
        }

        views.history.removeAllViews();
        views.history.setVisibility(records.isEmpty() ? View.GONE : View.VISIBLE);
        views.empty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        for (SharedExpense record : records) addRecord(record);
    }

    private void addRecord(SharedExpense record) {
        String day = Ui.dayName(this, record.day);
        if (record.payment) {
            ItemRowBinding row = Ui.addRow(views.history, getString(R.string.payment),
                    day + " · " + getString(R.string.transfer, names.get(record.payerId),
                            names.get(record.participants.get(0))), Money.format(record.amount));
            Ui.setIcon(row, R.drawable.ic_return, getColor(R.color.good_icon));
            Ui.onClick(row, () -> Ui.confirm(this, getString(R.string.delete_payment), R.string.delete, () -> {
                store.deleteShared(record.id);
                refresh();
            }));
            return;
        }
        ItemRowBinding row = Ui.addRow(views.history,
                record.note.isEmpty() ? getString(R.string.shared_untitled) : record.note,
                day + " · " + getString(R.string.paid_by, names.get(record.payerId), record.participants.size()),
                Money.format(record.amount));
        Ui.setLetter(row, names.get(record.payerId), record.payerId);
        Ui.onClick(row, () -> startActivity(new Intent(this, SharedActivity.class)
                .putExtra(SharedActivity.ID, record.id)));
    }

    private String title(Debts.Transfer transfer) {
        return getString(R.string.transfer, names.get(transfer.from), names.get(transfer.to));
    }

    private void recordReturn(Debts.Transfer transfer) {
        store.saveShared(new SharedExpense(0, company.id, transfer.from, transfer.amount, "",
                LocalDate.now().toEpochDay(), true, Collections.singletonList(transfer.to)), 0, null);
        refresh();
    }

    private boolean onMenu(MenuItem item) {
        if (item.getItemId() == R.id.share) {
            sendSummary();
        } else if (item.getItemId() == R.id.add_person) {
            askPerson();
        } else {
            Ui.confirm(this, getString(R.string.delete_company_question, company.name), R.string.delete, () -> {
                store.deleteCompany(company.id);
                finish();
            });
        }
        return true;
    }

    private void sendSummary() {
        List<String> lines = new ArrayList<>();
        lines.add(company.name);
        for (Debts.Transfer transfer : transfers) lines.add(title(transfer) + ": " + Money.format(transfer.amount));
        if (transfers.isEmpty()) lines.add(getString(R.string.settled));
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, String.join("\n", lines)), getString(R.string.share_text)));
    }

    private void askPerson() {
        DialogFieldsBinding fields = DialogFieldsBinding.inflate(getLayoutInflater());
        fields.secondBox.setVisibility(View.GONE);
        fields.firstBox.setHint(getString(R.string.person_name));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_person)
                .setView(fields.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.add, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = String.valueOf(fields.first.getText()).trim();
            for (String known : names.values()) {
                if (known.equalsIgnoreCase(name)) {
                    fields.firstBox.setError(getString(R.string.name_taken));
                    return;
                }
            }
            if (name.isEmpty()) return;
            store.addPerson(company.id, name, false);
            dialog.dismiss();
            refresh();
        });
    }
}
