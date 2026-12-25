package com.aroet.deenalislam.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.aroet.deenalislam.R;
import com.aroet.deenalislam.database.ZakatRecord;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║         PDF EXPORTER - PRODUCTION HARDENED                     ║
 * ║  - Native PDF generation using PdfDocument                     ║
 * ║  - Secure FileProvider sharing                                 ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class PDFExporter {

    private final Context context;
    private static final String TAG = "PDFExporter";

    public PDFExporter(Context context) {
        this.context = context;
    }

    public void exportAndShare(ZakatRecord record) {
        try {
            File pdfFile = generatePDFReport(record);
            sharePDFReport(pdfFile);
        } catch (Exception e) {
            Log.e(TAG, "Export error", e);
            Toast.makeText(context, "Failed to generate PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            shareAsText(record); // Fallback
        }
    }

    public File generatePDFReport(ZakatRecord record) throws Exception {
        String fileName = "Zakat_Report_" + System.currentTimeMillis() + ".pdf";
        File outputDir = context.getExternalFilesDir(null);
        if (outputDir == null) outputDir = context.getCacheDir();
        File pdfFile = new File(outputDir, fileName);

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 size
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint();
        Paint titlePaint = new Paint();
        titlePaint.setColor(ContextCompat.getColor(context, R.color.brand_primary));
        titlePaint.setTextSize(24f);
        titlePaint.setFakeBoldText(true);

        Paint subTitlePaint = new Paint();
        subTitlePaint.setColor(Color.GRAY);
        subTitlePaint.setTextSize(12f);

        Paint labelPaint = new Paint();
        labelPaint.setColor(Color.BLACK);
        labelPaint.setTextSize(14f);
        labelPaint.setFakeBoldText(true);

        Paint valuePaint = new Paint();
        valuePaint.setColor(Color.DKGRAY);
        valuePaint.setTextSize(14f);

        int y = 60;
        canvas.drawText("ZAKAT CALCULATION REPORT", 150, y, titlePaint);
        y += 20;
        canvas.drawText("Deen Al Islam - Your Islamic Companion", 185, y, subTitlePaint);
        
        y += 40;
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        drawRow(canvas, "Date:", sdf.format(new Date(record.timestamp)), y, labelPaint, valuePaint);
        y += 30;
        drawRow(canvas, "Currency:", record.currency, y, labelPaint, valuePaint);
        y += 30;
        drawRow(canvas, "Nisab Type:", record.nisabType.toUpperCase(), y, labelPaint, valuePaint);
        y += 30;
        drawRow(canvas, "Nisab Value:", String.format("%,.2f %s", toDisplayCurrency(record, record.nisabValue), record.currency), y, labelPaint, valuePaint);
        
        y += 50;
        paint.setColor(ContextCompat.getColor(context, R.color.brand_primary));
        canvas.drawRect(50, y - 20, 545, y + 10, paint);
        labelPaint.setColor(Color.WHITE);
        canvas.drawText("FINANCIAL SUMMARY", 60, y, labelPaint);
        
        y += 40;
        labelPaint.setColor(Color.BLACK);
        drawRow(canvas, "Total Assets:", String.format("%,.2f %s", toDisplayCurrency(record, record.totalAssets), record.currency), y, labelPaint, valuePaint);
        y += 30;
        drawRow(canvas, "Total Liabilities:", String.format("%,.2f %s", toDisplayCurrency(record, record.totalLiabilities), record.currency), y, labelPaint, valuePaint);
        y += 30;
        drawRow(canvas, "Net Zakatable Wealth:", String.format("%,.2f %s", toDisplayCurrency(record, record.netWealth), record.currency), y, labelPaint, valuePaint);
        
        y += 60;
        paint.setColor(ContextCompat.getColor(context, R.color.surface_main));
        canvas.drawRect(50, y - 30, 545, y + 40, paint);
        titlePaint.setTextSize(20f);
        canvas.drawText("ZAKAT DUE (2.5%):", 70, y + 10, titlePaint);
        valuePaint.setTextSize(20f);
        valuePaint.setColor(ContextCompat.getColor(context, R.color.brand_primary));
        
        double displayAmount = toDisplayCurrency(record, record.zakatAmount);
        canvas.drawText(String.format("%s %,.2f", record.currency, displayAmount), 350, y + 10, valuePaint);

        y += 100;
        subTitlePaint.setTextSize(10f);
        canvas.drawText("This report is generated by Deen Al Islam Zakat Calculator.", 150, y, subTitlePaint);
        y += 15;
        canvas.drawText("Please consult with scholars for complex financial situations.", 155, y, subTitlePaint);

        document.finishPage(page);
        try (FileOutputStream output = new FileOutputStream(pdfFile)) {
            document.writeTo(output);
        } finally {
            document.close();
        }

        return pdfFile;
    }

    private double toDisplayCurrency(ZakatRecord record, double usdAmount) {
        return record.currency != null && !"USD".equals(record.currency) && record.currencyRate > 0
                ? usdAmount * record.currencyRate : usdAmount;
    }

    private void drawRow(Canvas canvas, String label, String value, int y, Paint labelPaint, Paint valuePaint) {
        canvas.drawText(label, 60, y, labelPaint);
        canvas.drawText(value, 350, y, valuePaint);
        Paint linePaint = new Paint();
        linePaint.setColor(Color.LTGRAY);
        linePaint.setStrokeWidth(1f);
        canvas.drawLine(50, y + 5, 545, y + 5, linePaint);
    }

    public void sharePDFReport(File pdfFile) {
        Uri fileUri;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            fileUri = FileProvider.getUriForFile(
                context,
                "com.aroet.deenalislam.fileprovider",
                pdfFile
            );
        } else {
            fileUri = Uri.fromFile(pdfFile);
        }
        
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Zakat Calculation Report");
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        
        context.startActivity(Intent.createChooser(shareIntent, "Share Zakat Report"));
    }
    
    public void shareAsText(ZakatRecord record) {
        // Zakat amount in record is in USD, convert for display
        double amount = record.zakatAmount;
        if (record.currencyRate > 0 && !record.currency.equals("USD")) {
            amount = record.zakatAmount * record.currencyRate;
        }

        StringBuilder text = new StringBuilder();
        text.append("🕌 ZAKAT CALCULATION REPORT\n\n");
        text.append("Date: ").append(record.getFormattedDate()).append("\n");
        text.append("Currency: ").append(record.currency).append("\n\n");
        text.append("Zakat Due (2.5%): ").append(record.currency).append(" ").append(String.format("%,.2f", amount)).append("\n\n");
        text.append("اللهم تقبل منا الزكاة");
        
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, text.toString());
        
        context.startActivity(Intent.createChooser(shareIntent, "Share Zakat Report"));
    }
}
