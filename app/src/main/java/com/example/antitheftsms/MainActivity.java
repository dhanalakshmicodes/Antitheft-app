package com.example.antitheftsms;

import android.Manifest;
import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.location.LocationManager;


import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST = 100;

    EditText etTrusted, etSecret;
    Button btnSave, btnAdmin, btnDnd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind views
        etTrusted = findViewById(R.id.etTrustedNumber);
        etSecret  = findViewById(R.id.etSecretCode);
        btnSave   = findViewById(R.id.btnSave);
        btnAdmin  = findViewById(R.id.btnEnableAdmin);
        btnDnd    = findViewById(R.id.btnEnableDnd);

        requestPermissionsIfNeeded();

        SharedPreferences prefs =
                getSharedPreferences("AntiTheftPrefs", MODE_PRIVATE);

        // Load saved data
        etTrusted.setText(prefs.getString("trusted_number", ""));
        etSecret.setText(prefs.getString("secret_code", ""));

        updatePermissionButtons();

        /* 🔒 ENABLE DEVICE ADMIN */
        btnAdmin.setOnClickListener(v -> {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);

            ComponentName admin =
                    new ComponentName(this, MyDeviceAdminReceiver.class);

            if (dpm != null && !dpm.isAdminActive(admin)) {
                Intent intent =
                        new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
                intent.putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Required for remote lock via SMS");
                startActivity(intent);
            } else {
                Toast.makeText(this,
                        "Device Admin already enabled",
                        Toast.LENGTH_SHORT).show();
            }
        });

        /* 🔔 ENABLE DND ACCESS */
        btnDnd.setOnClickListener(v -> {
            NotificationManager nm =
                    (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    !nm.isNotificationPolicyAccessGranted()) {

                startActivity(
                        new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            } else {
                Toast.makeText(this,
                        "DND access already enabled",
                        Toast.LENGTH_SHORT).show();
            }
        });

        /* 💾 SAVE SETTINGS */
        btnSave.setOnClickListener(v -> {

            String trusted = etTrusted.getText().toString().trim();
            String secret  = etSecret.getText().toString().trim();

            if (trusted.isEmpty() || secret.isEmpty()) {
                Toast.makeText(this,
                        "Please enter all fields",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Normalize phone numbers
            String[] numbers = trusted.split(",");
            StringBuilder cleaned = new StringBuilder();

            for (String num : numbers) {
                String clean = num.replaceAll("\\D", "");
                if (clean.length() > 10)
                    clean = clean.substring(clean.length() - 10);

                if (!clean.isEmpty()) {
                    if (cleaned.length() > 0) cleaned.append(",");
                    cleaned.append(clean);
                }
            }

            prefs.edit()
                    .putString("trusted_number", cleaned.toString())
                    .putString("secret_code", secret)
                    .apply();

            Toast.makeText(this,
                    "Settings saved successfully",
                    Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionButtons();
    }

    private void updatePermissionButtons() {

        DevicePolicyManager dpm =
                (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);

        ComponentName admin =
                new ComponentName(this, MyDeviceAdminReceiver.class);

        if (dpm != null && dpm.isAdminActive(admin)) {
            btnAdmin.setText("Device Admin Enabled ✔");
            btnAdmin.setEnabled(false);
        }

        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                nm.isNotificationPolicyAccessGranted()) {

            btnDnd.setText("DND Access Enabled ✔");
            btnDnd.setEnabled(false);
        }
    }

    private void requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.RECEIVE_SMS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{
                                Manifest.permission.RECEIVE_SMS,
                                Manifest.permission.READ_SMS,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.SEND_SMS
                        },
                        PERMISSION_REQUEST);
            }
        }
    }
}