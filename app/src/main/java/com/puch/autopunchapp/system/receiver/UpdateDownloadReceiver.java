package com.puch.autopunchapp.system.receiver;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;

import com.puch.autopunchapp.core.util.AppLogger;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * APK 下载完成广播接收器
 * 监听 DownloadManager 下载完成事件，自动触发安装
 * 兼容 Gitee 下载 zip 包的情况，自动解压后安装
 */
public class UpdateDownloadReceiver extends BroadcastReceiver {

    private static final String TAG = "UpdateDownloadReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
            return;
        }

        long downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
        if (downloadId == -1) {
            return;
        }

        DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) {
            return;
        }

        DownloadManager.Query query = new DownloadManager.Query();
        query.setFilterById(downloadId);
        try (Cursor cursor = dm.query(query)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return;
            }

            int statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
            int status = cursor.getInt(statusIndex);

            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                int uriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                String localUri = cursor.getString(uriIndex);
                if (localUri != null) {
                    File apkFile = resolveDownloadFile(context, Uri.parse(localUri));
                    if (apkFile != null) {
                        installApk(context, apkFile);
                    }
                }
            } else if (status == DownloadManager.STATUS_FAILED) {
                int reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON);
                int reason = cursor.getInt(reasonIndex);
                AppLogger.log(TAG + ": 下载失败，reason=" + reason);
            }
        } catch (Exception e) {
            AppLogger.log(TAG + ": 处理下载结果异常: " + e.getMessage());
        }
    }

    /**
     * 将下载 URI 解析为本地文件
     */
    private static File resolveDownloadFile(Context context, Uri uri) {
        if ("file".equals(uri.getScheme())) {
            return new File(uri.getPath());
        }
        // content:// URI，复制到临时文件
        File tempFile = new File(context.getCacheDir(), "update_download.apk");
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(tempFile)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
            return tempFile;
        } catch (IOException e) {
            AppLogger.log(TAG + ": 复制下载文件失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 触发 APK 安装（公共静态方法，供 Activity 直接调用）
     * 如果下载的是 zip 包，先解压出 APK 再安装
     */
    public static void installApk(Context context, File apkFile) {
        try {
            // 只有文件名明确以 .zip 结尾时才需要解压（APK 本身也是 ZIP 格式，不能直接按魔数判断）
            if (apkFile.getName().toLowerCase().endsWith(".zip") && isZipFile(apkFile)) {
                AppLogger.log(TAG + ": 检测到 zip 包，开始解压");
                File extracted = extractApkFromZip(apkFile);
                if (extracted != null) {
                    apkFile = extracted;
                } else {
                    AppLogger.log(TAG + ": 从 zip 中提取 APK 失败");
                    return;
                }
            }

            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Uri contentUri = androidx.core.content.FileProvider.getUriForFile(
                        context,
                        context.getPackageName() + ".fileprovider",
                        apkFile
                );
                installIntent.setDataAndType(contentUri, "application/vnd.android.package-archive");
                installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                installIntent.setDataAndType(Uri.fromFile(apkFile), "application/vnd.android.package-archive");
            }

            if (installIntent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(installIntent);
                AppLogger.log(TAG + ": 已触发 APK 安装");
            } else {
                AppLogger.log(TAG + ": 未找到可处理安装意图的应用");
            }
        } catch (Exception e) {
            AppLogger.log(TAG + ": 触发安装失败: " + e.getMessage());
        }
    }

    /**
     * 检查文件是否为 zip 格式
     */
    public static boolean isZipFile(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[4];
            if (fis.read(header) == 4) {
                // ZIP 文件头: 50 4B 03 04
                return header[0] == 0x50 && header[1] == 0x4B
                        && header[2] == 0x03 && header[3] == 0x04;
            }
        } catch (IOException e) {
            // ignore
        }
        return false;
    }

    /**
     * 从 zip 包中提取 APK 文件
     */
    public static File extractApkFromZip(File zipFile) {
        File outputDir = new File(zipFile.getParent(), "extracted");
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            return null;
        }

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().endsWith(".apk")) {
                    File extractedApk = new File(outputDir, new File(entry.getName()).getName());
                    try (FileOutputStream fos = new FileOutputStream(extractedApk)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                    AppLogger.log(TAG + ": 已解压 APK: " + extractedApk.getAbsolutePath());
                    return extractedApk;
                }
            }
        } catch (IOException e) {
            AppLogger.log(TAG + ": 解压 zip 失败: " + e.getMessage());
        }
        return null;
    }
}
