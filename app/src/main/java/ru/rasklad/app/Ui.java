package ru.rasklad.app;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.LongConsumer;

import ru.rasklad.app.databinding.ItemRowBinding;

/** Общие кусочки экранов. */
final class Ui {

    private static final Locale RUSSIAN = new Locale("ru");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM", RUSSIAN);
    private static final DateTimeFormatter DAY_AND_YEAR = DateTimeFormatter.ofPattern("d MMMM yyyy", RUSSIAN);
    private static final int CATEGORY_CHIP = 1000;

    private Ui() {
    }

    /** Шапка hero заходит под строку состояния, а снизу содержимое не закрывают ни кнопки, ни клавиатура. */
    static void show(ComponentActivity activity, View root, View hero) {
        EdgeToEdge.enable(activity, SystemBarStyle.dark(Color.TRANSPARENT));
        activity.setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            hero.setPadding(hero.getPaddingLeft(), bars.top, hero.getPaddingRight(), hero.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Убирает сообщение об ошибке, как только человек начал исправлять поле. */
    static void onEdit(TextInputLayout box, EditText field, Runnable action) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                box.setError(null);
                action.run();
            }
        });
    }

    /** Добавляет в список строку без значка. Пустой subtitle прячет вторую строку. */
    static ItemRowBinding addRow(ViewGroup list, String title, String subtitle, String amount) {
        ItemRowBinding row = ItemRowBinding.inflate(LayoutInflater.from(list.getContext()), list, true);
        row.badge.setVisibility(View.GONE);
        list.setClipToOutline(true); // нажатие не вылезает за скругление карточки
        row.title.setText(title);
        row.subtitle.setText(subtitle);
        row.subtitle.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        row.amount.setText(amount);
        return row;
    }

    static void setIcon(ItemRowBinding row, int icon, int color) {
        GradientDrawable square = new GradientDrawable();
        square.setCornerRadius(14 * row.getRoot().getResources().getDisplayMetrics().density);
        square.setColor(color);
        row.badge.setBackground(square);
        row.badge.setVisibility(View.VISIBLE);
        row.icon.setImageResource(icon);
    }

    /** Кружок с первой буквой имени. У одного и того же number цвет всегда один. */
    static void setLetter(ItemRowBinding row, String name, long number) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        int colors = Category.values().length - 1; // серый «Другое» не берём
        circle.setColor(Category.values()[(int) ((number + 1) % colors)].color);
        row.badge.setBackground(circle);
        row.badge.setVisibility(View.VISIBLE);
        row.letter.setText(name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(RUSSIAN));
    }

    static void onClick(ItemRowBinding row, Runnable action) {
        TypedValue ripple = new TypedValue();
        row.getRoot().getContext().getTheme()
                .resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.getRoot().setBackgroundResource(ripple.resourceId);
        row.getRoot().setOnClickListener(view -> action.run());
    }

    /** id чипов постоянные, поэтому выбор переживает поворот экрана. */
    static Chip addChip(ChipGroup group, int id, String text) {
        Chip chip = new Chip(group.getContext(), null, com.google.android.material.R.attr.chipStyle);
        chip.setId(id);
        chip.setText(text);
        chip.setCheckable(true);
        group.addView(chip);
        return chip;
    }

    static void fillCategories(ChipGroup group, Category selected) {
        for (Category category : Category.values()) {
            Chip chip = addChip(group, CATEGORY_CHIP + category.ordinal(), category.title);
            chip.setChipIconResource(category.icon);
            chip.setChipIconTint(ColorStateList.valueOf(category.color));
            float density = group.getResources().getDisplayMetrics().density;
            chip.setChipIconSize(18 * density);
            chip.setIconStartPadding(4 * density);
        }
        group.check(CATEGORY_CHIP + selected.ordinal());
    }

    static Category selectedCategory(ChipGroup group) {
        return Category.values()[group.getCheckedChipId() - CATEGORY_CHIP];
    }

    static String dayName(Context context, long day) {
        long today = LocalDate.now().toEpochDay();
        if (day == today) return context.getString(R.string.today);
        if (day == today - 1) return context.getString(R.string.yesterday);
        LocalDate date = LocalDate.ofEpochDay(day);
        return date.format(date.getYear() == LocalDate.now().getYear() ? DAY : DAY_AND_YEAR);
    }

    static void pickDay(Activity activity, long day, LongConsumer onPicked) {
        LocalDate date = LocalDate.ofEpochDay(day);
        DatePickerDialog dialog = new DatePickerDialog(activity,
                (picker, year, month, dayOfMonth) ->
                        onPicked.accept(LocalDate.of(year, month + 1, dayOfMonth).toEpochDay()),
                date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    static void confirm(Context context, String question, int button, Runnable action) {
        new MaterialAlertDialogBuilder(context)
                .setMessage(question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(button, (dialog, which) -> action.run())
                .show();
    }
}
