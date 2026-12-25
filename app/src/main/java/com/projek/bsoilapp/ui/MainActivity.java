package com.projek.bsoilapp.ui;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.ui.control.ControlFragment;
import com.projek.bsoilapp.ui.dashboard.DashboardFragment;

/**
 * Hosts the two main screens. A single activity keeps the shared Firebase
 * listeners alive while the user switches between Dashboard and Kontrol.
 */
public final class MainActivity extends AppCompatActivity {

    private static final String TAG_DASHBOARD = "dashboard";
    private static final String TAG_CONTROL = "control";

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);

        configureSystemBars();
        bottomNavigation = findViewById(R.id.bottomNav);
        applyWindowInsets();
        setupNavigation(savedInstanceState);
    }

    private void configureSystemBars() {
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
    }

    private void applyWindowInsets() {
        final android.view.View root = findViewById(R.id.root);
        final android.view.View container = findViewById(R.id.fragmentContainer);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            container.setPadding(0, bars.top, 0, 0);
            bottomNavigation.setPadding(
                    bottomNavigation.getPaddingLeft(),
                    bottomNavigation.getPaddingTop(),
                    bottomNavigation.getPaddingRight(),
                    bars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void setupNavigation(Bundle savedInstanceState) {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_control) {
                showScreen(TAG_CONTROL, ControlFragment.class);
            } else {
                showScreen(TAG_DASHBOARD, DashboardFragment.class);
            }
            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    private void showScreen(String tag, Class<? extends Fragment> fragmentClass) {
        FragmentManager manager = getSupportFragmentManager();
        Fragment current = manager.findFragmentById(R.id.fragmentContainer);
        if (current != null && tag.equals(current.getTag())) {
            return;
        }

        Fragment target = manager.findFragmentByTag(tag);
        if (target == null) {
            try {
                target = fragmentClass.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException exception) {
                return;
            }
        }

        manager.beginTransaction()
                .replace(R.id.fragmentContainer, target, tag)
                .commit();
    }
}
