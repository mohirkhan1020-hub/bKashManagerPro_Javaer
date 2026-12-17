package com.bkashmanager.pro;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private EditText etApiKey, etDbUrl, etAppId, etProjectId, etPin, etKdMain, etKdNoFee, etKdWithFee;
    private TextView tvFirebaseStatus;
    private SwitchCompat switchBiometric, switchDarkMode, switchAutoBackup, switchSafeMode;

    private final ActivityResultLauncher<String[]> pickBackupFileLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handlePickedBackupUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PrefsManager(this);
        switchBiometric = findViewById(R.id.switchBiometric);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        switchAutoBackup = findViewById(R.id.switchAutoBackup);
        etPin = findViewById(R.id.etAppPin);
        etKdMain = findViewById(R.id.etKdMainRate);
        etKdNoFee = findViewById(R.id.etKdNoFeeRate);
        etKdWithFee = findViewById(R.id.etKdWithFeeRate);

        etApiKey = findViewById(R.id.etFbApiKey);
        etDbUrl = findViewById(R.id.etFbDbUrl);
        etAppId = findViewById(R.id.etFbAppId);
        etProjectId = findViewById(R.id.etFbProjectId);
        tvFirebaseStatus = findViewById(R.id.tvFirebaseStatus);

        switchBiometric.setChecked(prefs.isBiometricEnabled());
        switchBiometric.setOnCheckedChangeListener((b, checked) -> prefs.setBiometricEnabled(checked));

        switchDarkMode.setChecked(prefs.isDarkMode());
        switchDarkMode.setOnCheckedChangeListener((b, checked) -> {
            prefs.setDarkMode(checked);
            AppCompatDelegate.setDefaultNightMode(checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });

        switchAutoBackup.setChecked(prefs.isAutoBackupEnabled());
        switchAutoBackup.setOnCheckedChangeListener((b, checked) -> prefs.setAutoBackupEnabled(checked));

        switchSafeMode = findViewById(R.id.switchSafeMode);
        switchSafeMode.setChecked(prefs.isSafeMode());
        switchSafeMode.setOnCheckedChangeListener((b, checked) -> {
            prefs.setSafeMode(checked);
            Toast.makeText(this, checked ? "Safe Mode চালু হয়েছে (ডিলিট লক)" : "Safe Mode বন্ধ করা হয়েছে", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnRestoreFromFirebase).setOnClickListener(v ->
                FirebaseDynamicHelper.restoreFromCloud(this, prefs, this::updateFirebaseStatus));

        findViewById(R.id.btnRecycleBin).setOnClickListener(v -> showRecycleBinDialog());

        etPin.setText(prefs.getPin());
        etKdMain.setText(String.valueOf(prefs.getKdRate()));
        etKdNoFee.setText(String.valueOf(prefs.getKdNoFee()));
        etKdWithFee.setText(String.valueOf(prefs.getKdWithFee()));

        findViewById(R.id.btnSavePinAndRates).setOnClickListener(v -> {
            try {
                prefs.setPin(etPin.getText().toString().trim());
                prefs.saveKdRates(
                        Double.parseDouble(etKdMain.getText().toString().trim()),
                        Double.parseDouble(etKdNoFee.getText().toString().trim()),
                        Double.parseDouble(etKdWithFee.getText().toString().trim())
                );
                Toast.makeText(this, "PIN ও KD রেট সেভ হয়েছে!", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "সঠিক সংখ্যা দিন", Toast.LENGTH_SHORT).show();
            }
        });

        etApiKey.setText(prefs.getFbApiKey());
        etDbUrl.setText(prefs.getFbDbUrl());
        etAppId.setText(prefs.getFbAppId());
        etProjectId.setText(prefs.getFbProjectId());
        updateFirebaseStatus();

        findViewById(R.id.btnSaveFirebase).setOnClickListener(v -> {
            prefs.saveFirebaseConfig(
                    etApiKey.getText().toString().trim(),
                    etDbUrl.getText().toString().trim(),
                    etAppId.getText().toString().trim(),
                    etProjectId.getText().toString().trim()
            );
            boolean ok = FirebaseDynamicHelper.initFromPrefs(this, prefs);
            updateFirebaseStatus();
            Toast.makeText(this, ok ? "Firebase Connected & Synced!" : "Firebase Config Saved!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnExportJson).setOnClickListener(v -> {
            try {
                File exported = BackupExportHelper.exportJsonBackup(this, prefs);
                Toast.makeText(this, "JSON Exported: " + exported.getName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        findViewById(R.id.btnImportJson).setOnClickListener(v ->
                pickBackupFileLauncher.launch(new String[]{"application/json", "text/*", "*/*"}));

        findViewById(R.id.btnExportCsv).setOnClickListener(v -> {
            try {
                File csvFile = BackupExportHelper.exportCsvStatement(this, prefs);
                Toast.makeText(this, "CSV Exported: " + csvFile.getName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "CSV failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        findViewById(R.id.btnDeleteAllData).setOnClickListener(v -> {
            if (prefs.isSafeMode()) {
                Toast.makeText(this, "Safe Mode চালু আছে! আগে Safe Mode বন্ধ করুন।", Toast.LENGTH_LONG).show();
                return;
            }
            final EditText etConfirm = new EditText(this);
            etConfirm.setHint("কনফার্ম করতে DELETE লিখুন");
            new AlertDialog.Builder(this)
                    .setTitle("Danger: Delete All Data")
                    .setMessage("ডিলিট করার আগে অটো ব্যাকআপ সেভ হবে। নিশ্চিত করতে নিচে DELETE লিখুন:")
                    .setView(etConfirm)
                    .setPositiveButton("Confirm Delete", (d, w) -> {
                        if (!"DELETE".equalsIgnoreCase(etConfirm.getText().toString().trim())) {
                            Toast.makeText(this, "সঠিকভাবে DELETE লিখুন", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        try { BackupExportHelper.exportJsonBackup(this, prefs); } catch (Exception ignored) {}
                        prefs.clearAllData();
                        Toast.makeText(this, "Emergency Backup সেভ করে সব ডাটা মুছে ফেলা হয়েছে", Toast.LENGTH_LONG).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        findViewById(R.id.btnSwitchLogout).setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void updateFirebaseStatus() {
        tvFirebaseStatus.setText(prefs.hasFirebaseConfig()
                ? "Firebase Connected (Runtime Config Active)"
                : "Firebase Not Set (Offline Mode Active)");
    }

    private void handlePickedBackupUri(Uri uri) {
        if (uri == null) return;
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            prefs.importAllFromJson(sb.toString());
            etApiKey.setText(prefs.getFbApiKey());
            etDbUrl.setText(prefs.getFbDbUrl());
            etAppId.setText(prefs.getFbAppId());
            etProjectId.setText(prefs.getFbProjectId());
            updateFirebaseStatus();
            Toast.makeText(this, "Backup Imported Successfully!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showRecycleBinDialog() {
        org.json.JSONArray trash = prefs.getTrashUsers();
        if (trash.length() == 0) {
            Toast.makeText(this, "Recycle Bin খালি আছে", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[trash.length()];
        for (int i = 0; i < trash.length(); i++) {
            org.json.JSONObject u = trash.optJSONObject(i);
            names[i] = (u != null ? u.optString("name", "User") : "User") + " (Tap to Restore)";
        }
        new AlertDialog.Builder(this)
                .setTitle("Recycle Bin (" + trash.length() + ")")
                .setItems(names, (d, which) -> {
                    if (prefs.restoreTrashUser(which)) {
                        Toast.makeText(this, "ইউজার সফলভাবে Restore হয়েছে!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }
}
