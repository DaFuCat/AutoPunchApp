package com.puch.autopunchapp.core.schedule;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

/**
 * 按“任务标识 + 状态签名”抑制重复的调度日志。
 *
 * <p>相同任务在相同触发时间下重复预约只记录一次；触发时间改变（例如滚到下一天）时重新记录。
 * 取消任务或权限状态变化时通过 {@link #forget(String)}、{@link #forgetByPrefix(String)}
 * 或 {@link #clear()} 清除状态，使后续恢复仍然可见。</p>
 */
public final class ScheduleLogDeduplicator {

    private final Map<String, Long> lastSignatureByKey = new HashMap<>();

    /**
     * 判断本次状态是否需要记录。仅当该 key 是第一次出现，或签名与上次不同才返回 true。
     */
    public synchronized boolean shouldLog(String key, long signature) {
        Objects.requireNonNull(key, "key");
        Long previous = lastSignatureByKey.get(key);
        if (previous != null && previous == signature) {
            return false;
        }
        lastSignatureByKey.put(key, signature);
        return true;
    }

    public synchronized void forget(String key) {
        lastSignatureByKey.remove(key);
    }

    /**
     * 清除某个任务前缀下的全部记录，包括 {@code prefix} 本身和 {@code prefix:...} 子项。
     */
    public synchronized void forgetByPrefix(String prefix) {
        Iterator<String> iterator = lastSignatureByKey.keySet().iterator();
        while (iterator.hasNext()) {
            String key = iterator.next();
            if (key.equals(prefix) || key.startsWith(prefix + ":")) {
                iterator.remove();
            }
        }
    }

    public synchronized void clear() {
        lastSignatureByKey.clear();
    }
}
