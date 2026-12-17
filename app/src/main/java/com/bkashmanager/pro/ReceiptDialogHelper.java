package com.bkashmanager.pro;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;

public class ReceiptDialogHelper {

    public static void show(Context context, JSONObject tx) {
        if (tx == null) return;
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_bkash_receipt, null);

        LinearLayout header = view.findViewById(R.id.receiptHeaderLayout);
        TextView tvMethodTitle = view.findViewById(R.id.tvReceiptMethodTitle);
        TextView tvAmount = view.findViewById(R.id.tvReceiptAmount);
        TextView tvSubtitle = view.findViewById(R.id.tvReceiptSubtitle);
        TextView tvUser = view.findViewById(R.id.tvReceiptUser);
        TextView tvMobile = view.findViewById(R.id.tvReceiptMobile);
        TextView tvDate = view.findViewById(R.id.tvReceiptDate);
        TextView tvMethod = view.findViewById(R.id.tvReceiptMethod);
        TextView tvNote = view.findViewById(R.id.tvReceiptNote);
        TextView tvTrxId = view.findViewById(R.id.tvReceiptTrxId);

        String method = tx.optString("method", "bKash");
        String user = tx.optString("userName", "Unknown");
        String mobile = tx.optString("mobile", "");
        String date = tx.optString("date", "");
        String note = tx.optString("note", "টাকা জমা");
        String type = tx.optString("type", "PAYMENT");
        String trxId = tx.optString("trxId", PrefsManager.generateTrxId(method));
        double amount = Math.abs(tx.optDouble("amount", 0.0));

        int themeColor = Color.parseColor("#E2136E");
        if ("Nagad".equalsIgnoreCase(method)) themeColor = Color.parseColor("#EA580C");
        else if ("VIP".equalsIgnoreCase(method)) themeColor = Color.parseColor("#7E22CE");
        else if ("Cash".equalsIgnoreCase(method)) themeColor = Color.parseColor("#16A34A");
        final int finalThemeColor = themeColor;
        header.setBackgroundColor(finalThemeColor);

        tvMethodTitle.setText(method);
        tvAmount.setText(String.format(Locale.getDefault(), "৳%.2f", amount));
        tvSubtitle.setText("PAYMENT".equalsIgnoreCase(type) ? "Payment Received" : "Lenden Recorded");
        tvUser.setText(user);
        tvMobile.setText(mobile.isEmpty() ? "N/A" : mobile);
        tvDate.setText(date);
        tvMethod.setText(method);
        tvNote.setText(note);
        tvTrxId.setText("TrxID: " + trxId);

        AlertDialog dialog = new AlertDialog.Builder(context).setView(view).create();

        tvTrxId.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("TrxID", trxId));
                Toast.makeText(context, "TrxID Copied: " + trxId, Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.btnReceiptPng).setOnClickListener(v -> {
            try {
                Bitmap bmp = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                view.draw(c);
                File out = new File(BackupExportHelper.getBackupFolder(context), "receipt_" + trxId + ".png");
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                }
                Toast.makeText(context, "PNG Saved: " + out.getName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(context, "PNG Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.btnReceiptPdf).setOnClickListener(v -> {
            try {
                PdfDocument pdf = new PdfDocument();
                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(400, 560, 1).create();
                PdfDocument.Page page = pdf.startPage(info);
                Canvas canvas = page.getCanvas();
                Paint p = new Paint();
                p.setColor(finalThemeColor);
                canvas.drawRect(0, 0, 400, 110, p);
                p.setColor(Color.WHITE);
                p.setTextSize(22f);
                canvas.drawText(method + " Receipt", 30, 45, p);
                p.setTextSize(26f);
                canvas.drawText(String.format(Locale.getDefault(), "BDT %.2f", amount), 30, 88, p);
                p.setColor(Color.BLACK);
                p.setTextSize(15f);
                canvas.drawText("User: " + user, 30, 160, p);
                canvas.drawText("Mobile: " + mobile, 30, 195, p);
                canvas.drawText("Date: " + date, 30, 230, p);
                canvas.drawText("Method: " + method, 30, 265, p);
                canvas.drawText("Note: " + note, 30, 300, p);
                canvas.drawText("TrxID: " + trxId, 30, 345, p);
                pdf.finishPage(page);

                File out = new File(BackupExportHelper.getBackupFolder(context), "receipt_" + trxId + ".pdf");
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    pdf.writeTo(fos);
                }
                pdf.close();
                Toast.makeText(context, "PDF Saved: " + out.getName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(context, "PDF Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.btnReceiptCall).setOnClickListener(v -> {
            if (mobile.isEmpty()) {
                Toast.makeText(context, "মোবাইল নম্বর নেই", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent callIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + mobile));
            context.startActivity(callIntent);
        });

        view.findViewById(R.id.btnReceiptClose).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}
