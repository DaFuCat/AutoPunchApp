package com.puch.autopunchapp.core.util;

import android.content.Context;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.util.Log;

public class AppLogger {
    private static final String TAG = "AppLogger";
    private static final List<String> logs = new ArrayList<>();
    private static final int MAX_LINES = 500;
    private static final int KEEP_DAYS = 7;
    private static final Object lock = new Object();
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    private static Context appContext;
    private static File logDir;
    private static ExecutorService writeExecutor;
    private static boolean todayLoaded = false;
    private static String loadedDate = null;

    /**
     * 初始化日志模块，建议在 Application.onCreate() 中调用。
     * 多次调用只有第一次生效。
     */
    public static void init(Context context) {
        if (appContext != null) {
            return;
        }
        appContext = context.getApplicationContext();
        logDir = new File(appContext.getFilesDir(), "logs");
        Log.d(TAG, "日志目录: " + logDir.getAbsolutePath());
        if (!logDir.exists() && !logDir.mkdirs()) {
            Log.e(TAG, "日志目录创建失败，降级为纯内存模式");
            return;
        }
        writeExecutor = Executors.newSingleThreadExecutor();
        Log.d(TAG, "writeExecutor 创建成功");
        cleanupOldLogs();
        synchronized (lock) {
            loadTodayLogs();
        }
    }

    /**
     * 记录一条日志。保持原有调用方式不变。
     * 若未调用 init()，则仅写入内存。
     */
    public static void log(String message) {
        String safeMessage = LogSanitizer.sanitize(message);
        String line;
        synchronized (lock) {
            line = "[" + DATE_FORMAT.format(new Date()) + "] " + safeMessage;
            logs.add(line);
            if (logs.size() > MAX_LINES) {
                logs.remove(0);
            }
        }
        appendToFile(line);
    }

    /**
     * 获取所有日志（内存 + 当日文件），保持原有调用方式不变。
     */
    public static List<String> getLogs() {
        synchronized (lock) {
            ensureTodayLoaded();
            return new ArrayList<>(logs);
        }
    }

    /**
     * 清空内存中的日志并删除当日日志文件，保持原有调用方式不变。
     */
    public static void clear() {
        synchronized (lock) {
            logs.clear();
            todayLoaded = false;
            loadedDate = null;
            File logFile = getTodayLogFile();
            if (logFile != null && logFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                logFile.delete();
            }
        }
    }

    private static void appendToFile(String line) {
        if (writeExecutor == null) {
            return;
        }
        writeExecutor.execute(() -> {
            File logFile = getTodayLogFile();
            if (logFile == null) {
                return;
            }
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true))) {
                writer.write(line);
                writer.newLine();
                Log.d(TAG, "日志已写入文件: " + logFile.getAbsolutePath());
            } catch (IOException e) {
                Log.e(TAG, "日志写入文件失败: " + logFile.getAbsolutePath(), e);
            }
        });
    }

    private static void ensureTodayLoaded() {
        if (appContext == null) {
            return;
        }
        String today = formatFileDate(new Date());
        if (today.equals(loadedDate)) {
            return;
        }
        logs.clear();
        todayLoaded = false;
        loadTodayLogs();
    }

    private static void loadTodayLogs() {
        File logFile = getTodayLogFile();
        if (logFile == null || !logFile.exists()) {
            todayLoaded = true;
            loadedDate = formatFileDate(new Date());
            return;
        }

        List<String> fileLines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(logFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    fileLines.add(LogSanitizer.sanitize(line));
                }
            }
        } catch (IOException e) {
            todayLoaded = true;
            loadedDate = formatFileDate(new Date());
            return;
        }

        // 将文件历史与内存中已有的日志合并，保留最近的 MAX_LINES 条
        List<String> merged = new ArrayList<>(fileLines);
        merged.addAll(logs);
        if (merged.size() > MAX_LINES) {
            merged = merged.subList(merged.size() - MAX_LINES, merged.size());
        }
        logs.clear();
        logs.addAll(merged);
        todayLoaded = true;
        loadedDate = formatFileDate(new Date());
    }

    private static File getTodayLogFile() {
        if (logDir == null) {
            return null;
        }
        return new File(logDir, "log_" + formatFileDate(new Date()) + ".txt");
    }

    private static String formatFileDate(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date);
    }

    private static void cleanupOldLogs() {
        if (logDir == null || !logDir.exists()) {
            return;
        }
        File[] files = logDir.listFiles((dir, name) -> name.startsWith("log_") && name.endsWith(".txt"));
        if (files == null) {
            return;
        }

        Calendar threshold = Calendar.getInstance();
        threshold.add(Calendar.DAY_OF_YEAR, -KEEP_DAYS);
        String thresholdStr = formatFileDate(threshold.getTime());

        for (File file : files) {
            String datePart = file.getName().replace("log_", "").replace(".txt", "");
            if (datePart.compareTo(thresholdStr) < 0) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }
}
