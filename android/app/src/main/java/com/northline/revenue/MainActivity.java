package com.northline.revenue;

import android.app.Activity;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        webView.addJavascriptInterface(new CsvBridge(), "RevenueAndroid");
        webView.loadUrl("file:///android_asset/index.html");
    }

    private class CsvBridge {
        @JavascriptInterface
        public void saveCsv(String filename, String csv) {
            runOnUiThread(() -> {
                try {
                    String safeName = filename == null ? "revenue.csv" : filename.replaceAll("[^A-Za-z0-9._-]", "_");
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Downloads.DISPLAY_NAME, safeName);
                        values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                        values.put(MediaStore.Downloads.IS_PENDING, 1);
                        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                        if (uri == null) {
                            throw new IllegalStateException("Could not create the download");
                        }
                        try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                            output.write(csv.getBytes("UTF-8"));
                        }
                        values.clear();
                        values.put(MediaStore.Downloads.IS_PENDING, 0);
                        getContentResolver().update(uri, values, null, null);
                    } else {
                        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                        if (!dir.exists() && !dir.mkdirs()) {
                            dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                        }
                        File file = new File(dir, safeName);
                        try (FileOutputStream output = new FileOutputStream(file)) {
                            output.write(csv.getBytes("UTF-8"));
                        }
                    }
                    Toast.makeText(MainActivity.this, "Saved " + safeName + " to Downloads", Toast.LENGTH_LONG).show();
                } catch (Exception error) {
                    Toast.makeText(MainActivity.this, "Could not save the CSV", Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
