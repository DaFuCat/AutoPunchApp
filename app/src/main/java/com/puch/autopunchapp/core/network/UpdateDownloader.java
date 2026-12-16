package com.puch.autopunchapp.core.network;

import android.content.Context;
import android.os.Environment;

import com.puch.autopunchapp.core.util.AppLogger;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * 应用更新下载器
 * 使用 OkHttp 直接下载 APK，支持进度回调
 */
public class UpdateDownloader {

    private static final String TAG = "UpdateDownloader";

    public interface ProgressListener {
        void onProgress(long bytesRead, long totalBytes);
        void onSuccess(File apkFile);
        void onFailure(String error);
    }

    /**
     * 使用 OkHttp 异步下载 APK 更新包
     */
    public static void downloadApk(Context context, UpdateInfo updateInfo, ProgressListener listener) {
        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(60, TimeUnit.SECONDS)
                        .build();

                Request request = new Request.Builder()
                        .url(updateInfo.getDownloadUrl())
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36")
                        .build();

                Response response = client.newCall(request).execute();
                if (!response.isSuccessful() || response.body() == null) {
                    listener.onFailure("HTTP " + response.code());
                    return;
                }

                long totalBytes = response.body().contentLength();
                File downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (downloadDir == null) {
                    downloadDir = context.getCacheDir();
                }
                File outputFile = new File(downloadDir, updateInfo.getFileName());

                InputStream inputStream = response.body().byteStream();
                FileOutputStream outputStream = new FileOutputStream(outputFile);

                byte[] buffer = new byte[8192];
                long bytesRead = 0;
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                    bytesRead += read;
                    listener.onProgress(bytesRead, totalBytes);
                }

                outputStream.flush();
                outputStream.close();
                inputStream.close();

                AppLogger.log(TAG + ": 下载完成: " + outputFile.getAbsolutePath());
                listener.onSuccess(outputFile);
            } catch (Exception e) {
                AppLogger.log(TAG + ": 下载异常: " + e.getMessage());
                listener.onFailure(e.getMessage());
            }
        }).start();
    }

    /**
     * 保留旧方法签名兼容，内部已改为 OkHttp 实现
     */
    public static long startDownload(Context context, UpdateInfo updateInfo) {
        return -1;
    }
}
