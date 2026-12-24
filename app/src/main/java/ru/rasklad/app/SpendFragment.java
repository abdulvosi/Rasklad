package ru.rasklad.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ru.rasklad.app.databinding.DialogFieldsBinding;
import ru.rasklad.app.databinding.FragmentSpendBinding;
import ru.rasklad.app.databinding.ItemRowBinding;

/** Личные траты за выбранный месяц. */
public final class SpendFragment extends Fragment {

    private static final String LIMIT = "limit";
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL yyyy", new Locale("ru"));

    private FragmentSpendBinding views;
    private YearMonth month;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        month = state == null ? YearMonth.now() : YearMonth.parse(state.getString("month"));
        views = FragmentSpendBinding.inflate(inflater, parent, false);
        views.previous.setOnClickListener(view -> showMonth(month.minusMonths(1)));
        views.next.setOnClickListener(view -> showMonth(month.plusMonths(1)));
        views.add.setOnClickListener(view -> startActivity(new Intent(getContext(), ExpenseActivity.class)));
        views.limitButton.setOnClickListener(view -> askLimit());
        return views.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        showMonth(month);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        if (month != null) state.putString("month", month.toString());
    }

    private void showMonth(YearMonth value) {
        month = value;
        List<Expense> expenses = Store.get(requireContext())
                .expenses(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay());
        long total = 0;
        long[] days = new long[month.lengthOfMonth()];
        Map<Category, Long> totals = new EnumMap<>(Category.class);
        for (Expense expense : expenses) {
            total += expense.amount;
            totals.merge(expense.category, expense.amount, Long::sum);
            days[LocalDate.ofEpochDay(expense.day).getDayOfMonth() - 1] += expense.amount;
        }

        String name = month.format(MONTH);
        views.month.setText(name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
        boolean current = !month.isBefore(YearMonth.now());
        views.next.setEnabled(!current);
        views.next.setAlpha(current ? 0.3f : 1);
        views.total.setText(Money.format(total));
        showLimit(total);
        showCategories(totals, total);
        views.days.setDays(days);
        showList(expenses);

        int filled = expenses.isEmpty() ? View.GONE : View.VISIBLE;
        views.daysTitle.setVisibility(filled);
        views.daysCard.setVisibility(filled);
        views.categories.setVisibility(filled);
        views.empty.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showCategories(Map<Category, Long> totals, long total) {
        List<Map.Entry<Category, Long>> sorted = new ArrayList<>(totals.entrySet());
        sorted.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        Map<Category, Long> ordered = new LinkedHashMap<>();
        views.categories.removeAllViews();
        for (Map.Entry<Category, Long> entry : sorted) {
            ordered.put(entry.getKey(), entry.getValue());
            long percent = Math.round(100.0 * entry.getValue() / total);
            ItemRowBinding row = Ui.addRow(views.categories, entry.getKey().title,
                    percent == 0 ? "меньше 1 %" : percent + " %", Money.format(entry.getValue()));
            Ui.setIcon(row, entry.getKey().icon, entry.getKey().color);
        }
        views.donut.setTotals(ordered);
    }

    private void showList(List<Expense> expenses) {
        views.list.removeAllViews();
        LinearLayout card = null;
        long day = Long.MIN_VALUE;
        for (Expense expense : expenses) {
            if (expense.day != day) {
                day = expense.day;
                TextView heading = new TextView(getContext(), null, 0, R.style.Heading);
                float density = getResources().getDisplayMetrics().density;
                heading.setPadding(Math.round(28 * density), Math.round(24 * density), 0, Math.round(8 * density));
                heading.setText(Ui.dayName(requireContext(), day));
                views.list.addView(heading);
                card = new LinearLayout(getContext(), null, 0, R.style.Card);
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                size.setMarginStart(Math.round(16 * density));
                size.setMarginEnd(Math.round(16 * density));
                views.list.addView(card, size);
            }
            String title = expense.note.isEmpty() ? expense.category.title : expense.note;
            String subtitle = expense.note.isEmpty() ? "" : expense.category.title;
            if (expense.sharedId != 0) {
                subtitle += (subtitle.isEmpty() ? "" : " · ") + getString(R.string.from_shared);
            }
            ItemRowBinding row = Ui.addRow(card, title, subtitle, Money.format(expense.amount));
            Ui.setIcon(row, expense.category.icon, expense.category.color);
            Ui.onClick(row, () -> startActivity(expense.sharedId == 0
                    ? new Intent(getContext(), ExpenseActivity.class).putExtra(ExpenseActivity.ID, expense.id)
                    : new Intent(getContext(), SharedActivity.class).putExtra(SharedActivity.ID, expense.sharedId)));
        }
    }

    // Лимит

    private void showLimit(long total) {
        long limit = settings().getLong(LIMIT, 0);
        boolean set = limit > 0;
        views.limitBar.setVisibility(set ? View.VISIBLE : View.GONE);
        views.limitDay.setVisibility(View.GONE);
        views.limitButton.setText(set ? R.string.change_limit : R.string.set_limit);
        if (!set) {
            views.limitText.setText(R.string.no_limit);
            views.limitText.setTextColor(requireContext().getColor(R.color.on_hero_muted));
            return;
        }

        long left = limit - total;
        boolean over = left < 0;
        int color = requireContext().getColor(over ? R.color.hero_error : R.color.accent);
        views.limitBar.setIndicatorColor(color);
        views.limitBar.setProgress((int) Math.min(100, 100 * total / limit));
        views.limitText.setText(getString(over ? R.string.limit_over : R.string.limit_left,
                Money.format(Math.abs(left)), Money.format(limit)));
        views.limitText.setTextColor(over ? color : requireContext().getColor(R.color.on_hero));
        if (left > 0 && month.equals(YearMonth.now())) {
            int daysLeft = month.lengthOfMonth() - LocalDate.now().getDayOfMonth() + 1;
            views.limitDay.setVisibility(View.VISIBLE);
            // целые рубли: копейки в такой подсказке только мешают
            views.limitDay.setText(getString(R.string.limit_per_day, Money.format(left / daysLeft / 100 * 100)));
        }
    }

    private void askLimit() {
        long limit = settings().getLong(LIMIT, 0);
        DialogFieldsBinding fields = DialogFieldsBinding.inflate(getLayoutInflater());
        fields.secondBox.setVisibility(View.GONE);
        fields.firstBox.setHint(getString(R.string.limit_hint));
        fields.first.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        fields.first.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        if (limit > 0) fields.first.setText(Money.forInput(limit));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.limit_title)
                .setView(fields.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null);
        if (limit > 0) builder.setNeutralButton(R.string.remove_limit, (dialog, which) -> saveLimit(0));
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            long value = Money.parse(String.valueOf(fields.first.getText()));
            if (value == Money.INVALID) {
                fields.firstBox.setError(getString(R.string.amount_error));
                return;
            }
            saveLimit(value);
            dialog.dismiss();
        });
    }

    private void saveLimit(long value) {
        settings().edit().putLong(LIMIT, value).apply();
        showMonth(month);
    }

    private SharedPreferences settings() {
        return requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
}
