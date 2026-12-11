package com.puch.autopunchapp.core.util;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.RequiresApi;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogExporter {

    /**
     * 将当前日志导出到系统 Download 目录。
     *
     * @return 成功时返回文件名或完整路径，失败返回 null
     */
    public static String export(Context context) {
        List<String> logs = AppLogger.getLogs();
        if (logs.isEmpty()) {
            return null;
        }

        String fileName = "autopunch_log_" + formatDate(new Date()) + ".txt";
        String content = String.join("\n", logs);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return exportViaMediaStore(context, fileName, content);
        } else {
            return exportLegacy(fileName, content);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private static String exportViaMediaStore(Context context, String fileName, String content) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

        Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            return null;
        }

        try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
            if (os == null) {
                return null;
            }
            os.write(content.getBytes(StandardCharsets.UTF_8));
            return fileName;
        } catch (IOException e) {
            return null;
        }
    }

    private static String exportLegacy(String fileName, String content) {
        File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!downloadDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            downloadDir.mkdirs();
        }
        File destFile = new File(downloadDir, fileName);
        try (FileWriter writer = new FileWriter(destFile)) {
            writer.write(content);
            return destFile.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    private static String formatDate(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(date);
    }
}
