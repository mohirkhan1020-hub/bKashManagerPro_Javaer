package com.bkashmanager.pro;

import android.content.Context;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BackupExportHelper {

    public static File getBackupFolder(Context context) {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File folder = new File(downloads, "bKashManagerBackups");
        if (!folder.exists() && !folder.mkdirs()) {
            return context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        }
        return folder;
    }

    public static void runAutoDailyBackupIfNeeded(Context context, PrefsManager prefs) {
        if (!prefs.isAutoBackupEnabled()) return;
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        if (today.equals(prefs.getLastAutoBackupDate())) return;
        try {
            exportJsonBackup(context, prefs);
            prefs.setLastAutoBackupDate(today);
        } catch (Exception ignored) {}
    }

    public static File exportJsonBackup(Context context, PrefsManager prefs) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File outFile = new File(getBackupFolder(context), "bkash_backup_" + stamp + ".json");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(prefs.exportAllAsJson().toString(2).getBytes(StandardCharsets.UTF_8));
        }
        prefs.addLog("EXPORT_BACKUP", "System", "JSON exported: " + outFile.getName(), stamp);
        return outFile;
    }

    public static File exportCsvStatement(Context context, PrefsManager prefs) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File outFile = new File(getBackupFolder(context), "bkash_statement_" + stamp + ".csv");
        StringBuilder csv = new StringBuilder();
        csv.append("Name,Mobile,Method,Lenden,Paid,Due,DueDate,Date\n");
        JSONArray users = prefs.getUsers();
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u == null) continue;
            double lenden = u.optDouble("lenden", 0.0);
            double paid = u.optDouble("paid", 0.0);
            double due = Math.max(0.0, lenden - paid);
            csv.append(esc(u.optString("name", ""))).append(",")
                    .append(esc(u.optString("mobile", ""))).append(",")
                    .append(esc(u.optString("method", "bKash"))).append(",")
                    .append(String.format(Locale.US, "%.2f", lenden)).append(",")
                    .append(String.format(Locale.US, "%.2f", paid)).append(",")
                    .append(String.format(Locale.US, "%.2f", due)).append(",")
                    .append(esc(u.optString("dueDate", ""))).append(",")
                    .append(esc(u.optString("date", ""))).append("\n");
        }
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(csv.toString().getBytes(StandardCharsets.UTF_8));
        }
        prefs.addLog("EXPORT_CSV", "System", "CSV exported: " + outFile.getName(), stamp);
        return outFile;
    }

    private static String esc(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }
}
