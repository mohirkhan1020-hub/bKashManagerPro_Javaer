package com.bkashmanager.pro;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private TextView tvLifetimeTurnover, tvTotalDue, tvActiveLenden, tvTotalPaid, tvActiveUsers, tvLiveStatus, tvRoleBadge;
    private TextView tvTapBalance, tvBkashLenden, tvBkashJama, tvNagadLenden, tvNagadJama;
    private TextView tvVipLenden, tvVipJama, tvCashLenden, tvCashJama;
    private TextView tvCashflowSummary, tvAllUsersCount, tvUserListHeaderCount;
    private TextView btnFilterAll, btnFilterDue, btnFilterPaid, btnPeriod7d, btnPeriod6m;
    private EditText etSearchUser;
    private LinearLayout containerUserCards;

    private String currentFilter = "ALL";
    private String currentPeriod = "7D";
    private String currentSearch = "";
    private double lastTotalDue = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        prefs = new PrefsManager(this);
        BackupExportHelper.runAutoDailyBackupIfNeeded(this, prefs);

        tvLifetimeTurnover = findViewById(R.id.tvLifetimeTurnover);
        tvTotalDue = findViewById(R.id.tvTotalDue);
        tvActiveLenden = findViewById(R.id.tvActiveLenden);
        tvTotalPaid = findViewById(R.id.tvTotalPaid);
        tvActiveUsers = findViewById(R.id.tvActiveUsers);
        tvLiveStatus = findViewById(R.id.tvLiveStatus);
        tvRoleBadge = findViewById(R.id.tvRoleBadge);
        tvTapBalance = findViewById(R.id.tvTapBalance);

        tvBkashLenden = findViewById(R.id.tvBkashLenden);
        tvBkashJama = findViewById(R.id.tvBkashJama);
        tvNagadLenden = findViewById(R.id.tvNagadLenden);
        tvNagadJama = findViewById(R.id.tvNagadJama);
        tvVipLenden = findViewById(R.id.tvVipLenden);
        tvVipJama = findViewById(R.id.tvVipJama);
        tvCashLenden = findViewById(R.id.tvCashLenden);
        tvCashJama = findViewById(R.id.tvCashJama);

        tvCashflowSummary = findViewById(R.id.tvCashflowSummary);
        btnPeriod7d = findViewById(R.id.btnPeriod7d);
        btnPeriod6m = findViewById(R.id.btnPeriod6m);

        tvAllUsersCount = findViewById(R.id.tvAllUsersCount);
        tvUserListHeaderCount = findViewById(R.id.tvUserListHeaderCount);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterDue = findViewById(R.id.btnFilterDue);
        btnFilterPaid = findViewById(R.id.btnFilterPaid);
        etSearchUser = findViewById(R.id.etSearchUser);
        containerUserCards = findViewById(R.id.containerUserCards);

        // Tap for Balance (3 seconds reveal)
        tvTapBalance.setOnClickListener(v -> {
            tvTapBalance.setText(String.format(Locale.getDefault(), "মোট বাকি: ৳%.2f", lastTotalDue));
            new Handler(Looper.getMainLooper()).postDelayed(() ->
                    tvTapBalance.setText("৳ Tap for Balance"), 3000);
        });

        // Quick Actions Grid
        findViewById(R.id.qaAddUser).setOnClickListener(v -> openAddUser());
        findViewById(R.id.qaRateCalc).setOnClickListener(v -> showKdCalculatorDialog());
        findViewById(R.id.qaTrans).setOnClickListener(v -> startActivity(new Intent(this, TransactionsActivity.class)));
        findViewById(R.id.qaBackup).setOnClickListener(v -> {
            try {
                Toast.makeText(this, "Backup Saved: " + BackupExportHelper.exportJsonBackup(this, prefs).getName(), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Backup error", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnRateCalc).setOnClickListener(v -> showKdCalculatorDialog());
        btnPeriod7d.setOnClickListener(v -> { currentPeriod = "7D"; updatePeriodStyles(); refreshCashflowAnalytics(); });
        btnPeriod6m.setOnClickListener(v -> { currentPeriod = "6M"; updatePeriodStyles(); refreshCashflowAnalytics(); });

        btnFilterAll.setOnClickListener(v -> { currentFilter = "ALL"; updateFilterButtonStyles(); refreshDashboard(); });
        btnFilterDue.setOnClickListener(v -> { currentFilter = "DUE"; updateFilterButtonStyles(); refreshDashboard(); });
        btnFilterPaid.setOnClickListener(v -> { currentFilter = "PAID"; updateFilterButtonStyles(); refreshDashboard(); });

        etSearchUser.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearch = s.toString().trim().toLowerCase(Locale.getDefault());
                renderFilteredUsers();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.navHome).setOnClickListener(v -> refreshDashboard());
        findViewById(R.id.navAddUser).setOnClickListener(v -> openAddUser());
        findViewById(R.id.navTrans).setOnClickListener(v -> startActivity(new Intent(this, TransactionsActivity.class)));
        findViewById(R.id.navLog).setOnClickListener(v -> startActivity(new Intent(this, ActivityLogActivity.class)));
        findViewById(R.id.navSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        updatePeriodStyles();
        updateFilterButtonStyles();
        refreshDashboard();
        checkDueDateReminders();
    }

    private void openAddUser() {
        if (!prefs.isAdmin()) {
            Toast.makeText(this, "শুধুমাত্র Admin নতুন User যোগ করতে পারেন", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this, AddUserActivity.class));
    }

    private void checkDueDateReminders() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        JSONArray users = prefs.getUsers();
        int dueTodayCount = 0;
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u != null && today.equals(u.optString("dueDate", "")) && (u.optDouble("lenden", 0) - u.optDouble("paid", 0)) > 0.01) {
                dueTodayCount++;
            }
        }
        if (dueTodayCount > 0) {
            Toast.makeText(this, "আজ " + dueTodayCount + " জন গ্রাহকের বাকি আদায়ের তারিখ!", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        tvRoleBadge.setText(prefs.isAdmin() ? "Admin" : "User");
        refreshDashboard();
    }

    private void updatePeriodStyles() {
        btnPeriod7d.setBackgroundResource("7D".equals(currentPeriod) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnPeriod7d.setTextColor("7D".equals(currentPeriod) ? Color.WHITE : Color.parseColor("#1F2937"));
        btnPeriod6m.setBackgroundResource("6M".equals(currentPeriod) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnPeriod6m.setTextColor("6M".equals(currentPeriod) ? Color.WHITE : Color.parseColor("#1F2937"));
    }

    private void updateFilterButtonStyles() {
        btnFilterAll.setBackgroundResource("ALL".equals(currentFilter) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnFilterAll.setTextColor("ALL".equals(currentFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
        btnFilterDue.setBackgroundResource("DUE".equals(currentFilter) ? R.drawable.bg_pill_magenta : R.drawable.bg_pill_gray);
        btnFilterDue.setTextColor("DUE".equals(currentFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
        btnFilterPaid.setBackgroundResource("PAID".equals(currentFilter) ? R.drawable.bg_pill_green : R.drawable.bg_pill_gray);
        btnFilterPaid.setTextColor("PAID".equals(currentFilter) ? Color.WHITE : Color.parseColor("#1F2937"));
    }

    private void refreshCashflowAnalytics() {
        JSONArray txs = prefs.getTransactions();
        int maxItems = "7D".equals(currentPeriod) ? Math.min(7, txs.length()) : Math.min(30, txs.length());
        double inflow = 0.0, outflow = 0.0;
        for (int i = 0; i < maxItems; i++) {
            JSONObject t = txs.optJSONObject(i);
            if (t == null) continue;
            double amt = t.optDouble("amount", 0.0);
            if (amt >= 0) inflow += amt;
            else outflow += Math.abs(amt);
        }
        String label = "7D".equals(currentPeriod) ? "৭ দিন" : "৬ মাস";
        tvCashflowSummary.setText(String.format(Locale.getDefault(), "%s সামারি (%d tx): জমা ৳%.2f | ধার ৳%.2f", label, maxItems, inflow, outflow));
    }

    private void refreshDashboard() {
        JSONArray users = prefs.getUsers();
        double totalLenden = 0.0, totalPaid = 0.0;
        int dueUsers = 0, paidUsers = 0;

        Map<String, double[]> methodTotals = new HashMap<>();
        methodTotals.put("bKash", new double[]{0.0, 0.0});
        methodTotals.put("Nagad", new double[]{0.0, 0.0});
        methodTotals.put("VIP", new double[]{0.0, 0.0});
        methodTotals.put("Cash", new double[]{0.0, 0.0});

        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u != null) {
                double lenden = u.optDouble("lenden", 0.0);
                double paid = u.optDouble("paid", 0.0);
                double due = Math.max(0.0, lenden - paid);
                String method = u.optString("method", "bKash");
                if (!methodTotals.containsKey(method)) method = "bKash";
                methodTotals.get(method)[0] += lenden;
                methodTotals.get(method)[1] += paid;
                totalLenden += lenden;
                totalPaid += paid;
                if (due > 0.005) dueUsers++; else paidUsers++;
            }
        }
        lastTotalDue = Math.max(0.0, totalLenden - totalPaid);

        tvLifetimeTurnover.setText(String.format(Locale.getDefault(), "৳%.2f", prefs.getLifetimeTurnover()));
        tvTotalDue.setText(String.format(Locale.getDefault(), "৳%.2f", lastTotalDue));
        tvActiveLenden.setText(String.format(Locale.getDefault(), "৳%.2f", totalLenden));
        tvTotalPaid.setText(String.format(Locale.getDefault(), "৳%.2f", totalPaid));
        tvActiveUsers.setText(String.valueOf(users.length()));
        tvLiveStatus.setText(prefs.hasFirebaseConfig() ? "Live" : "Offline");

        tvBkashLenden.setText(String.format(Locale.getDefault(), "লেনদেন: ৳%.2f", methodTotals.get("bKash")[0]));
        tvBkashJama.setText(String.format(Locale.getDefault(), "জমা: ৳%.2f", methodTotals.get("bKash")[1]));
        tvNagadLenden.setText(String.format(Locale.getDefault(), "লেনদেন: ৳%.2f", methodTotals.get("Nagad")[0]));
        tvNagadJama.setText(String.format(Locale.getDefault(), "জমা: ৳%.2f", methodTotals.get("Nagad")[1]));
        tvVipLenden.setText(String.format(Locale.getDefault(), "লেনদেন: ৳%.2f", methodTotals.get("VIP")[0]));
        tvVipJama.setText(String.format(Locale.getDefault(), "জমা: ৳%.2f", methodTotals.get("VIP")[1]));
        tvCashLenden.setText(String.format(Locale.getDefault(), "লেনদেন: ৳%.2f", methodTotals.get("Cash")[0]));
        tvCashJama.setText(String.format(Locale.getDefault(), "জমা: ৳%.2f", methodTotals.get("Cash")[1]));

        btnFilterAll.setText(String.format(Locale.getDefault(), "সবাই (%d)", users.length()));
        btnFilterDue.setText(String.format(Locale.getDefault(), "বাকি আছে (%d)", dueUsers));
        btnFilterPaid.setText(String.format(Locale.getDefault(), "পরিশোধিত (%d)", paidUsers));

        refreshCashflowAnalytics();
        renderFilteredUsers();
    }

    private void renderFilteredUsers() {
        containerUserCards.removeAllViews();
        JSONArray users = prefs.getUsers();
        LayoutInflater inflater = LayoutInflater.from(this);
        List<Integer> matchedIndices = new ArrayList<>();

        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u == null) continue;
            String name = u.optString("name", "");
            String mobile = u.optString("mobile", "");
            double due = Math.max(0.0, u.optDouble("lenden", 0.0) - u.optDouble("paid", 0.0));

            boolean matchesSearch = currentSearch.isEmpty()
                    || name.toLowerCase(Locale.getDefault()).contains(currentSearch)
                    || mobile.toLowerCase(Locale.getDefault()).contains(currentSearch);
            boolean matchesFilter = "ALL".equals(currentFilter)
                    || ("DUE".equals(currentFilter) && due > 0.005)
                    || ("PAID".equals(currentFilter) && due <= 0.005);
            if (matchesSearch && matchesFilter) matchedIndices.add(i);
        }

        tvUserListHeaderCount.setText(String.format(Locale.getDefault(), "%d user", matchedIndices.size()));

        for (int idx : matchedIndices) {
            JSONObject u = users.optJSONObject(idx);
            if (u == null) continue;

            View cardView = inflater.inflate(R.layout.item_user_card, containerUserCards, false);
            TextView tvName = cardView.findViewById(R.id.tvCardUserName);
            TextView tvMobile = cardView.findViewById(R.id.tvCardMobile);
            TextView tvBadge = cardView.findViewById(R.id.tvCardStatusBadge);
            TextView tvLenden = cardView.findViewById(R.id.tvCardLenden);
            TextView tvPaid = cardView.findViewById(R.id.tvCardPaid);
            TextView tvBaki = cardView.findViewById(R.id.tvCardBaki);
            Button btnTagada = cardView.findViewById(R.id.btnCardTagada);
            Button btnEdit = cardView.findViewById(R.id.btnCardEdit);
            Button btnDelete = cardView.findViewById(R.id.btnCardDelete);

            String name = u.optString("name", "Unknown");
            String mobile = u.optString("mobile", "");
            double lenden = u.optDouble("lenden", 0.0);
            double paid = u.optDouble("paid", 0.0);
            double due = Math.max(0.0, lenden - paid);

            tvName.setText(name);
            tvMobile.setText(mobile.isEmpty() ? "No mobile" : mobile);
            tvLenden.setText(String.format(Locale.getDefault(), "৳%.2f", lenden));
            tvPaid.setText(String.format(Locale.getDefault(), "৳%.2f", paid));
            tvBaki.setText(String.format(Locale.getDefault(), "৳%.2f", due));

            if (due > 0.005) {
                tvBadge.setText("! বাকি");
                tvBadge.setBackgroundColor(Color.parseColor("#FEE2E2"));
                tvBadge.setTextColor(Color.parseColor("#DC2626"));
            } else {
                tvBadge.setText("✓ পরিশোধিত");
                tvBadge.setBackgroundColor(Color.parseColor("#DCFCE7"));
                tvBadge.setTextColor(Color.parseColor("#16A34A"));
            }

            // Customer-specific statement on card tap
            cardView.setOnClickListener(v -> showUserStatementDialog(name));

            btnTagada.setOnClickListener(v -> sendTagadaReminder(name, mobile, due));
            btnEdit.setOnClickListener(v -> {
                if (!prefs.isAdmin()) {
                    Toast.makeText(this, "শুধুমাত্র Admin হিসাব Edit করতে পারেন", Toast.LENGTH_SHORT).show();
                    return;
                }
                showEditUserDialog(idx, u);
            });
            btnDelete.setOnClickListener(v -> {
                if (!prefs.isAdmin()) {
                    Toast.makeText(this, "শুধুমাত্র Admin ইউজার Delete করতে পারেন", Toast.LENGTH_SHORT).show();
                    return;
                }
                confirmDeleteUser(idx, name);
            });

            containerUserCards.addView(cardView);
        }
    }

    private void showUserStatementDialog(String userName) {
        JSONArray txs = prefs.getTransactions();
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int i = 0; i < txs.length(); i++) {
            JSONObject t = txs.optJSONObject(i);
            if (t != null && userName.equalsIgnoreCase(t.optString("userName", ""))) {
                sb.append(t.optString("date")).append(" | ")
                  .append(t.optString("method")).append(" | ৳")
                  .append(String.format(Locale.getDefault(), "%.2f", Math.abs(t.optDouble("amount", 0))))
                  .append(" (").append(t.optString("note", "")).append(")\n");
                count++;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(userName + " — Statement (" + count + " tx)")
                .setMessage(count == 0 ? "কোনো লেনদেন পাওয়া যায়নি।" : sb.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    private void sendTagadaReminder(String name, String mobile, double due) {
        String msg = String.format(Locale.getDefault(),
                "প্রিয় %s, আপনার বকেয়া (বাকি) টাকার পরিমাণ ৳%.2f। অনুগ্রহ করে দ্রুত পরিশোধ করুন।", name, due);
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, msg);
        if (!mobile.isEmpty()) sendIntent.putExtra("address", mobile);
        startActivity(Intent.createChooser(sendIntent, "তাগাদা পাঠান"));
    }

    private void showEditUserDialog(int index, JSONObject userObj) {
        String name = userObj.optString("name", "");
        String mobile = userObj.optString("mobile", "");
        String method = userObj.optString("method", "bKash");
        double currentLenden = userObj.optDouble("lenden", 0.0);
        double currentPaid = userObj.optDouble("paid", 0.0);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 24, 40, 12);

        final EditText etAddPayment = new EditText(this);
        etAddPayment.setHint("জমা নেওয়া টাকা (Add Payment ৳)");
        etAddPayment.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final EditText etAddLenden = new EditText(this);
        etAddLenden.setHint("নতুন ধার যোগ (Add Lenden ৳)");
        etAddLenden.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final EditText etNote = new EditText(this);
        etNote.setHint("নোট (যেমন: টাকা জমা / দোকান বাকি)");

        layout.addView(etAddPayment);
        layout.addView(etAddLenden);
        layout.addView(etNote);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit — " + name + " (Hold Save to Confirm)")
                .setView(layout)
                .setPositiveButton("Hold to Confirm", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(di -> {
            Button posBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            posBtn.setOnClickListener(v -> Toast.makeText(this, "কনফার্ম করতে বাটনটি চেপে ধরে রাখুন (Long Press)", Toast.LENGTH_SHORT).show());
            posBtn.setOnLongClickListener(v -> {
                try {
                    double addPay = etAddPayment.getText().toString().trim().isEmpty() ? 0.0 : Double.parseDouble(etAddPayment.getText().toString().trim());
                    double addLen = etAddLenden.getText().toString().trim().isEmpty() ? 0.0 : Double.parseDouble(etAddLenden.getText().toString().trim());
                    String note = etNote.getText().toString().trim();

                    if ((addPay > 0 && prefs.isDuplicateRecentTx(name, addPay)) || (addLen > 0 && prefs.isDuplicateRecentTx(name, addLen))) {
                        Toast.makeText(this, "সতর্কতা: একই লেনদেন ১ মিনিটের মধ্যে আবার হচ্ছে!", Toast.LENGTH_LONG).show();
                    }

                    userObj.put("paid", currentPaid + addPay);
                    userObj.put("lenden", currentLenden + addLen);
                    JSONArray users = prefs.getUsers();
                    users.put(index, userObj);
                    prefs.saveUsers(users);

                    String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
                    String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

                    JSONObject latestTx = null;
                    if (addPay > 0) {
                        latestTx = prefs.addTransaction(name, mobile, today, method, addPay, "PAYMENT", note);
                        prefs.addLog("ADD_PAYMENT", name, String.format(Locale.getDefault(), "জমা নেওয়া: ৳%.2f (%s)", addPay, method), nowTime);
                    }
                    if (addLen > 0) {
                        latestTx = prefs.addTransaction(name, mobile, today, method, -addLen, "LENDEN", note);
                        prefs.addLog("ADD_LENDEN", name, String.format(Locale.getDefault(), "নতুন ধার: ৳%.2f (%s)", addLen, method), nowTime);
                    }

                    if (prefs.hasFirebaseConfig()) FirebaseDynamicHelper.initFromPrefs(this, prefs);
                    FeedbackHelper.playSuccess(this);
                    refreshDashboard();
                    dialog.dismiss();
                    if (latestTx != null) ReceiptDialogHelper.show(this, latestTx);
                } catch (Exception e) {
                    Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show();
                }
                return true;
            });
        });
        dialog.show();
    }

    private void confirmDeleteUser(int index, String name) {
        if (prefs.isSafeMode()) {
            Toast.makeText(this, "Safe Mode চালু আছে! ডিলিট করতে Settings থেকে Safe Mode বন্ধ করুন।", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Move to Recycle Bin")
                .setMessage(name + " এর হিসাব Recycle Bin-এ পাঠাতে চান? (জরুরি ব্যাকআপ অটো সেভ হবে)")
                .setPositiveButton("Delete", (d, w) -> {
                    try { BackupExportHelper.exportJsonBackup(this, prefs); } catch (Exception ignored) {}
                    JSONArray users = prefs.getUsers();
                    JSONArray updated = new JSONArray();
                    for (int i = 0; i < users.length(); i++) {
                        if (i == index) {
                            prefs.moveUserToTrash(users.optJSONObject(i));
                        } else {
                            updated.put(users.opt(i));
                        }
                    }
                    prefs.saveUsers(updated);
                    String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
                    prefs.addLog("DELETE_USER", name, "Recycle Bin-এ পাঠানো হয়েছে", nowTime);
                    if (prefs.hasFirebaseConfig()) FirebaseDynamicHelper.initFromPrefs(this, prefs);
                    refreshDashboard();
                    Toast.makeText(this, "Recycle Bin-এ রাখা হয়েছে (Settings থেকে Restore করা যাবে)", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showKdCalculatorDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_kd_calculator, null);
        EditText inputBdt = view.findViewById(R.id.etKdBdtInput);
        TextView tvKdMain = view.findViewById(R.id.tvKdMainResult);
        TextView tvNoFee = view.findViewById(R.id.tvKdNoFee);
        TextView tvWithFee = view.findViewById(R.id.tvKdWithFee);
        TextView btnClose = view.findViewById(R.id.btnCloseKdDialog);

        double mainRate = prefs.getKdRate();
        double noFeeRate = prefs.getKdNoFee();
        double withFeeRate = prefs.getKdWithFee();

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();
        btnClose.setOnClickListener(v -> dialog.dismiss());

        inputBdt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    double bdt = Double.parseDouble(s.toString().trim());
                    tvKdMain.setText(String.format(Locale.getDefault(), "%.3f KD", bdt / mainRate));
                    tvNoFee.setText(String.format(Locale.getDefault(), "%.2f KD", (bdt / 1000.0) * noFeeRate));
                    tvWithFee.setText(String.format(Locale.getDefault(), "%.2f KD", (bdt / 1000.0) * withFeeRate));
                } catch (Exception e) {
                    tvKdMain.setText("0.000 KD");
                    tvNoFee.setText("0.00 KD");
                    tvWithFee.setText("0.00 KD");
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        dialog.show();
    }
}
