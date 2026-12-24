package ru.rasklad.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ru.rasklad.app.databinding.DialogFieldsBinding;
import ru.rasklad.app.databinding.FragmentCompaniesBinding;
import ru.rasklad.app.databinding.ItemRowBinding;

/** Список компаний с общим счётом. */
public final class CompaniesFragment extends Fragment {

    private FragmentCompaniesBinding views;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        views = FragmentCompaniesBinding.inflate(inflater, parent, false);
        views.add.setOnClickListener(view -> askCompany());
        return views.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        Store store = Store.get(requireContext());
        List<Company> companies = store.companies();
        views.list.removeAllViews();
        views.list.setVisibility(companies.isEmpty() ? View.GONE : View.VISIBLE);
        views.empty.setVisibility(companies.isEmpty() ? View.VISIBLE : View.GONE);
        long owed = 0, owe = 0;
        for (Company company : companies) {
            List<Person> people = store.people(company.id);
            Map<Long, Long> balances = Debts.balances(people, store.sharedOfCompany(company.id));
            long mine = 0;
            List<String> names = new ArrayList<>();
            for (Person person : people) {
                names.add(person.name);
                if (person.me) mine = balances.get(person.id);
            }
            ItemRowBinding row = Ui.addRow(views.list, company.name, String.join(", ", names), "");
            Ui.setLetter(row, company.name, company.id);
            if (mine > 0) owed += mine;
            else owe -= mine;
            row.amount.setText(mine == 0 ? "0 ₽" : (mine > 0 ? "+" : "") + Money.format(mine));
            row.amount.setTextColor(requireContext().getColor(
                    mine > 0 ? R.color.good : mine < 0 ? R.color.error : R.color.on_surface_variant));
            Ui.onClick(row, () -> open(company.id));
        }
        String theyOwe = getString(R.string.they_owe, Money.format(owed));
        String youOwe = getString(R.string.you_owe, Money.format(owe));
        views.balance.setText(owed > 0 ? theyOwe : owe > 0 ? youOwe : getString(R.string.you_settled));
        views.secondBalance.setText(youOwe);
        views.secondBalance.setVisibility(owed > 0 && owe > 0 ? View.VISIBLE : View.GONE);
    }

    private void askCompany() {
        DialogFieldsBinding fields = DialogFieldsBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.new_company)
                .setView(fields.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.create, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = String.valueOf(fields.first.getText()).trim();
            List<String> friends = names(String.valueOf(fields.second.getText()));
            fields.firstBox.setError(name.isEmpty() ? getString(R.string.company_name_error) : null);
            fields.secondBox.setError(friends.isEmpty() ? getString(R.string.company_people_error) : null);
            if (name.isEmpty() || friends.isEmpty()) return;
            dialog.dismiss();
            open(Store.get(requireContext()).addCompany(name, getString(R.string.me), friends));
        });
    }

    /** «Аня, Тимур, аня» → Аня и Тимур: пустые имена и повторы пропускаем. */
    private List<String> names(String text) {
        List<String> result = new ArrayList<>();
        for (String part : text.split("[,;\\n]")) {
            String name = part.trim();
            boolean repeated = name.equalsIgnoreCase(getString(R.string.me));
            for (String known : result) repeated |= known.equalsIgnoreCase(name);
            if (!name.isEmpty() && !repeated) result.add(name);
        }
        return result;
    }

    private void open(long companyId) {
        startActivity(new Intent(getContext(), CompanyActivity.class).putExtra(CompanyActivity.ID, companyId));
    }
}
