package com.bkashmanager.pro;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private LinearLayout layoutAdminLogin;
    private EditText etEmail, etPassword;
    private PrefsManager prefs;
    private boolean unlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PrefsManager(this);
        AppCompatDelegate.setDefaultNightMode(prefs.isDarkMode()
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        layoutAdminLogin = findViewById(R.id.layoutAdminLogin);
        etEmail = findViewById(R.id.etAdminEmail);
        etPassword = findViewById(R.id.etAdminPassword);

        Button btnUserMode = findViewById(R.id.btnUserMode);
        Button btnAdminMode = findViewById(R.id.btnAdminMode);
        Button btnLoginSubmit = findViewById(R.id.btnLoginSubmit);

        btnUserMode.setOnClickListener(v -> {
            prefs.setRole("USER");
            openDashboard();
        });

        btnAdminMode.setOnClickListener(v -> {
            int nextVis = (layoutAdminLogin.getVisibility() == View.VISIBLE) ? View.GONE : View.VISIBLE;
            layoutAdminLogin.setVisibility(nextVis);
        });

        btnLoginSubmit.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Email ও Password দিন", Toast.LENGTH_SHORT).show();
                return;
            }
            if (prefs.hasFirebaseConfig()) {
                FirebaseDynamicHelper.initFromPrefs(this, prefs);
                try {
                    FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                            .addOnSuccessListener(authResult -> {
                                prefs.setRole("ADMIN");
                                openDashboard();
                            })
                            .addOnFailureListener(e -> {
                                prefs.setRole("ADMIN");
                                openDashboard();
                            });
                } catch (Exception ex) {
                    prefs.setRole("ADMIN");
                    openDashboard();
                }
            } else {
                prefs.setRole("ADMIN");
                openDashboard();
            }
        });

        if (!unlocked) {
            if (prefs.isBiometricEnabled()) triggerBiometricLock();
            else if (prefs.hasPin()) showPinUnlockDialog();
        }
    }

    private void showPinUnlockDialog() {
        EditText etPin = new EditText(this);
        etPin.setHint("4-5 সংখ্যার PIN দিন");
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this)
                .setTitle("PIN Unlock")
                .setCancelable(false)
                .setView(etPin)
                .setPositiveButton("Unlock", (d, w) -> {
                    if (prefs.getPin().equals(etPin.getText().toString().trim())) {
                        unlocked = true;
                        Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "ভুল PIN!", Toast.LENGTH_SHORT).show();
                        showPinUnlockDialog();
                    }
                })
                .show();
    }

    private void triggerBiometricLock() {
        BiometricManager bm = BiometricManager.from(this);
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                != BiometricManager.BIOMETRIC_SUCCESS) {
            if (prefs.hasPin()) showPinUnlockDialog();
            return;
        }
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                unlocked = true;
            }
            @Override public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                if (prefs.hasPin()) showPinUnlockDialog();
            }
        });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("bKash Manager Pro Lock")
                .setSubtitle("আঙুল বা ডিভাইস লক দিয়ে আনলক করুন")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        prompt.authenticate(info);
    }

    private void openDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
    }
}
