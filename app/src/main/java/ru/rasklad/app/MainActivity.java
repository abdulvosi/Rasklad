package ru.rasklad.app;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import ru.rasklad.app.databinding.ActivityMainBinding;

public final class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityMainBinding views = ActivityMainBinding.inflate(getLayoutInflater());
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(views.getRoot());
        // под строкой состояния виден фон корня, он того же цвета, что и шапка; снизу отступ делает меню
        ViewCompat.setOnApplyWindowInsetsListener(views.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
        });
        views.tabs.setOnItemSelectedListener(item -> {
            open(item.getItemId() == R.id.tab_spend ? new SpendFragment() : new CompaniesFragment());
            return true;
        });
        views.tabs.setOnItemReselectedListener(item -> {
        });
        if (state == null) open(new SpendFragment());
    }

    private void open(Fragment fragment) {
        getSupportFragmentManager().beginTransaction().replace(R.id.content, fragment).commit();
    }
}
