package com.arkay.gkinhindi.docHelper;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.util.Log;
import android.widget.Toast;

import com.arkay.gkinhindi.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

public class PdfPrintUtils {

    private static final String TAG = "PdfPrintUtils";

    private static class CustomPrintDocumentAdapter_Utils extends PrintDocumentAdapter {

        private final Uri pdfUri_Utils;
        private final Activity activity_Utils;

        public CustomPrintDocumentAdapter_Utils(Activity activity_Utils, Uri pdfUri_Utils) {
            this.pdfUri_Utils = pdfUri_Utils;
            this.activity_Utils = activity_Utils;
        }

        private InputStream openInputStream() throws Exception {
            if (pdfUri_Utils == null) {
                return null;
            }
            if ("content".equalsIgnoreCase(pdfUri_Utils.getScheme())) {
                return activity_Utils.getContentResolver().openInputStream(pdfUri_Utils);
            }
            String path = pdfUri_Utils.getPath();
            if (path != null) {
                File file = new File(path);
                if (file.exists() && file.canRead()) {
                    return new FileInputStream(file);
                }
            }
            return activity_Utils.getContentResolver().openInputStream(pdfUri_Utils);
        }

        @Override
        public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                             CancellationSignal cancellationSignal, LayoutResultCallback callback, Bundle extras) {
            if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                callback.onLayoutCancelled();
                return;
            }

            boolean changed = !newAttributes.equals(oldAttributes);
            String docName = "document.pdf";
            try {
                if (pdfUri_Utils != null && pdfUri_Utils.getLastPathSegment() != null) {
                    docName = pdfUri_Utils.getLastPathSegment();
                }
            } catch (Exception ignored) {}

            PrintDocumentInfo info = new PrintDocumentInfo.Builder(docName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build();

            callback.onLayoutFinished(info, changed);
        }

        @Override
        public void onWrite(PageRange[] pages, ParcelFileDescriptor destination,
                            CancellationSignal cancellationSignal, WriteResultCallback callback) {
            if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                callback.onWriteCancelled();
                return;
            }

