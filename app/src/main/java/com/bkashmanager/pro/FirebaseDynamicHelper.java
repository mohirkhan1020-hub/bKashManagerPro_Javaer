package com.bkashmanager.pro;

import android.content.Context;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FirebaseDynamicHelper {
    private static final String CUSTOM_APP_NAME = "bKashCustomSyncApp";

    private static FirebaseApp getOrInitApp(Context context, PrefsManager prefs) {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApiKey(prefs.getFbApiKey().trim())
                .setDatabaseUrl(prefs.getFbDbUrl().trim())
                .setApplicationId(prefs.getFbAppId().trim())
                .setProjectId(prefs.getFbProjectId().trim())
                .build();
        try {
            FirebaseApp existing = FirebaseApp.getInstance(CUSTOM_APP_NAME);
            return existing;
        } catch (IllegalStateException e) {
            return FirebaseApp.initializeApp(context.getApplicationContext(), options, CUSTOM_APP_NAME);
        }
    }

    public static boolean initFromPrefs(Context context, PrefsManager prefs) {
        if (!prefs.hasFirebaseConfig()) return false;
        try {
            FirebaseApp app = getOrInitApp(context, prefs);
            DatabaseReference rootRef = FirebaseDatabase.getInstance(app).getReference("bkash_manager_pro");
            final JSONObject localBackup = prefs.exportAllAsJson();
            final int localUserCount = prefs.getUsers().length();

            rootRef.child("latest_sync").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    int cloudUserCount = 0;
                    if (snapshot.exists() && snapshot.getValue() != null) {
                        try {
                            JSONObject cloudJson = new JSONObject(String.valueOf(snapshot.getValue()));
                            JSONArray cloudUsers = cloudJson.optJSONArray("users");
                            if (cloudUsers != null) cloudUserCount = cloudUsers.length();
                        } catch (Exception ignored) {}
                    }

                    // Protection 1: Block empty local overwrite over non-empty cloud
                    if (localUserCount == 0 && cloudUserCount > 0) {
                        Toast.makeText(context,
                                "সতর্কতা: ক্লাউডে " + cloudUserCount + " জন ইউজার আছে! খালি ডাটা সিঙ্ক বন্ধ করা হয়েছে। Settings থেকে Restore করুন।",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Protection 2: Block sudden massive drop (>50% drop when cloud >= 3)
                    if (cloudUserCount >= 3 && localUserCount < (cloudUserCount / 2)) {
                        Toast.makeText(context,
                                "সতর্কতা: হঠাৎ ডাটা কমে গেছে (Cloud: " + cloudUserCount + ", Local: " + localUserCount + ")! ওভাররাইট ব্লক করা হয়েছে।",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Safe to push + save daily cloud history snapshot
                    String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                    String payload = localBackup.toString();
                    rootRef.child("latest_sync").setValue(payload);
                    rootRef.child("cloud_backups").child(today).setValue(payload);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void restoreFromCloud(Context context, PrefsManager prefs, Runnable onSuccess) {
        if (!prefs.hasFirebaseConfig()) {
            Toast.makeText(context, "আগে Firebase কনফিগ সেভ করুন", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            FirebaseApp app = getOrInitApp(context, prefs);
            DatabaseReference rootRef = FirebaseDatabase.getInstance(app).getReference("bkash_manager_pro");
            rootRef.child("latest_sync").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (!snapshot.exists() || snapshot.getValue() == null) {
                        Toast.makeText(context, "ক্লাউডে কোনো ব্যাকআপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        prefs.importAllFromJson(String.valueOf(snapshot.getValue()));
                        Toast.makeText(context, "Firebase Cloud থেকে সব ডাটা রিস্টোর হয়েছে!", Toast.LENGTH_LONG).show();
                        if (onSuccess != null) onSuccess.run();
                    } catch (Exception e) {
                        Toast.makeText(context, "Restore failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(context, "Cloud Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Toast.makeText(context, "Firebase Init Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
