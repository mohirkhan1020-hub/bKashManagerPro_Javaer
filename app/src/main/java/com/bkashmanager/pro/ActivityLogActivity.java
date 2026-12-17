package com.bkashmanager.pro;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;

public class ActivityLogActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log);

        findViewById(R.id.btnLogBack).setOnClickListener(v -> finish());

        PrefsManager prefs = new PrefsManager(this);
        LinearLayout container = findViewById(R.id.containerLogs);
        JSONArray logs = prefs.getLogs();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < logs.length(); i++) {
            JSONObject l = logs.optJSONObject(i);
            if (l == null) continue;
            View card = inflater.inflate(R.layout.item_activity_log, container, false);
            ((TextView) card.findViewById(R.id.tvLogAction)).setText(l.optString("action", "LOG"));
            ((TextView) card.findViewById(R.id.tvLogTime)).setText(l.optString("time", ""));
            ((TextView) card.findViewById(R.id.tvLogUser)).setText(l.optString("userName", ""));
            ((TextView) card.findViewById(R.id.tvLogDetail)).setText(l.optString("detail", ""));
            container.addView(card);
        }
    }
}
