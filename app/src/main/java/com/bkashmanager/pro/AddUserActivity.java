package com.bkashmanager.pro;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AddUserActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_user);

        PrefsManager prefs = new PrefsManager(this);
        EditText etName = findViewById(R.id.etUserName);
        EditText etMobile = findViewById(R.id.etMobile);
        EditText etAmount = findViewById(R.id.etLendenAmount);
        EditText etNote = findViewById(R.id.etUserNote);
        EditText etDueDate = findViewById(R.id.etDueDate);
        Spinner spMethod = findViewById(R.id.spMethod);
        Button btnSave = findViewById(R.id.btnSaveUser);

        String[] methods = {"bKash", "Nagad", "VIP", "Cash"};
        spMethod.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, methods));

        btnSave.setOnClickListener(v -> Toast.makeText(this, "সেভ করতে বাটনটি চেপে ধরে রাখুন (Hold to Confirm)", Toast.LENGTH_SHORT).show());
        btnSave.setOnLongClickListener(v -> {
            String name = etName.getText().toString().trim();
            String mobile = etMobile.getText().toString().trim();
            String amtStr = etAmount.getText().toString().trim();
            String note = etNote.getText().toString().trim();
            String dueDate = etDueDate.getText().toString().trim();
            String method = spMethod.getSelectedItem().toString();

            if (name.isEmpty() || amtStr.isEmpty()) {
                Toast.makeText(this, "নাম ও Lenden Amount দিন", Toast.LENGTH_SHORT).show();
                return true;
            }

            double amount = Double.parseDouble(amtStr);
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());

            try {
                JSONArray users = prefs.getUsers();
                JSONObject u = new JSONObject();
                u.put("name", name);
                u.put("mobile", mobile);
                u.put("lenden", amount);
                u.put("paid", 0.0);
                u.put("method", method);
                u.put("dueDate", dueDate);
                u.put("date", today);
                users.put(u);
                prefs.saveUsers(users);

                prefs.addTransaction(name, mobile, today, method, -amount, "LENDEN", note);
                prefs.addLog("CREATE_USER", name, "নতুন গ্রাহক যোগ — ৳" + amount + " (" + method + ")", nowTime);

                if (prefs.hasFirebaseConfig()) FirebaseDynamicHelper.initFromPrefs(this, prefs);
                FeedbackHelper.playSuccess(this);
                Toast.makeText(this, "User Saved!", Toast.LENGTH_SHORT).show();
                finish();
            } catch (JSONException e) {
                Toast.makeText(this, "Error saving user", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }
}
