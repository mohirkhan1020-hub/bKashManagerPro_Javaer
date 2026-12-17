package com.bkashmanager.pro;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionsActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private LinearLayout container;
    private TextView tvTxCount, btnTxAll, btnTxToday, btnTxMonth;
    private String query = "";
    private String dateFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        findViewById(R.id.btnTxBack).setOnClickListener(v -> finish());
        prefs = new PrefsManager(this);
        container = findViewById(R.id.containerTransactions);
        tvTxCount = findViewById(R.id.tvTxCount);
        btnTxAll = findViewById(R.id.btnTxFilterAll);
        btnTxToday = findViewById(R.id.btnTxFilterToday);
        btnTxMonth = findViewById(R.id.btnTxFilterMonth);
        EditText etSearch = findViewById(R.id.etSearchTx);

        btnTxAll.setOnClickListener(v -> { dateFilter = "ALL"; updateDateStyles(); renderTransactions(); });
        btnTxToday.setOnClickListener(v -> { dateFilter = "TODAY"; updateDateStyles(); renderTransactions(); });
        btnTxMonth.setOnClickListener(v -> { dateFilter = "MONTH"; updateDateStyles(); renderTransactions(); });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString().trim().toLowerCase(Locale.getDefault());
                renderTransactions();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        updateDateStyles();
        renderTransactions();
    }

    private void updateDateStyles() {
        btnTxAll.setBackgroundResource("ALL".equals(dateFilter) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnTxAll.setTextColor("ALL".equals(dateFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
        btnTxToday.setBackgroundResource("TODAY".equals(dateFilter) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnTxToday.setTextColor("TODAY".equals(dateFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
        btnTxMonth.setBackgroundResource("MONTH".equals(dateFilter) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnTxMonth.setTextColor("MONTH".equals(dateFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
    }

    private void renderTransactions() {
        container.removeAllViews();
        JSONArray txs = prefs.getTransactions();
        LayoutInflater inflater = LayoutInflater.from(this);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String monthPrefix = today.substring(0, 7);
        int shown = 0;

        for (int i = 0; i < txs.length(); i++) {
            JSONObject t = txs.optJSONObject(i);
            if (t == null) continue;
            String user = t.optString("userName", "");
            String date = t.optString("date", "");
            String method = t.optString("method", "bKash");
            double amt = t.optDouble("amount", 0.0);
            String type = t.optString("type", "");

            if ("TODAY".equals(dateFilter) && !today.equals(date)) continue;
            if ("MONTH".equals(dateFilter) && !date.startsWith(monthPrefix)) continue;
            if (!query.isEmpty() && !user.toLowerCase(Locale.getDefault()).contains(query)
                    && !method.toLowerCase(Locale.getDefault()).contains(query)) continue;

            View row = inflater.inflate(R.layout.item_transaction_row, container, false);
            TextView tvArrow = row.findViewById(R.id.tvTxArrow);
            TextView tvUser = row.findViewById(R.id.tvTxUser);
            TextView tvSub = row.findViewById(R.id.tvTxSub);
            TextView tvAmount = row.findViewById(R.id.tvTxAmount);

            tvUser.setText(user);
            tvSub.setText(date + " (" + method + ")");

            boolean isPositive = "PAYMENT".equalsIgnoreCase(type) || amt > 0;
            if ("LENDEN".equalsIgnoreCase(type)) isPositive = false;

            if (isPositive) {
                tvArrow.setBackgroundResource(R.drawable.bg_circle_green);
                tvArrow.setText("↑");
                tvAmount.setText(String.format(Locale.getDefault(), "+৳%.2f", Math.abs(amt)));
                tvAmount.setTextColor(Color.parseColor("#16A34A"));
            } else {
                tvArrow.setBackgroundResource(R.drawable.bg_circle_magenta);
                tvArrow.setText("↓");
                tvAmount.setText(String.format(Locale.getDefault(), "-৳%.2f", Math.abs(amt)));
                tvAmount.setTextColor(Color.parseColor("#E2136E"));
            }

            // Open bKash-style digital receipt popup on click
            row.setOnClickListener(v -> ReceiptDialogHelper.show(this, t));
            container.addView(row);
            shown++;
        }
        tvTxCount.setText(shown + " tx");
    }
}
