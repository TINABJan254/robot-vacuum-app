package com.ht.robotvacuumapp.view.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.model.local.TokenManager;
import com.ht.robotvacuumapp.view.admin.AdminManagementActivity;
import com.ht.robotvacuumapp.view.auth.LoginActivity;
import com.ht.robotvacuumapp.view.profile.ProfileFragment;

public class MainActivity extends AppCompatActivity {
    private static final String ROBOTS = "robots";
    private static final String PROFILE = "profile";
    private static final String SELECTED_TAB = "selected_tab";
    private int selectedTab;
    private boolean navigationEnabled = true;
    private boolean navigatingToLogin;
    private View tabRobot, tabMine;

    private final OnBackPressedCallback backToRobots = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() {
            if (navigationEnabled) showTab(0);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (routeSession()) return;
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        tabRobot = findViewById(R.id.tab_robot);
        tabMine = findViewById(R.id.tab_mine);
        if (isAdminHome()) {
            ((ImageView) findViewById(R.id.img_tab_robot)).setImageResource(R.drawable.ic_nav_cube);
            ((TextView) findViewById(R.id.tv_tab_robot)).setText(R.string.tab_management);
        }
        tabRobot.setOnClickListener(v -> showTab(0));
        tabMine.setOnClickListener(v -> showTab(1));
        getOnBackPressedDispatcher().addCallback(this, backToRobots);
        showTab(savedInstanceState == null ? 0 : savedInstanceState.getInt(SELECTED_TAB, 0));
    }

    protected boolean isAdminHome() { return false; }

    protected Fragment createHomeFragment() { return new RobotListFragment(); }

    private boolean routeSession() {
        TokenManager tokens = TokenManager.getInstance(this);
        if (!tokens.isLoggedIn()) {
            openLogin(null);
            return true;
        }
        boolean admin = "ADMIN".equals(tokens.getUserRole());
        if (admin != isAdminHome()) {
            startActivity(new Intent(this, admin ? AdminManagementActivity.class : MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return true;
        }
        return false;
    }

    @Override protected void onStart() {
        super.onStart();
        if (!isFinishing() && !navigatingToLogin) routeSession();
    }

    private void showTab(int tab) {
        FragmentManager manager = getSupportFragmentManager();
        if (!navigationEnabled || isFinishing() || manager.isStateSaved()) return;
        Fragment robots = manager.findFragmentByTag(ROBOTS);
        Fragment profile = manager.findFragmentByTag(PROFILE);
        Fragment target = tab == 0 ? robots : profile;
        Fragment other = tab == 0 ? profile : robots;
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (other != null) {
            transaction.hide(other).setMaxLifecycle(other, Lifecycle.State.STARTED);
        }
        // Add each tab once, then show/hide it to keep its data and scroll position.
        if (target == null) {
            target = tab == 0 ? createHomeFragment() : new ProfileFragment();
            transaction.add(R.id.main_content, target, tab == 0 ? ROBOTS : PROFILE);
        } else {
            transaction.show(target);
        }
        selectedTab = tab;
        transaction.setMaxLifecycle(target, Lifecycle.State.RESUMED).commitNow();
        renderTabs();
    }

    private void renderTabs() {
        int active = ContextCompat.getColor(this, R.color.primary_green);
        int inactive = ContextCompat.getColor(this, R.color.text_secondary);
        ((ImageView) findViewById(R.id.img_tab_robot)).setColorFilter(selectedTab == 0 ? active : inactive);
        ((TextView) findViewById(R.id.tv_tab_robot)).setTextColor(selectedTab == 0 ? active : inactive);
        ((ImageView) findViewById(R.id.img_tab_mine)).setColorFilter(selectedTab == 1 ? active : inactive);
        ((TextView) findViewById(R.id.tv_tab_mine)).setTextColor(selectedTab == 1 ? active : inactive);
        tabRobot.setSelected(selectedTab == 0);
        tabMine.setSelected(selectedTab == 1);
        backToRobots.setEnabled(selectedTab == 1);
    }

    public void setNavigationEnabled(boolean enabled) {
        navigationEnabled = enabled;
        if (tabRobot != null) tabRobot.setEnabled(enabled);
        if (tabMine != null) tabMine.setEnabled(enabled);
    }

    public void openLogin(String message) {
        if (navigatingToLogin) return;
        navigatingToLogin = true;
        if (message != null) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(SELECTED_TAB, selectedTab);
        super.onSaveInstanceState(outState);
    }
}