            InputStream input = null;
            FileOutputStream output = null;
            try {
                input = openInputStream();
                if (input == null) {
                    callback.onWriteFailed("Cannot open document for printing");
                    return;
                }
                output = new FileOutputStream(destination.getFileDescriptor());

                byte[] buffer = new byte[16384];
                int bytesRead;

                while ((bytesRead = input.read(buffer)) > 0) {
                    if (cancellationSignal != null && cancellationSignal.isCanceled()) {
                        callback.onWriteCancelled();
                        return;
                    }
                    output.write(buffer, 0, bytesRead);
                }

                callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});

            } catch (Exception e) {
                Log.e(TAG, "Error writing PDF to print destination", e);
                callback.onWriteFailed(e.getMessage());
            } finally {
                try {
                    if (input != null) input.close();
                } catch (Exception ignored) {}
                try {
                    if (output != null) output.close();
                } catch (Exception ignored) {}
            }
        }
    }

    public static void printPdf_Utils(Activity activity, Uri pdfUri_Utils) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed() || pdfUri_Utils == null) {
            Log.e(TAG, "printPdf_Utils: invalid parameters (activity=" + activity + ", pdfUri=" + pdfUri_Utils + ")");
            if (activity != null && !activity.isFinishing()) {
                Toast.makeText(activity, "Invalid activity or file URI", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        PrintManager printManager = (PrintManager) activity.getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) {
            Log.e(TAG, "printPdf_Utils: PrintManager service is not available");
            Toast.makeText(activity, "This device does not support printing", Toast.LENGTH_LONG).show();
            return;
        }

        String jobName = activity.getString(R.string.app_name) + " Document";
        Log.d(TAG, "printPdf_Utils: launching print dialog with jobName=" + jobName + ", uri=" + pdfUri_Utils);
        printManager.print(jobName, new CustomPrintDocumentAdapter_Utils(activity, pdfUri_Utils), null);
    }

    public static void printTxt_Utils(Activity activity, Uri txtUri) {
        Log.d(TAG, "printTxt_Utils called with uri: " + txtUri);
        if (activity == null || activity.isFinishing() || activity.isDestroyed() || txtUri == null) {
            Log.e(TAG, "printTxt_Utils: invalid activity or txtUri");
            if (activity != null && !activity.isFinishing()) {
                Toast.makeText(activity, "Invalid activity or file URI", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        try {
            InputStream inputStream = null;
            if ("content".equalsIgnoreCase(txtUri.getScheme())) {
                inputStream = activity.getContentResolver().openInputStream(txtUri);
            } else {
                String path = txtUri.getPath();
                if (path != null) {
                    File file = new File(path);
                    if (file.exists() && file.canRead()) {
                        inputStream = new FileInputStream(file);
                    }
                }
                if (inputStream == null) {
                    inputStream = activity.getContentResolver().openInputStream(txtUri);
                }
            }

            if (inputStream == null) {
                Log.e(TAG, "printTxt_Utils: unable to open inputStream for " + txtUri);
                Toast.makeText(activity, "Unable to read text file for printing", Toast.LENGTH_SHORT).show();
                return;
            }

            // Convert text file to PDF
            android.graphics.pdf.PdfDocument pdfDocument = new android.graphics.pdf.PdfDocument();
            int pageWidth = 595;  // Standard A4 width (points)
            int pageHeight = 842; // Standard A4 height (points)
            int margin = 40;
            int printableWidth = pageWidth - (2 * margin);

            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(android.graphics.Color.BLACK);
            paint.setTextSize(11f);
            paint.setAntiAlias(true);

            android.graphics.Paint.FontMetrics fontMetrics = paint.getFontMetrics();
            float lineHeight = fontMetrics.bottom - fontMetrics.top + 5f;

            java.util.List<String> wrappedLines = new java.util.ArrayList<>();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(inputStream, java.nio.charset.StandardCharsets.UTF_8))) {
                String rawLine;
                while ((rawLine = reader.readLine()) != null) {
                    if (rawLine.isEmpty()) {
                        wrappedLines.add("");
                        continue;
                    }
                    int start = 0;
                    while (start < rawLine.length()) {
                        int count = paint.breakText(rawLine, start, rawLine.length(), true, (float) printableWidth, null);
                        wrappedLines.add(rawLine.substring(start, start + count));
                        start += count;
                    }
                }
            }

            Log.d(TAG, "printTxt_Utils: parsed " + wrappedLines.size() + " formatted lines");

            int linesPerPage = (int) ((pageHeight - (2 * margin)) / lineHeight);
            if (linesPerPage <= 0) linesPerPage = 40;
            int totalPages = (int) Math.ceil((double) Math.max(1, wrappedLines.size()) / (double) linesPerPage);

            int currentLineIndex = 0;
            for (int pageNum = 1; pageNum <= totalPages; pageNum++) {
                android.graphics.pdf.PdfDocument.PageInfo pageInfo =
                        new android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create();
                android.graphics.pdf.PdfDocument.Page page = pdfDocument.startPage(pageInfo);
                android.graphics.Canvas canvas = page.getCanvas();
                float y = margin - fontMetrics.top;

                for (int i = 0; i < linesPerPage && currentLineIndex < wrappedLines.size(); i++) {
                    String line = wrappedLines.get(currentLineIndex++);
                    canvas.drawText(line, margin, y, paint);
                    y += lineHeight;
                }
                pdfDocument.finishPage(page);
            }

            File tempPdf = new File(activity.getCacheDir(), "print_txt_" + System.currentTimeMillis() + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(tempPdf)) {
                pdfDocument.writeTo(fos);
            }
            pdfDocument.close();

            Log.d(TAG, "printTxt_Utils: generated temp PDF at " + tempPdf.getAbsolutePath() + " (" + tempPdf.length() + " bytes)");

            final File finalTempPdf = tempPdf;
            activity.runOnUiThread(() -> {
                Log.d(TAG, "printTxt_Utils: launching printPdf_Utils with converted PDF");
                printPdf_Utils(activity, Uri.fromFile(finalTempPdf));
            });
        } catch (Exception e) {
            Log.e(TAG, "printTxt_Utils: error converting/printing TXT", e);
            Toast.makeText(activity, "Failed to print text document: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}