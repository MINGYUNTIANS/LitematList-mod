package com.litematlist.client;

import java.util.Objects;

/** 首次观测作为基线，之后只有连续稳定的值才会触发一次刷新。允许 null 表示未启用的渲染层。 */
final class StableValue<T> {
    private final long delayNanos;
    private boolean initialized;
    private boolean pending;
    private T applied;
    private T candidate;
    private long since;

    StableValue(long delayNanos) {
        this.delayNanos = delayNanos;
    }

    boolean changed(T value, long now) {
        if (!initialized || Objects.equals(applied, value)) {
            initialized = true;
            applied = value;
            pending = false;
            return false;
        }
        if (!pending || !Objects.equals(candidate, value)) {
            candidate = value;
            pending = true;
            since = now;
            return false;
        }
        if (now - since < delayNanos) return false;
        applied = value;
        pending = false;
        return true;
    }
}
