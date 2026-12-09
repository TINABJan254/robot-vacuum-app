package com.ht.robotvacuumapp.view.admin;

import androidx.fragment.app.Fragment;
import com.ht.robotvacuumapp.view.home.MainActivity;

/** Admin home shares the account tab and session navigation with the user home. */
public class AdminManagementActivity extends MainActivity {
    @Override protected boolean isAdminHome() { return true; }

    @Override protected Fragment createHomeFragment() { return new AdminManagementFragment(); }
}
