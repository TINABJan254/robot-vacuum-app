package com.ht.robotvacuumapp.view.admin;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.model.local.TokenManager;

public class AdminRobotsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TokenManager tokens = TokenManager.getInstance(this);
        if (!tokens.isLoggedIn() || !"ADMIN".equals(tokens.getUserRole())) {
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_robots);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.admin_robots_root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }
}
