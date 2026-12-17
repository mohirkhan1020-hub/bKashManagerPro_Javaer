package com.bkashmanager.pro;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class PrefsManager {
    private static final String PREF_NAME = "bkash_manager_prefs";
    private static final String KEY_ROLE = "role";
    private static final String KEY_FB_API_KEY = "fb_api_key";
    private static final String KEY_FB_DB_URL = "fb_db_url";
    private static final String KEY_FB_APP_ID = "fb_app_id";
    private static final String KEY_FB_PROJECT_ID = "fb_project_id";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_PIN = "app_pin";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_LANG = "app_lang";
    private static final String KEY_AUTO_BACKUP = "auto_backup_enabled";
    private static final String KEY_LAST_AUTO_BACKUP = "last_auto_backup_date";
    private static final String KEY_KD_RATE = "kd_rate";
    private static final String KEY_KD_NO_FEE = "kd_no_fee";
    private static final String KEY_KD_WITH_FEE = "kd_with_fee";
    private static final String KEY_LIFETIME_TURNOVER = "lifetime_turnover";
    private static final String KEY_USERS_JSON = "users_json";
    private static final String KEY_TX_JSON = "tx_json";
    private static final String KEY_LOGS_JSON = "logs_json";
    private static final String KEY_TRASH_USERS_JSON = "trash_users_json";
    private static final String KEY_SAFE_MODE = "safe_mode";

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setRole(String role) { prefs.edit().putString(KEY_ROLE, role).apply(); }
    public String getRole() { return prefs.getString(KEY_ROLE, "USER"); }
    public boolean isAdmin() { return "ADMIN".equalsIgnoreCase(getRole()); }

    public void setBiometricEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply(); }
    public boolean isBiometricEnabled() { return prefs.getBoolean(KEY_BIOMETRIC, false); }

    public void setPin(String pin) { prefs.edit().putString(KEY_PIN, pin == null ? "" : pin.trim()).apply(); }
    public String getPin() { return prefs.getString(KEY_PIN, ""); }
    public boolean hasPin() { return getPin().length() >= 4; }

    public void setDarkMode(boolean enabled) { prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply(); }
    public boolean isDarkMode() { return prefs.getBoolean(KEY_DARK_MODE, false); }

    public void setLanguage(String lang) { prefs.edit().putString(KEY_LANG, lang).apply(); }
    public String getLanguage() { return prefs.getString(KEY_LANG, "BN"); }

    public void setAutoBackupEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply(); }
    public boolean isAutoBackupEnabled() { return prefs.getBoolean(KEY_AUTO_BACKUP, true); }
    public void setLastAutoBackupDate(String date) { prefs.edit().putString(KEY_LAST_AUTO_BACKUP, date).apply(); }
    public String getLastAutoBackupDate() { return prefs.getString(KEY_LAST_AUTO_BACKUP, ""); }

    public void saveKdRates(double mainRate, double noFee, double withFee) {
        prefs.edit()
                .putLong(KEY_KD_RATE, Double.doubleToLongBits(mainRate))
                .putLong(KEY_KD_NO_FEE, Double.doubleToLongBits(noFee))
                .putLong(KEY_KD_WITH_FEE, Double.doubleToLongBits(withFee))
                .apply();
    }
    public double getKdRate() { return Double.longBitsToDouble(prefs.getLong(KEY_KD_RATE, Double.doubleToLongBits(400.0))); }
    public double getKdNoFee() { return Double.longBitsToDouble(prefs.getLong(KEY_KD_NO_FEE, Double.doubleToLongBits(2.55))); }
    public double getKdWithFee() { return Double.longBitsToDouble(prefs.getLong(KEY_KD_WITH_FEE, Double.doubleToLongBits(2.60))); }

    public void saveFirebaseConfig(String apiKey, String dbUrl, String appId, String projectId) {
        prefs.edit()
                .putString(KEY_FB_API_KEY, apiKey)
                .putString(KEY_FB_DB_URL, dbUrl)
                .putString(KEY_FB_APP_ID, appId)
                .putString(KEY_FB_PROJECT_ID, projectId)
                .apply();
    }
    public String getFbApiKey() { return prefs.getString(KEY_FB_API_KEY, ""); }
    public String getFbDbUrl() { return prefs.getString(KEY_FB_DB_URL, ""); }
    public String getFbAppId() { return prefs.getString(KEY_FB_APP_ID, ""); }
    public String getFbProjectId() { return prefs.getString(KEY_FB_PROJECT_ID, ""); }
    public boolean hasFirebaseConfig() {
        return !getFbApiKey().isEmpty() && !getFbDbUrl().isEmpty() && !getFbAppId().isEmpty();
    }

    public double getLifetimeTurnover() {
        return Double.longBitsToDouble(prefs.getLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(0.0)));
    }
    public void addLifetimeTurnover(double amount) {
        double updated = getLifetimeTurnover() + Math.abs(amount);
        prefs.edit().putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(updated)).apply();
    }

    public JSONArray getArray(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }
    public void saveArray(String key, JSONArray array) { prefs.edit().putString(key, array.toString()).apply(); }

    public JSONArray getUsers() { return getArray(KEY_USERS_JSON); }
    public void saveUsers(JSONArray arr) { saveArray(KEY_USERS_JSON, arr); }
    public JSONArray getTransactions() { return getArray(KEY_TX_JSON); }
    public void saveTransactions(JSONArray arr) { saveArray(KEY_TX_JSON, arr); }
    public JSONArray getLogs() { return getArray(KEY_LOGS_JSON); }
    public void saveLogs(JSONArray arr) { saveArray(KEY_LOGS_JSON, arr); }

    public static String generateTrxId(String method) {
        String prefix = "BK";
        if ("Nagad".equalsIgnoreCase(method)) prefix = "NG";
        else if ("VIP".equalsIgnoreCase(method)) prefix = "VP";
        else if ("Cash".equalsIgnoreCase(method)) prefix = "CS";
        int num = 10000000 + new Random().nextInt(90000000);
        return prefix + num;
    }

    public boolean isDuplicateRecentTx(String userName, double amount) {
        JSONArray txs = getTransactions();
        if (txs.length() == 0) return false;
        JSONObject last = txs.optJSONObject(0);
        if (last == null) return false;
        long ts = last.optLong("timestamp", 0);
        boolean sameUser = userName.equalsIgnoreCase(last.optString("userName", ""));
        boolean sameAmt = Math.abs(Math.abs(last.optDouble("amount", 0)) - Math.abs(amount)) < 0.01;
        return sameUser && sameAmt && (System.currentTimeMillis() - ts) < 60000L;
    }

    public void addLog(String action, String userName, String detail, String timeStr) {
        JSONArray logs = getLogs();
        JSONObject item = new JSONObject();
        try {
            item.put("action", action);
            item.put("userName", userName);
            item.put("detail", detail);
            item.put("time", timeStr);
            logs.put(0, item);
            saveLogs(logs);
        } catch (JSONException ignored) {}
    }

    public JSONObject addTransaction(String userName, String mobile, String dateStr, String method, double deltaAmount, String type, String note) {
        JSONArray txs = getTransactions();
        JSONObject item = new JSONObject();
        try {
            item.put("userName", userName);
            item.put("mobile", mobile == null ? "" : mobile);
            item.put("date", dateStr);
            item.put("method", method);
            item.put("amount", deltaAmount);
            item.put("type", type);
            item.put("note", (note == null || note.trim().isEmpty()) ? ("PAYMENT".equals(type) ? "টাকা জমা" : "নতুন ধার") : note.trim());
            item.put("trxId", generateTrxId(method));
            item.put("timestamp", System.currentTimeMillis());
            txs.put(0, item);
            saveTransactions(txs);
            addLifetimeTurnover(deltaAmount);
        } catch (JSONException ignored) {}
        return item;
    }

    public JSONObject exportAllAsJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", "bKash Manager Pro");
        root.put("lifetimeTurnover", getLifetimeTurnover());
        root.put("users", getUsers());
        root.put("transactions", getTransactions());
        root.put("logs", getLogs());
        root.put("firebaseConfig", new JSONObject()
                .put("apiKey", getFbApiKey())
                .put("databaseUrl", getFbDbUrl())
                .put("appId", getFbAppId())
                .put("projectId", getFbProjectId()));
        return root;
    }

    public void importAllFromJson(String jsonString) throws JSONException {
        if (jsonString == null || jsonString.trim().isEmpty()) throw new JSONException("Empty backup");
        JSONObject root = new JSONObject(jsonString);
        JSONArray importedUsers = root.optJSONArray("users");
        JSONArray importedTx = root.optJSONArray("transactions");
        JSONArray importedLogs = root.optJSONArray("logs");
        if (importedUsers == null && importedTx == null) throw new JSONException("Invalid backup format");

        saveUsers(importedUsers != null ? importedUsers : new JSONArray());
        saveTransactions(importedTx != null ? importedTx : new JSONArray());
        saveLogs(importedLogs != null ? importedLogs : new JSONArray());
        double lt = root.optDouble("lifetimeTurnover", 0.0);
        prefs.edit().putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(Math.max(0.0, lt))).apply();

        if (root.has("firebaseConfig") && !root.isNull("firebaseConfig")) {
            JSONObject fb = root.optJSONObject("firebaseConfig");
            if (fb != null) {
                saveFirebaseConfig(
                        fb.optString("apiKey", getFbApiKey()),
                        fb.optString("databaseUrl", getFbDbUrl()),
                        fb.optString("appId", getFbAppId()),
                        fb.optString("projectId", getFbProjectId())
                );
            }
        }
        String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
        addLog("IMPORT_BACKUP", "System", "Offline JSON backup imported", nowTime);
    }

    public void clearAllData() {
        prefs.edit()
                .putString(KEY_USERS_JSON, "[]")
                .putString(KEY_TX_JSON, "[]")
                .putString(KEY_LOGS_JSON, "[]")
                .putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(0.0))
                .apply();
    }

    public void setSafeMode(boolean enabled) { prefs.edit().putBoolean(KEY_SAFE_MODE, enabled).apply(); }
    public boolean isSafeMode() { return prefs.getBoolean(KEY_SAFE_MODE, false); }

    public JSONArray getTrashUsers() { return getArray(KEY_TRASH_USERS_JSON); }
    public void saveTrashUsers(JSONArray arr) { saveArray(KEY_TRASH_USERS_JSON, arr); }

    public void moveUserToTrash(JSONObject userObj) {
        if (userObj == null) return;
        JSONArray trash = getTrashUsers();
        trash.put(0, userObj);
        saveTrashUsers(trash);
    }

    public boolean restoreTrashUser(int trashIndex) {
        JSONArray trash = getTrashUsers();
        if (trashIndex < 0 || trashIndex >= trash.length()) return false;
        JSONObject restored = trash.optJSONObject(trashIndex);
        if (restored == null) return false;

        JSONArray users = getUsers();
        users.put(restored);
        saveUsers(users);

        JSONArray updatedTrash = new JSONArray();
        for (int i = 0; i < trash.length(); i++) {
            if (i != trashIndex) updatedTrash.put(trash.opt(i));
        }
        saveTrashUsers(updatedTrash);
        String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
        addLog("RESTORE_USER", restored.optString("name", "User"), "Recycle Bin থেকে রিস্টোর করা হয়েছে", nowTime);
        return true;
    }
}
