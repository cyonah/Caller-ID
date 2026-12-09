package zorro.dimyon.calleridentity.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

import zorro.dimyon.calleridentity.R;
import zorro.dimyon.calleridentity.databinding.ActivityMainBinding;
import zorro.dimyon.calleridentity.helpers.LoginSaverPrefHelper;

public class MainActivity extends AppCompatActivity {

    /** Permissions the app cannot work without. */
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_STATE
    };

    private ActivityMainBinding binding;

    // POST_NOTIFICATIONS is optional (only used for the "blocked call" notice), so ask only once per launch
    private boolean notificationPromptShown = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                refreshStatus();
                if (hasRequiredPermissions()) {
                    continueSetup();
                } else {
                    Toast.makeText(this, R.string.toast_permissions_required, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> roleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                refreshStatus();
                if (isScreeningRoleHeld()) {
                    continueSetup();
                } else {
                    Toast.makeText(this, R.string.toast_screening_required, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> overlayLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                refreshStatus();
                if (Settings.canDrawOverlays(this)) {
                    continueSetup();
                } else {
                    Toast.makeText(this, R.string.toast_overlay_required, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        MaterialToolbar toolbar = findViewById(R.id.toolbar_include);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }

        binding.loginWithOtpBtn.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        binding.settingBtn.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        binding.searchBtn.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        binding.finishSetupBtn.setOnClickListener(v -> continueSetup());

        // First launch: start the setup walkthrough straight away
        if (savedInstanceState == null && !isSetupComplete()) {
            continueSetup();
        }
    }

    private boolean isSetupComplete() {
        return hasRequiredPermissions() && isScreeningRoleHeld() && Settings.canDrawOverlays(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    /** ------------------------------------------------------------------------------------------ */

    private boolean isLoggedIn() {
        return !new LoginSaverPrefHelper(this).getApiKey().isEmpty();
    }

    private boolean hasRequiredPermissions() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private boolean isScreeningRoleHeld() {
        RoleManager roleManager = (RoleManager) getSystemService(ROLE_SERVICE);
        return roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
    }

    /** Shows what still needs to be done instead of closing the app when a permission is denied. */
    private void refreshStatus() {
        boolean loggedIn = isLoggedIn();
        boolean permissions = hasRequiredPermissions();
        boolean screening = isScreeningRoleHeld();
        boolean overlay = Settings.canDrawOverlays(this);
        boolean allSet = loggedIn && permissions && screening && overlay;

        setStatus(binding.statusAccountTV, loggedIn, R.string.status_account_ok, R.string.status_account_missing);
        setStatus(binding.statusPermissionsTV, permissions, R.string.status_permissions_ok, R.string.status_permissions_missing);
        setStatus(binding.statusScreeningTV, screening, R.string.status_screening_ok, R.string.status_screening_missing);
        setStatus(binding.statusOverlayTV, overlay, R.string.status_overlay_ok, R.string.status_overlay_missing);

        binding.statusTitleTV.setText(allSet ? R.string.status_title_ready : R.string.status_title_setup);

        binding.loginWithOtpBtn.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        binding.finishSetupBtn.setVisibility(permissions && screening && overlay ? View.GONE : View.VISIBLE);
        binding.searchBtn.setEnabled(loggedIn);
    }

    private void setStatus(TextView view, boolean ok, int okText, int missingText) {
        view.setText(getString(ok ? R.string.status_tick : R.string.status_cross, getString(ok ? okText : missingText)));
        view.setTextColor(ContextCompat.getColor(this, ok ? R.color.status_ok : R.color.status_missing));
    }

    /** ------------------------------------------------------------------------------------------ */

    /** Walks through whichever setup step is still missing, one system dialog at a time. */
    private void continueSetup() {
        if (!hasRequiredPermissions() || needsNotificationPermission()) {
            List<String> toAsk = new ArrayList<>();
            for (String permission : REQUIRED_PERMISSIONS) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    toAsk.add(permission);
                }
            }
            if (needsNotificationPermission()) {
                toAsk.add(Manifest.permission.POST_NOTIFICATIONS);
                notificationPromptShown = true; // optional permission: never loop on a denial
            }
            permissionLauncher.launch(toAsk.toArray(new String[0]));
            return;
        }

        if (!isScreeningRoleHeld()) {
            RoleManager roleManager = (RoleManager) getSystemService(ROLE_SERVICE);
            if (roleManager != null) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING));
            }
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            overlayLauncher.launch(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }

        requestBatteryOptimizationExemption();
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !notificationPromptShown;
    }

    @SuppressLint("BatteryLife")
    private void requestBatteryOptimizationExemption() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }
    }
}
