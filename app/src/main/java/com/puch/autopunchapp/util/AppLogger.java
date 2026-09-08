package com.puch.autopunchapp.util;

import com.puch.autopunchapp.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AppLogger {
    private static final List<String> logs = new ArrayList<>();
    private static final int MAX_LINES = 500;
    private static final Object lock = new Object();
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public static void log(String message) {
        synchronized (lock) {
            logs.add("[" + DATE_FORMAT.format(new Date()) + "] " + message);
            if (logs.size() > MAX_LINES) {
                logs.remove(0);
            }
        }
    }

    public static List<String> getLogs() {
        synchronized (lock) {
            return new ArrayList<>(logs);
        }
    }

    public static void clear() {
        synchronized (lock) {
            logs.clear();
        }
    }
}
